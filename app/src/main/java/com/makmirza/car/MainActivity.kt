package com.makmirza.car
import com.makmirza.car.ui.OtaUpdateAvailableDialog
import com.makmirza.car.engines.OtaReleaseInfo
import com.makmirza.car.engines.OtaCheckResult
import com.makmirza.car.engines.GithubOtaEngine
import androidx.compose.runtime.DisposableEffect
import com.makmirza.car.engines.PrayerAudioEngine
import android.provider.DocumentsContract
import android.os.Build
import com.makmirza.car.ui.DetailedWeatherOverlay
import com.makmirza.car.ui.ZikrCheckInDialog
import com.makmirza.car.ui.TasbeehCockpitCard
import com.makmirza.car.services.LiveNavTurnState
import com.makmirza.car.data.TasbeehState
import com.makmirza.car.services.LiveNavNotificationBridge
import com.makmirza.car.ui.LiveNavTurnHud
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.ui.layout.onSizeChanged
import com.makmirza.car.services.SteeringWheelTasbeehController
import com.makmirza.car.ui.LayoutEditorFloatingBanner
import com.makmirza.car.ui.NavAppHubCard
import com.makmirza.car.ui.ProportionalHorizontalSplitHandle
import com.makmirza.car.ui.ProportionalVerticalSplitHandle
import com.makmirza.car.ui.TasbeehCockpitOverlay
import com.makmirza.car.ui.TasbeehDrivingMiniBar
import androidx.compose.ui.graphics.Brush
import androidx.compose.material.icons.rounded.Build

