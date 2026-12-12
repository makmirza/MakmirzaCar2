package com.makmirza.car.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.makmirza.car.engines.GithubOtaEngine
import com.makmirza.car.engines.OtaCheckResult
import com.makmirza.car.engines.OtaReleaseInfo
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun OtaFixedUpdateCard(
    isArabic: Boolean,
    accent: Color
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val installedVer = remember { GithubOtaEngine.currentVersionName(ctx) }
    var autoCheckOn by remember { mutableStateOf(GithubOtaEngine.isAutoCheckEnabled(ctx)) }
    var checking by remember { mutableStateOf(false) }
    var downloading by remember { mutableStateOf(false) }
    var downloadPct by remember { mutableIntStateOf(0) }
    var statusText by remember(isArabic) {
        mutableStateOf(
            if (isArabic) "الإصدار المثبّت: v$installedVer" else "Installed Version: v$installedVer"
        )
    }
    var foundRelease by remember { mutableStateOf<OtaReleaseInfo?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0x1EFFFFFF))
            .border(1.dp, accent.copy(alpha = 0.50f), RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                Column {
                    Text(
                        text = if (isArabic) "تحديثات التطبيق (GitHub)" else "App Updates (GitHub)",
                        color = accent,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = GithubOtaEngine.FIXED_REPO_URL,
                        color = CockpitColors.Sky,
                        fontSize = 11.5.sp,
                        modifier = Modifier.clickable {
                            try {
                                ctx.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(GithubOtaEngine.RELEASES_PAGE_URL))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            } catch (_: Throwable) { }
                        }
                    )
                }
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(CockpitColors.Emerald.copy(alpha = 0.16f))
                    .border(1.dp, CockpitColors.Emerald.copy(alpha = 0.55f), RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "v$installedVer",
                    color = CockpitColors.Emerald,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0x18FFFFFF))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (isArabic) "التحقق التلقائي من التحديثات" else "Auto-Check for Updates",
                color = CockpitColors.TextPrimary,
                fontSize = 13.5.sp,
                modifier = Modifier.weight(1f)
            )
            Switch(
                checked = autoCheckOn,
                onCheckedChange = { enabled ->
                    autoCheckOn = enabled
                    GithubOtaEngine.setAutoCheckEnabled(ctx, enabled)
                },
                colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = accent)
            )
        }

        Text(
            text = statusText,
            color = if (foundRelease != null) CockpitColors.Emerald else CockpitColors.TextSecondary,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold
        )

        if (downloading) {
            LinearProgressIndicator(
                progress = { (downloadPct / 100f).coerceIn(0f, 1f) },
                color = CockpitColors.Emerald,
                trackColor = Color(0x30FFFFFF),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(
                enabled = !checking && !downloading,
                onClick = {
                    checking = true
                    foundRelease = null
                    statusText = if (isArabic) "جارٍ التحقق من GitHub..." else "Checking GitHub Releases..."
                    scope.launch {
                        val res = GithubOtaEngine.checkForUpdate(ctx, manual = true)
                        checking = false
                        when (res) {
                            is OtaCheckResult.UpdateAvailable -> {
                                foundRelease = res.release
                                val sz = if (res.release.apkSizeMb > 0f) {
                                    String.format(Locale.US, " (%.1f MB)", res.release.apkSizeMb)
                                } else ""
                                statusText = if (isArabic) {
                                    "يتوفر تحديث جديد: ${res.release.tagName}$sz"
                                } else {
                                    "New update available: ${res.release.tagName}$sz"
                                }
                            }
                            is OtaCheckResult.UpToDate -> {
                                statusText = if (isArabic) {
                                    "أنت على أحدث إصدار (v${res.currentVersion} • GitHub: ${res.latestTag})"
                                } else {
                                    "Up to date (v${res.currentVersion} • Latest on GitHub: ${res.latestTag})"
                                }
                            }
                            is OtaCheckResult.Error -> {
                                statusText = if (isArabic) {
                                    "تعذّر التحقق: ${res.message}"
                                } else {
                                    "Update check failed: ${res.message}"
                                }
                            }
                            OtaCheckResult.Skipped -> Unit
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black)
            ) {
                if (checking) {
                    CircularProgressIndicator(color = Color.Black, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                } else {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(6.dp))
                Text(if (isArabic) "التحقق الآن" else "Check Now", fontWeight = FontWeight.Bold)
            }

            val rel = foundRelease
            if (rel != null) {
                Button(
                    enabled = !downloading,
                    onClick = {
                        downloading = true
                        downloadPct = 0
                        statusText = if (isArabic) "جارٍ تنزيل ${rel.tagName}..." else "Downloading ${rel.tagName}..."
                        scope.launch {
                            val file = GithubOtaEngine.downloadApk(ctx, rel) { pct ->
                                downloadPct = pct
                                statusText = if (isArabic) "جارٍ التنزيل... $pct%" else "Downloading... $pct%"
                            }
                            downloading = false
                            if (file != null) {
                                val launched = GithubOtaEngine.launchInstaller(ctx, file)
                                if (!launched) {
                                    Toast.makeText(
                                        ctx,
                                        if (isArabic) "فعّل صلاحية التثبيت ثم اضغط تثبيت مجدداً" else "Allow unknown app installs, then tap Install again",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            } else {
                                statusText = if (isArabic) "تعذّر التنزيل — جارٍ فتح GitHub" else "Download failed — opening GitHub"
                                try {
                                    ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(rel.htmlUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                } catch (_: Throwable) { }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.Emerald, contentColor = Color.Black)
                ) {
                    Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isArabic) "تثبيت ${rel.tagName}" else "Install ${rel.tagName}", fontWeight = FontWeight.Bold)
                }
            }

            OutlinedButton(
                onClick = {
                    try {
                        ctx.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(GithubOtaEngine.RELEASES_PAGE_URL))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    } catch (_: Throwable) { }
                }
            ) {
                Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, tint = CockpitColors.Sky, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isArabic) "صفحة الإصدارات" else "Releases", color = CockpitColors.Sky, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun OtaUpdateAvailableDialog(
    release: OtaReleaseInfo,
    isArabic: Boolean,
    accent: Color,
    onDismiss: () -> Unit,
    onSkipVersion: () -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var downloading by remember { mutableStateOf(false) }
    var progressPct by remember { mutableIntStateOf(0) }
    var statusMsg by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xE804070E))
            .clickable(enabled = !downloading, onClick = onDismiss)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.62f)
                .glassCard(24.dp, 0.96f, CockpitColors.Emerald.copy(alpha = 0.7f))
                .clickable(enabled = false) {}
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = CockpitColors.Emerald, modifier = Modifier.size(28.dp))
                    Column {
                        Text(
                            text = if (isArabic) "يتوفر تحديث جديد للتطبيق" else "New Update Available",
                            color = CockpitColors.Emerald,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold
                        )
                        val sz = if (release.apkSizeMb > 0f) String.format(Locale.US, " • %.1f MB", release.apkSizeMb) else ""
                        Text(
                            text = "${release.tagName}$sz",
                            color = accent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                if (!downloading) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(0x26FFFFFF))
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, tint = CockpitColors.TextPrimary, modifier = Modifier.size(18.dp))
                    }
                }
            }

            if (release.notes.isNotBlank()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 170.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0x1CFFFFFF))
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp)
                ) {
                    Text(
                        text = release.notes.take(800),
                        color = CockpitColors.TextPrimary,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp
                    )
                }
            }

            if (downloading) {
                LinearProgressIndicator(
                    progress = { (progressPct / 100f).coerceIn(0f, 1f) },
                    color = CockpitColors.Emerald,
                    trackColor = Color(0x30FFFFFF),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (statusMsg.isNotBlank()) {
                Text(statusMsg, color = CockpitColors.Sky, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    enabled = !downloading,
                    onClick = {
                        downloading = true
                        progressPct = 0
                        statusMsg = if (isArabic) "جارٍ تنزيل التحديث..." else "Downloading update..."
                        scope.launch {
                            val file = GithubOtaEngine.downloadApk(ctx, release) { pct ->
                                progressPct = pct
                                statusMsg = if (isArabic) "جارٍ التنزيل... $pct%" else "Downloading... $pct%"
                            }
                            downloading = false
                            if (file != null) {
                                val launched = GithubOtaEngine.launchInstaller(ctx, file)
                                if (launched) {
                                    onDismiss()
                                } else {
                                    statusMsg = if (isArabic) "فعّل صلاحية التثبيت ثم اضغط تحديث الآن مجدداً" else "Enable install permission, then tap Update Now again"
                                }
                            } else {
                                statusMsg = if (isArabic) "فشل التنزيل — جارٍ الفتح في المتصفح" else "Download failed — opening browser"
                                try {
                                    ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(release.htmlUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                } catch (_: Throwable) { }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.Emerald, contentColor = Color.Black),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isArabic) "تحديث الآن" else "Update Now", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(enabled = !downloading, onClick = onDismiss) {
                    Text(if (isArabic) "لاحقاً" else "Later", color = CockpitColors.TextSecondary)
                }

                OutlinedButton(enabled = !downloading, onClick = onSkipVersion) {
                    Text(if (isArabic) "تجاهل" else "Skip", color = CockpitColors.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
