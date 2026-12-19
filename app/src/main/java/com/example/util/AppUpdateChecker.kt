package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import com.example.BuildConfig
import com.example.data.firebase.FirebaseSafeProvider
import com.google.firebase.firestore.Source
import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URI
import java.net.URL
import java.net.UnknownHostException

enum class UpdateMetadataSource {
    FIREBASE_FIRESTORE,
    REMOTE_JSON,
    GITHUB_RELEASES
}

data class AppVersionMetadata(
    val latestVersionCode: Int,
    val minRequiredVersionCode: Int,
    val versionName: String,
    val downloadUrl: String,
    val releaseNotes: String,
    val source: UpdateMetadataSource = UpdateMetadataSource.FIREBASE_FIRESTORE
)

data class GitHubReleaseInfo(
    val tagName: String,
    val releaseName: String,
    val body: String,
    val apkDownloadUrl: String?,
    val htmlUrl: String,
    val publishedAt: String = "",
    val latestVersionCode: Int = 0,
    val minRequiredVersionCode: Int = 0,
    val allowDirectHttpsDownload: Boolean = false
) {
    val bestDownloadUrl: String
        get() = apkDownloadUrl?.takeIf { it.isNotBlank() } ?: htmlUrl

    val displayVersion: String
        get() {
            val trimmed = tagName.trim()
            if (trimmed.isEmpty()) return releaseName.trim().ifEmpty { "-" }
            return if (trimmed.startsWith("v", ignoreCase = true)) trimmed else "v$trimmed"
        }

    val hasDirectApkAsset: Boolean
        get() = !apkDownloadUrl.isNullOrBlank()
}

sealed interface AppUpdateCheckResult {
    data class ForceUpdateRequired(
        val currentVersion: String,
        val currentVersionCode: Int,
        val minRequiredVersionCode: Int,
        val latestVersionCode: Int,
        val release: GitHubReleaseInfo
    ) : AppUpdateCheckResult

    data class UpdateAvailable(
        val currentVersion: String,
        val release: GitHubReleaseInfo,
        val latestVersionCode: Int = release.latestVersionCode,
        val minRequiredVersionCode: Int = release.minRequiredVersionCode
    ) : AppUpdateCheckResult

    data class UpToDate(
        val currentVersion: String,
        val latestTag: String
    ) : AppUpdateCheckResult

    data class Error(
        val reason: UpdateErrorReason,
        val detail: String = ""
    ) : AppUpdateCheckResult
}

enum class UpdateErrorReason {
    OFFLINE_OR_TIMEOUT,
    RATE_LIMITED,
    NO_RELEASES_YET,
    SERVER_OR_PARSE_ERROR
}

private data class GitHubReleaseAssetDto(
    @Json(name = "name") val name: String? = null,
    @Json(name = "browser_download_url") val browserDownloadUrl: String? = null
)

private data class GitHubReleaseDto(
    @Json(name = "tag_name") val tagName: String? = null,
    @Json(name = "name") val name: String? = null,
    @Json(name = "body") val body: String? = null,
    @Json(name = "html_url") val htmlUrl: String? = null,
    @Json(name = "published_at") val publishedAt: String? = null,
    @Json(name = "draft") val draft: Boolean? = null,
    @Json(name = "assets") val assets: List<GitHubReleaseAssetDto>? = null
)

private data class RemoteVersionMetadataDto(
    @Json(name = "latest_version_code") val latestVersionCode: Int? = null,
    @Json(name = "min_required_version_code") val minRequiredVersionCode: Int? = null,
    @Json(name = "version_name") val versionName: String? = null,
    @Json(name = "download_url") val downloadUrl: String? = null,
    @Json(name = "release_notes") val releaseNotes: String? = null,
    // Optional camelCase fallbacks if JSON is edited manually
    @Json(name = "latestVersionCode") val latestVersionCodeCamel: Int? = null,
    @Json(name = "minRequiredVersionCode") val minRequiredVersionCodeCamel: Int? = null,
    @Json(name = "versionName") val versionNameCamel: String? = null,
    @Json(name = "downloadUrl") val downloadUrlCamel: String? = null,
    @Json(name = "releaseNotes") val releaseNotesCamel: String? = null
)

