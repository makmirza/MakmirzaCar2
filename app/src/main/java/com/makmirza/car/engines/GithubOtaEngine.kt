package com.makmirza.car.engines

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

data class OtaReleaseInfo(
    val tagName: String,
    val title: String,
    val notes: String,
    val apkUrl: String,
    val apkSizeMb: Float,
    val htmlUrl: String
)

sealed class OtaCheckResult {
    data class UpdateAvailable(val release: OtaReleaseInfo) : OtaCheckResult()
    data class UpToDate(val currentVersion: String, val latestTag: String) : OtaCheckResult()
    data object Skipped : OtaCheckResult()
    data class Error(val message: String) : OtaCheckResult()
}

object GithubOtaEngine {

    const val FIXED_REPO_URL = "https://github.com/makmirza/MakmirzaCar2"
    const val RELEASES_PAGE_URL = "https://github.com/makmirza/MakmirzaCar2/releases"
    private const val LATEST_API_URL = "https://api.github.com/repos/makmirza/MakmirzaCar2/releases/latest"
    private const val FALLBACK_APK_URL = "https://github.com/makmirza/MakmirzaCar2/releases/latest/download/app-release.apk"
    private const val AUTHORITY_SUFFIX = ".fileprovider"
    private const val AUTO_CHECK_INTERVAL_MS = 12 * 60 * 60_000L

    private val http = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private fun prefs(ctx: Context) =
        ctx.applicationContext.getSharedPreferences("makmirza_ota_prefs", Context.MODE_PRIVATE)

    fun isAutoCheckEnabled(ctx: Context): Boolean =
        prefs(ctx).getBoolean("ota_auto_check", true)

    fun setAutoCheckEnabled(ctx: Context, enabled: Boolean) {
        prefs(ctx).edit().putBoolean("ota_auto_check", enabled).apply()
    }

    fun currentVersionName(ctx: Context): String = try {
        val pi = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ctx.packageManager.getPackageInfo(ctx.packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            ctx.packageManager.getPackageInfo(ctx.packageName, 0)
        }
        pi.versionName ?: "2.2.0"
    } catch (_: Throwable) {
        "2.2.0"
    }

    fun isNewerVersion(remoteTag: String, currentVer: String): Boolean {
        fun parseParts(v: String): List<Int> {
            val clean = v.trim().removePrefix("v").removePrefix("V").substringBefore("-")
            return clean.split(".").map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        }
        val r = parseParts(remoteTag)
        val c = parseParts(currentVer)
        val maxLen = maxOf(r.size, c.size)
        for (i in 0 until maxLen) {
            val rv = r.getOrElse(i) { 0 }
            val cv = c.getOrElse(i) { 0 }
            if (rv > cv) return true
            if (rv < cv) return false
        }
        return false
    }

    suspend fun checkForUpdate(ctx: Context, manual: Boolean): OtaCheckResult = withContext(Dispatchers.IO) {
        val appCtx = ctx.applicationContext
        val p = prefs(appCtx)
        val now = System.currentTimeMillis()

        if (!manual) {
            if (!isAutoCheckEnabled(appCtx)) return@withContext OtaCheckResult.Skipped
            val lastCheck = p.getLong("last_auto_check_ms", 0L)
            if (now - lastCheck < AUTO_CHECK_INTERVAL_MS) return@withContext OtaCheckResult.Skipped
        }

        val installed = currentVersionName(appCtx)
        try {
            val req = Request.Builder()
                .url(LATEST_API_URL)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "makmirzaCar/$installed")
                .build()
            val resp = http.newCall(req).execute()
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful || body.isBlank()) {
                return@withContext OtaCheckResult.Error("GitHub HTTP ${resp.code}")
            }

            p.edit().putLong("last_auto_check_ms", now).apply()

            val obj = JSONObject(body)
            val tag = obj.optString("tag_name", "").trim()
            if (tag.isBlank()) return@withContext OtaCheckResult.Error("Missing tag_name")

            val title = obj.optString("name", tag).ifBlank { tag }
            val notes = obj.optString("body", "").trim()
            val htmlUrl = obj.optString("html_url", RELEASES_PAGE_URL)
            var apkUrl = FALLBACK_APK_URL
            var sizeBytes = 0L

            val assets = obj.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val a = assets.getJSONObject(i)
                    val name = a.optString("name", "")
                    if (name.endsWith(".apk", ignoreCase = true)) {
                        apkUrl = a.optString("browser_download_url", apkUrl)
                        sizeBytes = a.optLong("size", 0L)
                        break
                    }
                }
            }

            if (!isNewerVersion(tag, installed)) {
                return@withContext OtaCheckResult.UpToDate(installed, tag)
            }

            if (!manual) {
                val dismissedTag = p.getString("dismissed_tag", "") ?: ""
                if (dismissedTag.equals(tag, ignoreCase = true)) {
                    return@withContext OtaCheckResult.Skipped
                }
            }

            OtaCheckResult.UpdateAvailable(
                OtaReleaseInfo(
                    tagName = tag,
                    title = title,
                    notes = notes,
                    apkUrl = apkUrl,
                    apkSizeMb = if (sizeBytes > 0L) sizeBytes / (1024f * 1024f) else 0f,
                    htmlUrl = htmlUrl
                )
            )
        } catch (t: Throwable) {
            OtaCheckResult.Error(t.message ?: "Network error")
        }
    }

    fun dismissTagForAutoCheck(ctx: Context, tag: String) {
        prefs(ctx).edit().putString("dismissed_tag", tag).apply()
    }

    suspend fun downloadApk(
        ctx: Context,
        release: OtaReleaseInfo,
        onProgress: (Int) -> Unit
    ): File? = withContext(Dispatchers.IO) {
        try {
            val dir = File(ctx.applicationContext.cacheDir, "ota")
            if (!dir.exists()) dir.mkdirs()
            dir.listFiles()?.forEach { it.delete() }
            val safeTag = release.tagName.replace(Regex("[^A-Za-z0-9._-]"), "_")
            val dest = File(dir, "makmirzaCar_$safeTag.apk")

            val req = Request.Builder()
                .url(release.apkUrl)
                .header("User-Agent", "makmirzaCar-OTA")
                .build()
            val resp = http.newCall(req).execute()
            val body = resp.body ?: return@withContext null
            if (!resp.isSuccessful) return@withContext null

            val total = body.contentLength()
            var copied = 0L
            var lastPct = -1

            body.byteStream().use { inp ->
                FileOutputStream(dest).use { out ->
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        val n = inp.read(buf)
                        if (n <= 0) break
                        out.write(buf, 0, n)
                        copied += n
                        if (total > 0L) {
                            val pct = ((copied * 100L) / total).toInt().coerceIn(0, 100)
                            if (pct != lastPct) {
                                lastPct = pct
                                withContext(Dispatchers.Main) { onProgress(pct) }
                            }
                        }
                    }
                    out.flush()
                }
            }
            if (dest.exists() && dest.length() > 100_000L) dest else null
        } catch (_: Throwable) {
            null
        }
    }

    fun launchInstaller(ctx: Context, apkFile: File): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !ctx.packageManager.canRequestPackageInstalls()) {
                val permIntent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                    data = Uri.parse("package:${ctx.packageName}")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                ctx.startActivity(permIntent)
                return false
            }
            val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}$AUTHORITY_SUFFIX", apkFile)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            ctx.startActivity(intent)
            true
        } catch (_: Throwable) {
            false
        }
    }
}
