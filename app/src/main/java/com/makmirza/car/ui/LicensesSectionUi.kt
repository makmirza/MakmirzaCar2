package com.makmirza.car.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.util.concurrent.TimeUnit

private data class GithubStats(
    val totalApkDownloads: Int = 0,
    val latestTag: String = "",
    val loaded: Boolean = false
)

private val statsHttp = OkHttpClient.Builder()
    .connectTimeout(10, TimeUnit.SECONDS)
    .readTimeout(12, TimeUnit.SECONDS)
    .build()

private suspend fun fetchGithubDownloads(repoUrl: String): GithubStats = withContext(Dispatchers.IO) {
    val clean = repoUrl.trim()
        .removePrefix("https://github.com/")
        .removePrefix("http://github.com/")
        .removePrefix("github.com/")
        .removeSuffix(".git")
        .trim('/')
    val parts = clean.split("/").filter { it.isNotBlank() }
    if (parts.size < 2) return@withContext GithubStats(loaded = false)
    val apiUrl = "https://api.github.com/repos/${parts[0]}/${parts[1]}/releases"
    try {
        val req = Request.Builder()
            .url(apiUrl)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "makmirzaCar/2.2")
            .build()
        val resp = statsHttp.newCall(req).execute()
        val body = resp.body?.string().orEmpty()
        if (!resp.isSuccessful || body.isBlank()) return@withContext GithubStats(loaded = false)
        val releases = JSONArray(body)
        var total = 0
        var latestTag = ""
        for (i in 0 until releases.length()) {
            val rel = releases.getJSONObject(i)
            if (i == 0) latestTag = rel.optString("tag_name", "")
            val assets = rel.optJSONArray("assets") ?: continue
            for (j in 0 until assets.length()) {
                val asset = assets.getJSONObject(j)
                if (asset.optString("name", "").endsWith(".apk", ignoreCase = true)) {
                    total += asset.optInt("download_count", 0)
                }
            }
        }
        GithubStats(totalApkDownloads = total, latestTag = latestTag, loaded = true)
    } catch (_: Throwable) {
        GithubStats(loaded = false)
    }
}

@Composable
fun AboutLicensesSection(
    isArabic: Boolean,
    accent: Color,
    githubRepoUrl: String = "https://github.com/makmirza/MakmirzaCar2"
) {
    val ctx = LocalContext.current
    var showFullGpl by remember { mutableStateOf(false) }
    var refreshKey by remember { mutableIntStateOf(0) }
    var stats by remember { mutableStateOf(GithubStats()) }

    LaunchedEffect(githubRepoUrl, refreshKey) {
        if (githubRepoUrl.contains("/")) {
            stats = fetchGithubDownloads(githubRepoUrl)
        }
    }

    val gplText = remember {
        try {
            ctx.assets.open("fonts/ae_Cortoba-GPL.txt").bufferedReader().use { it.readText() }
        } catch (_: Throwable) {
            "ae_Cortoba — Typeface and data © 2003, Arabeyes.org (Hesham Darweesh / Nadim Shaikli).\nDistributed under the GNU General Public License (GPL)."
        }
    }

    if (githubRepoUrl.contains("/")) {
        HorizontalDivider(color = Color(0x26FFFFFF))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(CockpitColors.Sky.copy(alpha = 0.14f))
                .border(1.dp, CockpitColors.Sky.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.CloudDownload, contentDescription = null, tint = CockpitColors.Sky, modifier = Modifier.size(22.dp))
                Column {
                    Text(
                        text = if (isArabic) "إحصائيات تحميل GitHub Releases" else "GitHub Releases APK Downloads",
                        color = CockpitColors.Sky,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (stats.loaded) {
                            val tagStr = if (stats.latestTag.isNotBlank()) " • ${stats.latestTag}" else ""
                            if (isArabic) "إجمالي التحميلات: ${stats.totalApkDownloads}$tagStr" else "Total APK Downloads: ${stats.totalApkDownloads}$tagStr"
                        } else {
                            if (isArabic) "اضغط تحديث لجلب عدد التحميلات" else "Tap refresh to fetch live download count"
                        },
                        color = CockpitColors.TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color(0x26FFFFFF))
                    .clickable { refreshKey++ },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = CockpitColors.Sky, modifier = Modifier.size(18.dp))
            }
        }
    }

    HorizontalDivider(color = Color(0x26FFFFFF))

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0x18FFFFFF))
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Description,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isArabic) "التراخيص المفتوحة والحقوق" else "Open-Source Licenses & Credits",
                    color = accent,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedButton(onClick = { showFullGpl = true }) {
                Text(
                    text = if (isArabic) "عرض ترخيص GNU GPL" else "View GNU GPL",
                    color = accent,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Text(
            text = if (isArabic) {
                "• الخط العربي (قرطبة / الحجازي): ae_Cortoba — حقوق البيانات والتصميم © 2003 Arabeyes.org (هشام درويش / إعادة توليد نديم شيكلي)، موزّع بموجب رخصة GNU General Public License (GPL).\n" +
                    "• بيانات الطقس والمدن: Open-Meteo.com (ترخيص CC BY 4.0).\n" +
                    "• المكتبات البرمجية: OkHttp و ZXing Core (Apache 2.0) و MapLibre Native (BSD-2-Clause)."
            } else {
                "• Arabic Calligraphic Font: ae_Cortoba — Typeface and data © 2003, Arabeyes.org (Hesham Darweesh; regenerated by Nadim Shaikli), distributed under the GNU General Public License (GPL).\n" +
                    "• Weather & Geocoding Data: Open-Meteo.com (CC BY 4.0).\n" +
                    "• Libraries: OkHttp & ZXing Core (Apache 2.0), MapLibre Native (BSD-2-Clause)."
            },
            color = CockpitColors.TextSecondary,
            fontSize = 12.sp,
            lineHeight = 18.sp
        )
    }

    if (showFullGpl) {
        AlertDialog(
            onDismissRequest = { showFullGpl = false },
            containerColor = Color(0xFF111827),
            titleContentColor = CockpitColors.TextPrimary,
            textContentColor = CockpitColors.TextSecondary,
            title = {
                Text(
                    text = if (isArabic) "ترخيص خط ae_Cortoba (GNU GPL)" else "ae_Cortoba Font License (GNU GPL)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = gplText,
                        color = CockpitColors.TextSecondary,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showFullGpl = false }) {
                    Text(if (isArabic) "إغلاق" else "Close", color = accent, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}
