package com.example

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.firebase.AppCheckInitializer
import com.example.data.firebase.EmailVerificationAuthHelper
import com.example.data.firebase.FirebaseSafeProvider
import com.example.data.local.DisplayPreferences
import com.example.data.photoreport.PhotoReportJobStatus
import com.example.data.photoreport.PhotoReportNotifier
import com.example.data.photoreport.PhotoReportOcrWorker
import com.example.data.photoreport.PhotoReportStore
import com.example.ui.AppTab
import com.example.ui.AppUpdateStatus
import com.example.ui.AppUpdateUiState
import com.example.ui.AppUpdateViewModel
import com.example.ui.SoundingUiState
import com.example.ui.SoundingViewModel
import com.example.ui.UsernamePasswordLoginResult
import com.example.ui.components.AnimatedGradientBottomNav
import com.example.ui.components.AnimatedGradientNavRail
import com.example.ui.components.ExportDraftJpgBottomSheet
import com.example.ui.components.ExportJpgReportSheet
import com.example.ui.components.ForceUpdateBlockingScreen
import com.example.ui.components.UpdateAvailableBanner
import com.example.ui.components.UpdateAvailableDialog
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AppSplashScreen
import com.example.ui.screens.BlendingScreen
import com.example.ui.screens.CalculatorScreen
import com.example.ui.screens.DisplaySettingsScreen
import com.example.ui.screens.DraftReportScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.LicenseActivationBottomSheet
import com.example.ui.screens.LicenseExpiredScreen
import com.example.ui.screens.OilMovementScreen
import com.example.ui.screens.OperatorAuthScreen
import com.example.ui.screens.OperatorSectionHomeScreen
import com.example.ui.screens.PhotoReportCaptureScreen
import com.example.ui.screens.PhotoReportQuickCheckScreen
import com.example.ui.screens.SwitchUsernameBottomSheet
import com.example.ui.theme.MonoTypography
import com.example.ui.theme.SoundingTangkiTheme
import com.example.ui.theme.SoundingThemeExtras
import com.example.util.AppUpdateChecker
import com.example.util.AppUpdateNotifier
import com.example.util.DailyReportJpgGenerator
import com.example.util.GitHubReleaseInfo
import com.example.util.PhotoShiftReportJpgGenerator
import com.example.util.ShiftDraftJpgGenerator
import com.example.util.SoundingFormatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class EmailVerificationRequest(
    val username: String,
    val email: String = ""
)

class MainActivity : ComponentActivity() {

    private val pendingPhotoCameraTrigger = MutableStateFlow(false)
    private val pendingOpenPhotoReportId = MutableStateFlow<String?>(null)

