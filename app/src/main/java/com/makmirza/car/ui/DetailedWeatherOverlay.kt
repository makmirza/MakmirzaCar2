package com.makmirza.car.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.makmirza.car.data.WeatherCity
import com.makmirza.car.data.WeatherCityStore
import com.makmirza.car.engines.AstroEventItem
import com.makmirza.car.engines.AstroOverview
import com.makmirza.car.engines.DailyForecastItem
import com.makmirza.car.engines.DetailedWeatherData
import com.makmirza.car.engines.DetailedWeatherEngine
import com.makmirza.car.engines.GeoCityResult
import com.makmirza.car.engines.HourlyForecastItem
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID
import kotlin.math.cos
import kotlin.math.roundToInt

@Composable
fun DetailedWeatherOverlay(
    currentCityName: String,
    activeLat: Double,
    activeLon: Double,
    currentAqi: Int,
    isArabic: Boolean,
    accent: Color,
    onDismiss: () -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val cityStore = remember { WeatherCityStore(ctx.applicationContext) }

    var savedCities by remember { mutableStateOf(cityStore.load()) }
    var selectedCityId by remember { mutableStateOf("GPS_CURRENT") }
    var activeTab by remember { mutableIntStateOf(0) }
    var data by remember { mutableStateOf<DetailedWeatherData?>(null) }
    var loading by remember { mutableStateOf(true) }
    var showCityManager by remember { mutableStateOf(false) }

    val selectedSaved = savedCities.firstOrNull { it.id == selectedCityId }
    val isGpsSelected = selectedSaved == null
    val targetLat = selectedSaved?.lat ?: activeLat
    val targetLon = selectedSaved?.lon ?: activeLon
    val displayName = when {
        selectedSaved == null -> currentCityName
        isArabic -> selectedSaved.nameAr.ifBlank { selectedSaved.nameEn }
        else -> selectedSaved.nameEn.ifBlank { selectedSaved.nameAr }
    }

    LaunchedEffect(selectedCityId, targetLat, targetLon, displayName) {
        loading = true
        data = DetailedWeatherEngine.fetch(displayName, targetLat, targetLon, forceRefresh = false)
        loading = false
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF004070E))
            .clickable(onClick = onDismiss)
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.94f)
                .glassCard(24.dp, 0.96f, accent.copy(alpha = 0.55f))
                .clickable(enabled = false) {}
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    val d = data
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.20f))
                            .border(1.5.dp, accent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = weatherCodeIcon(d?.weatherCode ?: 0, true),
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = displayName,
                                color = CockpitColors.TextPrimary,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (d != null) {
                                Text(
                                    text = "${d.tempC}°",
                                    color = accent,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    text = DetailedWeatherEngine.conditionLabel(d.weatherCode, isArabic),
                                    color = CockpitColors.Sky,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                        if (d != null) {
                            val aqiText = if (isGpsSelected && currentAqi >= 0) " • AQI $currentAqi" else ""
                            Text(
                                text = if (isArabic) {
                                    "المحسوسة ${d.feelsLikeC}° • الرطوبة ${d.humidityPct}% • الرياح ${d.windKmh} كم/س (${DetailedWeatherEngine.windCardinal(d.windDirDeg, true)}) • الضغط ${d.pressureHpa} hPa • الرؤية ${String.format(Locale.US, "%.0f", d.visibilityKm)} كم$aqiText"
                                } else {
                                    "Feels ${d.feelsLikeC}° • Humidity ${d.humidityPct}% • Wind ${d.windKmh} km/h (${DetailedWeatherEngine.windCardinal(d.windDirDeg, false)}) • ${d.pressureHpa} hPa • Vis ${String.format(Locale.US, "%.0f", d.visibilityKm)} km$aqiText"
                                },
                                color = CockpitColors.TextSecondary,
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color(0x26FFFFFF))
                            .clickable {
                                scope.launch {
                                    loading = true
                                    data = DetailedWeatherEngine.fetch(displayName, targetLat, targetLon, forceRefresh = true)
                                    loading = false
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = accent, modifier = Modifier.size(19.dp))
                    }
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color(0x26FFFFFF))
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = CockpitColors.TextPrimary, modifier = Modifier.size(20.dp))
                    }
                }
            }

            // Quick City Switcher Strip + Manage/Add Cities Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LazyRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item(key = "GPS_CURRENT") {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (isGpsSelected) accent else Color(0x1EFFFFFF))
                                .border(1.dp, if (isGpsSelected) accent else Color(0x30FFFFFF), RoundedCornerShape(50))
                                .clickable { selectedCityId = "GPS_CURRENT" }
                                .padding(horizontal = 11.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = if (isGpsSelected) Color.Black else accent,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = if (isArabic) "موقعي ($currentCityName)" else "GPS ($currentCityName)",
                                color = if (isGpsSelected) Color.Black else CockpitColors.TextPrimary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    items(savedCities, key = { it.id }) { city ->
                        val sel = city.id == selectedCityId
                        val lbl = if (isArabic) city.nameAr.ifBlank { city.nameEn } else city.nameEn.ifBlank { city.nameAr }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (sel) accent else Color(0x1EFFFFFF))
                                .border(1.dp, if (sel) accent else Color(0x30FFFFFF), RoundedCornerShape(50))
                                .clickable { selectedCityId = city.id }
                                .padding(horizontal = 11.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = lbl,
                                color = if (sel) Color.Black else CockpitColors.TextPrimary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(CockpitColors.Sky.copy(alpha = 0.20f))
                        .border(1.dp, CockpitColors.Sky.copy(alpha = 0.70f), RoundedCornerShape(50))
                        .clickable { showCityManager = true }
                        .padding(horizontal = 11.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, tint = CockpitColors.Sky, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (isArabic) "تعديل المدن" else "Edit Cities",
                        color = CockpitColors.Sky,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // 3 Main Tabs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WeatherTabPill(
                    icon = Icons.Rounded.Schedule,
                    label = if (isArabic) "التوقعات الساعية (24 ساعة)" else "Hourly Forecast (24h)",
                    selected = activeTab == 0,
                    accent = accent,
                    modifier = Modifier.weight(1f)
                ) { activeTab = 0 }

                WeatherTabPill(
                    icon = Icons.Rounded.DateRange,
                    label = if (isArabic) "توقعات الأسبوع (7 أيام)" else "7-Day Weekly Forecast",
                    selected = activeTab == 1,
                    accent = CockpitColors.Sky,
                    modifier = Modifier.weight(1f)
                ) { activeTab = 1 }

                WeatherTabPill(
                    icon = Icons.Rounded.AutoAwesome,
                    label = if (isArabic) "الأحداث الفلكية ومواقع الرصد" else "Astronomy & Viewing Spots",
                    selected = activeTab == 2,
                    accent = CockpitColors.Gold,
                    modifier = Modifier.weight(1f)
                ) { activeTab = 2 }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                val d = data
                when {
                    loading && d == null -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = accent)
                        }
                    }
                    d == null -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = if (isArabic) "تعذّر تحميل بيانات الطقس — تأكد من اتصال الإنترنت" else "Unable to load forecast — check internet connection",
                                color = CockpitColors.TextSecondary,
                                fontSize = 15.sp
                            )
                        }
                    }
                    activeTab == 0 -> HourlyForecastTab(d, isArabic, accent)
                    activeTab == 1 -> WeeklyForecastTab(d, isArabic, accent)
                    else -> AstronomyAndViewingTab(d.astro, isArabic, accent)
                }
            }

            Text(
                text = "Weather data by Open-Meteo.com (CC BY 4.0)",
                color = CockpitColors.TextMuted,
                fontSize = 9.5.sp,
                modifier = Modifier.align(Alignment.End)
            )
        }
    }

    if (showCityManager) {
        WeatherCitiesManagerDialog(
            cities = savedCities,
            isArabic = isArabic,
            accent = accent,
            onSaveCities = { updated ->
                savedCities = updated
                cityStore.save(updated)
                if (selectedCityId != "GPS_CURRENT" && updated.none { it.id == selectedCityId }) {
                    selectedCityId = "GPS_CURRENT"
                }
            },
            onResetDefaults = {
                val defs = cityStore.resetToDefaults()
                savedCities = defs
                selectedCityId = "GPS_CURRENT"
            },
            onDismiss = { showCityManager = false }
        )
    }
}