import android.Manifest
import android.content.pm.PackageManager
import android.view.KeyEvent
import androidx.core.content.ContextCompat
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.location.Location
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WatchLater
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import com.makmirza.car.ai.AiCopilotController
import com.makmirza.car.ai.AiSecretStore
import com.makmirza.car.ai.CockpitActions
import com.makmirza.car.ai.CockpitLiveSnapshot
import com.makmirza.car.data.CockpitPrefs
import com.makmirza.car.data.TripHistoryStore
import com.makmirza.car.data.TripRecord
import com.makmirza.car.data.UserPrefsRepository
import com.makmirza.car.engines.CityLocator
import com.makmirza.car.engines.PodDisplayInfo
import com.makmirza.car.engines.PodResolver
import com.makmirza.car.engines.PrayerCalculator
import com.makmirza.car.engines.PrayerSnapshot
import com.makmirza.car.engines.PrayerVoiceAlerts
import com.makmirza.car.engines.WeatherEngine
import com.makmirza.car.engines.WeatherSnapshot
import com.makmirza.car.services.CarMediaController
import com.makmirza.car.services.DrivingDuaPlayer
import com.makmirza.car.services.MediaUiState
import com.makmirza.car.services.TelemetrySnapshot
import com.makmirza.car.services.VehicleTelemetry
import com.makmirza.car.ui.AiCopilotHud
import com.makmirza.car.ui.AppDrawerOverlay
import com.makmirza.car.ui.CarWidgetController
import com.makmirza.car.ui.CockpitColors
import com.makmirza.car.ui.DateHeaderFormatter
import com.makmirza.car.ui.DefaultHomePromptDialog
import com.makmirza.car.ui.LiveMapCard
import com.makmirza.car.ui.LuxurySpeedometer
import com.makmirza.car.ui.MiniTiltGauge
import com.makmirza.car.ui.SpeedLimitSignBadge
import com.makmirza.car.ui.MakmirzaTheme
import com.makmirza.car.ui.NativeWidgetsBoardPage
import com.makmirza.car.ui.NotificationPermissionPromptDialog
import com.makmirza.car.ui.LongDriveRestBanner
import com.makmirza.car.ui.MaintenanceExpiryAlertDialog
import com.makmirza.car.ui.MapQuickShortcutsBar
import com.makmirza.car.ui.OilMaintenanceSetupDialog
import com.makmirza.car.ui.QuickPlaceSetupDialog
import com.makmirza.car.ui.SmartParkingQrDialog
import com.makmirza.car.ui.SpeedLimitPresetDialog
import com.makmirza.car.ui.TripHistoryDialog
import com.makmirza.car.ui.VehicleMaintenanceHubDialog
import com.makmirza.car.ui.OilMaintenanceStrip
import com.makmirza.car.ui.OilStartupReminderDialog
import com.makmirza.car.ui.OnboardingWizardOverlay
import com.makmirza.car.ui.QiblaCompassOverlay
import com.makmirza.car.ui.ScreensaverOverlay
import com.makmirza.car.ui.SettingsOverlay
import com.makmirza.car.ui.SplashAnimationOverlay
import com.makmirza.car.ui.SystemPermissionCheck
import com.makmirza.car.ui.WeatherCard3D
import com.makmirza.car.ui.dynamicSkyBrush
import com.makmirza.car.ui.glassCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {

    private lateinit var telemetry: VehicleTelemetry
    private lateinit var mediaController: CarMediaController
    private lateinit var widgetController: CarWidgetController
    private lateinit var duaPlayer: DrivingDuaPlayer
    private lateinit var prayerVoiceAlerts: PrayerVoiceAlerts
    private lateinit var prefsRepo: UserPrefsRepository
    private lateinit var aiSecretStore: AiSecretStore
    private lateinit var tasbeehController: SteeringWheelTasbeehController
    private var voiceTriggerCallback: (() -> Unit)? = null
    private var appStoppingCallback: (() -> Unit)? = null

    private val micPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) voiceTriggerCallback?.invoke()
    }

    private val permLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        telemetry.start()
    }

    private val carPhotoPicker = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            lifecycleScope.launch {
                val savedPath = withContext(Dispatchers.IO) { copyPhotoToInternal(uri) }
                if (savedPath != null) prefsRepo.setCarPhotoPath(savedPath)
            }
        }
    }

    private val backupExportLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            lifecycleScope.launch {
                val ok = withContext(Dispatchers.IO) {
                    try {
                        val json = prefsRepo.exportJson()
                        contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                        true
                    } catch (_: Throwable) { false }
                }
                Toast.makeText(
                    this@MainActivity,
                    if (ok) "Backup exported successfully" else "Backup export failed",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private val backupImportLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            lifecycleScope.launch {
                val ok = withContext(Dispatchers.IO) {
                    try {
                        val text = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: return@withContext false
                        prefsRepo.importJson(text)
                    } catch (_: Throwable) { false }
                }
                Toast.makeText(
                    this@MainActivity,
                    if (ok) "Backup restored successfully" else "Invalid backup file",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private val widgetConfigLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { }

    private val widgetBindLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { res ->
        widgetController.onBindResult(res.resultCode) { cfgIntent ->
            widgetConfigLauncher.launch(cfgIntent)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableImmersiveMode()

        telemetry = VehicleTelemetry(applicationContext)
        mediaController = CarMediaController(applicationContext)
        widgetController = CarWidgetController(applicationContext).apply { start() }
        duaPlayer = DrivingDuaPlayer(applicationContext)
        prayerVoiceAlerts = PrayerVoiceAlerts(applicationContext)
        prefsRepo = UserPrefsRepository(applicationContext)
        aiSecretStore = AiSecretStore(applicationContext)
        tasbeehController = SteeringWheelTasbeehController(applicationContext)

        permLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )

        setContent {
            MakmirzaCockpitRoot(
                prefsRepo = prefsRepo,
                aiSecretStore = aiSecretStore,
                tasbeehController = tasbeehController,
                onRegisterVoiceTrigger = { cb -> voiceTriggerCallback = cb },
                onRegisterAppStopping = { cb -> appStoppingCallback = cb },
                onRequestMicThenStart = { cb ->
                    voiceTriggerCallback = cb
                    if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                        cb()
                    } else {
                        micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                telemetry = telemetry,
                mediaController = mediaController,
                widgetController = widgetController,
                duaPlayer = duaPlayer,
                prayerVoiceAlerts = prayerVoiceAlerts,
                onPickCarPhoto = { carPhotoPicker.launch("image/*") },
                onExportBackup = { backupExportLauncher.launch("makmirzaCar_backup.json") },
                onImportBackup = { backupImportLauncher.launch(arrayOf("application/json", "text/*")) },
                onRequestAddWidget = { slot, provider ->
                    widgetController.requestAddProvider(
                        pageSlot = slot,
                        provider = provider,
                        launchBindIntent = { widgetBindLauncher.launch(it) },
                        launchConfigIntent = { widgetConfigLauncher.launch(it) }
                    )
                }
            )
        }
    }

    private fun copyPhotoToInternal(uri: Uri): String? {
        return try {
            val dest = File(filesDir, "car_photo.jpg")
            contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            }
            dest.absolutePath
        } catch (_: Throwable) { null }
    }

    override fun onResume() {
        super.onResume()
        enableImmersiveMode()
        telemetry.start()
        mediaController.refresh()
    }

    override fun onStop() {
        appStoppingCallback?.invoke()
        super.onStop()
    }

    override fun onPause() {
        super.onPause()
        telemetry.stop()
    }

    override fun onDestroy() {
        duaPlayer.stop()
        prayerVoiceAlerts.shutdown()
        widgetController.stop()
        if (::tasbeehController.isInitialized) tasbeehController.release()
        super.onDestroy()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (::tasbeehController.isInitialized && tasbeehController.handleActivityKeyEvent(event)) {
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_VOICE_ASSIST || keyCode == KeyEvent.KEYCODE_ASSIST) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                voiceTriggerCallback?.invoke()
            } else {
                micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) enableImmersiveMode()
    }

    private fun enableImmersiveMode() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }
}

@Composable
fun MakmirzaCockpitRoot(
    prefsRepo: UserPrefsRepository,
    aiSecretStore: AiSecretStore,
    tasbeehController: SteeringWheelTasbeehController,
    onRegisterVoiceTrigger: (() -> Unit) -> Unit,
    onRegisterAppStopping: (() -> Unit) -> Unit,
    onRequestMicThenStart: (() -> Unit) -> Unit,
    telemetry: VehicleTelemetry,
    mediaController: CarMediaController,
    widgetController: CarWidgetController,
    duaPlayer: DrivingDuaPlayer,
    prayerVoiceAlerts: PrayerVoiceAlerts,
    onPickCarPhoto: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onRequestAddWidget: (Int, AppWidgetProviderInfo) -> Unit
) {
    val ctx = LocalContext.current
    val prefs by prefsRepo.state.collectAsState(initial = CockpitPrefs())
    val latestPrefs by rememberUpdatedState(prefs)
    val tele by telemetry.state.collectAsState()
    val latestTele by rememberUpdatedState(tele)
    val media by mediaController.state.collectAsState()
    val page2WidgetIds by widgetController.page2Ids.collectAsState()
    val page3WidgetIds by widgetController.page3Ids.collectAsState()
    val duaPlaying by duaPlayer.playing.collectAsState()

    val scope = rememberCoroutineScope()
    val totalPages = if (prefs.extraThirdPage) 3 else 2
    val pagerState = rememberPagerState(pageCount = { totalPages })

    LaunchedEffect(totalPages) {
        if (pagerState.currentPage >= totalPages) pagerState.scrollToPage(totalPages - 1)
    }

    var splashDone by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var settingsInitialTab by remember { mutableIntStateOf(0) }
    var voiceNavRequest by remember { mutableStateOf<Pair<Long, String>?>(null) }
    var forceOnboarding by remember { mutableStateOf(false) }
    var showAppDrawer by remember { mutableStateOf(false) }
    var showQiblaDialog by remember { mutableStateOf(false) }
    var mapExpanded by remember { mutableStateOf(false) }
    var screensaverActive by remember { mutableStateOf(false) }
    var showOilDialog by remember { mutableStateOf(false) }
    var showSpeedPresets by remember { mutableStateOf(false) }
    var showParkingQr by remember { mutableStateOf(false) }
    var showTripHistory by remember { mutableStateOf(false) }
    var showTasbeehOverlay by remember { mutableStateOf(false) }
    var showDetailedWeather by remember { mutableStateOf(false) }
    var editLayoutMode by remember { mutableStateOf(false) }
    val tasbeehState by tasbeehController.state.collectAsState()
    val tasbeehModeActive by tasbeehController.modeActive.collectAsState()
    val tasbeehLearning by tasbeehController.learningButton.collectAsState()
    var showZikrCheckIn by remember { mutableStateOf(false) }
    var activeZikrIsEvening by remember { mutableStateOf(false) }
    var morningHandledThisSession by remember { mutableStateOf(false) }
    var eveningHandledThisSession by remember { mutableStateOf(false) }
    var morningSnoozeUntilMs by remember { mutableStateOf(0L) }
    var eveningSnoozeUntilMs by remember { mutableStateOf(0L) }
    val tasbeehMilestone by tasbeehController.milestoneBanner.collectAsState()
    val liveNavTurn by LiveNavNotificationBridge.state.collectAsState()
    var navHudDismissedAt by remember { mutableLongStateOf(0L) }
    var showMorningZikrPrompt by remember { mutableStateOf(false) }
    var morningZikrPromptChecked by remember { mutableStateOf(false) }
    var morningZikrSnoozeToken by remember { mutableIntStateOf(0) }
    var editingQuickPlace by remember { mutableStateOf<String?>(null) }
    var manualDimOverride by remember { mutableStateOf<Boolean?>(null) }
    var showRestBanner by remember { mutableStateOf(false) }
    var aiHudOpen by remember { mutableStateOf(false) }
    var restDrivenMinutes by remember { mutableIntStateOf(0) }
    val tripStore = remember { TripHistoryStore(ctx.applicationContext) }
    val prayerAudio = remember { PrayerAudioEngine(ctx.applicationContext) }
    var availableOtaRelease by remember { mutableStateOf<OtaReleaseInfo?>(null) }

    LaunchedEffect(prefs.onboardingDone) {
        if (!prefs.onboardingDone) return@LaunchedEffect
        delay(8_000L)
        val res = GithubOtaEngine.checkForUpdate(ctx, manual = false)
        if (res is OtaCheckResult.UpdateAvailable) {
            availableOtaRelease = res.release
        }
    }
    val firedPrayerAlertKeys = remember { mutableSetOf<String>() }
    DisposableEffect(Unit) {
        onDispose { prayerAudio.release() }
    }
    var tripList by remember { mutableStateOf(tripStore.loadAll()) }
    var showOilReminder by remember { mutableStateOf(false) }
    var oilReminderShownOnce by remember { mutableStateOf(false) }
    var lastSyncedTripKm by remember { mutableFloatStateOf(0f) }

    var permPromptStage by remember { mutableIntStateOf(0) }
    var lastCityCheckAt by remember { mutableLongStateOf(0L) }
    var lastCityCheckLat by remember { mutableDoubleStateOf(Double.NaN) }
    var lastCityCheckLon by remember { mutableDoubleStateOf(Double.NaN) }

    var nowTick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var lastTouchAt by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var weather by remember { mutableStateOf(WeatherSnapshot()) }

    val activeLat = if (prefs.useGpsLocation && tele.hasGpsFix && !tele.lat.isNaN()) tele.lat else prefs.manualLat
    val activeLon = if (prefs.useGpsLocation && tele.hasGpsFix && !tele.lon.isNaN()) tele.lon else prefs.manualLon
    val displayCity = prefs.manualCityName

    LaunchedEffect(prefs.speedLimitKmh) {
        telemetry.setSpeedLimit(prefs.speedLimitKmh)
    }

    LaunchedEffect(prefs.preferredMediaPkg) {
        mediaController.setPreferredPackage(prefs.preferredMediaPkg)
    }

    LaunchedEffect(splashDone, prefs.onboardingDone) {
        if (splashDone && prefs.onboardingDone && permPromptStage == 0) {
            delay(500L)
            permPromptStage = when {
                !SystemPermissionCheck.isDefaultHomeLauncher(ctx) -> 1
                !SystemPermissionCheck.isNotificationAccessEnabled(ctx) -> 2
                else -> 3
            }
        }
    }

    LaunchedEffect(prefs.useGpsLocation, prefs.isArabic) {
        while (true) {
            if (latestPrefs.useGpsLocation && latestTele.hasGpsFix && !latestTele.lat.isNaN() && !latestTele.lon.isNaN()) {
                val resolved = CityLocator.resolveCityName(ctx, latestTele.lat, latestTele.lon, latestPrefs.isArabic)
                lastCityCheckAt = System.currentTimeMillis()
                lastCityCheckLat = latestTele.lat
                lastCityCheckLon = latestTele.lon
                if (!resolved.isNullOrBlank() && resolved != latestPrefs.manualCityName) {
                    prefsRepo.setManualCity(resolved, latestTele.lat, latestTele.lon)
                }
            }
            delay(30 * 60_000L)
        }
    }

    LaunchedEffect(tele.hasGpsFix, tele.lat, tele.lon, prefs.useGpsLocation, prefs.isArabic) {
        if (!prefs.useGpsLocation || !tele.hasGpsFix || tele.lat.isNaN() || tele.lon.isNaN()) return@LaunchedEffect
        val now = System.currentTimeMillis()
        val movedFar = if (lastCityCheckLat.isNaN() || lastCityCheckLon.isNaN()) {
            true
        } else {
            val res = FloatArray(1)
            Location.distanceBetween(lastCityCheckLat, lastCityCheckLon, tele.lat, tele.lon, res)
            res[0] >= 5000f
        }
        if (movedFar || (now - lastCityCheckAt >= 30 * 60_000L)) {
            lastCityCheckAt = now
            lastCityCheckLat = tele.lat
            lastCityCheckLon = tele.lon
            val resolved = CityLocator.resolveCityName(ctx, tele.lat, tele.lon, prefs.isArabic)
            if (!resolved.isNullOrBlank() && resolved != prefs.manualCityName) {
                prefsRepo.setManualCity(resolved, tele.lat, tele.lon)
            }
        }
    }

    LaunchedEffect(Unit) {
        delay(5_000L)
        if (latestPrefs.autoResumeYtMusic && !mediaController.state.value.isPlaying) {
            mediaController.togglePlayPause()
        }
    }

    LaunchedEffect(Unit) {
        delay(30_000L)
        if (latestPrefs.startupDuaEnabled && duaPlayer.hasRukub()) {
            duaPlayer.playRukub(latestPrefs.isArabic, showMissingToast = false)
        }
    }

    LaunchedEffect(splashDone, prefs.oilConfigured, prefs.oilRemainingKm, prefs.onboardingDone, permPromptStage) {
        if (splashDone && prefs.onboardingDone && permPromptStage == 3 && !oilReminderShownOnce && prefs.upcomingAlerts(System.currentTimeMillis()).isNotEmpty()) {
            oilReminderShownOnce = true
            showOilReminder = true
        }
    }

    LaunchedEffect(tele.tripKm) {
        val delta = tele.tripKm - lastSyncedTripKm
        if (delta >= 0.2f) {
            lastSyncedTripKm = tele.tripKm
            prefsRepo.addOdometerDelta(delta.toDouble())
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            val now = System.currentTimeMillis()
            nowTick = now
            mediaController.refresh()
            if (!screensaverActive && !showSettings && !forceOnboarding && !showAppDrawer && !showQiblaDialog && !showOilDialog && !showSpeedPresets && !showParkingQr && !showTripHistory && !showTasbeehOverlay && !showDetailedWeather && !showZikrCheckIn && !editLayoutMode && editingQuickPlace == null && !aiHudOpen && latestPrefs.idleTimeoutMinutes > 0) {
                if (now - lastTouchAt >= latestPrefs.idleTimeoutMinutes * 60_000L) {
                    screensaverActive = true
                }
            }
            delay(1000L)
        }
    }

    LaunchedEffect(Math.round(activeLat * 100.0), Math.round(activeLon * 100.0), displayCity) {
        while (true) {
            WeatherEngine.fetch(activeLat, activeLon)?.let { weather = it }
            delay(30 * 60_000L)
        }
    }

    val prayer = remember(nowTick, activeLat, activeLon, prefs.prayerMethod, prefs.prayerAsrHanafi, prefs.prayerOffsets) {
        PrayerCalculator.compute(activeLat, activeLon, prefs.prayerMethod, prefs.prayerAsrHanafi, prefs.prayerOffsets)
    }

    // Replaced by lightweight PrayerAudioEngine scheduler


    val calNow = remember(nowTick) { Calendar.getInstance() }
    val nowMin = calNow.get(Calendar.HOUR_OF_DAY) * 60 + calNow.get(Calendar.MINUTE)
    val solarHour = when {
        nowMin in prayer.fajrMin until prayer.sunriseMin -> 5
        nowMin in prayer.sunriseMin until (prayer.maghribMin - 30) -> 12
        nowMin in (prayer.maghribMin - 30) until prayer.ishaMin -> 18
        else -> 22
    }

    val isNightSolar = nowMin >= prayer.maghribMin || nowMin < prayer.fajrMin
    val dimmerActive = manualDimOverride ?: (prefs.nightDimAuto && isNightSolar)

    

    val launchCoordRoute: (Double, Double, String) -> Unit = { lat, lon, label ->
        if (lat != 0.0 || lon != 0.0) {
            try {
                val isWaze = latestPrefs.preferredNavApp == "WAZE"
                val uri = if (isWaze) {
                    Uri.parse(String.format(java.util.Locale.US, "https://waze.com/ul?ll=%.6f,%.6f&navigate=yes", lat, lon))
                } else {
                    Uri.parse(String.format(java.util.Locale.US, "google.navigation:q=%.6f,%.6f", lat, lon))
                }
                val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                    setPackage(if (isWaze) "com.waze" else "com.google.android.apps.maps")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                ctx.startActivity(intent)
            } catch (_: Throwable) {
                if (label.isNotBlank()) voiceNavRequest = System.currentTimeMillis() to label
            }
        } else if (label.isNotBlank()) {
            voiceNavRequest = System.currentTimeMillis() to label
        }
    }

    val layoutDir = if (prefs.isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    val accent = Color(prefs.accentHex)

    val latestWeather by rememberUpdatedState(weather)
    val latestPrayer by rememberUpdatedState(prayer)
    val latestActiveLat by rememberUpdatedState(activeLat)
    val latestActiveLon by rememberUpdatedState(activeLon)
    val latestCity by rememberUpdatedState(displayCity)

    // Lightweight 20-second Prayer Scheduler (-10m Pre-Azan, Azan MP3/Voice, +15m Iqamah)
    val latestPrefsForAudio by rememberUpdatedState(prefs)
    val latestPrayerForAudio by rememberUpdatedState(prayer)
    LaunchedEffect(Unit) {
        while (true) {
            val prf = latestPrefsForAudio
            val p = latestPrayerForAudio
            if (prf.prayerVoiceAlerts) {
                val cal = Calendar.getInstance()
                val dayKey = "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}"
                val nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
                for (i in 0..4) {
                    val pMin = p.times.getOrNull(i)?.let { PrayerAudioEngine.parsePrayerTimeMinutes(it, i) } ?: continue
                    val nameAr = PrayerCalculator.namesAr.getOrElse(i) { "الصلاة" }
                    val nameEn = PrayerCalculator.namesEn.getOrElse(i) { "Prayer" }

                    if (prf.preAzan10MinAlert && nowMin == pMin - 10) {
                        if (firedPrayerAlertKeys.add("${dayKey}_${i}_PRE10")) {
                            prayerAudio.playPreAzan10Min(nameAr, nameEn, prf)
                        }
                    }
                    if (nowMin == pMin) {
                        if (firedPrayerAlertKeys.add("${dayKey}_${i}_AZAN")) {
                            prayerAudio.playAzan(nameAr, nameEn, prf)
                        }
                    }
                    if (prf.iqamahAlertEnabled && nowMin == pMin + 15) {
                        if (firedPrayerAlertKeys.add("${dayKey}_${i}_IQAMAH")) {
                            prayerAudio.playIqamah(prf)
                        }
                    }
                }
            }
            delay(20_000L)
        }
    }

    // Optional Spoken Overspeed Warning (only fires when enabled & exceeding limit by 2 km/h)
    LaunchedEffect(telemetry) {
     telemetry.state.collect { snap ->
         val prf = latestPrefsForAudio
         if (prf.overspeedVoiceAlert && snap.speedKmh >= (prf.speedLimitKmh + 2).toFloat()) {
             prayerAudio.playOverspeedWarning(prf.speedLimitKmh, prf.useMph, prf)
         }
     }
 }


    val asrMinForZikr = remember(prayer.times) {
        parsePrayerTimeMinutes(prayer.times.getOrElse(2) { "15:30" }, 15 * 60 + 30, forcePmIfUnder12 = true)
    }

    LaunchedEffect(splashDone, prefs.onboardingDone, permPromptStage, nowTick, asrMinForZikr) {
        if (!splashDone || !prefs.onboardingDone || permPromptStage < 3) return@LaunchedEffect
        if (showZikrCheckIn || showTasbeehOverlay || showDetailedWeather || showSettings || showOilDialog || showOilReminder) return@LaunchedEffect
        val calNow = java.util.Calendar.getInstance()
        val curMin = calNow.get(java.util.Calendar.HOUR_OF_DAY) * 60 + calNow.get(java.util.Calendar.MINUTE)
        val nowMs = System.currentTimeMillis()
        if (curMin >= asrMinForZikr) {
            if (tasbeehController.shouldShowEveningZikrPrompt()) {
                val snoozeDue = eveningSnoozeUntilMs > 0L && nowMs >= eveningSnoozeUntilMs
                if (!eveningHandledThisSession || snoozeDue) {
                    if (!eveningHandledThisSession) delay(1200L)
                    eveningHandledThisSession = true
                    eveningSnoozeUntilMs = 0L
                    activeZikrIsEvening = true
                    showZikrCheckIn = true
                }
            }
        } else {
            if (tasbeehController.shouldShowMorningZikrPrompt()) {
                val snoozeDue = morningSnoozeUntilMs > 0L && nowMs >= morningSnoozeUntilMs
                if (!morningHandledThisSession || snoozeDue) {
                    if (!morningHandledThisSession) delay(1200L)
                    morningHandledThisSession = true
                    morningSnoozeUntilMs = 0L
                    activeZikrIsEvening = false
                    showZikrCheckIn = true
                }
            }
        }
    }

    

    LaunchedEffect(morningZikrSnoozeToken) {
        if (morningZikrSnoozeToken > 0) {
            delay(20 * 60_000L)
            if (tasbeehController.shouldShowMorningZikrPrompt()) {
                showMorningZikrPrompt = true
            }
        }
    }

    LaunchedEffect(prefs.tasbeehKeyCode, prefs.tasbeehSoundEnabled) {
        tasbeehController.assignedKeyCode = prefs.tasbeehKeyCode
        tasbeehController.soundEnabled = prefs.tasbeehSoundEnabled
    }
    LaunchedEffect(tasbeehController) {
        tasbeehController.onButtonLearned = { code, label ->
            scope.launch {
                prefsRepo.setTasbeehKey(code, label)
                Toast.makeText(
                    ctx,
                    if (latestPrefs.isArabic) "تم تعيين زر المقود للتسبيح: $label" else "Steering button assigned: $label",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val onResetTrip: () -> Unit = {
        lastSyncedTripKm = 0f
        telemetry.resetTrip()
        Toast.makeText(
            ctx,
            if (prefs.isArabic) "تم تصفير عداد الرحلة (0.0 كم)" else "Trip Odometer Reset (0.0 km)",
            Toast.LENGTH_SHORT
        ).show()
    }

    val aiActions = remember {
        object : CockpitActions {
            override fun getSnapshot() = CockpitLiveSnapshot(
                prefs = latestPrefs,
                telemetry = latestTele,
                weather = latestWeather,
                prayer = latestPrayer,
                activeLat = latestActiveLat,
                activeLon = latestActiveLon,
                cityName = latestCity
            )
            override fun navigateInApp(destination: String) {
                scope.launch { pagerState.animateScrollToPage(0) }
                voiceNavRequest = System.currentTimeMillis() to destination
            }
            override fun launchExternalNav(destination: String, app: String) {
                try {
                    val enc = Uri.encode(destination)
                    val isWaze = app == "WAZE"
                    val uri = if (isWaze) Uri.parse("https://waze.com/ul?q=$enc&navigate=yes") else Uri.parse("google.navigation:q=$enc")
                    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                        setPackage(if (isWaze) "com.waze" else "com.google.android.apps.maps")
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    ctx.startActivity(intent)
                } catch (_: Throwable) { }
            }
            override fun setMapExpanded(expanded: Boolean) {
                scope.launch { pagerState.animateScrollToPage(0) }
                mapExpanded = expanded
            }
            override fun mediaAction(action: String) {
                when (action) {
                    "PLAY_PAUSE" -> mediaController.togglePlayPause()
                    "NEXT" -> mediaController.skipNext()
                    "PREVIOUS" -> mediaController.skipPrevious()
                    "OPEN_MUSIC" -> mediaController.openDefaultPlayer()
                    "OPEN_YOUTUBE" -> launchYouTube(ctx)
                    "OPEN_QURAN_TV" -> launchSaudiQuranChannel(ctx)
                }
            }
            override fun duaAction(type: String) {
                when (type) {
                    "RUKUB" -> duaPlayer.playRukub(latestPrefs.isArabic, showMissingToast = true)
                    "STOP" -> duaPlayer.stop()
                    else -> duaPlayer.toggleSafar(latestPrefs.isArabic)
                }
            }
            override fun openQibla() { showQiblaDialog = true }
            override fun setSpeedLimit(kmh: Int) { scope.launch { prefsRepo.setSpeedLimit(kmh) } }
            override fun setThemeAccent(hex: Long, glassAlpha: Float?) {
                scope.launch {
                    prefsRepo.setAccentHex(hex)
                    if (glassAlpha != null) prefsRepo.setGlassAlpha(glassAlpha)
                }
            }
            override fun setLanguage(isArabic: Boolean) { scope.launch { prefsRepo.setArabic(isArabic) } }
            override fun navigateUi(target: String) {
                when (target) {
                    "COCKPIT" -> { mapExpanded = false; scope.launch { pagerState.animateScrollToPage(0) } }
                    "CALENDAR" -> { mapExpanded = false; scope.launch { pagerState.animateScrollToPage(1) } }
                    "WIDGETS_3" -> {
                        if (latestPrefs.extraThirdPage) {
                            mapExpanded = false
                            scope.launch { pagerState.animateScrollToPage(2) }
                        }
                    }
                    "APPS" -> showAppDrawer = true
                    "SETTINGS" -> { settingsInitialTab = 0; showSettings = true }
                    "SCREENSAVER" -> screensaverActive = true
                }
            }
            override fun resetTripOdometer() { onResetTrip() }
            override fun openHotspot() { launchHotspotSettings(ctx) }
            override fun setPreferredNavApp(app: String) { scope.launch { prefsRepo.setPreferredNavApp(app) } }
        }
    }

    val aiController = remember { AiCopilotController(ctx.applicationContext, aiSecretStore, aiActions) }
    val aiUi by aiController.uiState.collectAsState()

    LaunchedEffect(aiUi.hudVisible) {
        aiHudOpen = aiUi.hudVisible
    }

    androidx.compose.runtime.DisposableEffect(aiController) {
        onRegisterVoiceTrigger { aiController.startOrToggle() }
        onRegisterAppStopping {
            if (latestTele.hasGpsFix && !latestTele.lat.isNaN() && !latestTele.lon.isNaN()) {
                scope.launch {
                    prefsRepo.saveParkingPin(latestTele.lat, latestTele.lon, latestPrefs.manualCityName)
                }
            }
        }
        onDispose { aiController.shutdown() }
    }

    BackHandler(enabled = true) {
        when {
            showZikrCheckIn -> showZikrCheckIn = false
            showDetailedWeather -> showDetailedWeather = false
            showTasbeehOverlay -> showTasbeehOverlay = false
            editLayoutMode -> editLayoutMode = false
            showSpeedPresets -> showSpeedPresets = false
            editingQuickPlace != null -> editingQuickPlace = null
            showParkingQr -> showParkingQr = false
            showTripHistory -> showTripHistory = false
            showOilDialog -> showOilDialog = false
            showQiblaDialog -> showQiblaDialog = false
            showAppDrawer -> showAppDrawer = false
            showSettings -> showSettings = false
            aiUi.hudVisible -> aiController.stopAndClose()
            screensaverActive -> {
                screensaverActive = false
                lastTouchAt = System.currentTimeMillis()
            }
            mapExpanded -> mapExpanded = false
            pagerState.currentPage != 0 -> scope.launch { pagerState.animateScrollToPage(0) }
        }
    }

    MakmirzaTheme(accent = accent) {
        CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                awaitPointerEvent(PointerEventPass.Initial)
                                lastTouchAt = System.currentTimeMillis()
                            }
                        }
                    }
                    .background(dynamicSkyBrush(solarHour, prefs.adaptiveSunsetDimming))
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    TopHeaderBar(
                        prefs = prefs,
                        cityName = displayCity,
                        accent = accent,
                        telemetry = tele,
                        nowTick = nowTick,
                        dimmerActive = dimmerActive,
                        onToggleDimmer = { manualDimOverride = !dimmerActive },
                        editLayoutMode = editLayoutMode,
                        onToggleEditLayout = { editLayoutMode = !editLayoutMode },
                        onToggleLang = { scope.launch { prefsRepo.toggleLanguage() } }
                    )

                    Spacer(Modifier.height(8.dp))

                    HorizontalPager(
                        state = pagerState,
                        userScrollEnabled = !mapExpanded,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) { page ->
                        when (page) {
                            0 -> MainCockpitPage(
                                prefs = prefs,
                                cityName = displayCity,
                                accent = accent,
                                textDir = layoutDir,
                                telemetry = tele,
                                activeLat = activeLat,
                                activeLon = activeLon,
                                prayer = prayer,
                                weather = weather,
                                media = media,
                                mediaController = mediaController,
                                mapExpanded = mapExpanded,
                                onToggleMapExpand = { mapExpanded = !mapExpanded },
                                onResetTrip = onResetTrip,
                                onOpenOilSetup = { showOilDialog = true },
                                onOpenSpeedPresets = { showSpeedPresets = true },
                                onPickCarPhoto = onPickCarPhoto,
                                onTapHome = {
                                    if (prefs.hasHomeSaved) launchCoordRoute(prefs.homeLat, prefs.homeLon, prefs.homeAddress)
                                    else editingQuickPlace = "HOME"
                                },
                                onLongPressHome = { editingQuickPlace = "HOME" },
                                onTapWork = {
                                    if (prefs.hasWorkSaved) launchCoordRoute(prefs.workLat, prefs.workLon, prefs.workAddress)
                                    else editingQuickPlace = "WORK"
                                },
                                onLongPressWork = { editingQuickPlace = "WORK" },
                                onTapParkingQr = { showParkingQr = true },
                                voiceNavRequest = voiceNavRequest,
                                editLayoutMode = editLayoutMode,
                                onSelectNavApp = { pkg, lbl -> scope.launch { prefsRepo.setCustomNavApp(pkg, lbl) } },
                                onSaveMapWidgetId = { id -> scope.launch { prefsRepo.setMapWidgetId(id) } },
                                onUpdateCols = { l, m -> scope.launch { prefsRepo.updatePage1Columns(l, m) } },
                                onUpdateSpeedCar = { r -> scope.launch { prefsRepo.updatePage1SpeedCarSplit(r) } },
                                onUpdateMapPrayer = { r -> scope.launch { prefsRepo.updatePage1MapPrayerSplit(r) } },
                                onUpdateRightTop = { r -> scope.launch { prefsRepo.updatePage1RightTopSplit(r) } },
                                onUpdateWeatherTasbeeh = { r -> scope.launch { prefsRepo.updatePage1WeatherTasbeehSplit(r) } },
                                onUpdatePodsMusic = { r -> scope.launch { prefsRepo.updatePage1PodsMusicSplit(r) } },
                                tasbeehState = tasbeehState,
                                tasbeehModeActive = tasbeehModeActive,
                                onTasbeehIncrement = { tasbeehController.increment() },
                                onTasbeehToggleMode = { tasbeehController.setModeActive(it) },
                                onOpenTasbeeh = { showTasbeehOverlay = true },
                                onOpenWeatherDetail = { showDetailedWeather = true },
                                nowTick = nowTick
                            )
                            1 -> NativeWidgetsBoardPage(
                                pageSlot = 0,
                                prefs = prefs,
                                accent = accent,
                                controller = widgetController,
                                widgetIds = page2WidgetIds,
                                editLayoutMode = editLayoutMode,
                                splitRatio = prefs.p2HorizSplit,
                                onUpdateSplit = { r -> scope.launch { prefsRepo.updatePage2Split(r) } },
                                onRequestAddProvider = onRequestAddWidget
                            )
                            else -> NativeWidgetsBoardPage(
                                pageSlot = 1,
                                prefs = prefs,
                                accent = accent,
                                controller = widgetController,
                                widgetIds = page3WidgetIds,
                                editLayoutMode = editLayoutMode,
                                splitRatio = prefs.p3HorizSplit,
                                onUpdateSplit = { r -> scope.launch { prefsRepo.updatePage3Split(r) } },
                                onRequestAddProvider = onRequestAddWidget
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    BottomDockBar(
                        prefs = prefs,
                        accent = accent,
                        currentPage = pagerState.currentPage,
                        totalPages = totalPages,
                        duaPlaying = duaPlaying,
                        onOpenApps = { showAppDrawer = true },
                        onOpenYouTube = { launchYouTube(ctx) },
                        onOpenQuranChannel = { launchSaudiQuranChannel(ctx) },
                        onOpenHotspot = { launchHotspotSettings(ctx) },
                        onToggleDua = { duaPlayer.toggleSafar(prefs.isArabic) },
                        onOpenQibla = { showQiblaDialog = true },
                        onSelectPage = { idx ->
                            mapExpanded = false
                            scope.launch { pagerState.animateScrollToPage(idx) }
                        },
                        onScreensaver = { screensaverActive = true },
                        aiActive = aiUi.isActive,
                        onToggleAi = { onRequestMicThenStart { aiController.startOrToggle() } },
                        onOpenSettings = { settingsInitialTab = 0; showSettings = true }
                    )
                }

                if (showAppDrawer) {
                    AppDrawerOverlay(
                        isArabic = prefs.isArabic,
                        accent = accent,
                        onDismiss = { showAppDrawer = false }
                    )
                }

                if (showQiblaDialog) {
                    QiblaCompassOverlay(
                        isArabic = prefs.isArabic,
                        accent = accent,
                        cityName = displayCity,
                        activeLat = activeLat,
                        activeLon = activeLon,
                        telemetry = tele,
                        onDismiss = { showQiblaDialog = false }
                    )
                }

                if (aiUi.hudVisible) {
                    AiCopilotHud(
                        state = aiUi,
                        isArabic = prefs.isArabic,
                        accent = accent,
                        onToggleVoice = { onRequestMicThenStart { aiController.startOrToggle() } },
                        onSendText = { aiController.sendTextCommand(it) },
                        onOpenAiSettings = {
                            aiController.stopAndClose()
                            settingsInitialTab = 6
                            showSettings = true
                        },
                        onClose = { aiController.stopAndClose() },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 66.dp)
                    )
                }

                if (showSettings) {
                    SettingsOverlay(
                        prefs = prefs,
                        prefsRepo = prefsRepo,
                        secretStore = aiSecretStore,
                        initialTab = settingsInitialTab,
                        accent = accent,
                        onPickCarPhoto = onPickCarPhoto,
                        onOpenOilSetup = { showOilDialog = true },
                        onPreviewScreensaver = { screensaverActive = true },
                        onOpenOnboarding = { forceOnboarding = true },
                        onExportBackup = onExportBackup,
                        onImportBackup = onImportBackup,
                        onTestPrayerVoice = { isIqamah ->
                            if (isIqamah) {
                                prayerAudio.playIqamah(prefs)
                            } else {
                                prayerAudio.playAzan(prayer.nextNameAr, prayer.nextNameEn, prefs)
                            }
                        },
                        onTestPrayerMode = { mode ->
                            when (mode) {
                                "AZAN" -> prayerAudio.playAzan(prayer.nextNameAr, prayer.nextNameEn, prefs)
                                "PRE10" -> prayerAudio.playPreAzan10Min(prayer.nextNameAr, prayer.nextNameEn, prefs)
                                "IQAMAH" -> prayerAudio.playIqamah(prefs)
                            }
                        },
                        currentLat = activeLat,
                        currentLon = activeLon,
                        onOpenTripHistory = {
                            tripList = tripStore.loadAll()
                            showSettings = false
                            showTripHistory = true
                        },
                        onDismiss = { showSettings = false }
                    )
                }

                if (splashDone && (!prefs.onboardingDone || forceOnboarding)) {
                    OnboardingWizardOverlay(
                        prefs = prefs,
                        accent = accent,
                        onPickCarPhoto = onPickCarPhoto,
                        onSaveAndClose = { oAr, oEn, cName, nav, dua ->
                            scope.launch {
                                prefsRepo.saveProfileAndFinishOnboarding(oAr, oEn, cName, nav, dua)
                                forceOnboarding = false
                            }
                        },
                        onCancel = if (prefs.onboardingDone) ({ forceOnboarding = false }) else null
                    )
                }

                if (permPromptStage == 1) {
                    DefaultHomePromptDialog(
                        isArabic = prefs.isArabic,
                        accent = accent,
                        onAccept = {
                            try {
                                ctx.startActivity(Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            } catch (_: Throwable) { }
                            permPromptStage = if (!SystemPermissionCheck.isNotificationAccessEnabled(ctx)) 2 else 3
                        },
                        onDecline = {
                            permPromptStage = if (!SystemPermissionCheck.isNotificationAccessEnabled(ctx)) 2 else 3
                        }
                    )
                } else if (permPromptStage == 2) {
                    NotificationPermissionPromptDialog(
                        isArabic = prefs.isArabic,
                        accent = accent,
                        onAccept = {
                            try {
                                ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            } catch (_: Throwable) { }
                            permPromptStage = 3
                        },
                        onDecline = {
                            permPromptStage = 3
                        }
                    )
                }

                if (screensaverActive) {
                    ScreensaverOverlay(
                        prefs = prefs,
                        accent = accent,
                        telemetry = tele,
                        prayer = prayer,
                        weather = weather,
                        liveNavTurn = if (liveNavTurn.active && liveNavTurn.updatedAtMs > navHudDismissedAt) liveNavTurn else LiveNavTurnState(),
                        nowTick = nowTick,
                        onResetTrip = onResetTrip,
                        onOpenSpeedPresets = { showSpeedPresets = true },
                        onDismissNavHud = { navHudDismissedAt = System.currentTimeMillis() },
                        onDismiss = {
                            screensaverActive = false
                            lastTouchAt = System.currentTimeMillis()
                        }
                    )
                }

                if (showOilDialog) {
                    VehicleMaintenanceHubDialog(
                        prefs = prefs,
                        accent = accent,
                        onSaveOil = { odo, last, iv ->
                            scope.launch { prefsRepo.saveOilMaintenance(odo, last, iv) }
                        },
                        onOilChangedNow = {
                            scope.launch { prefsRepo.markOilChangedNow() }
                        },
                        onSaveTires = { tc, ti ->
                            scope.launch { prefsRepo.saveTireMaintenance(tc, ti) }
                        },
                        onSaveDocExpiry = { key, ms ->
                            scope.launch { prefsRepo.saveDocumentExpiry(key, ms) }
                        },
                        onDismiss = { showOilDialog = false }
                    )
                }

                if (showOilReminder) {
                    val alerts = prefs.upcomingAlerts(System.currentTimeMillis())
                    if (alerts.isNotEmpty()) {
                        MaintenanceExpiryAlertDialog(
                            alerts = alerts,
                            isArabic = prefs.isArabic,
                            accent = accent,
                            onOpenHub = { showOilDialog = true },
                            onDismiss = { showOilReminder = false }
                        )
                    } else {
                        showOilReminder = false
                    }
                }

                if (showSpeedPresets) {
                    SpeedLimitPresetDialog(
                        currentLimitKmh = prefs.speedLimitKmh,
                        isArabic = prefs.isArabic,
                        accent = accent,
                        onSetLimit = { spd -> scope.launch { prefsRepo.setSpeedLimit(spd) } },
                        onDismiss = { showSpeedPresets = false }
                    )
                }

                if (showParkingQr) {
                    SmartParkingQrDialog(
                        prefs = prefs,
                        currentLat = activeLat,
                        currentLon = activeLon,
                        currentCity = displayCity,
                        accent = accent,
                        onPinNow = { lat, lon, city ->
                            scope.launch {
                                prefsRepo.saveParkingPin(lat, lon, city)
                                Toast.makeText(ctx, if (prefs.isArabic) "تم تثبيت موقع الموقف" else "Parking spot pinned", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onNavigateBack = { lat, lon ->
                            launchCoordRoute(lat, lon, if (prefs.isArabic) "موقف السيارة" else "Parked Car")
                        },
                        onDismiss = { showParkingQr = false }
                    )
                }

                if (editingQuickPlace != null) {
                    val slot = editingQuickPlace!!
                    QuickPlaceSetupDialog(
                        slot = slot,
                        prefs = prefs,
                        currentLat = activeLat,
                        currentLon = activeLon,
                        accent = accent,
                        onSave = { addr, lat, lon ->
                            scope.launch {
                                prefsRepo.saveQuickPlace(slot, addr, lat, lon)
                                Toast.makeText(ctx, if (prefs.isArabic) "تم حفظ الموقع بنجاح" else "Location saved", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onDismiss = { editingQuickPlace = null }
                    )
                }

                if (showTripHistory) {
                    TripHistoryDialog(
                        trips = tripList,
                        isArabic = prefs.isArabic,
                        accent = accent,
                        onClearAll = {
                            tripStore.clearAll()
                            tripList = emptyList()
                        },
                        onDismiss = { showTripHistory = false }
                    )
                }

                if (editLayoutMode) {
                    LayoutEditorFloatingBanner(
                        isArabic = prefs.isArabic,
                        accent = accent,
                        onReset = { scope.launch { prefsRepo.resetAllLayoutWeights() } },
                        onDone = { editLayoutMode = false },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 56.dp)
                    )
                }

                if (tasbeehModeActive && !showTasbeehOverlay && (pagerState.currentPage != 0 || mapExpanded)) {
                    TasbeehDrivingMiniBar(
                        state = tasbeehState,
                        keyLabel = prefs.tasbeehKeyLabel,
                        isArabic = prefs.isArabic,
                        accent = accent,
                        onTapIncrement = { tasbeehController.increment() },
                        onOpenFull = { showTasbeehOverlay = true },
                        onStopMode = { tasbeehController.setModeActive(false) },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 18.dp, bottom = 64.dp)
                    )
                }

                if (showTasbeehOverlay) {
                    TasbeehCockpitOverlay(
                        state = tasbeehState,
                        modeActive = tasbeehModeActive,
                        learningButton = tasbeehLearning,
                        assignedKeyLabel = prefs.tasbeehKeyLabel,
                        soundEnabled = prefs.tasbeehSoundEnabled,
                        milestoneBanner = tasbeehMilestone,
                        isArabic = prefs.isArabic,
                        accent = accent,
                        onToggleMode = { tasbeehController.setModeActive(it) },
                        onIncrement = { tasbeehController.increment() },
                        onResetCurrent = { tasbeehController.resetCurrent() },
                        onSelectZikr = { tasbeehController.selectZikr(it) },
                        onSetTarget = { tasbeehController.setCurrentTarget(it) },
                        onStepTarget100 = { d -> tasbeehController.stepTargetBy100(d) },
                        onToggleSound = { scope.launch { prefsRepo.setTasbeehSound(it) } },
                        onStartLearnButton = { tasbeehController.startButtonLearning() },
                        onCancelLearnButton = { tasbeehController.cancelButtonLearning() },
                        onAddCustomZikr = { ar, en, t -> tasbeehController.addCustomZikr(ar, en, t) },
                        onDeleteCustomZikr = { tasbeehController.deleteCustomZikr(it) },
                        onDismiss = { showTasbeehOverlay = false }
                    )
                }

                if (showRestBanner) {
                    LongDriveRestBanner(
                        minutesDriven = restDrivenMinutes,
                        isArabic = prefs.isArabic,
                        accent = accent,
                        onDismiss = { showRestBanner = false },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 60.dp)
                    )
                }

                

                if (showZikrCheckIn) {
                    ZikrCheckInDialog(
                        isEvening = activeZikrIsEvening,
                        streakDays = tasbeehState.streakDays,
                        isArabic = prefs.isArabic,
                        accent = accent,
                        onYesDone = {
                            if (activeZikrIsEvening) {
                                tasbeehController.markEveningZikrDone()
                                eveningSnoozeUntilMs = 0L
                            } else {
                                tasbeehController.markMorningZikrDone()
                                morningSnoozeUntilMs = 0L
                            }
                            showZikrCheckIn = false
                            Toast.makeText(
                                ctx,
                                if (prefs.isArabic) "تقبّل الله منك وحفظك" else "May Allah accept & protect you",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        onRemind20Min = {
                            val triggerAt = System.currentTimeMillis() + 20 * 60_000L
                            if (activeZikrIsEvening) eveningSnoozeUntilMs = triggerAt else morningSnoozeUntilMs = triggerAt
                            showZikrCheckIn = false
                            Toast.makeText(
                                ctx,
                                if (prefs.isArabic) "سأذكّرك بعد 20 دقيقة إن شاء الله" else "Will remind you in 20 minutes",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        onDismissToday = {
                            if (activeZikrIsEvening) {
                                tasbeehController.dismissEveningZikrToday()
                                eveningSnoozeUntilMs = 0L
                            } else {
                                tasbeehController.dismissMorningZikrToday()
                                morningSnoozeUntilMs = 0L
                            }
                            showZikrCheckIn = false
                        },
                        onOpenTasbeeh = {
                            showZikrCheckIn = false
                            showTasbeehOverlay = true
                        },
                        onCloseForNow = {
                            showZikrCheckIn = false
                        }
                    )
                }

                if (showDetailedWeather) {
                    DetailedWeatherOverlay(
                        currentCityName = displayCity,
                        activeLat = activeLat,
                        activeLon = activeLon,
                        currentAqi = weather.aqi,
                        isArabic = prefs.isArabic,
                        accent = accent,
                        onDismiss = { showDetailedWeather = false }
                    )
                }

                val otaRel = availableOtaRelease
                if (otaRel != null && splashDone) {
                    OtaUpdateAvailableDialog(
                        release = otaRel,
                        isArabic = prefs.isArabic,
                        accent = accent,
                        onDismiss = { availableOtaRelease = null },
                        onSkipVersion = {
                            GithubOtaEngine.dismissTagForAutoCheck(ctx, otaRel.tagName)
                            availableOtaRelease = null
                        }
                    )
                }

                if (!splashDone) {
                    SplashAnimationOverlay(
                        carName = prefs.carName,
                        accent = accent,
                        onFinished = { splashDone = true }
                    )
                }
            }
        }
    }
}

private fun launchYouTube(ctx: Context) {
    try {
        val intent = ctx.packageManager.getLaunchIntentForPackage("com.google.android.youtube")
            ?: Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com"))
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(intent)
    } catch (_: Throwable) { }
}

private fun launchSaudiQuranChannel(ctx: Context) {
    try {
        val uri = Uri.parse("https://www.youtube.com/@SaudiQuranTv/live")
        val ytIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage("com.google.android.youtube")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (ytIntent.resolveActivity(ctx.packageManager) != null) {
            ctx.startActivity(ytIntent)
        } else {
            ctx.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    } catch (_: Throwable) { }
}

private fun launchHotspotSettings(ctx: Context) {
    val candidates = listOf(
        Intent("android.settings.TETHER_SETTINGS"),
        Intent().setClassName("com.android.settings", "com.android.settings.TetherSettings"),
        Intent(Settings.ACTION_WIRELESS_SETTINGS),
        Intent(Settings.ACTION_WIFI_SETTINGS)
    )
    for (i in candidates) {
        try {
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(i)
            return
        } catch (_: Throwable) { }
    }
}

@Composable
private fun TopHeaderBar(
    prefs: CockpitPrefs,
    cityName: String,
    accent: Color,
    telemetry: TelemetrySnapshot,
    nowTick: Long,
    dimmerActive: Boolean,
    onToggleDimmer: () -> Unit,
    editLayoutMode: Boolean,
    onToggleEditLayout: () -> Unit,
    onToggleLang: () -> Unit
) {
    val dateLine = remember(nowTick, prefs.isArabic) { DateHeaderFormatter.singleLine(prefs.isArabic) }
    val greeting = if (prefs.isArabic) prefs.ownerNameAr else prefs.ownerNameEn

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .glassCard(14.dp, prefs.glassAlpha)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = greeting,
                color = CockpitColors.TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                text = "•  $cityName  •  ${if (telemetry.hasGpsFix) "GPS" else (if (prefs.isArabic) "بحث GPS" else "No GPS")}",
                color = accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }

        Row(
            modifier = Modifier
                .fillMaxHeight()
                .glassCard(14.dp, prefs.glassAlpha)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = dateLine,
                color = CockpitColors.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (editLayoutMode) accent.copy(alpha = 0.30f) else Color(0x26FFFFFF))
                    .border(1.dp, if (editLayoutMode) accent else Color.Transparent, CircleShape)
                    .clickable(onClick = onToggleEditLayout),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Tune, contentDescription = "Resize Layout", tint = if (editLayoutMode) accent else CockpitColors.TextSecondary, modifier = Modifier.size(18.dp))
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (dimmerActive) accent.copy(alpha = 0.28f) else Color(0x26FFFFFF))
                    .border(1.dp, if (dimmerActive) accent else Color.Transparent, CircleShape)
                    .clickable(onClick = onToggleDimmer),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.NightsStay, contentDescription = "Night Dimmer", tint = if (dimmerActive) accent else CockpitColors.TextSecondary, modifier = Modifier.size(18.dp))
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color(0x26FFFFFF))
                    .clickable(onClick = onToggleLang),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Language, contentDescription = null, tint = accent, modifier = Modifier.size(19.dp))
            }
        }
    }
}

@Composable
private fun MainCockpitPage(
    prefs: CockpitPrefs,
    cityName: String,
    accent: Color,
    textDir: LayoutDirection,
    telemetry: TelemetrySnapshot,
    activeLat: Double,
    activeLon: Double,
    prayer: PrayerSnapshot,
    weather: WeatherSnapshot,
    media: MediaUiState,
    mediaController: CarMediaController,
    mapExpanded: Boolean,
    onToggleMapExpand: () -> Unit,
    onResetTrip: () -> Unit,
    onOpenOilSetup: () -> Unit,
    onOpenSpeedPresets: () -> Unit,
    onPickCarPhoto: () -> Unit,
    onTapHome: () -> Unit,
    onLongPressHome: () -> Unit,
    onTapWork: () -> Unit,
    onLongPressWork: () -> Unit,
    onTapParkingQr: () -> Unit,
    voiceNavRequest: Pair<Long, String>?,
    editLayoutMode: Boolean,
    onSelectNavApp: (String, String) -> Unit,
    onSaveMapWidgetId: (Int) -> Unit,
    onUpdateCols: (Float, Float) -> Unit,
    onUpdateSpeedCar: (Float) -> Unit,
    onUpdateMapPrayer: (Float) -> Unit,
    onUpdateRightTop: (Float) -> Unit,
    onUpdateWeatherTasbeeh: (Float) -> Unit,
    onUpdatePodsMusic: (Float) -> Unit,
    tasbeehState: TasbeehState,
    tasbeehModeActive: Boolean,
    onTasbeehIncrement: () -> Unit,
    onTasbeehToggleMode: (Boolean) -> Unit,
    onOpenTasbeeh: () -> Unit,
    onOpenWeatherDetail: () -> Unit,
    nowTick: Long
) {
    var rowWidthPx by remember { mutableStateOf(1600f) }
    var midHeightPx by remember { mutableStateOf(640f) }

    var liveLeft by remember { mutableStateOf(prefs.p1LeftColWeight) }
    var liveMid by remember { mutableStateOf(prefs.p1MidColWeight) }
    var liveMapPrayer by remember { mutableStateOf(prefs.p1MapPrayerSplit) }

    LaunchedEffect(prefs.p1LeftColWeight, prefs.p1MidColWeight, prefs.p1MapPrayerSplit) {
        liveLeft = prefs.p1LeftColWeight
        liveMid = prefs.p1MidColWeight
        liveMapPrayer = prefs.p1MapPrayerSplit
    }

    val liveRight = (1f - liveLeft - liveMid).coerceIn(0.18f, 0.54f)
    val showLeftCol = !mapExpanded && prefs.mainShowSpeedBox
    val showMidCol = mapExpanded || prefs.mainShowPrayer || prefs.mainShowMap
    val showRightCol = !mapExpanded && (prefs.mainShowWeather || prefs.mainShowTasbeeh || prefs.mainShowPods || prefs.mainShowMusic)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { rowWidthPx = it.width.toFloat().coerceAtLeast(200f) },
            horizontalArrangement = Arrangement.spacedBy(if (mapExpanded) 0.dp else if (editLayoutMode) 2.dp else 12.dp)
        ) {
            if (showLeftCol) {
                CompositionLocalProvider(LocalLayoutDirection provides textDir) {
                    VehicleSpeedBox(
                        prefs = prefs,
                        accent = accent,
                        telemetry = telemetry,
                        onResetTrip = onResetTrip,
                        onOpenOilSetup = onOpenOilSetup,
                        onOpenSpeedPresets = onOpenSpeedPresets,
                        onPickCarPhoto = onPickCarPhoto,
                        editLayoutMode = editLayoutMode,
                        onUpdateSpeedCar = onUpdateSpeedCar,
                        modifier = Modifier
                            .weight(liveLeft.coerceIn(0.18f, 0.48f))
                            .fillMaxHeight()
                    )
                }
                if (editLayoutMode && (showMidCol || showRightCol)) {
                    ProportionalVerticalSplitHandle(
                        accent = accent,
                        containerWidthPx = rowWidthPx,
                        onDeltaRatio = { d ->
                            val newLeft = (liveLeft + d).coerceIn(0.18f, 0.46f)
                            val applied = newLeft - liveLeft
                            val newMid = (liveMid - applied).coerceIn(0.24f, (0.82f - newLeft).coerceAtLeast(0.24f))
                            liveLeft = newLeft
                            liveMid = newMid
                        },
                        onDragEnd = { onUpdateCols(liveLeft, liveMid) }
                    )
                }
            }

            if (showMidCol) {
                val showPrayer = !mapExpanded && prefs.mainShowPrayer
                val showMap = mapExpanded || prefs.mainShowMap
                Column(
                    modifier = Modifier
                        .weight(if (mapExpanded) 1f else liveMid.coerceIn(0.24f, 0.62f))
                        .fillMaxHeight()
                        .onSizeChanged { midHeightPx = it.height.toFloat().coerceAtLeast(200f) },
                    verticalArrangement = Arrangement.spacedBy(if (mapExpanded) 0.dp else if (editLayoutMode) 2.dp else 10.dp)
                ) {
                    if (showPrayer) {
                        CompositionLocalProvider(LocalLayoutDirection provides textDir) {
                            PrayerOffRoadCard(
                                prefs = prefs,
                                accent = accent,
                                prayer = prayer,
                                weather = weather,
                                telemetry = telemetry,
                                modifier = Modifier
                                    .weight(if (showMap) (1f - liveMapPrayer).coerceIn(0.16f, 0.58f) else 1f)
                                    .fillMaxWidth()
                            )
                        }
                        if (showMap && editLayoutMode) {
                            ProportionalHorizontalSplitHandle(
                                accent = accent,
                                containerHeightPx = midHeightPx,
                                onDeltaRatio = { d ->
                                    liveMapPrayer = (liveMapPrayer - d).coerceIn(0.42f, 0.84f)
                                },
                                onDragEnd = { onUpdateMapPrayer(liveMapPrayer) }
                            )
                        }
                    }
                    if (showMap) {
                        Box(
                            modifier = Modifier
                                .weight(if (showPrayer) liveMapPrayer.coerceIn(0.42f, 0.84f) else 1f)
                                .fillMaxWidth()
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides textDir) {
                                NavAppHubCard(
                                    prefs = prefs,
                                    accent = accent,
                                    activeLat = activeLat,
                                    activeLon = activeLon,
                                    cityName = cityName,
                                    voiceNavRequest = voiceNavRequest,
                                    onSelectNavApp = onSelectNavApp,
                                    onSaveMapWidgetId = onSaveMapWidgetId,
                                    modifier = Modifier.fillMaxSize()
                                )
                                MapQuickShortcutsBar(
                                    prefs = prefs,
                                    accent = accent,
                                    onTapHome = onTapHome,
                                    onLongPressHome = onLongPressHome,
                                    onTapWork = onTapWork,
                                    onLongPressWork = onLongPressWork,
                                    onTapParkingQr = onTapParkingQr,
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(start = 10.dp, bottom = 10.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (showRightCol) {
                if (editLayoutMode && showMidCol) {
                    ProportionalVerticalSplitHandle(
                        accent = accent,
                        containerWidthPx = rowWidthPx,
                        onDeltaRatio = { d ->
                            val maxMid = (0.82f - liveLeft).coerceAtLeast(0.24f)
                            liveMid = (liveMid + d).coerceIn(0.24f, maxMid)
                        },
                        onDragEnd = { onUpdateCols(liveLeft, liveMid) }
                    )
                }
                CompositionLocalProvider(LocalLayoutDirection provides textDir) {
                    RightWidgetsColumn(
                        prefs = prefs,
                        cityName = cityName,
                        accent = accent,
                        weather = weather,
                        media = media,
                        mediaController = mediaController,
                        nowTick = nowTick,
                        editLayoutMode = editLayoutMode,
                        onUpdateRightTop = onUpdateRightTop,
                        onUpdateWeatherTasbeeh = onUpdateWeatherTasbeeh,
                        onUpdatePodsMusic = onUpdatePodsMusic,
                        tasbeehState = tasbeehState,
                        tasbeehModeActive = tasbeehModeActive,
                        onTasbeehIncrement = onTasbeehIncrement,
                        onTasbeehToggleMode = onTasbeehToggleMode,
                        onOpenTasbeeh = onOpenTasbeeh,
                        onOpenWeatherDetail = onOpenWeatherDetail,
                        modifier = Modifier
                            .weight(liveRight)
                            .fillMaxHeight()
                    )
                }
            }
        }
    }
}

@Composable
private fun PrayerOffRoadCard(
    prefs: CockpitPrefs,
    accent: Color,
    prayer: PrayerSnapshot,
    weather: WeatherSnapshot,
    telemetry: TelemetrySnapshot,
    modifier: Modifier
) {
    val isAr = prefs.isArabic
    val names = if (isAr) PrayerCalculator.namesAr else PrayerCalculator.namesEn
    val nextTitle = if (isAr) {
        "المتبقي لصلاة ${prayer.nextNameAr}   ${prayer.remainingHms}"
    } else {
        "${prayer.nextNameEn} in   ${prayer.remainingHms}"
    }
    val altText = if (!telemetry.altitudeM.isNaN()) "${telemetry.altitudeM.roundToInt()}m" else "--m"
    val tiltText = if (prefs.inclinometerEnabled) "${telemetry.rollDeg.roundToInt()}°" else "--"

    Column(
        modifier = modifier
            .glassCard(20.dp, prefs.glassAlpha, accent.copy(alpha = 0.45f))
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = nextTitle,
                color = accent,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (isAr) prayer.method.nameAr else prayer.method.nameEn,
                color = CockpitColors.TextSecondary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (i in 0..4) {
                val isNext = i == prayer.nextIndex
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isNext) CockpitColors.Crimson.copy(alpha = 0.28f) else Color(0x18FFFFFF))
                        .border(1.dp, if (isNext) accent else Color.Transparent, RoundedCornerShape(10.dp))
                        .padding(vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = names[i],
                        color = if (isNext) accent else CockpitColors.TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Text(
                        text = prayer.times[i],
                        color = CockpitColors.TextPrimary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }

    }
}

@Composable
private fun OffRoadCirclePill(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0x36000000))
            .border(1.dp, color.copy(alpha = 0.55f), RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(5.dp))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = value,
                color = color,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                color = CockpitColors.TextMuted,
                fontSize = 8.5.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun VehicleSpeedBox(
    prefs: CockpitPrefs,
    accent: Color,
    telemetry: TelemetrySnapshot,
    onResetTrip: () -> Unit,
    onOpenOilSetup: () -> Unit,
    onOpenSpeedPresets: () -> Unit,
    onPickCarPhoto: () -> Unit,
    editLayoutMode: Boolean = false,
    onUpdateSpeedCar: (Float) -> Unit = {},
    modifier: Modifier
) {
    val isAr = prefs.isArabic
    val carBitmap = remember(prefs.carPhotoPath, prefs.carPhotoVersion) {
        val p = prefs.carPhotoPath
        if (p.isBlank()) null else try {
            val f = File(p)
            if (!f.exists()) null else {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(f.absolutePath, bounds)
                var sample = 1
                while (bounds.outWidth / sample > 1000 || bounds.outHeight / sample > 1000) {
                    sample *= 2
                }
                BitmapFactory.decodeFile(
                    f.absolutePath,
                    BitmapFactory.Options().apply { inSampleSize = sample }
                )
            }
        } catch (_: Throwable) {
            null
        }
    }

    val oilRemKm = prefs.oilRemainingKm.roundToInt()
    val oilColor = when {
        !prefs.oilConfigured -> accent
        oilRemKm <= 300 -> CockpitColors.Crimson
        oilRemKm <= 1000 -> CockpitColors.Gold
        else -> CockpitColors.Emerald
    }
    val oilLabel = when {
        !prefs.oilConfigured -> if (isAr) "إعداد صيانة الزيت والوثائق" else "Setup Oil & Car Docs"
        oilRemKm <= 0 -> if (isAr) "الزيت تجاوز الموعد (${-oilRemKm} كم)" else "Oil overdue (${-oilRemKm} km)"
        else -> if (isAr) "الزيت المتبقي: $oilRemKm كم" else "Oil left: $oilRemKm km"
    }

    var boxHeightPx by remember { mutableStateOf(600f) }
    var liveSpeedCar by remember { mutableStateOf(prefs.p1SpeedCarSplit) }
    LaunchedEffect(prefs.p1SpeedCarSplit) { liveSpeedCar = prefs.p1SpeedCarSplit }
    Column(
        modifier = modifier
            .onSizeChanged { boxHeightPx = it.height.toFloat().coerceAtLeast(100f) }
            .glassCard(20.dp, prefs.glassAlpha)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                modifier = Modifier
                    .weight(if (prefs.mainShowCarPhoto) liveSpeedCar.coerceIn(0.36f, 0.74f) else 1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                LuxurySpeedometer(
                    telemetry = telemetry,
                    accent = accent,
                    speedLimitKmh = prefs.speedLimitKmh,
                    useMph = prefs.useMph,
                    isArabic = prefs.isArabic,
                    largeMode = false,
                    onResetTrip = onResetTrip,
                    modifier = Modifier.fillMaxSize()
                )
                if (prefs.inclinometerEnabled && telemetry.hasTiltSensor) {
                    MiniTiltGauge(
                        pitchDeg = telemetry.pitchDeg,
                        rollDeg = telemetry.rollDeg,
                        accent = accent,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = 2.dp, top = 2.dp)
                    )
                }
                SpeedLimitSignBadge(
                    speedLimitKmh = prefs.speedLimitKmh,
                    useMph = prefs.useMph,
                    isOverspeed = telemetry.speedKmh >= prefs.speedLimitKmh,
                    onClick = onOpenSpeedPresets,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 2.dp, top = 2.dp)
                )
            }
        }

        if (prefs.mainShowCarPhoto && editLayoutMode) {
            ProportionalHorizontalSplitHandle(
                accent = accent,
                containerHeightPx = boxHeightPx,
                onDeltaRatio = { d -> liveSpeedCar = (liveSpeedCar + d).coerceIn(0.36f, 0.74f) },
                onDragEnd = { onUpdateSpeedCar(liveSpeedCar) }
            )
        }

        if (prefs.mainShowCarPhoto) {
        Box(
            modifier = Modifier
                .weight((1f - liveSpeedCar).coerceIn(0.26f, 0.64f))
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0x2A000000))
                .border(1.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(16.dp))
                .clickable(onClick = onPickCarPhoto),
            contentAlignment = Alignment.Center
        ) {
            if (carBitmap != null) {
                Image(
                    bitmap = carBitmap.asImageBitmap(),
                    contentDescription = prefs.carName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.DirectionsCar,
                    contentDescription = null,
                    tint = accent.copy(alpha = 0.85f),
                    modifier = Modifier.size(44.dp)
                )
                Text(
                    text = if (isAr) "اضغط لاختيار صورة السيارة" else "Tap to set car photo",
                    color = CockpitColors.TextSecondary,
                    fontSize = 11.5.sp
                )
            }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color(0xCC060911))
                        )
                    )
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = prefs.carName,
                        color = CockpitColors.TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (prefs.inclinometerEnabled && telemetry.hasTiltSensor) {
                        Text(
                            text = "${telemetry.pitchDeg.roundToInt()}° / ${telemetry.rollDeg.roundToInt()}°",
                            color = accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
        }

        if (prefs.mainShowOilBar) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0x28000000))
                .border(1.dp, oilColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                .clickable(onClick = onOpenOilSetup)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Build,
                        contentDescription = null,
                        tint = oilColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = oilLabel,
                        color = CockpitColors.TextPrimary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (prefs.oilConfigured) {
                    Text(
                        text = "${(prefs.oilProgress * 100f).roundToInt()}%",
                        color = oilColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            if (prefs.oilConfigured) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0x33FFFFFF))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(prefs.oilProgress.coerceIn(0.03f, 1f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .background(oilColor)
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun RightWidgetsColumn(
    prefs: CockpitPrefs,
    cityName: String,
    accent: Color,
    weather: WeatherSnapshot,
    media: MediaUiState,
    mediaController: CarMediaController,
    nowTick: Long,
    editLayoutMode: Boolean = false,
    onUpdateRightTop: (Float) -> Unit = {},
    onUpdateWeatherTasbeeh: (Float) -> Unit = {},
    onUpdatePodsMusic: (Float) -> Unit = {},
    tasbeehState: TasbeehState,
    tasbeehModeActive: Boolean,
    onTasbeehIncrement: () -> Unit,
    onTasbeehToggleMode: (Boolean) -> Unit,
    onOpenTasbeeh: () -> Unit,
    onOpenWeatherDetail: () -> Unit = {},
    modifier: Modifier
) {
    val pod0 = remember(nowTick, prefs.moeWesternRegion, prefs.pod0CustomEnabled, prefs.pod0CustomTitle, prefs.pod0CustomTargetMs, prefs.isArabic) {
        PodResolver.resolve(0, prefs, nowTick)
    }
    val pod1 = remember(nowTick, prefs.pod1CustomEnabled, prefs.pod1CustomTitle, prefs.pod1CustomTargetMs, prefs.isArabic) {
        PodResolver.resolve(1, prefs, nowTick)
    }
    var colHeightPx by remember { mutableStateOf(640f) }
    var topHeightPx by remember { mutableStateOf(340f) }
    var botHeightPx by remember { mutableStateOf(300f) }

    var liveRightTop by remember { mutableStateOf(prefs.p1RightTopSplit) }
    var liveWeatherTasbeeh by remember { mutableStateOf(prefs.p1WeatherTasbeehSplit) }
    var livePodsMusic by remember { mutableStateOf(prefs.p1PodsMusicSplit) }

    LaunchedEffect(prefs.p1RightTopSplit, prefs.p1WeatherTasbeehSplit, prefs.p1PodsMusicSplit) {
        liveRightTop = prefs.p1RightTopSplit
        liveWeatherTasbeeh = prefs.p1WeatherTasbeehSplit
        livePodsMusic = prefs.p1PodsMusicSplit
    }

    val showTopGroup = prefs.mainShowWeather || prefs.mainShowTasbeeh
    val showBotGroup = prefs.mainShowPods || prefs.mainShowMusic
    val topGroupWeight = liveRightTop.coerceIn(0.32f, 0.72f)
    val botGroupWeight = (1f - topGroupWeight).coerceIn(0.28f, 0.68f)
    val weatherW = liveWeatherTasbeeh.coerceIn(0.32f, 0.75f)
    val tasbeehW = (1f - weatherW).coerceIn(0.25f, 0.68f)
    val podsW = livePodsMusic.coerceIn(0.24f, 0.68f)
    val musicW = (1f - podsW).coerceIn(0.32f, 0.76f)

    Column(
        modifier = modifier.onSizeChanged { colHeightPx = it.height.toFloat().coerceAtLeast(200f) },
        verticalArrangement = Arrangement.spacedBy(if (editLayoutMode) 2.dp else 7.dp)
    ) {
        if (showTopGroup) {
            Column(
                modifier = Modifier
                    .weight(if (showBotGroup) topGroupWeight else 1f)
                    .fillMaxWidth()
                    .onSizeChanged { topHeightPx = it.height.toFloat().coerceAtLeast(140f) },
                verticalArrangement = Arrangement.spacedBy(if (editLayoutMode) 2.dp else 7.dp)
            ) {
                if (prefs.mainShowWeather) {
                    WeatherCard3D(
                        weather = weather,
                        cityName = cityName,
                        isArabic = prefs.isArabic,
                        glassAlpha = prefs.glassAlpha,
                        modifier = Modifier
                            .weight(if (prefs.mainShowTasbeeh) weatherW else 1f)
                            .fillMaxWidth()
                            .clickable(onClick = onOpenWeatherDetail)
                    )
                }
                if (editLayoutMode && prefs.mainShowWeather && prefs.mainShowTasbeeh) {
                    ProportionalHorizontalSplitHandle(
                        accent = accent,
                        containerHeightPx = topHeightPx,
                        onDeltaRatio = { d -> liveWeatherTasbeeh = (liveWeatherTasbeeh + d).coerceIn(0.32f, 0.75f) },
                        onDragEnd = { onUpdateWeatherTasbeeh(liveWeatherTasbeeh) }
                    )
                }
                if (prefs.mainShowTasbeeh) {
                    TasbeehCockpitCard(
                        state = tasbeehState,
                        modeActive = tasbeehModeActive,
                        assignedKeyLabel = prefs.tasbeehKeyLabel,
                        isArabic = prefs.isArabic,
                        accent = accent,
                        glassAlpha = prefs.glassAlpha,
                        onTapIncrement = onTasbeehIncrement,
                        onToggleWheelMode = onTasbeehToggleMode,
                        onOpenFull = onOpenTasbeeh,
                        modifier = Modifier
                            .weight(if (prefs.mainShowWeather) tasbeehW else 1f)
                            .fillMaxWidth()
                    )
                }
            }
        }

        if (editLayoutMode && showTopGroup && showBotGroup) {
            ProportionalHorizontalSplitHandle(
                accent = accent,
                containerHeightPx = colHeightPx,
                onDeltaRatio = { d -> liveRightTop = (liveRightTop + d).coerceIn(0.32f, 0.72f) },
                onDragEnd = { onUpdateRightTop(liveRightTop) }
            )
        }

        if (showBotGroup) {
            Column(
                modifier = Modifier
                    .weight(if (showTopGroup) botGroupWeight else 1f)
                    .fillMaxWidth()
                    .onSizeChanged { botHeightPx = it.height.toFloat().coerceAtLeast(140f) },
                verticalArrangement = Arrangement.spacedBy(if (editLayoutMode) 2.dp else 7.dp)
            ) {
                if (prefs.mainShowPods) {
                    Row(
                        modifier = Modifier
                            .weight(if (prefs.mainShowMusic) podsW else 1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LiveEventPod(
                            ev = pod0,
                            nowTick = nowTick,
                            glassAlpha = prefs.glassAlpha,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        LiveEventPod(
                            ev = pod1,
                            nowTick = nowTick,
                            glassAlpha = prefs.glassAlpha,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                }

                if (editLayoutMode && prefs.mainShowPods && prefs.mainShowMusic) {
                    ProportionalHorizontalSplitHandle(
                        accent = accent,
                        containerHeightPx = botHeightPx,
                        onDeltaRatio = { d -> livePodsMusic = (livePodsMusic + d).coerceIn(0.24f, 0.68f) },
                        onDragEnd = { onUpdatePodsMusic(livePodsMusic) }
                    )
                }

                if (prefs.mainShowMusic) {
                    MusicCardBox(
                        prefs = prefs,
                        accent = accent,
                        media = media,
                        mediaController = mediaController,
                        modifier = Modifier
                            .weight(if (prefs.mainShowPods) musicW else 1f)
                            .fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun MusicCardBox(
    prefs: CockpitPrefs,
    accent: Color,
    media: MediaUiState,
    mediaController: CarMediaController,
    modifier: Modifier
) {
    val title = when {
        media.title.isNotEmpty() -> media.title
        media.needsAccess -> if (prefs.isArabic) "تفعيل قراءة الموسيقى" else "Enable Music Access"
        else -> if (prefs.isArabic) "يوتيوب ميوزك" else "YouTube Music"
    }
    val sub = when {
        media.artist.isNotEmpty() -> media.artist
        media.needsAccess -> if (prefs.isArabic) "اضغط لمنح إذن الإشعارات" else "Tap to grant Notification Access"
        else -> if (prefs.isArabic) "اضغط لتشغيل الموسيقى" else "Tap to launch music player"
    }

    Column(
        modifier = modifier
            .glassCard(20.dp, prefs.glassAlpha)
            .clickable { mediaController.openPreferredMusicApp(prefs.preferredMediaPkg) }
            .clickable {
                if (media.needsAccess) mediaController.openNotificationAccessSettings()
                else mediaController.openDefaultPlayer()
            }
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(CockpitColors.Crimson.copy(alpha = 0.28f)),
                contentAlignment = Alignment.Center
            ) {
                val bmp = media.albumArt
                if (bmp != null && !bmp.isRecycled) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = CockpitColors.Crimson)
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = CockpitColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(sub, color = CockpitColors.TextSecondary, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Rounded.SkipPrevious,
                contentDescription = null,
                tint = CockpitColors.TextPrimary,
                modifier = Modifier
                    .size(30.dp)
                    .clickable { mediaController.skipPrevious() }
            )
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(accent)
                    .clickable { mediaController.togglePlayPause() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = Color.Black,
                    modifier = Modifier.size(26.dp)
                )
            }
            Icon(
                Icons.Rounded.SkipNext,
                contentDescription = null,
                tint = CockpitColors.TextPrimary,
                modifier = Modifier
                    .size(30.dp)
                    .clickable { mediaController.skipNext() }
            )
        }
    }
}

@Composable
private fun LiveEventPod(
    ev: PodDisplayInfo,
    nowTick: Long,
    glassAlpha: Float,
    modifier: Modifier
) {
    val diffMs = (ev.targetMillis - nowTick).coerceAtLeast(0L)
    val days = diffMs / 86_400_000L
    val numColor = if (ev.isOngoing) CockpitColors.Emerald else CockpitColors.Gold

    Column(
        modifier = modifier
            .glassCard(18.dp, glassAlpha)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(ev.badge, color = CockpitColors.TextSecondary, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(days.toString(), color = numColor, fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(ev.title, color = CockpitColors.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun BottomDockBar(
    prefs: CockpitPrefs,
    accent: Color,
    currentPage: Int,
    totalPages: Int,
    duaPlaying: Boolean,
    onOpenApps: () -> Unit,
    onOpenYouTube: () -> Unit,
    onOpenQuranChannel: () -> Unit,
    onOpenHotspot: () -> Unit,
    onToggleDua: () -> Unit,
    onOpenQibla: () -> Unit,
    onSelectPage: (Int) -> Unit,
    onScreensaver: () -> Unit,
    aiActive: Boolean,
    onToggleAi: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val isAr = prefs.isArabic
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .glassCard(16.dp, prefs.glassAlpha)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            DockIcon(Icons.Rounded.Apps, if (isAr) "التطبيقات" else "Apps", accent, false, onOpenApps)
            DockIcon(Icons.Rounded.PlayCircle, if (isAr) "يوتيوب" else "YouTube", CockpitColors.Crimson, false, onOpenYouTube)
            DockIcon(Icons.AutoMirrored.Rounded.MenuBook, if (isAr) "قناة القرآن" else "Quran TV", CockpitColors.Emerald, false, onOpenQuranChannel)
            DockIcon(Icons.Rounded.WifiTethering, if (isAr) "هوت سبوت" else "Hotspot", CockpitColors.Sky, false, onOpenHotspot)
            DockIcon(
                icon = if (duaPlaying) Icons.Rounded.Stop else Icons.Rounded.RecordVoiceOver,
                label = if (isAr) "دعاء السفر" else "Dua",
                tint = if (duaPlaying) CockpitColors.Crimson else CockpitColors.Gold,
                highlighted = duaPlaying,
                onClick = onToggleDua
            )
            DockIcon(Icons.Rounded.Explore, if (isAr) "القبلة" else "Qibla", CockpitColors.Gold, false, onOpenQibla)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (aiActive) CockpitColors.Emerald.copy(alpha = 0.30f) else accent.copy(alpha = 0.22f))
                    .border(1.5.dp, if (aiActive) CockpitColors.Emerald else accent, CircleShape)
                    .clickable(onClick = onToggleAi),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "AI Co-Pilot",
                    tint = if (aiActive) CockpitColors.Emerald else accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            repeat(totalPages) { idx ->
                Box(
                    modifier = Modifier
                        .size(if (idx == currentPage) 10.dp else 7.dp)
                        .clip(CircleShape)
                        .background(if (idx == currentPage) accent else CockpitColors.TextMuted)
                        .clickable { onSelectPage(idx) }
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            DockIcon(Icons.Rounded.CalendarMonth, if (isAr) "التقويم" else "Calendar", CockpitColors.Sky, currentPage == 1) {
                onSelectPage(if (currentPage == 0) 1 else 0)
            }
            DockIcon(Icons.Rounded.WatchLater, if (isAr) "التوقف" else "Clock", CockpitColors.Sky, false, onScreensaver)
            DockIcon(Icons.Rounded.Settings, if (isAr) "الإعدادات" else "Settings", CockpitColors.TextPrimary, false, onOpenSettings)
        }
    }
}

@Composable
private fun DockIcon(
    icon: ImageVector,
    label: String,
    tint: Color,
    highlighted: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (highlighted) tint.copy(alpha = 0.25f) else Color(0x1CFFFFFF))
            .border(1.dp, if (highlighted) tint else Color.Transparent, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, color = CockpitColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}


private fun parsePrayerTimeMinutes(timeStr: String, fallbackMin: Int, forcePmIfUnder12: Boolean = false): Int {
    return try {
        val clean = timeStr.trim()
            .replace('٠', '0').replace('١', '1').replace('٢', '2').replace('٣', '3').replace('٤', '4')
            .replace('٥', '5').replace('٦', '6').replace('٧', '7').replace('٨', '8').replace('٩', '9')
        val isPm = clean.contains("PM", ignoreCase = true) || clean.contains("م")
        val isAm = clean.contains("AM", ignoreCase = true) || clean.contains("ص")
        val match = Regex("(\\d{1,2})\\s*:\\s*(\\d{2})").find(clean) ?: return fallbackMin
        var h = match.groupValues[1].toInt()
        val m = match.groupValues[2].toInt()
        if (isPm && h < 12) h += 12
        else if (isAm && h == 12) h = 0
        else if (!isAm && !isPm && forcePmIfUnder12 && h in 1..11) h += 12
        h * 60 + m
    } catch (_: Throwable) {
        fallbackMin
    }
}
