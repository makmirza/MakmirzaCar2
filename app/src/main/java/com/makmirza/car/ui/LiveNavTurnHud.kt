package com.makmirza.car.ui

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.RoundaboutRight
import androidx.compose.material.icons.rounded.Straight
import androidx.compose.material.icons.rounded.TurnLeft
import androidx.compose.material.icons.rounded.TurnRight
import androidx.compose.material.icons.rounded.TurnSlightLeft
import androidx.compose.material.icons.rounded.TurnSlightRight
import androidx.compose.material.icons.rounded.UTurnLeft
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.makmirza.car.services.LiveNavTurnState
import java.util.Locale

@Composable
fun LiveNavTurnHud(
    nav: LiveNavTurnState,
    isArabic: Boolean,
    accent: Color,
    onDismissTemporarily: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!nav.active) return
    val ctx = LocalContext.current

    Box(
        modifier = modifier
            .width(304.dp)
            .height(152.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(Color(0xF20B251F), Color(0xF507121E))))
            .border(1.8.dp, CockpitColors.Emerald.copy(alpha = 0.85f), RoundedCornerShape(22.dp))
            .clickable {
                try {
                    val launch = ctx.packageManager.getLaunchIntentForPackage(nav.packageName)
                    if (launch != null) {
                        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        ctx.startActivity(launch)
                    }
                } catch (_: Throwable) { }
            }
            .padding(12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(CockpitColors.Emerald.copy(alpha = 0.20f))
                        .border(1.dp, CockpitColors.Emerald.copy(alpha = 0.65f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = nav.maneuverIcon
                    if (bmp != null && !bmp.isRecycled) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Next Turn",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(54.dp)
                        )
                    } else {
                        Icon(
                            imageVector = guessManeuverVector(nav.instructionText),
                            contentDescription = "Next Turn",
                            tint = Color.White,
                            modifier = Modifier.size(46.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight().padding(end = 18.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    if (nav.distanceText.isNotBlank()) {
                        Text(
                            text = nav.distanceText,
                            color = CockpitColors.Emerald,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = nav.instructionText.ifBlank { if (isArabic) "ملاحة نشطة" else "Active Navigation" },
                        color = CockpitColors.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 18.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0x36000000))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (nav.packageName.contains("waze")) "Waze" else "Google Maps",
                    color = accent,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = nav.etaText.ifBlank { if (isArabic) "اضغط للعودة للخريطة" else "Tap to return to map" },
                    color = CockpitColors.TextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(24.dp)
                .clip(CircleShape)
                .background(Color(0x55000000))
                .clickable(onClick = onDismissTemporarily),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Close, contentDescription = "Hide Turn HUD", tint = CockpitColors.TextSecondary, modifier = Modifier.size(14.dp))
        }
    }
}

private fun guessManeuverVector(text: String): ImageVector {
    val t = text.lowercase(Locale.US)
    return when {
        t.contains("u-turn") || t.contains("uturn") || t.contains("الالتفاف") || t.contains("للخلف") -> Icons.Rounded.UTurnLeft
        t.contains("roundabout") || t.contains("دوار") -> Icons.Rounded.RoundaboutRight
        t.contains("slight left") || t.contains("يسار طفيف") || t.contains("الزم اليسار") -> Icons.Rounded.TurnSlightLeft
        t.contains("slight right") || t.contains("يمين طفيف") || t.contains("الزم اليمين") -> Icons.Rounded.TurnSlightRight
        t.contains("left") || t.contains("يسار") -> Icons.Rounded.TurnLeft
        t.contains("right") || t.contains("يمين") || t.contains("مخرج") || t.contains("exit") -> Icons.Rounded.TurnRight
        t.contains("straight") || t.contains("continue") || t.contains("مستقيم") || t.contains("واصل") -> Icons.Rounded.Straight
        else -> Icons.Rounded.Navigation
    }
}
