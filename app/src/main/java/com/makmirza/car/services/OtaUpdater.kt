package com.makmirza.car.services

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class OtaReleaseInfo(
    val latestVersion: String,
    val releaseNotes: String,
    val apkUrl: String,
    val apkSizeBytes: Long,
    val isNewer: Boolean
)

sealed class OtaCheckResult {
    data object NotConfigured : OtaCheckResult()
    data class Success(val info: OtaReleaseInfo) : OtaCheckResult()
    data class Error(val message: String) : OtaCheckResult()
}

object OtaUpdater {

    fun installedVersionName(context: Context): String {
        return try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "2.0.0"
        } catch (_: Throwable) {
            "2.0.0"
        }
    }

    fun installedVersionCode(context: Context): Long {
        return try {
            val pi = context.packageManager.getPackageInfo(context.packageName, 0)
            if (Build.VERSION.SDK_INT >= 28) pi.longVersionCode else @Suppress("DEPRECATION") pi.versionCode.toLong()
        } catch (_: Throwable) {
            1L
        }
    }

    fun normalizeApiUrl(rawInput: String): String? {
        val clean = rawInput.trim().removeSuffix("/")
        if (clean.isEmpty()) return null
        return when {
            clean.startsWith("https://api.github.com/") -> clean
            clean.startsWith("https://github.com/") -> {
                val path = clean.removePrefix("https://github.com/").split("/").filter { it.isNotEmpty() }
                if (path.size >= 2) "https://api.github.com/repos/${path[0]}/${path[1]}/releases/latest" else null
            }
            clean.startsWith("http://") || clean.startsWith("https://") -> clean
            clean.contains("/") -> "https://api.github.com/repos/$clean/releases/latest"
            else -> null
        }
    }

    suspend fun checkLatest(context: Context, repoOrUrl: String): OtaCheckResult = withContext(Dispatchers.IO) {
        val apiUrl = normalizeApiUrl(repoOrUrl) ?: return@withContext OtaCheckResult.NotConfigured
        try {
            val conn = (URL(apiUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 9000
                readTimeout = 9000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "MakmirzaCar/2.0")
            }
            val code = conn.responseCode
            if (code != 200) {
                conn.disconnect()
                return@withContext OtaCheckResult.Error("HTTP $code")
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val root = JSONObject(body)
            val tag = root.optString("tag_name", "").trim()
            val notes = root.optString("body", "").trim()
            val assets = root.optJSONArray("assets")

            var apkUrl = ""
            var apkSize = 0L
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val a = assets.getJSONObject(i)
                    val name = a.optString("name", "")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = a.optString("browser_download_url", "")
                        apkSize = a.optLong("size", 0L)
                        break
                    }
                }
            }

            if (tag.isEmpty()) return@withContext OtaCheckResult.Error("No release tag found")
            val current = installedVersionName(context)
            val newer = isVersionNewer(tag, current)

            OtaCheckResult.Success(
                OtaReleaseInfo(
                    latestVersion = tag,
                    releaseNotes = notes,
                    apkUrl = apkUrl,
                    apkSizeBytes = apkSize,
                    isNewer = newer
                )
            )
        } catch (t: Throwable) {
            OtaCheckResult.Error(t.message ?: "Network error")
        }
    }

    suspend fun downloadAndInstall(
        context: Context,
        apkUrl: String,
        onProgress: (Float) -> Unit
    ): Boolean {
        if (!context.packageManager.canRequestPackageInstalls()) {
            withContext(Dispatchers.Main) {
                try {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:${context.packageName}")
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                } catch (_: Throwable) { }
            }
            return false
        }

        val apkFile = withContext(Dispatchers.IO) {
            try {
                val dir = File(context.cacheDir, "updates").apply { mkdirs() }
                val out = File(dir, "makmirzaCar_update.apk")
                if (out.exists()) out.delete()

                val conn = (URL(apkUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 12000
                    readTimeout = 20000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "MakmirzaCar/2.0")
                }
                if (conn.responseCode != 200) {
                    conn.disconnect()
                    return@withContext null
                }
                val total = conn.contentLengthLong.coerceAtLeast(1L)
                var copied = 0L
                val buf = ByteArray(16384)
                conn.inputStream.use { input ->
                    out.outputStream().use { output ->
                        while (true) {
                            val n = input.read(buf)
                            if (n <= 0) break
                            output.write(buf, 0, n)
                            copied += n
                            onProgress((copied.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                        }
                    }
                }
                conn.disconnect()
                out
            } catch (_: Throwable) {
                null
            }
        } ?: return false

        withContext(Dispatchers.Main) {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(installIntent)
        }
        return true
    }

    private fun isVersionNewer(remoteTag: String, currentVer: String): Boolean {
        val rNums = extractNumbers(remoteTag)
        val cNums = extractNumbers(currentVer)
        val maxLen = maxOf(rNums.size, cNums.size)
        for (i in 0 until maxLen) {
            val r = rNums.getOrElse(i) { 0 }
            val c = cNums.getOrElse(i) { 0 }
            if (r != c) return r > c
        }
        val currentIsPre = currentVer.contains("-")
        val remoteIsPre = remoteTag.contains("-")
        return currentIsPre && !remoteIsPre
    }

    private fun extractNumbers(v: String): List<Int> {
        val base = v.trim().removePrefix("v").removePrefix("V").substringBefore("-")
        return base.split(".").map { it.filter { ch -> ch.isDigit() }.toIntOrNull() ?: 0 }
    }
}