object AppUpdateChecker {

    private const val TAG = "AppUpdateChecker"
    const val GITHUB_OWNER = "basrieshaputra-dev"
    const val GITHUB_REPO = "Sounding"
    const val GITHUB_RELEASES_API_URL =
        "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
    const val GITHUB_RELEASES_PAGE_URL =
        "https://github.com/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
    const val VERSION_METADATA_JSON_URL =
        "https://raw.githubusercontent.com/$GITHUB_OWNER/$GITHUB_REPO/main/version.json"

    const val FIRESTORE_CONFIG_COLLECTION = "app_config"
    const val FIRESTORE_UPDATE_DOCUMENT = "app_update"

    private const val CONNECT_TIMEOUT_MS = 8_000
    private const val READ_TIMEOUT_MS = 8_000
    private const val FIRESTORE_FETCH_TIMEOUT_MS = 6_000L

    private val MIN_REQUIRED_CODE_REGEX = Regex(
        pattern = """(?im)^\s*(?:min_required_version_code|minRequiredVersionCode)\s*[:=]\s*(\d+)\s*$"""
    )
    private val LATEST_CODE_REGEX = Regex(
        pattern = """(?im)^\s*(?:latest_version_code|latestVersionCode)\s*[:=]\s*(\d+)\s*$"""
    )

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .add(KotlinJsonAdapterFactory())
            .build()
    }

    private val releaseAdapter by lazy {
        moshi.adapter(GitHubReleaseDto::class.java)
    }

    private val versionMetadataAdapter by lazy {
        moshi.adapter(RemoteVersionMetadataDto::class.java)
    }

    /**
     * Checks app version status using a layered, crash-safe remote policy chain that can be
     * updated remotely without re-releasing the app:
     * 1. Firebase Firestore (`/app_config/app_update`) — live admin-managed version policy
     * 2. Remote JSON metadata endpoint (`version.json` on GitHub main branch)
     * 3. GitHub Releases API (`releases/latest`) fallback (also parses optional version_code directives)
     */
    suspend fun checkLatestRelease(
        context: Context? = null,
        currentVersionName: String = BuildConfig.VERSION_NAME,
        currentVersionCode: Int = BuildConfig.VERSION_CODE
    ): AppUpdateCheckResult = withContext(Dispatchers.IO) {
        // 1. Primary source: Firebase Firestore /app_config/app_update
        if (context != null) {
            val firestoreMetadata = fetchVersionMetadataFromFirestore(context)
            if (firestoreMetadata != null) {
                return@withContext evaluateVersionPolicy(
                    currentVersionName = currentVersionName,
                    currentVersionCode = currentVersionCode,
                    metadata = firestoreMetadata
                )
            }
        }

        // 2. Secondary source: Remote JSON metadata endpoint (version.json)
        val jsonMetadataResult = fetchVersionMetadataFromJsonEndpoint(
            currentVersionName = currentVersionName,
            currentVersionCode = currentVersionCode
        )
        if (jsonMetadataResult != null) {
            return@withContext jsonMetadataResult
        }

        // 3. Fallback source: GitHub Releases latest API
        fetchFromGitHubReleasesApi(
            currentVersionName = currentVersionName,
            currentVersionCode = currentVersionCode
        )
    }

    private suspend fun fetchVersionMetadataFromFirestore(context: Context): AppVersionMetadata? {
        val db = FirebaseSafeProvider.getFirestore(context) ?: return null
        return try {
            val snapshot = withTimeoutOrNull(FIRESTORE_FETCH_TIMEOUT_MS) {
                db.collection(FIRESTORE_CONFIG_COLLECTION)
                    .document(FIRESTORE_UPDATE_DOCUMENT)
                    .get(Source.SERVER)
                    .await()
            } ?: return null

            if (!snapshot.exists()) return null
            val data = snapshot.data ?: return null
            parseVersionMetadataMap(data)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            safeLogDebug("Firestore app_config/app_update unavailable; falling back safely: ${t.javaClass.simpleName}")
            null
        }
    }

    internal fun parseVersionMetadataMap(data: Map<String, Any?>): AppVersionMetadata? {
        val latestCode = ((data["latest_version_code"] ?: data["latestVersionCode"]) as? Number)
            ?.toInt()?.coerceAtLeast(0) ?: 0
        val minRequiredCode = ((data["min_required_version_code"] ?: data["minRequiredVersionCode"]) as? Number)
            ?.toInt()?.coerceAtLeast(0) ?: 0
        val versionName = ((data["version_name"] ?: data["versionName"]) as? String)
            .orEmpty().trim()
        val downloadUrl = ((data["download_url"] ?: data["downloadUrl"]) as? String)
            .orEmpty().trim()
        val releaseNotes = ((data["release_notes"] ?: data["releaseNotes"]) as? String)
            .orEmpty().trim()

        if (latestCode <= 0 && minRequiredCode <= 0 && versionName.isEmpty()) {
            return null
        }

        return AppVersionMetadata(
            latestVersionCode = latestCode,
            minRequiredVersionCode = minRequiredCode,
            versionName = versionName,
            downloadUrl = downloadUrl,
            releaseNotes = releaseNotes,
            source = UpdateMetadataSource.FIREBASE_FIRESTORE
        )
    }

    private fun fetchVersionMetadataFromJsonEndpoint(
        currentVersionName: String,
        currentVersionCode: Int
    ): AppUpdateCheckResult? {
        var connection: HttpURLConnection? = null
        return try {
            val url = URL(VERSION_METADATA_JSON_URL)
            connection = (url.openConnection() as? HttpURLConnection) ?: return null
            connection.requestMethod = "GET"
            connection.connectTimeout = CONNECT_TIMEOUT_MS
            connection.readTimeout = READ_TIMEOUT_MS
            connection.instanceFollowRedirects = true
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty(
                "User-Agent",
                "SoundingTangki-Android/${currentVersionName.ifBlank { "1.0" }}"
            )

            val responseCode = connection.responseCode
            if (responseCode in 200..299) {
                val responseBody = connection.inputStream.use { stream ->
                    BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).readText()
                }
                val metadata = parseVersionMetadataJson(responseBody) ?: return null
                evaluateVersionPolicy(
                    currentVersionName = currentVersionName,
                    currentVersionCode = currentVersionCode,
                    metadata = metadata
                )
            } else {
                // 404 or non-2xx simply falls through to GitHub Releases API
                null
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            safeLogDebug("Remote version.json unavailable; falling back to GitHub Releases: ${t.javaClass.simpleName}")
            null
        } finally {
            runCatching { connection?.disconnect() }
        }
    }

    private fun fetchFromGitHubReleasesApi(
        currentVersionName: String,
        currentVersionCode: Int
    ): AppUpdateCheckResult {
        var connection: HttpURLConnection? = null
        return try {
            val url = URL(GITHUB_RELEASES_API_URL)
            connection = (url.openConnection() as? HttpURLConnection)
                ?: return AppUpdateCheckResult.Error(
                    reason = UpdateErrorReason.SERVER_OR_PARSE_ERROR,
                    detail = "HTTP connection unavailable"
                )
            connection.requestMethod = "GET"
            connection.connectTimeout = CONNECT_TIMEOUT_MS
            connection.readTimeout = READ_TIMEOUT_MS
            connection.instanceFollowRedirects = true
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            connection.setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            connection.setRequestProperty(
                "User-Agent",
                "SoundingTangki-Android/${currentVersionName.ifBlank { "1.0" }}"
            )

            val responseCode = connection.responseCode
            when {
                responseCode in 200..299 -> {
                    val responseBody = connection.inputStream.use { stream ->
                        BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).readText()
                    }
                    val release = parseGitHubReleaseJson(responseBody)
                        ?: return AppUpdateCheckResult.Error(
                            reason = UpdateErrorReason.SERVER_OR_PARSE_ERROR,
                            detail = "Invalid release payload"
                        )

                    evaluateGitHubRelease(
                        currentVersionName = currentVersionName,
                        currentVersionCode = currentVersionCode,
                        release = release
                    )
                }

                responseCode == HttpURLConnection.HTTP_NOT_FOUND -> {
                    AppUpdateCheckResult.Error(
                        reason = UpdateErrorReason.NO_RELEASES_YET,
                        detail = "HTTP 404"
                    )
                }

                responseCode == HttpURLConnection.HTTP_FORBIDDEN || responseCode == 429 -> {
                    AppUpdateCheckResult.Error(
                        reason = UpdateErrorReason.RATE_LIMITED,
                        detail = "HTTP $responseCode"
                    )
                }

                else -> {
                    AppUpdateCheckResult.Error(
                        reason = UpdateErrorReason.SERVER_OR_PARSE_ERROR,
                        detail = "HTTP $responseCode"
                    )
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: UnknownHostException) {
            safeLogDebug("Update check skipped (offline): ${e.message}")
            AppUpdateCheckResult.Error(
                reason = UpdateErrorReason.OFFLINE_OR_TIMEOUT,
                detail = e.localizedMessage.orEmpty()
            )
        } catch (e: SocketTimeoutException) {
            safeLogDebug("Update check timed out: ${e.message}")
            AppUpdateCheckResult.Error(
                reason = UpdateErrorReason.OFFLINE_OR_TIMEOUT,
                detail = e.localizedMessage.orEmpty()
            )
        } catch (e: IOException) {
            safeLogWarn("Update check I/O failure", e)
            AppUpdateCheckResult.Error(
                reason = UpdateErrorReason.OFFLINE_OR_TIMEOUT,
                detail = e.localizedMessage.orEmpty()
            )
        } catch (t: Throwable) {
            safeLogWarn("Unexpected error checking GitHub release", t)
            AppUpdateCheckResult.Error(
                reason = UpdateErrorReason.SERVER_OR_PARSE_ERROR,
                detail = t.localizedMessage.orEmpty()
            )
        } finally {
            runCatching { connection?.disconnect() }
        }
    }

    internal fun parseVersionMetadataJson(rawJson: String): AppVersionMetadata? {
        return try {
            val trimmed = rawJson.trim()
            if (trimmed.isEmpty()) return null
            val dto = versionMetadataAdapter.fromJson(trimmed) ?: return null
            val latestCode = (dto.latestVersionCode ?: dto.latestVersionCodeCamel ?: 0).coerceAtLeast(0)
            val minRequiredCode = (dto.minRequiredVersionCode ?: dto.minRequiredVersionCodeCamel ?: 0).coerceAtLeast(0)
            val versionName = (dto.versionName ?: dto.versionNameCamel).orEmpty().trim()
            val downloadUrl = (dto.downloadUrl ?: dto.downloadUrlCamel).orEmpty().trim()
            val releaseNotes = (dto.releaseNotes ?: dto.releaseNotesCamel).orEmpty().trim()

            if (latestCode <= 0 && minRequiredCode <= 0 && versionName.isEmpty()) {
                return null
            }

            AppVersionMetadata(
                latestVersionCode = latestCode,
                minRequiredVersionCode = minRequiredCode,
                versionName = versionName,
                downloadUrl = downloadUrl,
                releaseNotes = releaseNotes,
                source = UpdateMetadataSource.REMOTE_JSON
            )
        } catch (t: Throwable) {
            safeLogWarn("Failed to parse remote version metadata JSON", t)
            null
        }
    }

    /**
     * Evaluates installed [currentVersionCode] & [currentVersionName] against remote [metadata]:
     * - If `minRequiredVersionCode > 0 && currentVersionCode < minRequiredVersionCode` -> [AppUpdateCheckResult.ForceUpdateRequired]
     * - Else if `latestVersionCode > currentVersionCode` (or semver `versionName` is newer) -> [AppUpdateCheckResult.UpdateAvailable]
     * - Else -> [AppUpdateCheckResult.UpToDate]
     */
    internal fun evaluateVersionPolicy(
        currentVersionName: String,
        currentVersionCode: Int,
        metadata: AppVersionMetadata
    ): AppUpdateCheckResult {
        val currentLabel = formatCurrentVersionLabel(currentVersionName)
        val effectiveLatestCode = maxOf(metadata.latestVersionCode, metadata.minRequiredVersionCode)
        val safeDownloadUrl = metadata.downloadUrl
            .trim()
            .takeIf { isSafeDirectDownloadUrl(it) }
            ?: GITHUB_RELEASES_PAGE_URL

        val displayTag = metadata.versionName.trim().ifEmpty {
            if (effectiveLatestCode > 0) "build-$effectiveLatestCode" else currentLabel
        }

        val release = GitHubReleaseInfo(
            tagName = displayTag,
            releaseName = displayTag,
            body = metadata.releaseNotes.trim(),
            apkDownloadUrl = safeDownloadUrl,
            htmlUrl = safeDownloadUrl,
            latestVersionCode = effectiveLatestCode,
            minRequiredVersionCode = metadata.minRequiredVersionCode,
            allowDirectHttpsDownload = true
        )

        if (metadata.minRequiredVersionCode > 0 && currentVersionCode < metadata.minRequiredVersionCode) {
            return AppUpdateCheckResult.ForceUpdateRequired(
                currentVersion = currentLabel,
                currentVersionCode = currentVersionCode,
                minRequiredVersionCode = metadata.minRequiredVersionCode,
                latestVersionCode = effectiveLatestCode,
                release = release
            )
        }

        val newerByCode = effectiveLatestCode > 0 && currentVersionCode < effectiveLatestCode
        val newerByName = effectiveLatestCode <= 0 &&
            metadata.versionName.isNotBlank() &&
            isRemoteVersionNewer(currentVersionName, currentVersionCode, metadata.versionName)

        return if (newerByCode || newerByName) {
            AppUpdateCheckResult.UpdateAvailable(
                currentVersion = currentLabel,
                release = release,
                latestVersionCode = effectiveLatestCode,
                minRequiredVersionCode = metadata.minRequiredVersionCode
            )
        } else {
            AppUpdateCheckResult.UpToDate(
                currentVersion = currentLabel,
                latestTag = release.displayVersion
            )
        }
    }

    internal fun evaluateGitHubRelease(
        currentVersionName: String,
        currentVersionCode: Int,
        release: GitHubReleaseInfo
    ): AppUpdateCheckResult {
        val currentLabel = formatCurrentVersionLabel(currentVersionName)
        if (release.minRequiredVersionCode > 0 && currentVersionCode < release.minRequiredVersionCode) {
            return AppUpdateCheckResult.ForceUpdateRequired(
                currentVersion = currentLabel,
                currentVersionCode = currentVersionCode,
                minRequiredVersionCode = release.minRequiredVersionCode,
                latestVersionCode = maxOf(release.latestVersionCode, release.minRequiredVersionCode),
                release = release
            )
        }

        val newerByCode = release.latestVersionCode > 0 && currentVersionCode < release.latestVersionCode
        val newerByTag = isRemoteVersionNewer(currentVersionName, currentVersionCode, release.tagName)
        return if (newerByCode || newerByTag) {
            AppUpdateCheckResult.UpdateAvailable(
                currentVersion = currentLabel,
                release = release,
                latestVersionCode = release.latestVersionCode,
                minRequiredVersionCode = release.minRequiredVersionCode
            )
        } else {
            AppUpdateCheckResult.UpToDate(
                currentVersion = currentLabel,
                latestTag = release.displayVersion
            )
        }
    }

    internal fun parseGitHubReleaseJson(rawJson: String): GitHubReleaseInfo? {
        return try {
            val trimmed = rawJson.trim()
            if (trimmed.isEmpty()) return null
            val dto = releaseAdapter.fromJson(trimmed) ?: return null

            if (dto.draft == true) return null

            val tagName = dto.tagName.orEmpty().trim()
            if (tagName.isEmpty()) return null

            val releaseName = dto.name.orEmpty().trim().ifEmpty { tagName }
            val rawBody = dto.body.orEmpty().trim()
            val minRequiredCode = MIN_REQUIRED_CODE_REGEX.find(rawBody)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
            val latestCode = LATEST_CODE_REGEX.find(rawBody)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
            val cleanedBody = rawBody
                .replace(MIN_REQUIRED_CODE_REGEX, "")
                .replace(LATEST_CODE_REGEX, "")
                .trim()

            val rawHtmlUrl = dto.htmlUrl.orEmpty().trim()
            val htmlUrl = if (isSafeReleaseUrl(rawHtmlUrl)) rawHtmlUrl else GITHUB_RELEASES_PAGE_URL
            val publishedAt = dto.publishedAt.orEmpty().trim()

            val apkDownloadUrl = dto.assets
                .orEmpty()
                .firstOrNull { asset ->
                    val assetName = asset.name.orEmpty().trim()
                    val downloadUrl = asset.browserDownloadUrl.orEmpty().trim()
                    assetName.endsWith(".apk", ignoreCase = true) && isSafeReleaseUrl(downloadUrl)
                }
                ?.browserDownloadUrl
                ?.trim()

            GitHubReleaseInfo(
                tagName = tagName,
                releaseName = releaseName,
                body = cleanedBody,
                apkDownloadUrl = apkDownloadUrl,
                htmlUrl = htmlUrl,
                publishedAt = publishedAt,
                latestVersionCode = latestCode,
                minRequiredVersionCode = minRequiredCode,
                allowDirectHttpsDownload = false
            )
        } catch (t: Throwable) {
            safeLogWarn("Failed to parse GitHub release JSON", t)
            null
        }
    }

    /**
     * Compares a GitHub release tag (e.g. "v1.0.1", "1.2.0", "v1.0.0+2") against the installed
     * app versionName / versionCode. Returns true only when remote is strictly newer.
     */
    internal fun isRemoteVersionNewer(
        currentVersionName: String,
        currentVersionCode: Int,
        remoteTagName: String
    ): Boolean {
        val current = parseVersionComponents(currentVersionName, fallbackBuildCode = currentVersionCode)
            ?: return false
        val remote = parseVersionComponents(remoteTagName, fallbackBuildCode = null)
            ?: return false

        val maxLen = maxOf(current.numbers.size, remote.numbers.size)
        for (i in 0 until maxLen) {
            val c = current.numbers.getOrElse(i) { 0 }
            val r = remote.numbers.getOrElse(i) { 0 }
            if (r != c) return r > c
        }

        // Same numeric version (e.g., 1.0.1-beta vs 1.0.1): stable release is newer than pre-release
        if (current.isPreRelease != remote.isPreRelease) {
            return current.isPreRelease && !remote.isPreRelease
        }

        // If remote tag explicitly encodes a build number (e.g., v1.0+2), compare with versionCode
        val remoteBuild = remote.buildCode
        if (remoteBuild != null && currentVersionCode > 0 && remoteBuild != currentVersionCode) {
            return remoteBuild > currentVersionCode
        }

        return false
    }

    internal fun isSafeReleaseUrl(rawUrl: String): Boolean {
        if (rawUrl.isBlank()) return false
        return try {
            val uri = URI(rawUrl.trim())
            val scheme = uri.scheme?.lowercase() ?: return false
            val host = uri.host?.lowercase() ?: return false
            if (scheme != "https") return false
            if (uri.userInfo != null) return false
            host == "github.com" ||
                host.endsWith(".github.com") ||
                host == "githubusercontent.com" ||
                host.endsWith(".githubusercontent.com")
        } catch (_: Throwable) {
            false
        }
    }

    /**
     * Validates admin-configured direct APK download URLs (GitHub Releases, Firebase Storage,
     * Google Drive, or corporate HTTPS servers): strictly HTTPS, public host only, no embedded
     * credentials, no loopback/private/link-local addresses, and no unsafe URI schemes.
     */
    internal fun isSafeDirectDownloadUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank() || trimmed.any { it.isWhitespace() || it.isISOControl() }) return false
        return try {
            val uri = URI(trimmed)
            val scheme = uri.scheme?.lowercase() ?: return false
            val host = uri.host?.lowercase() ?: return false
            if (scheme != "https") return false
            if (uri.userInfo != null) return false
            if (!host.contains('.')) return false
            if (isBlockedLocalOrPrivateHost(host)) return false
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun isBlockedLocalOrPrivateHost(host: String): Boolean {
        val clean = host.trim('[', ']').lowercase()
        if (clean == "localhost" || clean.endsWith(".localhost") || clean.endsWith(".local") || clean.endsWith(".internal")) {
            return true
        }
        if (clean == "::1" || clean == "0:0:0:0:0:0:0:1" || clean == "0.0.0.0") return true
        val ipv4Parts = clean.split('.')
        if (ipv4Parts.size == 4 && ipv4Parts.all { it.toIntOrNull() in 0..255 }) {
            val a = ipv4Parts[0].toInt()
            val b = ipv4Parts[1].toInt()
            if (a == 127 || a == 10 || a == 0) return true
            if (a == 169 && b == 254) return true
            if (a == 192 && b == 168) return true
            if (a == 172 && b in 16..31) return true
        }
        return false
    }

    fun formatCurrentVersionLabel(versionName: String = BuildConfig.VERSION_NAME): String {
        val clean = versionName.trim().ifEmpty { "1.0" }
        return if (clean.startsWith("v", ignoreCase = true)) clean else "v$clean"
    }

    fun openUpdateDownloadUrl(
        context: Context,
        rawUrl: String,
        allowTrustedDirectHttps: Boolean = false
    ): Boolean {
        val isSafe = if (allowTrustedDirectHttps) {
            isSafeDirectDownloadUrl(rawUrl)
        } else {
            isSafeReleaseUrl(rawUrl)
        }
        val safeUrl = if (isSafe) rawUrl.trim() else GITHUB_RELEASES_PAGE_URL
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (t: Throwable) {
            safeLogWarn("Unable to open update download URL", t)
            false
        }
    }

    private fun safeLogDebug(message: String) {
        runCatching { Log.d(TAG, message) }
    }

    private fun safeLogWarn(message: String, t: Throwable) {
        runCatching { Log.w(TAG, message, t) }
    }

    private data class ParsedVersion(
        val numbers: List<Int>,
        val isPreRelease: Boolean,
        val buildCode: Int?
    )

    private fun parseVersionComponents(raw: String, fallbackBuildCode: Int?): ParsedVersion? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null

        val firstDigitIdx = trimmed.indexOfFirst { it.isDigit() }
        if (firstDigitIdx < 0) return null
        val versionPart = trimmed.substring(firstDigitIdx)

        val plusParts = versionPart.split("+", limit = 2)
        val mainAndPre = plusParts[0]
        val explicitBuild = plusParts.getOrNull(1)
            ?.takeWhile { it.isDigit() }
            ?.toIntOrNull()

        val dashParts = mainAndPre.split("-", limit = 2)
        val coreNumeric = dashParts[0]
        val preSuffix = dashParts.getOrNull(1)?.trim().orEmpty()
        val isPreRelease = preSuffix.isNotEmpty()

        val numbers = coreNumeric
            .split(".")
            .mapNotNull { segment ->
                segment.takeWhile { it.isDigit() }.toIntOrNull()
            }

        if (numbers.isEmpty()) return null

        return ParsedVersion(
            numbers = numbers,
            isPreRelease = isPreRelease,
            buildCode = explicitBuild ?: fallbackBuildCode
        )
    }
}
