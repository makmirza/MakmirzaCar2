package com.makmirza.car.ui
import com.makmirza.car.engines.GithubOtaEngine
import androidx.compose.foundation.clickable
import android.net.Uri
import android.content.Intent

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.makmirza.car.data.CockpitPrefs
import com.makmirza.car.data.UserPrefsRepository
import com.makmirza.car.services.CarNotificationListener
import com.makmirza.car.services.OtaCheckResult
import com.makmirza.car.services.OtaReleaseInfo
import com.makmirza.car.services.OtaUpdater
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun AboutOtaPane(
    prefs: CockpitPrefs,
    repo: UserPrefsRepository,
    accent: Color
) {
    val ctx = LocalContext.current
    val isAr = prefs.isArabic
    val appVer = remember { GithubOtaEngine.currentVersionName(ctx) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0x1CFFFFFF))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "makmirzaCar v$appVer",
            color = accent,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = if (isAr) {
                "لانشر قيادة فاخر مصمم لشاشات السيارات وأجهزة الأندرويد بوكس."
            } else {
                "Luxury glassmorphic Android cockpit launcher for car head units and AI boxes."
            },
            color = CockpitColors.TextSecondary,
            fontSize = 12.5.sp,
            lineHeight = 18.sp
        )
    }

    OtaFixedUpdateCard(isArabic = isAr, accent = accent)

    AboutLicensesSection(
        isArabic = isAr,
        accent = accent,
        githubRepoUrl = GithubOtaEngine.FIXED_REPO_URL
    )
}

@Composable
private fun DiagBox(label: String, value: String, sub: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0x18FFFFFF))
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, color = CockpitColors.TextMuted, fontSize = 10.5.sp, maxLines = 1)
        Spacer(Modifier.height(3.dp))
        Text(value, color = CockpitColors.TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(sub, color = CockpitColors.TextSecondary, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