@Composable
private fun WeatherCitiesManagerDialog(
    cities: List<WeatherCity>,
    isArabic: Boolean,
    accent: Color,
    onSaveCities: (List<WeatherCity>) -> Unit,
    onResetDefaults: () -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var searchQuery by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    var searchResults by remember { mutableStateOf<List<GeoCityResult>>(emptyList()) }
    var editingCity by remember { mutableStateOf<WeatherCity?>(null) }
    var creatingManual by remember { mutableStateOf(false) }

    fun runSearch() {
        val q = searchQuery.trim()
        if (q.length < 2) return
        scope.launch {
            searching = true
            searchResults = DetailedWeatherEngine.searchCities(q, isArabic)
            searching = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xE804070E))
            .clickable(onClick = onDismiss)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.84f)
                .fillMaxHeight(0.88f)
                .glassCard(24.dp, 0.96f, CockpitColors.Sky.copy(alpha = 0.6f))
                .clickable(enabled = false) {}
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isArabic) "إدارة مدن الطقس (إضافة وتعديل وحذف)" else "Manage Weather Cities (Add, Edit & Reorder)",
                    color = accent,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = { creatingManual = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = CockpitColors.Emerald, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isArabic) "إدخال يدوي" else "Manual Add", color = CockpitColors.Emerald, fontSize = 12.sp)
                    }
                    OutlinedButton(onClick = onResetDefaults) {
                        Text(if (isArabic) "المدن الافتراضية" else "Reset Defaults", color = CockpitColors.TextSecondary, fontSize = 12.sp)
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0x26FFFFFF))
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, tint = CockpitColors.TextPrimary)
                    }
                }
            }

            // Search any city worldwide via Open-Meteo Geocoding
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = if (isArabic) "ابحث عن أي مدينة في العالم لإضافتها (مثال: أبها، بخارى، طرابزون)..." else "Search any city worldwide to add (e.g., Abha, Bukhara, Safranbolu)...",
                            fontSize = 12.5.sp
                        )
                    },
                    singleLine = true,
                    colors = cockpitTextFieldColors(accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { runSearch() }),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = { runSearch() },
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black)
                ) {
                    if (searching) {
                        CircularProgressIndicator(color = Color.Black, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    } else {
                        Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(if (isArabic) "بحث" else "Search", fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (searchResults.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(searchResults) { res ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(CockpitColors.Emerald.copy(alpha = 0.16f))
                                .border(1.dp, CockpitColors.Emerald.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                                .clickable {
                                    val newCity = WeatherCity(
                                        id = "city_${UUID.randomUUID().toString().take(8)}",
                                        nameAr = res.name,
                                        nameEn = res.name,
                                        lat = res.lat,
                                        lon = res.lon
                                    )
                                    onSaveCities(cities + newCity)
                                    searchResults = emptyList()
                                    searchQuery = ""
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = CockpitColors.Emerald, modifier = Modifier.size(16.dp))
                            Column {
                                Text(res.name, color = CockpitColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                if (res.subtitle.isNotBlank()) {
                                    Text(res.subtitle, color = CockpitColors.TextSecondary, fontSize = 10.5.sp)
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = Color(0x26FFFFFF))

            // Saved Cities List with Reorder, Edit & Delete
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                itemsIndexed(cities, key = { _, c -> c.id }) { idx, city ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0x1CFFFFFF))
                            .border(1.dp, Color(0x28FFFFFF), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${city.nameAr}  •  ${city.nameEn}",
                                color = CockpitColors.TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = String.format(Locale.US, "Lat %.4f, Lon %.4f", city.lat, city.lon),
                                color = CockpitColors.TextSecondary,
                                fontSize = 11.sp
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (idx > 0) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(Color(0x24FFFFFF))
                                        .clickable {
                                            val mut = cities.toMutableList()
                                            val tmp = mut[idx - 1]
                                            mut[idx - 1] = mut[idx]
                                            mut[idx] = tmp
                                            onSaveCities(mut)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Move Up", tint = CockpitColors.TextPrimary, modifier = Modifier.size(18.dp))
                                }
                            }
                            if (idx < cities.lastIndex) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(Color(0x24FFFFFF))
                                        .clickable {
                                            val mut = cities.toMutableList()
                                            val tmp = mut[idx + 1]
                                            mut[idx + 1] = mut[idx]
                                            mut[idx] = tmp
                                            onSaveCities(mut)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Move Down", tint = CockpitColors.TextPrimary, modifier = Modifier.size(18.dp))
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(accent.copy(alpha = 0.22f))
                                    .clickable { editingCity = city },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = accent, modifier = Modifier.size(16.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(CockpitColors.Crimson.copy(alpha = 0.22f))
                                    .clickable { onSaveCities(cities.filterNot { it.id == city.id }) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = CockpitColors.Crimson, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (editingCity != null || creatingManual) {
        val target = editingCity
        var nameAr by remember(target) { mutableStateOf(target?.nameAr ?: "") }
        var nameEn by remember(target) { mutableStateOf(target?.nameEn ?: "") }
        var latStr by remember(target) { mutableStateOf(target?.lat?.toString() ?: "") }
        var lonStr by remember(target) { mutableStateOf(target?.lon?.toString() ?: "") }

        AlertDialog(
            onDismissRequest = { editingCity = null; creatingManual = false },
            containerColor = Color(0xFF111827),
            titleContentColor = CockpitColors.TextPrimary,
            title = {
                Text(
                    text = if (target != null) {
                        if (isArabic) "تعديل المدينة" else "Edit City"
                    } else {
                        if (isArabic) "إضافة مدينة يدوياً" else "Add City Manually"
                    },
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = nameAr,
                        onValueChange = { nameAr = it },
                        label = { Text(if (isArabic) "الاسم بالعربية" else "Arabic Name") },
                        singleLine = true,
                        colors = cockpitTextFieldColors(accent),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = nameEn,
                        onValueChange = { nameEn = it },
                        label = { Text(if (isArabic) "الاسم بالإنجليزية" else "English Name") },
                        singleLine = true,
                        colors = cockpitTextFieldColors(accent),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = latStr,
                            onValueChange = { latStr = it },
                            label = { Text("Latitude") },
                            singleLine = true,
                            colors = cockpitTextFieldColors(accent),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = lonStr,
                            onValueChange = { lonStr = it },
                            label = { Text("Longitude") },
                            singleLine = true,
                            colors = cockpitTextFieldColors(accent),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val lat = latStr.trim().toDoubleOrNull()
                        val lon = lonStr.trim().toDoubleOrNull()
                        val ar = nameAr.trim().ifBlank { nameEn.trim() }
                        val en = nameEn.trim().ifBlank { nameAr.trim() }
                        if (ar.isNotBlank() && lat != null && lon != null) {
                            if (target != null) {
                                onSaveCities(cities.map {
                                    if (it.id == target.id) it.copy(nameAr = ar, nameEn = en, lat = lat, lon = lon) else it
                                })
                            } else {
                                onSaveCities(cities + WeatherCity("city_${UUID.randomUUID().toString().take(8)}", ar, en, lat, lon))
                            }
                            editingCity = null
                            creatingManual = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black)
                ) {
                    Text(if (isArabic) "حفظ" else "Save", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingCity = null; creatingManual = false }) {
                    Text(if (isArabic) "إلغاء" else "Cancel", color = CockpitColors.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun WeatherTabPill(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) accent.copy(alpha = 0.24f) else Color(0x1AFFFFFF))
            .border(1.2.dp, if (selected) accent else Color(0x28FFFFFF), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = null, tint = if (selected) accent else CockpitColors.TextSecondary, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(7.dp))
        Text(
            text = label,
            color = if (selected) CockpitColors.TextPrimary else CockpitColors.TextSecondary,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HourlyForecastTab(
    d: DetailedWeatherData,
    isArabic: Boolean,
    accent: Color
) {
    val minT = remember(d.hourly) { d.hourly.minOfOrNull { it.tempC } ?: 0 }
    val maxT = remember(d.hourly) { d.hourly.maxOfOrNull { it.tempC } ?: 40 }
    val span = (maxT - minT).coerceAtLeast(1)

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MetricMiniTile(Icons.Rounded.WbSunny, if (isArabic) "الأشعة UV" else "UV Index", String.format(Locale.US, "%.1f", d.uvIndex), CockpitColors.Gold, Modifier.weight(1f))
            MetricMiniTile(Icons.Rounded.WaterDrop, if (isArabic) "الرطوبة" else "Humidity", "${d.humidityPct}%", CockpitColors.Sky, Modifier.weight(1f))
            MetricMiniTile(Icons.Rounded.Air, if (isArabic) "الرياح" else "Wind", "${d.windKmh} km/h", CockpitColors.Emerald, Modifier.weight(1f))
            MetricMiniTile(Icons.Rounded.Cloud, if (isArabic) "الغيوم" else "Clouds", "${d.cloudPct}%", CockpitColors.TextSecondary, Modifier.weight(1f))
            MetricMiniTile(Icons.Rounded.Speed, if (isArabic) "الضغط" else "Pressure", "${d.pressureHpa} hPa", accent, Modifier.weight(1f))
            MetricMiniTile(Icons.Rounded.Visibility, if (isArabic) "الرؤية" else "Visibility", "${d.visibilityKm.roundToInt()} km", CockpitColors.Sky, Modifier.weight(1f))
        }

        LazyRow(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(d.hourly) { item ->
                HourlyGlassColumn(
                    item = item,
                    barFraction = ((item.tempC - minT).toFloat() / span.toFloat()).coerceIn(0.15f, 1f),
                    accent = accent
                )
            }
        }
    }
}

@Composable
private fun HourlyGlassColumn(
    item: HourlyForecastItem,
    barFraction: Float,
    accent: Color
) {
    Column(
        modifier = Modifier
            .width(86.dp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(18.dp))
            .background(if (item.isDay) Color(0x1EFFFFFF) else Color(0x28081224))
            .border(1.dp, if (item.rainProb >= 35) CockpitColors.Sky.copy(alpha = 0.6f) else Color(0x26FFFFFF), RoundedCornerShape(18.dp))
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(item.hourLabel, color = CockpitColors.TextSecondary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Icon(
            imageVector = weatherCodeIcon(item.weatherCode, item.isDay),
            contentDescription = null,
            tint = if (item.isDay) CockpitColors.Gold else CockpitColors.Sky,
            modifier = Modifier.size(28.dp)
        )
        Text("${item.tempC}°", color = CockpitColors.TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Black)

        Box(
            modifier = Modifier
                .width(8.dp)
                .weight(1f)
                .padding(vertical = 6.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0x24FFFFFF)),
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(barFraction)
                    .clip(RoundedCornerShape(50))
                    .background(Brush.verticalGradient(listOf(CockpitColors.Gold, accent, CockpitColors.Sky)))
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "💧 ${item.rainProb}%",
                color = if (item.rainProb >= 30) CockpitColors.Sky else CockpitColors.TextMuted,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold
            )
            Text("${item.windKmh} km/h", color = CockpitColors.TextSecondary, fontSize = 9.5.sp)
        }
    }
}

@Composable
private fun WeeklyForecastTab(
    d: DetailedWeatherData,
    isArabic: Boolean,
    accent: Color
) {
    val weekMin = remember(d.daily) { d.daily.minOfOrNull { it.minC } ?: 0 }
    val weekMax = remember(d.daily) { d.daily.maxOfOrNull { it.maxC } ?: 45 }
    val span = (weekMax - weekMin).coerceAtLeast(1)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        items(d.daily) { day ->
            WeeklyForecastRow(day, weekMin, span, isArabic, accent)
        }
    }
}

@Composable
private fun WeeklyForecastRow(
    day: DailyForecastItem,
    weekMin: Int,
    span: Int,
    isArabic: Boolean,
    accent: Color
) {
    val startFrac = ((day.minC - weekMin).toFloat() / span.toFloat()).coerceIn(0f, 0.85f)
    val widthFrac = ((day.maxC - day.minC).toFloat() / span.toFloat()).coerceIn(0.12f, 1f - startFrac)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0x1CFFFFFF))
            .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.width(108.dp)) {
            Text(if (isArabic) day.dayAr else day.dayEn, color = CockpitColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(day.dateLabel, color = CockpitColors.TextSecondary, fontSize = 11.sp)
        }

        Row(
            modifier = Modifier.width(132.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(weatherCodeIcon(day.weatherCode, true), contentDescription = null, tint = CockpitColors.Gold, modifier = Modifier.size(22.dp))
            Text(DetailedWeatherEngine.conditionLabel(day.weatherCode, isArabic), color = CockpitColors.TextSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }

        Text(
            text = "💧 ${day.rainProb}%",
            color = if (day.rainProb >= 25) CockpitColors.Sky else CockpitColors.TextMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(62.dp)
        )

        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("${day.minC}°", color = CockpitColors.Sky, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(34.dp), textAlign = TextAlign.End)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0x28FFFFFF))
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (startFrac > 0.01f) Spacer(Modifier.weight(startFrac))
                    Box(
                        modifier = Modifier
                            .weight(widthFrac)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .background(Brush.horizontalGradient(listOf(CockpitColors.Sky, accent, CockpitColors.Gold)))
                    )
                    val rem = (1f - startFrac - widthFrac).coerceAtLeast(0f)
                    if (rem > 0.01f) Spacer(Modifier.weight(rem))
                }
            }
            Text("${day.maxC}°", color = CockpitColors.Gold, fontSize = 14.sp, fontWeight = FontWeight.Black, modifier = Modifier.width(34.dp))
        }

        Text(
            text = "UV ${day.uvMax.roundToInt()} • ${day.windMaxKmh} km/h",
            color = CockpitColors.TextSecondary,
            fontSize = 11.sp,
            modifier = Modifier.width(114.dp),
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun AstronomyAndViewingTab(
    astro: AstroOverview,
    isArabic: Boolean,
    accent: Color
) {
    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier.weight(0.38f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0x24FFFFFF))
                    .border(1.dp, CockpitColors.Gold.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                MoonPhaseDiscCanvas(phaseFraction = astro.moonFraction, modifier = Modifier.size(64.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(if (isArabic) astro.moonPhaseAr else astro.moonPhaseEn, color = CockpitColors.Gold, fontSize = 15.5.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (isArabic) "الإضاءة: ${astro.moonIlluminationPct}% • عمر القمر: ${String.format(Locale.US, "%.1f", astro.moonAgeDays)} يوم"
                        else "Illumination: ${astro.moonIlluminationPct}% • Age: ${String.format(Locale.US, "%.1f", astro.moonAgeDays)}d",
                        color = CockpitColors.TextSecondary,
                        fontSize = 11.5.sp
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0x1EFFFFFF))
                    .border(1.dp, Color(0x28FFFFFF), RoundedCornerShape(18.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(if (isArabic) "دورة الشمس والساعة الذهبية" else "Sun Cycle & Golden Hours", color = accent, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(if (isArabic) "الشروق: ${astro.sunrise}" else "Sunrise: ${astro.sunrise}", color = CockpitColors.TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    Text(if (isArabic) "الغروب: ${astro.sunset}" else "Sunset: ${astro.sunset}", color = CockpitColors.TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                }
                Text(if (isArabic) "طول النهار: ${astro.dayLengthText}" else "Daylight: ${astro.dayLengthText}", color = CockpitColors.TextSecondary, fontSize = 11.5.sp)
                Text(
                    text = if (isArabic) "الساعة الذهبية صباحاً: ${astro.morningGolden}  |  مساءً: ${astro.eveningGolden}"
                    else "Golden Hour AM: ${astro.morningGolden}  |  PM: ${astro.eveningGolden}",
                    color = CockpitColors.Gold,
                    fontSize = 11.sp
                )
            }

            val scoreColor = when {
                astro.stargazingScore >= 75 -> CockpitColors.Emerald
                astro.stargazingScore >= 50 -> CockpitColors.Gold
                else -> CockpitColors.Crimson
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(scoreColor.copy(alpha = 0.14f))
                    .border(1.dp, scoreColor.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (isArabic) "جودة رصد النجوم الليلة" else "Tonight's Stargazing Index", color = CockpitColors.TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                    Text("${astro.stargazingScore}/100", color = scoreColor, fontSize = 20.sp, fontWeight = FontWeight.Black)
                }
                Text(if (isArabic) astro.stargazingVerdictAr else astro.stargazingVerdictEn, color = CockpitColors.TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    text = if (isArabic) "أفضل مناطق السماء المظلمة القريبة: وادي القمر بعسفان • مرتفعات الهدا والشفا • صحراء خليص • العلا"
                    else "Top Dark-Sky Spots: Wadi Moon (Asfan) • Al-Hada & Al-Shafa • Khulais Desert • AlUla",
                    color = CockpitColors.TextSecondary,
                    fontSize = 11.sp
                )
            }
        }

        Column(
            modifier = Modifier.weight(0.62f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (isArabic) "الأحداث الفلكية القادمة وأماكن ومواعيد رصدها" else "Upcoming Astronomical Events & Where to See Them",
                color = CockpitColors.Gold,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(astro.events) { ev ->
                    AstroEventCard(ev, isArabic)
                }
            }
        }
    }
}

@Composable
private fun AstroEventCard(
    ev: AstroEventItem,
    isArabic: Boolean
) {
    val borderCol = if (ev.isMajor) CockpitColors.Gold.copy(alpha = 0.72f) else Color(0x2EFFFFFF)
    val badgeBg = if (ev.isMajor) CockpitColors.Gold else CockpitColors.Sky

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (ev.isMajor) CockpitColors.Gold.copy(alpha = 0.10f) else Color(0x1CFFFFFF))
            .border(1.dp, borderCol, RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (isArabic) ev.titleAr else ev.titleEn,
                color = if (ev.isMajor) CockpitColors.Gold else CockpitColors.TextPrimary,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(badgeBg.copy(alpha = 0.24f))
                    .border(1.dp, badgeBg, RoundedCornerShape(50))
                    .padding(horizontal = 9.dp, vertical = 3.dp)
            ) {
                val countdown = when {
                    ev.daysAway == 0 -> if (isArabic) "اليوم" else "Today"
                    ev.daysAway == 1 -> if (isArabic) "غداً" else "Tomorrow"
                    else -> if (isArabic) "بعد ${ev.daysAway} يوم" else "In ${ev.daysAway}d"
                }
                Text(
                    text = "${if (isArabic) ev.dateAr else ev.dateEn} • $countdown",
                    color = badgeBg,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Rounded.Explore, contentDescription = null, tint = CockpitColors.Sky, modifier = Modifier.size(14.dp))
            Text(
                text = (if (isArabic) "الاتجاه في السماء: " else "Sky Direction: ") + (if (isArabic) ev.skyDirectionAr else ev.skyDirectionEn),
                color = CockpitColors.TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = CockpitColors.Emerald, modifier = Modifier.size(14.dp))
            Text(
                text = (if (isArabic) "أفضل أماكن المشاهدة: " else "Where to See: ") + (if (isArabic) ev.whereToSeeAr else ev.whereToSeeEn),
                color = CockpitColors.Emerald,
                fontSize = 11.8.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Text(if (isArabic) ev.tipAr else ev.tipEn, color = CockpitColors.TextSecondary, fontSize = 11.2.sp)
    }
}

@Composable
private fun MoonPhaseDiscCanvas(
    phaseFraction: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val r = size.minDimension / 2f
        val c = Offset(size.width / 2f, size.height / 2f)

        drawCircle(color = Color(0xFF131B2E), radius = r, center = c)

        val litColor = Color(0xFFF6E7B2)
        val waxing = phaseFraction <= 0.5f
        val k = cos(2.0 * Math.PI * phaseFraction).toFloat()

        val path = Path()
        if (waxing) {
            path.arcTo(Rect(c.x - r, c.y - r, c.x + r, c.y + r), -90f, 180f, false)
            val rx = kotlin.math.abs(k) * r
            if (rx > 0.5f) {
                path.arcTo(Rect(c.x - rx, c.y - r, c.x + rx, c.y + r), 90f, if (k >= 0f) -180f else 180f, false)
            }
        } else {
            path.arcTo(Rect(c.x - r, c.y - r, c.x + r, c.y + r), 90f, 180f, false)
            val rx = kotlin.math.abs(k) * r
            if (rx > 0.5f) {
                path.arcTo(Rect(c.x - rx, c.y - r, c.x + rx, c.y + r), -90f, if (k >= 0f) 180f else -180f, false)
            }
        }
        path.close()
        drawPath(path = path, color = litColor)
    }
}

@Composable
private fun MetricMiniTile(
    icon: ImageVector,
    title: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0x1CFFFFFF))
            .border(1.dp, tint.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Column {
            Text(title, color = CockpitColors.TextSecondary, fontSize = 10.sp, maxLines = 1)
            Text(value, color = CockpitColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

private fun weatherCodeIcon(code: Int, isDay: Boolean): ImageVector = when (code) {
    0, 1 -> if (isDay) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay
    2, 3, 45, 48 -> Icons.Rounded.Cloud
    51, 53, 55, 61, 63, 65, 80, 81, 82 -> Icons.Rounded.Grain
    71, 73, 75 -> Icons.Rounded.AcUnit
    95, 96, 99 -> Icons.Rounded.Bolt
    else -> if (isDay) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay
}
