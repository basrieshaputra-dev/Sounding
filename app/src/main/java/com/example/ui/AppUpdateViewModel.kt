package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.util.AppUpdateCheckResult
import com.example.util.AppUpdateChecker
import com.example.util.GitHubReleaseInfo
import com.example.util.UpdateErrorReason
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppUpdateStatus {
    IDLE,
    CHECKING,
    FORCE_UPDATE_REQUIRED,
    UPDATE_AVAILABLE,
    UP_TO_DATE,
    OFFLINE_OR_TIMEOUT,
    RATE_LIMITED,
    NO_RELEASES_YET,
    ERROR
}

data class AppUpdateUiState(
    val status: AppUpdateStatus = AppUpdateStatus.IDLE,
    val currentVersionLabel: String = AppUpdateChecker.formatCurrentVersionLabel(BuildConfig.VERSION_NAME),
    val currentVersionCode: Int = BuildConfig.VERSION_CODE,
    val latestVersionCode: Int = 0,
    val minRequiredVersionCode: Int = 0,
    val availableRelease: GitHubReleaseInfo? = null,
    val latestTagSeen: String = "",
    val showUpdateDialog: Boolean = false,
    val showUpdateBanner: Boolean = false,
    val lastCheckWasManual: Boolean = false,
    val manualCheckSequence: Int = 0,
    val pendingNotificationRelease: GitHubReleaseInfo? = null,
    val isForceUpdateRechecking: Boolean = false,
    val forceUpdateRecheckError: String? = null
) {
    val isChecking: Boolean get() = status == AppUpdateStatus.CHECKING || isForceUpdateRechecking
    val isForceUpdateRequired: Boolean
        get() = status == AppUpdateStatus.FORCE_UPDATE_REQUIRED && availableRelease != null
    val hasUpdate: Boolean
        get() = (status == AppUpdateStatus.UPDATE_AVAILABLE || status == AppUpdateStatus.FORCE_UPDATE_REQUIRED) &&
            availableRelease != null
}

class AppUpdateViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val _uiState = MutableStateFlow(AppUpdateUiState())
    val uiState: StateFlow<AppUpdateUiState> = _uiState.asStateFlow()

    private var hasRunAutomaticStartupCheck = false
    private var lastAutoRetryAtMs = 0L
    private var lastNotifiedTag: String? = null

    private val safeHandler = CoroutineExceptionHandler { _, throwable ->
        Log.w(TAG, "Suppressed unexpected error during update check", throwable)
        _uiState.update { current ->
            when {
                current.isForceUpdateRequired -> current.copy(isForceUpdateRechecking = false)
                current.status == AppUpdateStatus.CHECKING -> current.copy(status = AppUpdateStatus.ERROR)
                else -> current
            }
        }
    }

    fun checkAutomaticallyOnce() {
        if (hasRunAutomaticStartupCheck) return
        hasRunAutomaticStartupCheck = true
        lastAutoRetryAtMs = System.currentTimeMillis()
        checkForUpdates(isManual = false)
    }

    /**
     * Retries version check cleanly on foreground resume if the earlier automatic check
     * failed because the device was temporarily offline (throttled to avoid redundant calls).
     */
    fun retryAutomaticCheckIfNeededOnResume() {
        val current = _uiState.value
        if (current.isChecking || current.isForceUpdateRequired) return
        val shouldRetry = current.status == AppUpdateStatus.IDLE ||
            current.status == AppUpdateStatus.OFFLINE_OR_TIMEOUT ||
            current.status == AppUpdateStatus.ERROR
        if (!shouldRetry) return
        val now = System.currentTimeMillis()
        if (now - lastAutoRetryAtMs < AUTO_RETRY_COOLDOWN_MS) return
        lastAutoRetryAtMs = now
        checkForUpdates(isManual = false)
    }

    fun checkForUpdates(isManual: Boolean) {
        val snapshot = _uiState.value
        if (snapshot.isChecking) return

        val wasForceBlocking = snapshot.isForceUpdateRequired
        _uiState.update {
            if (wasForceBlocking) {
                it.copy(
                    isForceUpdateRechecking = true,
                    forceUpdateRecheckError = null,
                    lastCheckWasManual = isManual
                )
            } else {
                it.copy(
                    status = AppUpdateStatus.CHECKING,
                    lastCheckWasManual = isManual
                )
            }
        }

        viewModelScope.launch(safeHandler) {
            val result = try {
                AppUpdateChecker.checkLatestRelease(
                    context = appContext,
                    currentVersionName = BuildConfig.VERSION_NAME,
                    currentVersionCode = BuildConfig.VERSION_CODE
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                Log.w(TAG, "Update check failed safely", t)
                AppUpdateCheckResult.Error(
                    reason = UpdateErrorReason.SERVER_OR_PARSE_ERROR,
                    detail = t.localizedMessage.orEmpty()
                )
            }

            when (result) {
                is AppUpdateCheckResult.ForceUpdateRequired -> {
                    _uiState.update { current ->
                        current.copy(
                            status = AppUpdateStatus.FORCE_UPDATE_REQUIRED,
                            currentVersionLabel = result.currentVersion,
                            currentVersionCode = result.currentVersionCode,
                            latestVersionCode = result.latestVersionCode,
                            minRequiredVersionCode = result.minRequiredVersionCode,
                            availableRelease = result.release,
                            latestTagSeen = result.release.displayVersion,
                            showUpdateDialog = false,
                            showUpdateBanner = false,
                            isForceUpdateRechecking = false,
                            forceUpdateRecheckError = null,
                            lastCheckWasManual = isManual,
                            manualCheckSequence = if (isManual) current.manualCheckSequence + 1 else current.manualCheckSequence
                        )
                    }
                }

                is AppUpdateCheckResult.UpdateAvailable -> {
                    val shouldNotify = isManual || lastNotifiedTag != result.release.tagName
                    if (shouldNotify) {
                        lastNotifiedTag = result.release.tagName
                    }
                    _uiState.update { current ->
                        current.copy(
                            status = AppUpdateStatus.UPDATE_AVAILABLE,
                            currentVersionLabel = result.currentVersion,
                            latestVersionCode = result.latestVersionCode,
                            minRequiredVersionCode = result.minRequiredVersionCode,
                            availableRelease = result.release,
                            latestTagSeen = result.release.displayVersion,
                            showUpdateDialog = true,
                            showUpdateBanner = true,
                            isForceUpdateRechecking = false,
                            forceUpdateRecheckError = null,
                            lastCheckWasManual = isManual,
                            manualCheckSequence = if (isManual) current.manualCheckSequence + 1 else current.manualCheckSequence,
                            pendingNotificationRelease = if (shouldNotify) result.release else current.pendingNotificationRelease
                        )
                    }
                }

                is AppUpdateCheckResult.UpToDate -> {
                    _uiState.update { current ->
                        current.copy(
                            status = AppUpdateStatus.UP_TO_DATE,
                            currentVersionLabel = result.currentVersion,
                            latestVersionCode = 0,
                            minRequiredVersionCode = 0,
                            availableRelease = null,
                            latestTagSeen = result.latestTag,
                            showUpdateDialog = false,
                            showUpdateBanner = false,
                            isForceUpdateRechecking = false,
                            forceUpdateRecheckError = null,
                            lastCheckWasManual = isManual,
                            manualCheckSequence = if (isManual) current.manualCheckSequence + 1 else current.manualCheckSequence
                        )
                    }
                }

                is AppUpdateCheckResult.Error -> {
                    val mappedStatus = when (result.reason) {
                        UpdateErrorReason.OFFLINE_OR_TIMEOUT -> AppUpdateStatus.OFFLINE_OR_TIMEOUT
                        UpdateErrorReason.RATE_LIMITED -> AppUpdateStatus.RATE_LIMITED
                        UpdateErrorReason.NO_RELEASES_YET -> AppUpdateStatus.NO_RELEASES_YET
                        UpdateErrorReason.SERVER_OR_PARSE_ERROR -> AppUpdateStatus.ERROR
                    }
                    _uiState.update { current ->
                        // Never weaken an active Force Update block on a failed recheck (fail-closed)
                        if (current.isForceUpdateRequired) {
                            current.copy(
                                isForceUpdateRechecking = false,
                                forceUpdateRecheckError = mappedStatus.name
                            )
                        } else if (!isManual && current.availableRelease != null) {
                            current.copy(
                                status = AppUpdateStatus.UPDATE_AVAILABLE,
                                isForceUpdateRechecking = false
                            )
                        } else {
                            current.copy(
                                status = mappedStatus,
                                isForceUpdateRechecking = false,
                                lastCheckWasManual = isManual,
                                manualCheckSequence = if (isManual) current.manualCheckSequence + 1 else current.manualCheckSequence
                            )
                        }
                    }
                }
            }
        }
    }

    fun openUpdateDialog() {
        val current = _uiState.value
        if (current.availableRelease != null && !current.isForceUpdateRequired) {
            _uiState.update { it.copy(showUpdateDialog = true) }
        }
    }

    fun dismissUpdateDialog() {
        if (_uiState.value.isForceUpdateRequired) return
        _uiState.update { it.copy(showUpdateDialog = false) }
    }

    fun dismissUpdateBanner() {
        if (_uiState.value.isForceUpdateRequired) return
        _uiState.update { it.copy(showUpdateBanner = false) }
    }

    fun consumePendingNotification() {
        _uiState.update { it.copy(pendingNotificationRelease = null) }
    }

    companion object {
        private const val TAG = "AppUpdateViewModel"
        private const val AUTO_RETRY_COOLDOWN_MS = 30_000L
    }
}