    private fun handleLaunchIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.action == PhotoReportNotifier.ACTION_PHOTO_REPORT_CAMERA) {
            pendingPhotoCameraTrigger.value = true
        }
        val openReportId = intent.getStringExtra(PhotoReportNotifier.EXTRA_OPEN_PHOTO_REPORT_ID)
        if (!openReportId.isNullOrBlank()) {
            pendingOpenPhotoReportId.value = openReportId
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunchIntent(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                splashScreen.setOnExitAnimationListener { splashScreenView ->
                    splashScreenView.remove()
                }
            }
        }
        AppCheckInitializer.configureAppCheck(this, intent)
        FirebaseSafeProvider.ensureInitialized(applicationContext)
        DisplayPreferences.ensureLoaded(applicationContext)
        PhotoReportStore.ensureLoaded(applicationContext)
        PhotoReportNotifier.ensureChannel(applicationContext)
        handleLaunchIntent(intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching {
                window.decorView.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_YES
            }
        }
        setContent {
            val viewModel: SoundingViewModel = viewModel(
                factory = SoundingViewModel.provideFactory(applicationContext)
            )
            val updateViewModel: AppUpdateViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val updateUiState by updateViewModel.uiState.collectAsStateWithLifecycle()
            val photoReports by PhotoReportStore.records.collectAsStateWithLifecycle()
            val displaySettings by DisplayPreferences.state.collectAsStateWithLifecycle()
            val isSystemDark = isSystemInDarkTheme()
            val effectiveDarkTheme = displaySettings.resolveIsDark(isSystemDark)
            val shortcutCameraTrigger by pendingPhotoCameraTrigger.collectAsStateWithLifecycle()
            val notifOpenReportId by pendingOpenPhotoReportId.collectAsStateWithLifecycle()
            var showSplash by rememberSaveable { mutableStateOf(true) }
            var hasEnteredSection by rememberSaveable { mutableStateOf(false) }
            var showPhotoCaptureScreen by rememberSaveable { mutableStateOf(false) }
            var showDisplaySettings by rememberSaveable { mutableStateOf(false) }
            var activeQuickCheckJobId by rememberSaveable { mutableStateOf<String?>(null) }
            var authOverlayRequest by remember { mutableStateOf<EmailVerificationRequest?>(null) }
            var hasRequestedNotifPermission by remember { mutableStateOf(false) }
            var deferredNotificationRelease by remember { mutableStateOf<GitHubReleaseInfo?>(null) }
            val activityScope = rememberCoroutineScope()
            val rootLifecycleOwner = LocalLifecycleOwner.current

            DisposableEffect(rootLifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        PhotoReportStore.reloadFromDisk(applicationContext)
                        updateViewModel.retryAutomaticCheckIfNeededOnResume()
                    }
                }
                rootLifecycleOwner.lifecycle.addObserver(observer)
                onDispose { rootLifecycleOwner.lifecycle.removeObserver(observer) }
            }

            LaunchedEffect(shortcutCameraTrigger, uiState.isOperatorLoggedIn, updateUiState.isForceUpdateRequired) {
                if (shortcutCameraTrigger && uiState.isOperatorLoggedIn && !updateUiState.isForceUpdateRequired) {
                    pendingPhotoCameraTrigger.value = false
                    showSplash = false
                    showDisplaySettings = false
                    activeQuickCheckJobId = null
                    showPhotoCaptureScreen = true
                }
            }

            LaunchedEffect(notifOpenReportId, uiState.isOperatorLoggedIn, updateUiState.isForceUpdateRequired) {
                val targetId = notifOpenReportId
                if (!targetId.isNullOrBlank() && uiState.isOperatorLoggedIn && !updateUiState.isForceUpdateRequired) {
                    pendingOpenPhotoReportId.value = null
                    showSplash = false
                    showDisplaySettings = false
                    showPhotoCaptureScreen = false
                    activeQuickCheckJobId = targetId
                }
            }

            LaunchedEffect(uiState.isOperatorLoggedIn, updateUiState.isForceUpdateRequired) {
                if (!uiState.isOperatorLoggedIn || updateUiState.isForceUpdateRequired) {
                    hasEnteredSection = false
                    showPhotoCaptureScreen = false
                    showDisplaySettings = false
                    activeQuickCheckJobId = null
                    authOverlayRequest = null
                }
            }

            LaunchedEffect(showSplash, effectiveDarkTheme) {
                if (showSplash) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        ),
                        navigationBarStyle = SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    )
                } else {
                    val surfaceColor = if (effectiveDarkTheme) 0xFF0B1715.toInt() else 0xFFF3F6F3.toInt()
                    runCatching {
                        window.setBackgroundDrawable(ColorDrawable(surfaceColor))
                    }
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    )
                }
            }

            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { granted ->
                val queued = deferredNotificationRelease
                deferredNotificationRelease = null
                if (granted && queued != null) {
                    AppUpdateNotifier.showUpdateNotification(applicationContext, queued)
                }
            }

            // Automatic asynchronous check for latest GitHub release once when the app opens
            LaunchedEffect(Unit) {
                AppUpdateNotifier.ensureNotificationChannel(applicationContext)
                updateViewModel.checkAutomaticallyOnce()
            }

            // Dispatch local Android notification safely when an update is detected
            LaunchedEffect(updateUiState.pendingNotificationRelease) {
                val pendingRelease = updateUiState.pendingNotificationRelease ?: return@LaunchedEffect
                updateViewModel.consumePendingNotification()
                if (AppUpdateNotifier.hasNotificationPermission(applicationContext)) {
                    AppUpdateNotifier.showUpdateNotification(applicationContext, pendingRelease)
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasRequestedNotifPermission) {
                    hasRequestedNotifPermission = true
                    deferredNotificationRelease = pendingRelease
                    runCatching {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }.onFailure {
                        deferredNotificationRelease = null
                    }
                }
            }

            fun openUpdateDownload(release: GitHubReleaseInfo) {
                val opened = AppUpdateChecker.openUpdateDownloadUrl(
                    context = this@MainActivity,
                    rawUrl = release.bestDownloadUrl,
                    allowTrustedDirectHttps = release.allowDirectHttpsDownload
                )
                if (!opened) {
                    runCatching {
                        Toast.makeText(
                            this@MainActivity,
                            getString(R.string.msg_update_browser_failed),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }

            val showAuthScreen = !uiState.isOperatorLoggedIn || authOverlayRequest != null
            val forceUpdateRelease = updateUiState.availableRelease
            val showForceUpdateGate = updateUiState.isForceUpdateRequired && forceUpdateRelease != null

            val toggleQuickThemeAction = {
                DisplayPreferences.toggleQuickTheme(applicationContext, effectiveDarkTheme)
                Unit
            }

            SoundingTangkiTheme(
                darkTheme = effectiveDarkTheme,
                displaySettings = displaySettings
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (showForceUpdateGate && forceUpdateRelease != null) {
                        ForceUpdateBlockingScreen(
                            currentVersionLabel = updateUiState.currentVersionLabel,
                            currentVersionCode = updateUiState.currentVersionCode,
                            minRequiredVersionCode = updateUiState.minRequiredVersionCode,
                            latestVersionCode = updateUiState.latestVersionCode,
                            release = forceUpdateRelease,
                            isRechecking = updateUiState.isForceUpdateRechecking,
                            recheckError = updateUiState.forceUpdateRecheckError,
                            onDownloadApk = ::openUpdateDownload,
                            onRecheckVersion = { updateViewModel.checkForUpdates(isManual = true) }
                        )
                    } else if (showAuthScreen) {
                        val req = authOverlayRequest
                        OperatorAuthScreen(
                            verifiedAccounts = uiState.verifiedAccounts,
                            savedCredentialUsernames = uiState.savedCredentialUsernames,
                            pendingVerification = uiState.pendingEmailVerification,
                            initialAccountName = req?.username ?: uiState.activeAccountName,
                            initialEmail = req?.email ?: uiState.activeOperatorEmail,
                            forceRegisterTab = req != null,
                            allowCancelBack = uiState.isOperatorLoggedIn && req != null,
                            isNetworkOnline = uiState.isNetworkOnline,
                            onCheckNetworkOnline = viewModel::isNetworkCurrentlyOnline,
                            onLoadSavedPassword = viewModel::getSavedPasswordForAccount,
                            onForgetSavedAccount = viewModel::forgetSavedAccountCredentials,
                            onLoginWithUsernamePassword = { rawUsername, rawPassword, rememberCredentials ->
                                val result = viewModel.authenticateWithUsernameAndPassword(
                                    rawIdentifier = rawUsername,
                                    rawPassword = rawPassword,
                                    rememberCredentials = rememberCredentials
                                )
                                if (result is UsernamePasswordLoginResult.Success) {
                                    authOverlayRequest = null
                                }
                                result
                            },
                            onResolvePasswordResetEmail = viewModel::resolveEmailForPasswordReset,
                            onSavePendingVerification = { rawUsername, email, passwordHash, rawPasswordToRemember ->
                                viewModel.savePendingEmailVerification(
                                    rawUsername = rawUsername,
                                    email = email,
                                    passwordHash = passwordHash,
                                    rawPasswordToRemember = rawPasswordToRemember
                                )
                            },
                            onClearPendingVerification = {
                                viewModel.clearPendingEmailVerification()
                            },
                            onAccountEmailVerified = { rawUsername, email, passwordHash, rawPasswordToRemember ->
                                viewModel.completeVerifiedAccountRegistration(
                                    rawUsername = rawUsername,
                                    email = email,
                                    passwordHash = passwordHash,
                                    rawPasswordToRemember = rawPasswordToRemember
                                )
                                authOverlayRequest = null
                            },
                            onCancelBack = { authOverlayRequest = null }
                        )
                    } else if (showPhotoCaptureScreen) {
                        PhotoReportCaptureScreen(
                            activeSectionId = uiState.selectedSection.id,
                            autoLaunchCamera = true,
                            onJobQueued = { recordId, isOnlineNow ->
                                showPhotoCaptureScreen = false
                                activeQuickCheckJobId = recordId
                                runCatching {
                                    Toast.makeText(
                                        this@MainActivity,
                                        getString(
                                            if (isOnlineNow) R.string.photo_report_msg_processing_started
                                            else R.string.photo_report_msg_queued_offline
                                        ),
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            },
                            onClose = { showPhotoCaptureScreen = false }
                        )
                    } else if (activeQuickCheckJobId != null) {
                        val activeRecord = photoReports.firstOrNull { it.id == activeQuickCheckJobId }
                        if (activeRecord == null) {
                            activeQuickCheckJobId = null
                        } else {
                            PhotoReportQuickCheckScreen(
                                record = activeRecord,
                                onShareJpgFile = { file ->
                                    if (!shareJpgImage(this@MainActivity, file)) {
                                        runCatching {
                                            Toast.makeText(
                                                this@MainActivity,
                                                getString(R.string.msg_share_failed),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                },
                                onClose = { activeQuickCheckJobId = null }
                            )
                        }
                    } else if (showDisplaySettings) {
                        DisplaySettingsScreen(
                            settings = displaySettings,
                            onUpdateSettings = { transform ->
                                DisplayPreferences.update(applicationContext, transform)
                            },
                            onResetToDefaults = {
                                DisplayPreferences.resetToDefaults(applicationContext)
                            },
                            onClose = { showDisplaySettings = false }
                        )
                    } else if (!hasEnteredSection) {
                        val sectionPhotoReports = remember(photoReports, uiState.selectedSection) {
                            photoReports.filter { it.sectionId.equals(uiState.selectedSection.id, ignoreCase = true) }
                        }
                        OperatorSectionHomeScreen(
                            activeAccountName = uiState.activeAccountName,
                            selectedSection = uiState.selectedSection,
                            isDarkTheme = effectiveDarkTheme,
                            isOnlineRealtime = uiState.isOnlineRealtime,
                            photoReports = sectionPhotoReports,
                            onToggleTheme = toggleQuickThemeAction,
                            onOpenDisplaySettings = { showDisplaySettings = true },
                            onOpenPhotoReportCamera = { showPhotoCaptureScreen = true },
                            onOpenLatestReadyPhotoReport = { rec -> activeQuickCheckJobId = rec.id },
                            onSelectAvailableSection = { section ->
                                viewModel.selectOperatorSection(section)
                                hasEnteredSection = true
                            }
                        )
                    } else {
                        val sectionPhotoReports = remember(photoReports, uiState.selectedSection) {
                            photoReports.filter { it.sectionId.equals(uiState.selectedSection.id, ignoreCase = true) }
                        }
                        SoundingTangkiApp(
                            uiState = uiState,
                            isDarkTheme = effectiveDarkTheme,
                            viewModel = viewModel,
                            updateUiState = updateUiState,
                            photoReports = sectionPhotoReports,
                            onToggleTheme = toggleQuickThemeAction,
                            onOpenDisplaySettings = { showDisplaySettings = true },
                            onOpenPhotoReportCamera = { showPhotoCaptureScreen = true },
                            onOpenPhotoReportQuickCheck = { rec -> activeQuickCheckJobId = rec.id },
                            onRetryPhotoReport = { rec ->
                                PhotoReportStore.upsertRecord(
                                    applicationContext,
                                    rec.copy(
                                        status = PhotoReportJobStatus.QUEUED_OFFLINE.name,
                                        errorMessage = ""
                                    )
                                )
                                PhotoReportOcrWorker.enqueue(applicationContext, rec.id)
                                runCatching {
                                    Toast.makeText(
                                        this@MainActivity,
                                        getString(R.string.quick_check_msg_requeued),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            onDeletePhotoReport = { rec ->
                                activityScope.launch {
                                    withContext(Dispatchers.IO) {
                                        PhotoReportStore.deleteRecord(applicationContext, rec.id)
                                    }
                                    runCatching {
                                        Toast.makeText(
                                            this@MainActivity,
                                            getString(R.string.quick_check_msg_deleted),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            },
                            onSwitchSection = { hasEnteredSection = false },
                            onCheckForUpdate = { updateViewModel.checkForUpdates(isManual = true) },
                            onOpenUpdateDialog = updateViewModel::openUpdateDialog,
                            onDismissUpdateBanner = updateViewModel::dismissUpdateBanner,
                            onDownloadUpdate = ::openUpdateDownload,
                            onOpenEmailVerification = { username, email ->
                                authOverlayRequest = EmailVerificationRequest(
                                    username = username,
                                    email = email
                                )
                            }
                        )
                    }

                    if (showSplash) {
                        AppSplashScreen(
                            onSplashFinished = { showSplash = false }
                        )
                    }
                }

                val dialogRelease = updateUiState.availableRelease
                if (!showSplash && !showForceUpdateGate && uiState.isOperatorLoggedIn && updateUiState.showUpdateDialog && dialogRelease != null) {
                    UpdateAvailableDialog(
                        currentVersionLabel = updateUiState.currentVersionLabel,
                        release = dialogRelease,
                        onDownloadApk = { release ->
                            updateViewModel.dismissUpdateDialog()
                            openUpdateDownload(release)
                        },
                        onDismiss = updateViewModel::dismissUpdateDialog
                    )
                }
            }
        }
    }
}

@Composable
fun SoundingTangkiApp(
    uiState: SoundingUiState,
    isDarkTheme: Boolean,
    viewModel: SoundingViewModel,
    updateUiState: AppUpdateUiState,
    photoReports: List<com.example.data.photoreport.PhotoShiftReportRecord> = emptyList(),
    onToggleTheme: () -> Unit = viewModel::toggleTheme,
    onOpenDisplaySettings: () -> Unit = {},
    onOpenPhotoReportCamera: () -> Unit = {},
    onOpenPhotoReportQuickCheck: (com.example.data.photoreport.PhotoShiftReportRecord) -> Unit = {},
    onRetryPhotoReport: (com.example.data.photoreport.PhotoShiftReportRecord) -> Unit = {},
    onDeletePhotoReport: (com.example.data.photoreport.PhotoShiftReportRecord) -> Unit = {},
    onSwitchSection: () -> Unit,
    onCheckForUpdate: () -> Unit,
    onOpenUpdateDialog: () -> Unit,
    onDismissUpdateBanner: () -> Unit,
    onDownloadUpdate: (GitHubReleaseInfo) -> Unit,
    onOpenEmailVerification: (username: String, email: String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showExportJpgSheet by remember { mutableStateOf(false) }
    var showExportDraftJpgSheet by remember { mutableStateOf(false) }
    var showLicenseActivationSheet by remember { mutableStateOf(false) }
    var showSwitchUsernameSheet by remember { mutableStateOf(false) }
    var pendingJpgBytes by remember { mutableStateOf<ByteArray?>(null) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshLicenseState()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun showFeedback(message: String) {
        scope.launch {
            runCatching {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(
                    message = message,
                    duration = SnackbarDuration.Short
                )
            }
        }
    }

    // Surface any Firebase / Firestore / local persistence error on screen cleanly instead of force-closing
    LaunchedEffect(uiState.cloudSyncError) {
        val err = uiState.cloudSyncError
        if (!err.isNullOrBlank()) {
            runCatching {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(
                    message = err,
                    duration = SnackbarDuration.Long
                )
            }
            viewModel.clearCloudError()
        }
    }

    // Surface feedback after a manual "Cek Update" action from About screen
    LaunchedEffect(updateUiState.manualCheckSequence) {
        if (updateUiState.manualCheckSequence <= 0) return@LaunchedEffect
        val feedbackMessage = when (updateUiState.status) {
            AppUpdateStatus.UP_TO_DATE -> context.getString(
                R.string.msg_update_up_to_date,
                updateUiState.latestTagSeen.ifBlank { updateUiState.currentVersionLabel }
            )
            AppUpdateStatus.UPDATE_AVAILABLE -> context.getString(
                R.string.msg_update_found,
                updateUiState.availableRelease?.displayVersion ?: "-"
            )
            AppUpdateStatus.OFFLINE_OR_TIMEOUT -> context.getString(R.string.about_update_status_offline)
            AppUpdateStatus.RATE_LIMITED -> context.getString(R.string.about_update_status_rate_limited)
            AppUpdateStatus.NO_RELEASES_YET -> context.getString(R.string.about_update_status_no_release)
            AppUpdateStatus.ERROR -> context.getString(R.string.about_update_status_error)
            else -> null
        }
        if (!feedbackMessage.isNullOrBlank()) {
            showFeedback(feedbackMessage)
        }
    }

    fun openEmailCloudVerification() {
        onOpenEmailVerification(
            uiState.activeAccountName,
            uiState.activeOperatorEmail.ifBlank { uiState.currentUserEmail }
        )
    }

    val csvDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val csvData = viewModel.getCsvExportText() ?: return@rememberLauncherForActivityResult
        scope.launch {
            val savedOk = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(csvData.toByteArray(Charsets.UTF_8))
                    } != null
                }.getOrDefault(false)
            }
            showFeedback(
                context.getString(
                    if (savedOk) R.string.msg_csv_exported else R.string.msg_csv_export_failed
                )
            )
        }
    }

    val jpgDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/jpeg")
    ) { uri ->
        val bytes = pendingJpgBytes
        pendingJpgBytes = null
        if (uri == null || bytes == null) return@rememberLauncherForActivityResult
        scope.launch {
            val savedOk = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(bytes)
                    } != null
                }.getOrDefault(false)
            }
            showFeedback(
                context.getString(
                    if (savedOk) R.string.msg_jpg_saved else R.string.msg_jpg_failed
                )
            )
        }
    }

    // When 60-day trial has expired and no permanent license is active, lock the app behind activation
    if (uiState.licenseState.isTrialExpired && !uiState.licenseState.isActivated) {
        LicenseExpiredScreen(
            onActivateLicense = viewModel::activateLicense,
            onActivatedSuccess = { code ->
                showFeedback(context.getString(R.string.msg_license_activated, code))
            }
        )
        return
    }

    // Hardware back returns cleanly to Calculator from secondary tabs, or back to Operator Section Home
    BackHandler(enabled = true) {
        if (uiState.selectedTab != AppTab.CALCULATOR) {
            viewModel.selectTab(AppTab.CALCULATOR)
        } else {
            onSwitchSection()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 720.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                AppBrandHeader(
                    activeAccountName = uiState.activeAccountName,
                    isDarkTheme = isDarkTheme,
                    isCloudConnected = uiState.isCloudConnected,
                    isOnlineRealtime = uiState.isOnlineRealtime,
                    isAboutSelected = uiState.selectedTab == AppTab.ABOUT,
                    onSwitchSection = onSwitchSection,
                    onOpenSwitchAccount = { showSwitchUsernameSheet = true },
                    onConnectCloud = ::openEmailCloudVerification,
                    onToggleTheme = onToggleTheme,
                    onOpenDisplaySettings = onOpenDisplaySettings,
                    onOpenAbout = {
                        viewModel.selectTab(
                            if (uiState.selectedTab == AppTab.ABOUT) AppTab.CALCULATOR else AppTab.ABOUT
                        )
                    }
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    AnimatedGradientBottomNav(
                        selectedTab = uiState.selectedTab,
                        logCount = uiState.historyRecords.size,
                        onSelectTab = viewModel::selectTab
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    AnimatedGradientNavRail(
                        selectedTab = uiState.selectedTab,
                        logCount = uiState.historyRecords.size,
                        onSelectTab = viewModel::selectTab
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    val bannerRelease = updateUiState.availableRelease
                    if (updateUiState.showUpdateBanner && bannerRelease != null) {
                        UpdateAvailableBanner(
                            currentVersionLabel = updateUiState.currentVersionLabel,
                            release = bannerRelease,
                            onOpenDetails = onOpenUpdateDialog,
                            onDismiss = onDismissUpdateBanner
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        if (!uiState.isLoaded) {
                            CircularProgressIndicator(
                                modifier = Modifier.align(Alignment.Center),
                                color = SoundingThemeExtras.colors.leafAccent
                            )
                        } else {
                        when (uiState.selectedTab) {
                            AppTab.CALCULATOR -> CalculatorScreen(
                                uiState = uiState,
                                onSelectTank = viewModel::selectTank,
                                onSelectProduct = viewModel::selectProduct,
                                onToggleFavoriteProduct = viewModel::toggleFavoriteProduct,
                                onSoundingChanged = viewModel::updateSoundingInput,
                                onBottomSoundingChanged = viewModel::updateBottomSoundingInput,
                                onTempChanged = viewModel::updateTempInput,
                                onDiagramStockKgChanged = viewModel::updateDiagramStockKgInput,
                                onDiagramStockKgEditDone = viewModel::commitDiagramStockKgEdit,
                                onManualKgChanged = viewModel::updateManualKgInput,
                                onManualNoteChanged = viewModel::updateManualNoteInput,
                                onResetInput = viewModel::resetSoundingInput,
                                onSaveHistory = {
                                    viewModel.saveCurrentCalculation { tankId, kgFormatted ->
                                        showFeedback(
                                            context.getString(R.string.msg_saved, tankId, kgFormatted)
                                        )
                                    }
                                },
                                onCopyWhatsApp = { calc ->
                                    val summary = SoundingFormatters.formatWhatsAppSummary(calc)
                                    val copied = copyToClipboard(context, summary)
                                    showFeedback(
                                        context.getString(
                                            if (copied) R.string.msg_copied_wa else R.string.msg_clipboard_failed
                                        )
                                    )
                                },
                                onShareWhatsApp = { calc ->
                                    val summary = SoundingFormatters.formatWhatsAppSummary(calc)
                                    if (!sharePlainText(context, summary)) {
                                        showFeedback(context.getString(R.string.msg_share_failed))
                                    }
                                }
                            )

                            AppTab.BLENDING -> BlendingScreen(
                                activeAccountName = uiState.activeAccountName,
                                onCopyBlendingSummary = { summary ->
                                    val copied = copyToClipboard(context, summary)
                                    showFeedback(
                                        context.getString(
                                            if (copied) R.string.msg_blending_copied else R.string.msg_clipboard_failed
                                        )
                                    )
                                }
                            )

                            AppTab.HISTORY -> HistoryScreen(
                                uiState = uiState,
                                onSelectDateFilter = viewModel::setHistoryDateFilter,
                                onSelectAccountFilter = viewModel::setHistoryAccountFilter,
                                onOpenExportJpg = {
                                    if (uiState.logs.isEmpty()) {
                                        showFeedback(context.getString(R.string.msg_no_data_export))
                                    } else {
                                        showExportJpgSheet = true
                                    }
                                },
                                onExportCsv = {
                                    if (uiState.logs.isEmpty()) {
                                        showFeedback(context.getString(R.string.msg_no_data_export))
                                    } else {
                                        runCatching {
                                            csvDocumentLauncher.launch("rekap_sounding_tangki.csv")
                                        }.onFailure {
                                            showFeedback(context.getString(R.string.msg_file_picker_failed))
                                        }
                                    }
                                },
                                onCopyLogWa = { log ->
                                    val summary = SoundingFormatters.formatLogWhatsAppSummary(log)
                                    val copied = copyToClipboard(context, summary)
                                    showFeedback(
                                        context.getString(
                                            if (copied) R.string.msg_copied_wa else R.string.msg_clipboard_failed
                                        )
                                    )
                                },
                                onDeleteRecord = { record ->
                                    viewModel.deleteHistoryRecord(record) { deleted, tankId ->
                                        if (deleted) {
                                            showFeedback(context.getString(R.string.msg_deleted, tankId))
                                        } else {
                                            showFeedback(context.getString(R.string.msg_cannot_delete_other_shift))
                                        }
                                    }
                                },
                                onClearAllLogs = {
                                    viewModel.clearLocalLogs {
                                        showFeedback(context.getString(R.string.msg_all_cleared))
                                    }
                                }
                            )

                            AppTab.DRAFT -> DraftReportScreen(
                                draft = uiState.shiftDraft,
                                historyLogs = uiState.historyRecords.map { it.entity },
                                tankCapacitiesTon = remember(uiState.tanks) {
                                    uiState.tanks.associate { it.id to it.capacityTon }
                                },
                                calibrationDataset = viewModel.currentCalibrationDataset(),
                                availableProducts = uiState.products,
                                cloudShiftReports = uiState.filteredCloudShiftReports,
                                availableDraftDates = uiState.availableDraftDates,
                                availableDraftAccounts = uiState.availableDraftAccounts,
                                selectedDraftDateFilter = uiState.draftFilterDateKey,
                                selectedDraftAccountFilter = uiState.draftFilterAccount,
                                isViewingCloudReport = uiState.isViewingCloudReport,
                                onSelectDraftDateFilter = viewModel::setDraftDateFilter,
                                onSelectDraftAccountFilter = viewModel::setDraftAccountFilter,
                                onOpenCloudShiftReport = { report ->
                                    viewModel.openCloudShiftReport(report)
                                    showFeedback(
                                        context.getString(
                                            R.string.msg_loaded_shift_report,
                                            report.dateLabel.ifBlank { report.dateKey },
                                            report.displayAccountName.ifBlank { "-" }
                                        )
                                    )
                                },
                                onReturnToActiveDraft = viewModel::returnToCurrentDraft,
                                onSaveDraftToCloud = {
                                    if (com.example.data.model.ShiftDraftEngine.isDraftEditLocked(uiState.shiftDraft)) {
                                        showFeedback(context.getString(R.string.msg_draft_edit_locked))
                                    } else {
                                        viewModel.saveDraftToCloudNow { synced ->
                                            showFeedback(
                                                context.getString(
                                                    if (synced && uiState.isOnlineRealtime) {
                                                        R.string.msg_draft_saved_cloud
                                                    } else {
                                                        R.string.msg_draft_saved_offline
                                                    }
                                                )
                                            )
                                        }
                                    }
                                },
                                onDateChanged = viewModel::updateDraftDate,
                                onShiftChanged = viewModel::updateDraftShift,
                                onOperatorChanged = viewModel::updateDraftOperator,
                                onNbChanged = viewModel::updateDraftNb,
                                onUpdateTankRow = viewModel::updateDraftTankRow,
                                onSaveTransferRow = viewModel::saveDraftTransfer,
                                onDeleteTransferRow = viewModel::deleteDraftTransfer,
                                onSyncFromHistory = {
                                    if (com.example.data.model.ShiftDraftEngine.isDraftEditLocked(uiState.shiftDraft)) {
                                        showFeedback(context.getString(R.string.msg_draft_edit_locked))
                                    } else {
                                        viewModel.syncDraftFromHistory()
                                        showFeedback(context.getString(R.string.msg_draft_synced))
                                    }
                                },
                                onResetDraft = {
                                    viewModel.resetShiftDraft()
                                    showFeedback(context.getString(R.string.msg_draft_reset))
                                },
                                onOpenExportDraftJpg = { showExportDraftJpgSheet = true },
                                activeSectionId = uiState.selectedSection.id,
                                photoReports = photoReports,
                                onCapturePhotoReport = onOpenPhotoReportCamera,
                                onOpenPhotoReportQuickCheck = onOpenPhotoReportQuickCheck,
                                onSharePhotoReportJpg = { photoRecord ->
                                    scope.launch {
                                        val file = withContext(Dispatchers.IO) {
                                            val existing = photoRecord.jpgPath.takeIf { it.isNotBlank() }?.let { java.io.File(it) }
                                            if (existing != null && existing.exists() && existing.length() > 0L) {
                                                existing
                                            } else {
                                                val generated = PhotoShiftReportJpgGenerator.renderAndSave(
                                                    context = context,
                                                    record = photoRecord,
                                                    showDraftWatermark = !photoRecord.isVerified
                                                )
                                                PhotoReportStore.upsertRecord(
                                                    context = context,
                                                    record = photoRecord.copy(jpgPath = generated.absolutePath)
                                                )
                                                generated
                                            }
                                        }
                                        if (!shareJpgImage(context, file)) {
                                            showFeedback(context.getString(R.string.msg_share_failed))
                                        }
                                    }
                                },
                                onRetryPhotoReport = onRetryPhotoReport,
                                onDeletePhotoReport = onDeletePhotoReport
                            )

                            AppTab.OIL_MOVEMENT -> OilMovementScreen(
                                state = uiState.oilMovementState,
                                onUpdateReceiveDate = viewModel::updateOilReceiveDate,
                                onSaveReceiveEntry = viewModel::saveOilReceiveEntry,
                                onDeleteReceiveEntry = viewModel::deleteOilReceiveEntry,
                                onUpdateReturnDate = viewModel::updateOilReturnDate,
                                onSaveReturnEntry = viewModel::saveOilReturnEntry,
                                onDeleteReturnEntry = viewModel::deleteOilReturnEntry,
                                onClearAll = {
                                    viewModel.clearOilMovementEntries()
                                    showFeedback(context.getString(R.string.msg_oil_reset_done))
                                },
                                onAutoCopyWhatsApp = { reportText ->
                                    copyToClipboard(context, reportText)
                                },
                                onCopyWhatsApp = { reportText ->
                                    val copied = copyToClipboard(context, reportText)
                                    showFeedback(
                                        context.getString(
                                            if (copied) R.string.msg_oil_copied_wa else R.string.msg_clipboard_failed
                                        )
                                    )
                                },
                                onShareWhatsApp = { reportText ->
                                    if (!sharePlainText(context, reportText)) {
                                        showFeedback(context.getString(R.string.msg_share_failed))
                                    }
                                }
                            )

                            AppTab.ABOUT -> AboutScreen(
                                licenseState = uiState.licenseState,
                                activeAccountName = uiState.activeAccountName,
                                isCloudConnected = uiState.isCloudConnected,
                                cloudEmail = uiState.currentUserEmail.ifBlank { uiState.activeOperatorEmail },
                                isOnlineRealtime = uiState.isOnlineRealtime,
                                onOpenLicenseActivation = { showLicenseActivationSheet = true },
                                onOpenSwitchAccount = { showSwitchUsernameSheet = true },
                                onConnectCloud = ::openEmailCloudVerification,
                                onDisconnectCloud = {
                                    scope.launch {
                                        runCatching {
                                            EmailVerificationAuthHelper.performFirebaseSignOut(context)
                                        }
                                        showFeedback(context.getString(R.string.msg_cloud_disconnected))
                                    }
                                },
                                onLogoutAccount = {
                                    viewModel.logoutOperatorSession()
                                },
                                appUpdateState = updateUiState,
                                onCheckForUpdate = onCheckForUpdate,
                                onDownloadUpdate = onDownloadUpdate
                            )
                        }
                    }
                    }
                }
            }
        }
    }

    if (showExportJpgSheet) {
        ExportJpgReportSheet(
            initialOperatorName = uiState.lastOperatorName,
            latestLogEpochMs = uiState.logs.firstOrNull()?.createdAtEpochMs,
            onShareJpg = { metadata ->
                showExportJpgSheet = false
                viewModel.saveLastOperator(metadata.operatorName)
                val logsSnapshot = uiState.logs
                scope.launch {
                    val fileResult = withContext(Dispatchers.IO) {
                        runCatching {
                            val bytes = DailyReportJpgGenerator.renderToJpegBytes(
                                context = context,
                                logs = logsSnapshot,
                                metadata = metadata
                            )
                            DailyReportJpgGenerator.writeReportToCacheFile(context, bytes)
                        }
                    }
                    val file = fileResult.getOrNull()
                    if (file != null) {
                        if (!shareJpgImage(context, file)) {
                            showFeedback(context.getString(R.string.msg_share_failed))
                        }
                    } else {
                        showFeedback(context.getString(R.string.msg_jpg_failed))
                    }
                }
            },
            onDownloadJpg = { metadata ->
                showExportJpgSheet = false
                viewModel.saveLastOperator(metadata.operatorName)
                val logsSnapshot = uiState.logs
                scope.launch {
                    val bytesResult = withContext(Dispatchers.IO) {
                        runCatching {
                            DailyReportJpgGenerator.renderToJpegBytes(
                                context = context,
                                logs = logsSnapshot,
                                metadata = metadata
                            )
                        }
                    }
                    val bytes = bytesResult.getOrNull()
                    if (bytes != null) {
                        pendingJpgBytes = bytes
                        runCatching {
                            jpgDocumentLauncher.launch("laporan_sounding_harian.jpg")
                        }.onFailure {
                            pendingJpgBytes = null
                            showFeedback(context.getString(R.string.msg_file_picker_failed))
                        }
                    } else {
                        showFeedback(context.getString(R.string.msg_jpg_failed))
                    }
                }
            },
            onDismiss = { showExportJpgSheet = false }
        )
    }

    if (showExportDraftJpgSheet) {
        ExportDraftJpgBottomSheet(
            onShareJpg = {
                showExportDraftJpgSheet = false
                val draftSnapshot = uiState.shiftDraft
                scope.launch {
                    val fileResult = withContext(Dispatchers.IO) {
                        runCatching {
                            val bytes = ShiftDraftJpgGenerator.renderToJpegBytes(
                                context = context,
                                draft = draftSnapshot
                            )
                            ShiftDraftJpgGenerator.writeDraftToCacheFile(context, bytes)
                        }
                    }
                    val file = fileResult.getOrNull()
                    if (file != null) {
                        if (!shareJpgImage(context, file)) {
                            showFeedback(context.getString(R.string.msg_share_failed))
                        }
                    } else {
                        showFeedback(context.getString(R.string.msg_draft_jpg_failed))
                    }
                }
            },
            onDownloadJpg = {
                showExportDraftJpgSheet = false
                val draftSnapshot = uiState.shiftDraft
                scope.launch {
                    val bytesResult = withContext(Dispatchers.IO) {
                        runCatching {
                            ShiftDraftJpgGenerator.renderToJpegBytes(
                                context = context,
                                draft = draftSnapshot
                            )
                        }
                    }
                    val bytes = bytesResult.getOrNull()
                    if (bytes != null) {
                        pendingJpgBytes = bytes
                        runCatching {
                            jpgDocumentLauncher.launch("draft_laporan_shift.jpg")
                        }.onFailure {
                            pendingJpgBytes = null
                            showFeedback(context.getString(R.string.msg_file_picker_failed))
                        }
                    } else {
                        showFeedback(context.getString(R.string.msg_draft_jpg_failed))
                    }
                }
            },
            onDismiss = { showExportDraftJpgSheet = false }
        )
    }

    if (showLicenseActivationSheet && !uiState.licenseState.isActivated) {
        LicenseActivationBottomSheet(
            onActivateLicense = viewModel::activateLicense,
            onActivatedSuccess = { code ->
                showLicenseActivationSheet = false
                showFeedback(context.getString(R.string.msg_license_activated, code))
            },
            onDismiss = { showLicenseActivationSheet = false }
        )
    }

    if (showSwitchUsernameSheet) {
        SwitchUsernameBottomSheet(
            currentAccountName = uiState.activeAccountName,
            verifiedAccounts = uiState.verifiedAccounts,
            savedCredentialUsernames = uiState.savedCredentialUsernames,
            onLoadSavedPassword = viewModel::getSavedPasswordForAccount,
            onForgetSavedAccount = { forgottenAccount ->
                viewModel.forgetSavedAccountCredentials(forgottenAccount)
                showFeedback(
                    context.getString(R.string.msg_saved_credentials_removed, forgottenAccount)
                )
            },
            onAuthenticateSwitch = { rawUsername, rawPassword, rememberCredentials ->
                val result = viewModel.authenticateWithUsernameAndPassword(
                    rawIdentifier = rawUsername,
                    rawPassword = rawPassword,
                    rememberCredentials = rememberCredentials
                )
                if (result is UsernamePasswordLoginResult.Success) {
                    showSwitchUsernameSheet = false
                    showFeedback(
                        context.getString(R.string.msg_username_switched, result.accountName)
                    )
                }
                result
            },
            onRequestCreateVerifiedAccount = { rawUsername ->
                showSwitchUsernameSheet = false
                onOpenEmailVerification(rawUsername, "")
            },
            onDismiss = { showSwitchUsernameSheet = false }
        )
    }
}

@Composable
private fun AppBrandHeader(
    activeAccountName: String,
    isDarkTheme: Boolean,
    isCloudConnected: Boolean,
    isOnlineRealtime: Boolean,
    isAboutSelected: Boolean,
    onSwitchSection: () -> Unit,
    onOpenSwitchAccount: () -> Unit,
    onConnectCloud: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenDisplaySettings: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val extras = SoundingThemeExtras.colors
    val headerBrush = Brush.horizontalGradient(
        colors = listOf(
            extras.headerGradientStart,
            extras.headerGradientMid,
            extras.headerGradientEnd
        )
    )
    val toggleCd = stringResource(
        if (isDarkTheme) R.string.cd_switch_to_light else R.string.cd_switch_to_dark
    )
    val settingsCd = stringResource(R.string.cd_open_display_settings)
    val aboutCd = stringResource(R.string.cd_open_about)
    val switchAccountCd = stringResource(R.string.cd_switch_username)
    val switchSectionCd = stringResource(R.string.cd_switch_section)
    val logoCd = stringResource(R.string.cd_company_logo)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.Transparent,
        shadowElevation = if (isDarkTheme) 0.dp else 3.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(headerBrush)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 14.dp, end = 14.dp, top = 9.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // E - TXT Woven Logo inside crisp pure-white rounded badge
                Surface(
                    modifier = Modifier
                        .size(42.dp)
                        .testTag("header_company_logo_badge"),
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    shadowElevation = 2.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_launcher_etxt_foreground),
                            contentDescription = logoCd,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                // Compact Title + Inline Account Pill + Byline + Subtitle
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.5.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.app_header_title),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.sp,
                                lineHeight = 19.sp
                            ),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("header_title")
                        )

                        if (activeAccountName.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.White.copy(alpha = 0.16f),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable(
                                        role = Role.Button,
                                        onClick = onOpenSwitchAccount
                                    )
                                    .semantics { contentDescription = switchAccountCd }
                                    .testTag("header_switch_account_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.92f),
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = activeAccountName,
                                        style = MonoTypography.badge.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Icon(
                                        imageVector = Icons.Default.SwapHoriz,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.85f),
                                        modifier = Modifier.size(11.dp)
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = stringResource(R.string.app_header_byline),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Medium,
                            fontSize = 9.5.sp,
                            lineHeight = 12.sp,
                            letterSpacing = 0.15.sp
                        ),
                        color = Color.White.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("header_byline")
                    )

                    Text(
                        text = stringResource(R.string.app_header_main_subtitle),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp,
                            lineHeight = 12.5.sp,
                            letterSpacing = 0.25.sp
                        ),
                        color = extras.headerSubtitleAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("header_subtitle")
                    )

                    // Compact Connection Status Pill neatly tucked below subtitle
                    val statusBg = if (isOnlineRealtime) {
                        extras.emeraldAccent.copy(alpha = 0.22f)
                    } else {
                        extras.amberAccent.copy(alpha = 0.24f)
                    }
                    val statusBorder = if (isOnlineRealtime) {
                        extras.emeraldAccent.copy(alpha = 0.65f)
                    } else {
                        extras.amberAccent.copy(alpha = 0.65f)
                    }
                    val dotColor = if (isOnlineRealtime) extras.onlineIndicatorDot else extras.amberAccent

                    Row(
                        modifier = Modifier.padding(top = 1.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = statusBg,
                            border = BorderStroke(1.dp, statusBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(
                                    enabled = !isCloudConnected,
                                    role = Role.Button,
                                    onClick = onConnectCloud
                                )
                                .testTag("header_connection_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.5.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                                Icon(
                                    imageVector = if (isOnlineRealtime) Icons.Default.CloudDone else Icons.Default.CloudOff,
                                    contentDescription = null,
                                    tint = if (isOnlineRealtime) Color(0xFFA7F3D0) else Color(0xFFFDE68A),
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = stringResource(
                                        if (isOnlineRealtime) R.string.status_online else R.string.status_offline_local
                                    ),
                                    style = MonoTypography.badge.copy(
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Right Utility Controls: Compact About, Theme Switcher & Display Settings
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    val pillShape = RoundedCornerShape(12.dp)
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(pillShape)
                            .clickable(
                                role = Role.Button,
                                onClick = onOpenAbout
                            )
                            .semantics { contentDescription = aboutCd }
                            .testTag("header_about_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = pillShape,
                            color = if (isAboutSelected) {
                                extras.logoBadgeSurface
                            } else {
                                Color.White.copy(alpha = 0.16f)
                            }
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isAboutSelected) Icons.Filled.Info else Icons.Outlined.Info,
                                    contentDescription = null,
                                    tint = if (isAboutSelected) extras.headerGradientStart else Color.White,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(pillShape)
                            .clickable(
                                role = Role.Switch,
                                onClick = onToggleTheme
                            )
                            .semantics { contentDescription = toggleCd }
                            .testTag("theme_toggle_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = pillShape,
                            color = Color.White.copy(alpha = 0.16f)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(pillShape)
                            .clickable(
                                role = Role.Button,
                                onClick = onOpenDisplaySettings
                            )
                            .semantics { contentDescription = settingsCd }
                            .testTag("header_settings_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = pillShape,
                            color = Color.White.copy(alpha = 0.16f)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Separate row below ONLINE status so full "Ganti Bagian" text always fits cleanly on 360dp screens
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 66.dp, end = 14.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(
                            role = Role.Button,
                            onClick = onSwitchSection
                        )
                        .semantics { contentDescription = switchSectionCd }
                        .testTag("header_switch_section_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.GridView,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = stringResource(R.string.action_switch_section),
                            style = MonoTypography.badge.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

private fun copyToClipboard(context: Context, text: String): Boolean {
    return runCatching {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            ?: return false
        clipboard.setPrimaryClip(ClipData.newPlainText("Sounding Tangki", text))
        true
    }.getOrDefault(false)
}

private fun sharePlainText(context: Context, text: String): Boolean {
    return runCatching {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, null))
        true
    }.getOrDefault(false)
}

private fun shareJpgImage(context: Context, imageFile: java.io.File): Boolean {
    return runCatching {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            imageFile
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/jpeg"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri("Laporan Sounding Harian", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, null))
        true
    }.getOrDefault(false)
}
