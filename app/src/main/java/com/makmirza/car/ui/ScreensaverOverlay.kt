package com.makmirza.car.ui

import android.content.Intent
import android.graphics.Typeface
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.makmirza.car.data.CockpitPrefs
import com.makmirza.car.engines.PodDisplayInfo
import com.makmirza.car.engines.PodResolver
import com.makmirza.car.engines.PrayerCalculator
import com.makmirza.car.engines.PrayerSnapshot
import com.makmirza.car.engines.WeatherSnapshot
import com.makmirza.car.services.LiveNavTurnState
import com.makmirza.car.services.TelemetrySnapshot
import java.util.Calendar
import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val THULUTH_DAYS_AR = arrayOf(
    "",
    "الْأَحَد",
    "الْإِثْنَيْن",
    "الثُّلَاثَاء",
    "الْأَرْبِعَاء",
    "الْخَمِيس",
    "الْجُمُعَة",
    "السَّبْت"
)

private enum class SkyCondition { SUNNY, CLOUDY, RAINY, STORMY }

@Composable
fun ScreensaverOverlay(
    prefs: CockpitPrefs,
    accent: Color,
    telemetry: TelemetrySnapshot,
    prayer: PrayerSnapshot,
    weather: WeatherSnapshot = WeatherSnapshot(),
    liveNavTurn: LiveNavTurnState = LiveNavTurnState(),
    nowTick: Long,
    onResetTrip: () -> Unit,
    onOpenSpeedPresets: () -> Unit = {},
    onDismissNavHud: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val ctx = LocalContext.current
    val thuluthFamily = remember {
        val tf = try {
            Typeface.createFromAsset(ctx.assets, "fonts/arabic_thuluth.ttf")
        } catch (_: Throwable) {
            Typeface.SERIF
        }
        FontFamily(tf)
    }

    val calNow = remember(nowTick) { Calendar.getInstance() }
    val nowMin = calNow.get(Calendar.HOUR_OF_DAY) * 60 + calNow.get(Calendar.MINUTE)
    val isNight = nowMin >= prayer.maghribMin || nowMin < prayer.fajrMin

    val skyCondition = remember(weather.rainProb, weather.tempC, weather.aqi) {
        val desc = weather.conditionText(false).lowercase(Locale.US)
        when {
            desc.contains("thunder") || desc.contains("storm") -> SkyCondition.STORMY
            desc.contains("rain") || desc.contains("drizzle") || desc.contains("shower") || weather.rainProb >= 45 -> SkyCondition.RAINY
            desc.contains("cloud") || desc.contains("overcast") || desc.contains("fog") || desc.contains("mist") || desc.contains("haze") || desc.contains("dust") -> SkyCondition.CLOUDY
            else -> SkyCondition.SUNNY
        }
    }

    val arabicDayCalligraphy = remember(nowTick) {
        val dow = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        if (dow in 1..7) THULUTH_DAYS_AR[dow] else ""
    }

    val dateLine = remember(nowTick, prefs.isArabic) { DateHeaderFormatter.singleLine(prefs.isArabic) }
    val pod0 = remember(nowTick, prefs.moeWesternRegion, prefs.pod0CustomEnabled, prefs.pod0CustomTitle, prefs.pod0CustomTargetMs, prefs.isArabic) {
        PodResolver.resolve(0, prefs, nowTick)
    }
    val pod1 = remember(nowTick, prefs.pod1CustomEnabled, prefs.pod1CustomTitle, prefs.pod1CustomTargetMs, prefs.isArabic) {
        PodResolver.resolve(1, prefs, nowTick)
    }
    val textDir = if (prefs.isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    val isAr = prefs.isArabic

    val altVal = if (!telemetry.altitudeM.isNaN()) "${telemetry.altitudeM.roundToInt()}m" else "--m"
    val rawHdg = if (telemetry.hasCompassSensor || telemetry.bearing < 0f) telemetry.compassAzimuthDeg else telemetry.bearing
    val hdgDeg = ((rawHdg.roundToInt() % 360) + 360) % 360
    val cardinal = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")[((hdgDeg + 22) % 360) / 45]
    val hdgVal = "$cardinal $hdgDeg°"
    val tempVal = "${weather.tempC}°"
    val aqiSub = if (weather.aqi >= 0) "AQI ${weather.aqi}" else "AQI --"
    val maxVal = "${telemetry.maxSpeedKmh.roundToInt()}"

    val showMidCluster = prefs.ssShowSpeedLimit || prefs.ssShowTelemetryDials
    val bothDials = prefs.ssShowSpeedometer && prefs.ssShowWatch

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(onClick = onDismiss)
    ) {
        DynamicWeatherScreensaverBackdrop(
            condition = skyCondition,
            isNight = isNight,
            autoNightDimAlpha = if (isNight) prefs.nightDimLevel.coerceIn(0.22f, 0.55f) else 0f
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            if (prefs.ssShowDate) {
                Text(
                    text = dateLine,
                    color = CockpitColors.TextPrimary.copy(alpha = if (isNight) 0.92f else 1f),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    if (prefs.ssShowSpeedometer) {
                        val speedAlign = when {
                            bothDials || showMidCluster -> Alignment.CenterStart
                            else -> Alignment.Center
                        }
                        val speedWidthFrac = when {
                            bothDials -> 0.39f
                            showMidCluster -> 0.52f
                            else -> 0.68f
                        }
                        Box(
                            modifier = Modifier
                                .align(speedAlign)
                                .fillMaxWidth(speedWidthFrac)
                                .fillMaxHeight(0.97f),
                            contentAlignment = Alignment.Center
                        ) {
                            LuxurySpeedometer(
                                telemetry = telemetry,
                                accent = accent,
                                speedLimitKmh = prefs.speedLimitKmh,
                                useMph = prefs.useMph,
                                isArabic = prefs.isArabic,
                                largeMode = true,
                                onResetTrip = onResetTrip,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    if (prefs.ssShowWatch) {
                        val watchAlign = when {
                            bothDials || showMidCluster -> Alignment.CenterEnd
                            else -> Alignment.Center
                        }
                        val watchWidthFrac = when {
                            bothDials -> 0.39f
                            showMidCluster -> 0.52f
                            else -> 0.68f
                        }
                        BoxWithConstraints(
                            modifier = Modifier
                                .align(watchAlign)
                                .fillMaxWidth(watchWidthFrac)
                                .fillMaxHeight(0.97f),
                            contentAlignment = Alignment.Center
                        ) {
                            val dialSize = minOf(maxWidth, maxHeight)
                            val dayFontSp = (dialSize.value * 0.082f).coerceIn(17f, 26f).sp

                            SwissWatchDial(
                                accentColor = CockpitColors.Crimson,
                                modifier = Modifier.size(dialSize)
                            )

                            // Seated proportionally in the open lower space between center pivot and numeral 6
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Text(
                                    text = arabicDayCalligraphy,
                                    color = CockpitColors.Gold,
                                    textAlign = TextAlign.Center,
                                    style = TextStyle(
                                        fontFamily = thuluthFamily,
                                        fontSize = dayFontSp,
                                        fontWeight = FontWeight.Normal,
                                        shadow = Shadow(
                                            color = Color(0xCC000000),
                                            offset = Offset(0f, 1.5f),
                                            blurRadius = 5f
                                        )
                                    ),
                                    maxLines = 1,
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .offset(y = dialSize * 0.165f)
                                        .widthIn(max = dialSize * 0.52f)
                                )
                            }
                        }
                    }

                    if (prefs.ssShowLiveNav && liveNavTurn.active) {
                        ScreensaverTopNavWedge(
                            nav = liveNavTurn,
                            isArabic = isAr,
                            accent = accent,
                            onDismiss = onDismissNavHud,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 2.dp)
                        )
                    }

                    if (showMidCluster) {
                        val clusterAlign = when {
                            bothDials || (!prefs.ssShowSpeedometer && !prefs.ssShowWatch) -> Alignment.BottomCenter
                            prefs.ssShowSpeedometer -> Alignment.CenterEnd
                            else -> Alignment.CenterStart
                        }
                        Column(
                            modifier = Modifier
                                .align(clusterAlign)
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (prefs.ssShowSpeedLimit) {
                                LuxurySilverBezelFrame(sizeDp = 68) {
                                    SpeedLimitSignBadge(
                                        speedLimitKmh = prefs.speedLimitKmh,
                                        useMph = prefs.useMph,
                                        isOverspeed = telemetry.speedKmh >= prefs.speedLimitKmh,
                                        onClick = onOpenSpeedPresets
                                    )
                                }
                            }

                            if (prefs.ssShowTelemetryDials) {
                                LuxurySilverSwissMiniDial(
                                    label = if (isAr) "الارتفاع" else "ALT",
                                    value = altVal,
                                    accent = CockpitColors.Gold
                                )

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    LuxurySilverSwissMiniDial(
                                        label = if (isAr) "الاتجاه" else "HDG",
                                        value = hdgVal,
                                        accent = CockpitColors.Sky
                                    )
                                    LuxurySilverSwissMiniDial(
                                        label = aqiSub,
                                        value = tempVal,
                                        accent = CockpitColors.Emerald
                                    )
                                    LuxurySilverSwissMiniDial(
                                        label = if (isAr) "القصوى" else "MAX",
                                        value = maxVal,
                                        accent = accent
                                    )
                                }
                            }
                        }
                    }
                }

                if (prefs.ssShowPods || prefs.ssShowPrayer) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth(0.96f)
                            .height(128.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (prefs.ssShowPods) {
                            ScreensaverPodCard(
                                ev = pod0,
                                nowTick = nowTick,
                                accent = accent,
                                textDir = textDir,
                                modifier = Modifier
                                    .weight(if (prefs.ssShowPrayer) 0.25f else 1f)
                                    .fillMaxHeight()
                            )
                        }

                        if (prefs.ssShowPrayer) {
                            ScreensaverPrayerCard(
                                prayer = prayer,
                                isArabic = prefs.isArabic,
                                accent = accent,
                                textDir = textDir,
                                modifier = Modifier
                                    .weight(if (prefs.ssShowPods) 0.50f else 1f)
                                    .fillMaxHeight()
                            )
                        }

                        if (prefs.ssShowPods) {
                            ScreensaverPodCard(
                                ev = pod1,
                                nowTick = nowTick,
                                accent = accent,
                                textDir = textDir,
                                modifier = Modifier
                                    .weight(if (prefs.ssShowPrayer) 0.25f else 1f)
                                    .fillMaxHeight()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScreensaverTopNavWedge(
    nav: LiveNavTurnState,
    isArabic: Boolean,
    accent: Color,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ctx = LocalContext.current
    Box(
        modifier = modifier
            .width(270.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.linearGradient(listOf(Color(0xEE0B251F), Color(0xF2081320))))
            .border(
                width = 1.6.dp,
                brush = Brush.linearGradient(listOf(Color(0xFFE2E8F0), CockpitColors.Emerald, Color(0xFF94A3B8))),
                shape = RoundedCornerShape(18.dp)
            )
            .clickable {
                try {
                    val launch = ctx.packageManager.getLaunchIntentForPackage(nav.packageName)
                    if (launch != null) {
                        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        ctx.startActivity(launch)
                    }
                } catch (_: Throwable) { }
            }
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(CockpitColors.Emerald.copy(alpha = 0.22f))
                    .border(1.dp, CockpitColors.Emerald.copy(alpha = 0.7f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                val bmp = nav.maneuverIcon
                if (bmp != null && !bmp.isRecycled) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Turn",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(36.dp)
                    )
                } else {
                    Icon(
                        imageVector = screensaverManeuverVector(nav.instructionText),
                        contentDescription = "Turn",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f).padding(end = 16.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (nav.distanceText.isNotBlank()) {
                        Text(
                            text = nav.distanceText,
                            color = CockpitColors.Emerald,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1
                        )
                    }
                    if (nav.etaText.isNotBlank()) {
                        Text(
                            text = "• ${nav.etaText}",
                            color = accent,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text(
                    text = nav.instructionText.ifBlank { if (isArabic) "ملاحة نشطة" else "Active Navigation" },
                    color = CockpitColors.TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 15.sp
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(20.dp)
                .clip(CircleShape)
                .background(Color(0x55000000))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Close, contentDescription = null, tint = CockpitColors.TextSecondary, modifier = Modifier.size(12.dp))
        }
    }
}

@Composable
private fun LuxurySilverBezelFrame(
    sizeDp: Int,
    content: @Composable () -> Unit
) {
    val silverSweep = remember {
        Brush.sweepGradient(
            listOf(
                Color(0xFFF8FAFC),
                Color(0xFF94A3B8),
                Color(0xFFE2E8F0),
                Color(0xFF475569),
                Color(0xFFF1F5F9),
                Color(0xFF64748B),
                Color(0xFFF8FAFC)
            )
        )
    }
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(Color(0xFA050810))
            .border(3.5.dp, silverSweep, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun LuxurySilverSwissMiniDial(
    label: String,
    value: String,
    accent: Color
) {
    val silverBezel = remember {
        Brush.sweepGradient(
            listOf(
                Color(0xFFFFFFFF),
                Color(0xFF94A3B8),
                Color(0xFFE2E8F0),
                Color(0xFF334155),
                Color(0xFFF8FAFC),
                Color(0xFF64748B),
                Color(0xFFFFFFFF)
            )
        )
    }

    Box(
        modifier = Modifier
            .size(62.dp)
            .clip(CircleShape)
            .background(Brush.radialGradient(listOf(Color(0xFF1A2236), Color(0xFF0A0F1A), Color(0xFF04060B))))
            .border(3.2.dp, silverBezel, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(3.5.dp)) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val r = size.minDimension / 2f

            drawCircle(
                color = Color(0x66E2E8F0),
                radius = r * 0.96f,
                style = Stroke(width = 1.2f)
            )

            for (i in 0 until 24) {
                val ang = Math.toRadians(i * 15.0)
                val major = i % 6 == 0
                val inner = if (major) r * 0.77f else r * 0.85f
                drawLine(
                    color = if (major) Color(0xFFE2E8F0) else Color(0x55CBD5E1),
                    start = Offset(cx + inner * cos(ang).toFloat(), cy + inner * sin(ang).toFloat()),
                    end = Offset(cx + r * 0.94f * cos(ang).toFloat(), cy + r * 0.94f * sin(ang).toFloat()),
                    strokeWidth = if (major) 1.8f else 0.9f,
                    cap = StrokeCap.Round
                )
            }

            drawArc(
                color = Color(0x28FFFFFF),
                startAngle = -145f,
                sweepAngle = 110f,
                useCenter = false,
                style = Stroke(width = 2.0f, cap = StrokeCap.Round)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = value,
                color = Color(0xFFF8FAFC),
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1
            )
            Text(
                text = label,
                color = accent,
                fontSize = 7.8.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

private fun screensaverManeuverVector(text: String): ImageVector {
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

@Composable
private fun DynamicWeatherScreensaverBackdrop(
    condition: SkyCondition,
    isNight: Boolean,
    autoNightDimAlpha: Float
) {
    val inf = rememberInfiniteTransition(label = "skyAnim")
    val drift by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(18000, easing = LinearEasing), RepeatMode.Restart),
        label = "cloudDrift"
    )
    val rainPhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
        label = "rainFall"
    )
    val twinkle by inf.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Reverse),
        label = "starTwinkle"
    )

    val topCol = when {
        isNight && condition == SkyCondition.STORMY -> Color(0xFF04060D)
        isNight -> Color(0xFF03060E)
        condition == SkyCondition.RAINY || condition == SkyCondition.STORMY -> Color(0xFF0D1726)
        condition == SkyCondition.CLOUDY -> Color(0xFF121D30)
        else -> Color(0xFF0C1A33)
    }
    val bottomCol = when {
        isNight -> Color(0xFF070C17)
        condition == SkyCondition.SUNNY -> Color(0xFF111828)
        else -> Color(0xFF090F1A)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(Brush.verticalGradient(listOf(topCol, bottomCol)))

            if (isNight) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x28CBD5E1), Color.Transparent),
                        center = Offset(size.width * 0.82f, size.height * 0.16f),
                        radius = size.minDimension * 0.34f
                    ),
                    radius = size.minDimension * 0.34f,
                    center = Offset(size.width * 0.82f, size.height * 0.16f)
                )
                if (condition == SkyCondition.SUNNY || condition == SkyCondition.CLOUDY) {
                    for (i in 0 until 42) {
                        val sx = ((i * 197 + 41) % 1000) / 1000f * size.width
                        val sy = ((i * 313 + 73) % 620) / 1000f * size.height
                        val alpha = if (i % 3 == 0) twinkle * 0.65f else (1.1f - twinkle) * 0.45f
                        drawCircle(
                            color = Color.White.copy(alpha = alpha.coerceIn(0.1f, 0.7f)),
                            radius = if (i % 5 == 0) 2.2f else 1.3f,
                            center = Offset(sx, sy)
                        )
                    }
                }
            } else if (condition == SkyCondition.SUNNY) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x38F5C45E), Color(0x12E5B85B), Color.Transparent),
                        center = Offset(size.width * 0.18f, size.height * 0.12f),
                        radius = size.minDimension * 0.58f
                    ),
                    radius = size.minDimension * 0.58f,
                    center = Offset(size.width * 0.18f, size.height * 0.12f)
                )
            }

            if (condition == SkyCondition.CLOUDY || condition == SkyCondition.RAINY || condition == SkyCondition.STORMY) {
                val cloudAlpha = if (isNight) 0.10f else 0.18f
                for (c in 0 until 5) {
                    val baseX = ((c * 0.27f + drift) % 1.35f) - 0.20f
                    val cx = baseX * size.width
                    val cy = (0.14f + (c % 3) * 0.16f) * size.height
                    val rad = size.minDimension * (0.24f + (c % 2) * 0.10f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF94A3B8).copy(alpha = cloudAlpha), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = rad
                        ),
                        radius = rad,
                        center = Offset(cx, cy)
                    )
                }
            }

            if (condition == SkyCondition.RAINY || condition == SkyCondition.STORMY) {
                val dropColor = if (isNight) Color(0x4593C5FD) else Color(0x55CBD5E1)
                for (r in 0 until 54) {
                    val rx = ((r * 137 + 19) % 1000) / 1000f * size.width
                    val offsetY = (((r * 211) % 1000) / 1000f + rainPhase) % 1f
                    val ry = offsetY * (size.height + 60f) - 30f
                    drawLine(
                        color = dropColor,
                        start = Offset(rx, ry),
                        end = Offset(rx - 9f, ry + 26f),
                        strokeWidth = 1.6f,
                        cap = StrokeCap.Round
                    )
                }
                if (condition == SkyCondition.STORMY && rainPhase > 0.92f) {
                    drawRect(Color(0x18E0F2FE))
                }
            }
        }

        if (autoNightDimAlpha > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = autoNightDimAlpha))
            )
        }
    }
}

