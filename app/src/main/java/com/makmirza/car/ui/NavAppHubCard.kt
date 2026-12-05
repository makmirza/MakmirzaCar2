package com.makmirza.car.ui

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.net.Uri
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.VerticalSplit
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.makmirza.car.data.CockpitPrefs
import java.util.Locale

private data class InstalledNavApp(val pkg: String, val label: String)

private const val MAP_WIDGET_HOST_ID = 202609

@Composable
fun NavAppHubCard(
    prefs: CockpitPrefs,
    accent: Color,
    activeLat: Double,
    activeLon: Double,
    cityName: String,
    voiceNavRequest: Pair<Long, String>?,
    onSelectNavApp: (String, String) -> Unit,
    onSaveMapWidgetId: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val ctx = LocalContext.current
    val isAr = prefs.isArabic
    var query by remember { mutableStateOf("") }
    var showAppPicker by remember { mutableStateOf(false) }

    val appWidgetManager = remember { AppWidgetManager.getInstance(ctx.applicationContext) }
    val widgetHost = remember { AppWidgetHost(ctx.applicationContext, MAP_WIDGET_HOST_ID) }

    DisposableEffect(widgetHost) {
        try { widgetHost.startListening() } catch (_: Throwable) { }
        onDispose {
            try { widgetHost.stopListening() } catch (_: Throwable) { }
        }
    }

    val widgetPickLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { res ->
        val id = res.data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1) ?: -1
        if (res.resultCode == Activity.RESULT_OK && id != -1) {
            onSaveMapWidgetId(id)
        } else if (id != -1) {
            try { widgetHost.deleteAppWidgetId(id) } catch (_: Throwable) { }
        }
    }

    fun launchNavApp(destination: String?, splitScreen: Boolean) {
        val pkg = prefs.customNavPackage.ifBlank { "com.google.android.apps.maps" }
        val flags = if (splitScreen) {
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT or Intent.FLAG_ACTIVITY_MULTIPLE_TASK
        } else {
            Intent.FLAG_ACTIVITY_NEW_TASK
        }

        val intent: Intent? = if (!destination.isNullOrBlank()) {
            val enc = Uri.encode(destination.trim())
            val uri = when {
                pkg.contains("waze") -> Uri.parse("https://waze.com/ul?q=$enc&navigate=yes")
                pkg == "com.google.android.apps.maps" -> Uri.parse("google.navigation:q=$enc")
                else -> Uri.parse("geo:$activeLat,$activeLon?q=$enc")
            }
            Intent(Intent.ACTION_VIEW, uri).apply {
                setPackage(pkg)
                addFlags(flags)
            }
        } else {
            ctx.packageManager.getLaunchIntentForPackage(pkg)?.apply {
                addFlags(flags)
            }
        }

        try {
            if (intent != null) {
                ctx.startActivity(intent)
            } else {
                val fallback = Intent(Intent.ACTION_VIEW, Uri.parse("geo:$activeLat,$activeLon")).apply { addFlags(flags) }
                ctx.startActivity(fallback)
            }
        } catch (_: Throwable) {
            try {
                val fallback = Intent(Intent.ACTION_VIEW, Uri.parse("geo:$activeLat,$activeLon")).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                ctx.startActivity(fallback)
            } catch (_: Throwable) {
                Toast.makeText(
                    ctx,
                    if (isAr) "تطبيق الخرائط غير مثبت على الجهاز" else "Selected map app is not installed",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    LaunchedEffect(voiceNavRequest?.first) {
        val dest = voiceNavRequest?.second?.trim().orEmpty()
        if (dest.isNotEmpty()) {
            launchNavApp(dest, splitScreen = false)
        }
    }

    val boundWidgetInfo = remember(prefs.mapWidgetId) {
        if (prefs.mapWidgetId != -1) appWidgetManager.getAppWidgetInfo(prefs.mapWidgetId) else null
    }

    Column(
        modifier = modifier
            .glassCard(20.dp, prefs.glassAlpha)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Top Nav Bar: App Selector + Search + Split-Screen + Expand
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.22f))
                    .border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                    .clickable { showAppPicker = true }
                    .padding(horizontal = 9.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Map, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                    text = prefs.customNavLabel.ifBlank { "Google Maps" },
                    color = CockpitColors.TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.width(3.dp))
                Icon(Icons.Rounded.SwapHoriz, contentDescription = "Change Map App", tint = accent, modifier = Modifier.size(14.dp))
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = {
                    Text(
                        text = if (isAr) "ابحث عن وجهة..." else "Search destination...",
                        fontSize = 11.5.sp,
                        maxLines = 1
                    )
                },
                singleLine = true,
                colors = cockpitTextFieldColors(accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    if (query.isNotBlank()) {
                        launchNavApp(query, splitScreen = false)
                        query = ""
                    }
                }),
                trailingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Go",
                        tint = accent,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable {
                                if (query.isNotBlank()) {
                                    launchNavApp(query, splitScreen = false)
                                    query = ""
                                } else {
                                    launchNavApp(null, splitScreen = false)
                                }
                            }
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            )

            // Split-Screen Launch Button
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color(0x28FFFFFF))
                    .border(1.dp, CockpitColors.Sky.copy(alpha = 0.65f), CircleShape)
                    .clickable { launchNavApp(query.ifBlank { null }, splitScreen = true) },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.VerticalSplit, contentDescription = "Split Screen", tint = CockpitColors.Sky, modifier = Modifier.size(18.dp))
            }

            // Fullscreen Expand Launch Button
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.25f))
                    .border(1.dp, accent, CircleShape)
                    .clickable { launchNavApp(query.ifBlank { null }, splitScreen = false) },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.OpenInFull, contentDescription = "Open Full Map", tint = accent, modifier = Modifier.size(18.dp))
            }
        }

        // Center Body: Native Android Map Widget OR Luxury Map Launchpad
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xCC0D1628), Color(0xE0070C16))
                    )
                )
                .border(1.dp, Color(0x2AFFFFFF), RoundedCornerShape(16.dp))
        ) {
            if (boundWidgetInfo != null) {
                AndroidView(
                    factory = { c ->
                        FrameLayout(c).apply {
                            val hostView = widgetHost.createView(c.applicationContext, prefs.mapWidgetId, boundWidgetInfo)
                            hostView.setAppWidget(prefs.mapWidgetId, boundWidgetInfo)
                            addView(hostView, FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(0xCC0B111E))
                        .clickable {
                            try { widgetHost.deleteAppWidgetId(prefs.mapWidgetId) } catch (_: Throwable) { }
                            onSaveMapWidgetId(-1)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Remove Widget", tint = CockpitColors.TextSecondary, modifier = Modifier.size(15.dp))
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = cityName,
                                color = CockpitColors.TextPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = String.format(Locale.US, "GPS %.4f, %.4f", activeLat, activeLon),
                                color = accent,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0x26FFFFFF))
                                    .border(1.dp, Color(0x40FFFFFF), RoundedCornerShape(12.dp))
                                    .clickable {
                                        val newId = widgetHost.allocateAppWidgetId()
                                        val pickIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_PICK).apply {
                                            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, newId)
                                        }
                                        widgetPickLauncher.launch(pickIntent)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Widgets, contentDescription = null, tint = CockpitColors.Sky, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = if (isAr) "ربط ويدجت الخرائط" else "Bind Map Widget",
                                    color = CockpitColors.TextPrimary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Button(
                                onClick = { launchNavApp(null, splitScreen = false) },
                                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black)
                            ) {
                                Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = if (isAr) "فتح الخريطة" else "Open Map",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Quick Nearby POI Buttons (launch directly in selected map app)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 34.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickPoiChip(
                            icon = Icons.Rounded.LocalGasStation,
                            label = if (isAr) "محطة وقود" else "Fuel",
                            tint = CockpitColors.Gold,
                            modifier = Modifier.weight(1f)
                        ) { launchNavApp(if (isAr) "محطة وقود" else "gas station", splitScreen = false) }

                        QuickPoiChip(
                            icon = Icons.Rounded.Place,
                            label = if (isAr) "مسجد قريب" else "Mosque",
                            tint = CockpitColors.Emerald,
                            modifier = Modifier.weight(1f)
                        ) { launchNavApp(if (isAr) "مسجد" else "mosque", splitScreen = false) }

                        QuickPoiChip(
                            icon = Icons.Rounded.LocalCafe,
                            label = if (isAr) "قهوة" else "Coffee",
                            tint = CockpitColors.Sky,
                            modifier = Modifier.weight(1f)
                        ) { launchNavApp(if (isAr) "قهوة" else "coffee", splitScreen = false) }

                        QuickPoiChip(
                            icon = Icons.Rounded.LocalHospital,
                            label = if (isAr) "طوارئ" else "Hospital",
                            tint = CockpitColors.Crimson,
                            modifier = Modifier.weight(1f)
                        ) { launchNavApp(if (isAr) "مستشفى" else "hospital", splitScreen = false) }
                    }
                }
            }
        }
    }

    if (showAppPicker) {
        val navApps = remember { discoverInstalledMapApps(ctx) }
        AlertDialog(
            onDismissRequest = { showAppPicker = false },
            containerColor = Color(0xFF111827),
            titleContentColor = CockpitColors.TextPrimary,
            title = {
                Text(
                    text = if (isAr) "اختر تطبيق الملاحة الافتراضي" else "Choose Default Map App",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                LazyColumn(
                    modifier = Modifier.height(260.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(navApps) { app ->
                        val sel = app.pkg == prefs.customNavPackage
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (sel) accent.copy(alpha = 0.25f) else Color(0x1CFFFFFF))
                                .border(1.dp, if (sel) accent else Color.Transparent, RoundedCornerShape(12.dp))
                                .clickable {
                                    onSelectNavApp(app.pkg, app.label)
                                    showAppPicker = false
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(app.label, color = CockpitColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text(app.pkg, color = CockpitColors.TextMuted, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAppPicker = false }) {
                    Text(if (isAr) "إغلاق" else "Close", color = accent)
                }
            }
        )
    }
}

@Composable
private fun QuickPoiChip(
    icon: ImageVector,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x22FFFFFF))
            .border(1.dp, tint.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(5.dp))
        Text(label, color = CockpitColors.TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private fun discoverInstalledMapApps(context: android.content.Context): List<InstalledNavApp> {
    val pm = context.packageManager
    val found = LinkedHashMap<String, InstalledNavApp>()

    // 1. Query all apps that handle geo: map intents
    val geoIntent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:21.4858,39.1925"))
    pm.queryIntentActivities(geoIntent, 0).forEach { ri ->
        val pkg = ri.activityInfo.packageName
        if (pkg != context.packageName) {
            found[pkg] = InstalledNavApp(pkg, ri.loadLabel(pm).toString())
        }
    }

    // 2. Also include known navigation apps if installed
    val known = listOf(
        "com.google.android.apps.maps" to "Google Maps",
        "com.waze" to "Waze",
        "com.sygic.aura" to "Sygic",
        "com.huawei.maps.app" to "Petal Maps",
        "com.here.app.maps" to "HERE WeGo",
        "app.organicmaps" to "Organic Maps",
        "net.osmand" to "OsmAnd"
    )
    for ((pkg, fallbackName) in known) {
        if (!found.containsKey(pkg)) {
            val li = pm.getLaunchIntentForPackage(pkg)
            if (li != null) {
                val label = try {
                    pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
                } catch (_: Throwable) { fallbackName }
                found[pkg] = InstalledNavApp(pkg, label)
            }
        }
    }

    if (found.isEmpty()) {
        found["com.google.android.apps.maps"] = InstalledNavApp("com.google.android.apps.maps", "Google Maps")
    }
    return found.values.toList()
}
