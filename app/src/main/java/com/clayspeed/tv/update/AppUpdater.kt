package com.clayspeed.tv.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.clayspeed.tv.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit

data class AppUpdateInfo(
    val versionName: String,
    val tagName: String,
    val releaseTitle: String,
    val changelog: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long
)

sealed class UpdateUiState {
    data object Idle : UpdateUiState()
    data class Available(val info: AppUpdateInfo) : UpdateUiState()
    data class Downloading(val info: AppUpdateInfo, val progressPercent: Int) : UpdateUiState()
    data class Error(val info: AppUpdateInfo, val message: String) : UpdateUiState()
    data object Dismissed : UpdateUiState()
}

class AppUpdater(
    private val httpClient: OkHttpClient = defaultClient(),
    private val apiBaseUrl: String = "https://api.github.com"
) {

    suspend fun checkForUpdate(
        currentVersion: String = BuildConfig.VERSION_NAME
    ): AppUpdateInfo? = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder()
                .url("$apiBaseUrl/repos/naman29nd/TV-Speed-Test/releases/latest")
                .cacheControl(CacheControl.FORCE_NETWORK)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "TV-Speed-Test/$currentVersion")
                .build()

            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val body = resp.body?.string().orEmpty()
                val parsed = parseReleaseJson(body) ?: return@withContext null
                if (isNewerVersion(parsed.tagName, currentVersion)) parsed else null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    suspend fun downloadApk(
        info: AppUpdateInfo,
        cacheDir: File,
        onProgress: (Int) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val updatesDir = File(cacheDir, "updates").apply { mkdirs() }
        // Keep storage tidy: remove stale APK files from previous update attempts
        updatesDir.listFiles()?.forEach { old ->
            if (old.isFile) old.delete()
        }

        val targetFile = File(updatesDir, "tv-speed-test-${info.versionName}.apk")
        val partFile = File(updatesDir, "tv-speed-test-${info.versionName}.apk.part")

        val req = Request.Builder()
            .url(info.apkDownloadUrl)
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("User-Agent", "TV-Speed-Test/${BuildConfig.VERSION_NAME}")
            .build()

        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IOException("Download failed (HTTP ${resp.code})")
            }
            val body = resp.body ?: throw IOException("Empty download response")
            val totalBytes = body.contentLength().takeIf { it > 0L } ?: info.apkSizeBytes
            var downloaded = 0L
            var lastReportedPct = -1

            body.byteStream().use { input ->
                FileOutputStream(partFile).use { output ->
                    val buffer = ByteArray(16_384)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (totalBytes > 0L) {
                            val pct = ((downloaded * 100L) / totalBytes).toInt().coerceIn(0, 100)
                            if (pct >= lastReportedPct + 2 || pct == 100) {
                                lastReportedPct = pct
                                onProgress(pct)
                            }
                        }
                    }
                    output.flush()
                }
            }
        }

        if (targetFile.exists()) targetFile.delete()
        if (!partFile.renameTo(targetFile)) {
            throw IOException("Could not finalize downloaded APK")
        }
        targetFile
    }

    internal fun parseReleaseJson(jsonText: String): AppUpdateInfo? {
        return try {
            val root = JSONObject(jsonText)
            if (root.optBoolean("draft", false)) return null
            val tag = root.optString("tag_name").trim()
            if (tag.isBlank()) return null

            val cleanVersion = normalizeVersionString(tag)
            val title = root.optString("name").ifBlank { "Version $cleanVersion" }
            val changelog = root.optString("body").trim()
                .ifBlank { "Bug fixes and performance improvements." }

            val assets = root.optJSONArray("assets") ?: return null
            var chosenUrl = ""
            var chosenSize = 0L
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name")
                val url = asset.optString("browser_download_url")
                if (name.endsWith(".apk", ignoreCase = true) && url.isNotBlank()) {
                    chosenUrl = url
                    chosenSize = asset.optLong("size", 0L)
                    if (name.equals("tv-speed-test.apk", ignoreCase = true)) break
                }
            }
            if (chosenUrl.isBlank()) return null

            AppUpdateInfo(
                versionName = cleanVersion,
                tagName = tag,
                releaseTitle = title,
                changelog = changelog,
                apkDownloadUrl = chosenUrl,
                apkSizeBytes = chosenSize
            )
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        fun normalizeVersionString(raw: String): String {
            return raw.trim()
                .removePrefix("v")
                .removePrefix("V")
                .substringBefore("-")
                .trim()
        }

        fun isNewerVersion(remoteTag: String, currentVersion: String): Boolean {
            val remoteParts = normalizeVersionString(remoteTag).split('.').mapNotNull { it.toIntOrNull() }
            val localParts = normalizeVersionString(currentVersion).split('.').mapNotNull { it.toIntOrNull() }
            if (remoteParts.isEmpty() || localParts.isEmpty()) return false

            val maxLen = maxOf(remoteParts.size, localParts.size)
            for (i in 0 until maxLen) {
                val r = remoteParts.getOrElse(i) { 0 }
                val l = localParts.getOrElse(i) { 0 }
                if (r > l) return true
                if (r < l) return false
            }
            return false
        }

        /**
         * Returns true if the installer intent was launched directly, or false if Android TV
         * needs the user to grant "Install unknown apps" permission first.
         */
        fun launchInstallerOrPermissionSettings(context: Context, apkFile: File): Boolean {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                !context.packageManager.canRequestPackageInstalls()
            ) {
                val permIntent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${context.packageName}")
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                val launchedSettings = runCatching { context.startActivity(permIntent) }.isSuccess
                if (launchedSettings) return false
            }

            val uri = FileProvider.getUriForFile(
                context,
                "${BuildConfig.APPLICATION_ID}.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(installIntent)
            return true
        }

        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }
}