@Composable
private fun ScreensaverPodCard(
    ev: PodDisplayInfo,
    nowTick: Long,
    accent: Color,
    textDir: LayoutDirection,
    modifier: Modifier
) {
    val diffMs = (ev.targetMillis - nowTick).coerceAtLeast(0L)
    val days = diffMs / 86_400_000L
    val numCol = if (ev.isOngoing) CockpitColors.Emerald else CockpitColors.Gold

    CompositionLocalProvider(LocalLayoutDirection provides textDir) {
        Column(
            modifier = modifier
                .glassCard(18.dp, 0.78f, numCol.copy(alpha = 0.45f))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            Text(ev.badge, color = CockpitColors.TextSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(days.toString(), color = numCol, fontSize = 30.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(ev.title, color = CockpitColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(ev.formattedDate, color = accent.copy(alpha = 0.85f), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun ScreensaverPrayerCard(
    prayer: PrayerSnapshot,
    isArabic: Boolean,
    accent: Color,
    textDir: LayoutDirection,
    modifier: Modifier
) {
    val names = if (isArabic) PrayerCalculator.namesAr else PrayerCalculator.namesEn
    val nextBanner = if (isArabic) {
        "المتبقي لصلاة ${prayer.nextNameAr}   ${prayer.remainingHms}"
    } else {
        "${prayer.nextNameEn} in   ${prayer.remainingHms}"
    }

    CompositionLocalProvider(LocalLayoutDirection provides textDir) {
        Column(
            modifier = modifier
                .glassCard(18.dp, 0.78f, accent.copy(alpha = 0.45f))
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(nextBanner, color = accent, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = if (isArabic) prayer.method.nameAr else prayer.method.nameEn,
                    color = CockpitColors.TextMuted,
                    fontSize = 11.sp,
                    maxLines = 1
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (i in 0..4) {
                    val isNext = i == prayer.nextIndex
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isNext) CockpitColors.Crimson.copy(alpha = 0.28f) else Color(0x16FFFFFF))
                            .border(1.dp, if (isNext) accent else Color.Transparent, RoundedCornerShape(12.dp))
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(names[i], color = if (isNext) accent else CockpitColors.TextSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(2.dp))
                        Text(prayer.times[i], color = CockpitColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
