package com.makmirza.car.ui

import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.makmirza.car.data.CockpitPrefs
import com.makmirza.car.engines.ActiveRoute
import com.makmirza.car.engines.NavVoiceEngine
import com.makmirza.car.engines.NavigationEngine
import com.makmirza.car.engines.PlaceSearchResult
import com.makmirza.car.services.TelemetrySnapshot
import kotlinx.coroutines.launch
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point

private const val STYLE_DARK_URL = "https://basemaps.cartocdn.com/gl/dark-matter-gl-style/style.json"
private const val SRC_ROUTE = "mk-route-src"
private const val LAYER_ROUTE_GLOW = "mk-route-glow"
private const val LAYER_ROUTE = "mk-route-line"
private const val SRC_CAR = "mk-car-src"
private const val LAYER_CAR_HALO = "mk-car-halo"
private const val LAYER_CAR = "mk-car-dot"

@Composable
fun LiveMapCard(
    prefs: CockpitPrefs,
    accent: Color,
    telemetry: TelemetrySnapshot,
    activeLat: Double,
    activeLon: Double,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    voiceNavRequest: Pair<Long, String>? = null,
    modifier: Modifier = Modifier
) {
    val ctx = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val voiceEngine = remember { NavVoiceEngine(ctx.applicationContext) }
    var voiceMuted by remember { mutableStateOf(false) }
    var lastSpokenStepKey by remember { mutableStateOf("") }

    var mapRef by remember { mutableStateOf<MapLibreMap?>(null) }
    var styleReady by remember { mutableStateOf(false) }
    var followHeadingUp by remember { mutableStateOf(true) }
    var activeRoute by remember { mutableStateOf<ActiveRoute?>(null) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var routingBusy by remember { mutableStateOf(false) }

    val mapView = remember {
        MapLibre.getInstance(ctx.applicationContext)
        MapView(ctx).apply { onCreate(null) }
    }

    DisposableEffect(voiceEngine) {
        onDispose { voiceEngine.shutdown() }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val obs = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        mapView.onStart()
        mapView.onResume()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(obs)
            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
        }
    }

    LaunchedEffect(mapView) {
        mapView.getMapAsync { map ->
            mapRef = map
            map.uiSettings.apply {
                isCompassEnabled = false
                isLogoEnabled = false
                isAttributionEnabled = false
            }
            map.addOnMoveListener(object : MapLibreMap.OnMoveListener {
                override fun onMoveBegin(detector: org.maplibre.android.gestures.MoveGestureDetector) {
                    followHeadingUp = false
                }
                override fun onMove(detector: org.maplibre.android.gestures.MoveGestureDetector) {}
                override fun onMoveEnd(detector: org.maplibre.android.gestures.MoveGestureDetector) {}
            })
            map.setStyle(Style.Builder().fromUri(STYLE_DARK_URL)) { style ->
                ensureMapLayers(style)
                styleReady = true
            }
        }
    }

    LaunchedEffect(styleReady, activeLat, activeLon, telemetry.bearing, followHeadingUp, expanded) {
        val map = mapRef ?: return@LaunchedEffect
        if (!styleReady) return@LaunchedEffect
        map.style?.getSourceAs<GeoJsonSource>(SRC_CAR)?.setGeoJson(
            Feature.fromGeometry(Point.fromLngLat(activeLon, activeLat))
        )
        if (followHeadingUp) {
            val bearing = if (telemetry.bearing >= 0f) telemetry.bearing.toDouble() else 0.0
            val zoom = if (expanded) 16.4 else 15.6
            val pos = CameraPosition.Builder()
                .target(LatLng(activeLat, activeLon))
                .zoom(zoom)
                .tilt(45.0)
                .bearing(bearing)
                .build()
            map.animateCamera(CameraUpdateFactory.newCameraPosition(pos), 650)
        }
    }

    LaunchedEffect(styleReady, activeRoute) {
        val map = mapRef ?: return@LaunchedEffect
        if (!styleReady) return@LaunchedEffect
        val src = map.style?.getSourceAs<GeoJsonSource>(SRC_ROUTE) ?: return@LaunchedEffect
        val route = activeRoute
        if (route == null || route.polyline.size < 2) {
            src.setGeoJson(Feature.fromGeometry(LineString.fromLngLats(emptyList())))
            lastSpokenStepKey = ""
        } else {
            val pts = route.polyline.map { Point.fromLngLat(it.second, it.first) }
            src.setGeoJson(Feature.fromGeometry(LineString.fromLngLats(pts)))
        }
    }

    LaunchedEffect(voiceNavRequest?.first) {
        val destQuery = voiceNavRequest?.second?.trim().orEmpty()
        if (destQuery.isEmpty()) return@LaunchedEffect
        routingBusy = true
        val places = NavigationEngine.searchPlaces(destQuery, activeLat, activeLon)
        val first = places.firstOrNull()
        if (first != null) {
            val route = NavigationEngine.computeRoute(activeLat, activeLon, first)
            if (route != null) {
                lastSpokenStepKey = ""
                activeRoute = route
                followHeadingUp = true
            }
        }
        routingBusy = false
    }

    val nextInfo = remember(activeRoute, activeLat, activeLon) {
        activeRoute?.let { NavigationEngine.nextStepAndDistance(it, activeLat, activeLon) }
    }

    LaunchedEffect(nextInfo?.first?.instructionEn, activeRoute?.destinationName, prefs.isArabic, voiceMuted) {
        val info = nextInfo ?: return@LaunchedEffect
        val route = activeRoute ?: return@LaunchedEffect
        if (voiceMuted) return@LaunchedEffect
        val stepKey = "${route.destinationName}|${info.first.lat}|${info.first.lon}|${prefs.isArabic}"
        if (stepKey != lastSpokenStepKey) {
            lastSpokenStepKey = stepKey
            voiceEngine.speakManeuver(info.first, info.second)
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .border(1.dp, accent.copy(alpha = 0.40f), RoundedCornerShape(22.dp))
            .background(Color(0xFF0A101C))
    ) {
        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize()
        )

        if (activeRoute != null && nextInfo != null) {
            val step = nextInfo.first
            val distM = nextInfo.second
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(10.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xEB0B4F35))
                    .border(1.dp, Color(0xAA34D399), RoundedCornerShape(16.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x44000000)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Navigation, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (prefs.isArabic) step.instructionAr else step.instructionEn,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = NavigationEngine.formatDist(distM, prefs.isArabic) + "  •  " +
                            NavigationEngine.formatEta(activeRoute!!.totalDurationSec, prefs.isArabic) + "  •  " +
                            activeRoute!!.destinationName,
                        color = Color(0xFFFDE68A),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(0x44000000))
                        .clickable {
                            voiceMuted = !voiceMuted
                            voiceEngine.setMuted(voiceMuted)
                            if (!voiceMuted) {
                                voiceEngine.speakManeuver(step, distM)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (voiceMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = null,
                        tint = if (voiceMuted) CockpitColors.TextMuted else Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(0x44000000))
                        .clickable {
                            voiceEngine.stop()
                            activeRoute = null
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xCC0D1320))
                    .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(14.dp))
                    .clickable { showSearchDialog = true }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (prefs.isArabic) "ابحث عن وجهة للملاحة..." else "Search destination...",
                    color = CockpitColors.TextPrimary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.End
        ) {
            if (routingBusy) {
                CircularProgressIndicator(color = accent, modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
            }
            MapControlFab(
                icon = if (expanded) Icons.Rounded.CloseFullscreen else Icons.Rounded.OpenInFull,
                tint = CockpitColors.TextPrimary,
                onClick = onToggleExpand
            )
            MapControlFab(
                icon = Icons.Rounded.MyLocation,
                tint = if (followHeadingUp) CockpitColors.Emerald else CockpitColors.TextSecondary,
                onClick = { followHeadingUp = true }
            )
            MapControlFab(
                icon = Icons.Rounded.Map,
                tint = CockpitColors.Sky,
                onClick = { launchExternalNav(ctx, prefs.preferredNavApp, activeRoute) }
            )
        }
    }

    if (showSearchDialog) {
        DestinationSearchDialog(
            isArabic = prefs.isArabic,
            accent = accent,
            biasLat = activeLat,
            biasLon = activeLon,
            onDismiss = { showSearchDialog = false },
            onSelectPlace = { place ->
                showSearchDialog = false
                routingBusy = true
                scope.launch {
                    val route = NavigationEngine.computeRoute(activeLat, activeLon, place)
                    routingBusy = false
                    if (route != null) {
                        lastSpokenStepKey = ""
                        activeRoute = route
                        followHeadingUp = true
                        if (!voiceMuted) {
                            voiceEngine.speakEnglish("Starting guidance to ${route.destinationName}")
                        }
                    } else {
                        Toast.makeText(
                            ctx,
                            if (prefs.isArabic) "تعذر حساب المسار حالياً" else "Could not calculate route",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        )
    }
}

private fun ensureMapLayers(style: Style) {
    if (style.getSource(SRC_ROUTE) == null) {
        style.addSource(GeoJsonSource(SRC_ROUTE))
        style.addLayer(
            LineLayer(LAYER_ROUTE_GLOW, SRC_ROUTE).withProperties(
                PropertyFactory.lineColor(AndroidColor.parseColor("#5538BDF8")),
                PropertyFactory.lineWidth(14f),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
            )
        )
        style.addLayer(
            LineLayer(LAYER_ROUTE, SRC_ROUTE).withProperties(
                PropertyFactory.lineColor(AndroidColor.parseColor("#38BDF8")),
                PropertyFactory.lineWidth(6.5f),
                PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
            )
        )
    }
    if (style.getSource(SRC_CAR) == null) {
        style.addSource(GeoJsonSource(SRC_CAR))
        style.addLayer(
            CircleLayer(LAYER_CAR_HALO, SRC_CAR).withProperties(
                PropertyFactory.circleRadius(16f),
                PropertyFactory.circleColor(AndroidColor.parseColor("#4434D399"))
            )
        )
        style.addLayer(
            CircleLayer(LAYER_CAR, SRC_CAR).withProperties(
                PropertyFactory.circleRadius(8.5f),
                PropertyFactory.circleColor(AndroidColor.parseColor("#10B981")),
                PropertyFactory.circleStrokeWidth(3f),
                PropertyFactory.circleStrokeColor(AndroidColor.WHITE)
            )
        )
    }
}

@Composable
private fun MapControlFab(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(Color(0xD80D1320))
            .border(1.dp, Color(0x44FFFFFF), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
    }
}

private fun launchExternalNav(ctx: Context, preferredNavApp: String, route: ActiveRoute?) {
    try {
        val isWaze = preferredNavApp == "WAZE"
        val pkg = if (isWaze) "com.waze" else "com.google.android.apps.maps"
        val intent = if (route != null) {
            if (isWaze) {
                Intent(Intent.ACTION_VIEW, Uri.parse("https://waze.com/ul?ll=${route.destLat},${route.destLon}&navigate=yes")).apply {
                    setPackage(pkg)
                }
            } else {
                Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=${route.destLat},${route.destLon}")).apply {
                    setPackage(pkg)
                }
            }
        } else {
            ctx.packageManager.getLaunchIntentForPackage(pkg)
                ?: ctx.packageManager.getLaunchIntentForPackage("com.google.android.apps.maps")
                ?: Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0"))
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(intent)
    } catch (_: Throwable) { }
}

@Composable
private fun DestinationSearchDialog(
    isArabic: Boolean,
    accent: Color,
    biasLat: Double,
    biasLon: Double,
    onDismiss: () -> Unit,
    onSelectPlace: (PlaceSearchResult) -> Unit
) {
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<PlaceSearchResult>>(emptyList()) }

    val triggerSearch: () -> Unit = {
        if (query.isNotBlank()) {
            searching = true
            scope.launch {
                results = NavigationEngine.searchPlaces(query, biasLat, biasLon)
                searching = false
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF111827),
        titleContentColor = CockpitColors.TextPrimary,
        textContentColor = CockpitColors.TextSecondary,
        title = { Text(if (isArabic) "البحث عن وجهة" else "Search Destination", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text(if (isArabic) "مثال: الحرم المكي، رد سي مول..." else "e.g., Red Sea Mall, Jeddah...") },
                        singleLine = true,
                        colors = cockpitTextFieldColors(accent),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { triggerSearch() }),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = triggerSearch,
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black)
                    ) {
                        Text(if (isArabic) "بحث" else "Go", fontWeight = FontWeight.Bold)
                    }
                }
                if (searching) {
                    Box(modifier = Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = accent, modifier = Modifier.size(28.dp))
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(results) { item ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0x1EFFFFFF))
                                    .clickable { onSelectPlace(item) }
                                    .padding(10.dp)
                            ) {
                                Text(item.name, color = CockpitColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (item.subtitle.isNotEmpty()) {
                                    Text(item.subtitle, color = CockpitColors.TextMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "إغلاق" else "Close", color = CockpitColors.TextSecondary)
            }
        }
    )
}
