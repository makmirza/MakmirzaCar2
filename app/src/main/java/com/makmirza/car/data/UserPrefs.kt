package com.makmirza.car.data
import java.io.File
import java.io.ByteArrayOutputStream
import android.util.Base64
import android.graphics.BitmapFactory
import android.graphics.Bitmap

import android.content.Context
import android.view.KeyEvent
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONObject

private val Context.dataStore by preferencesDataStore(name = "makmirza_car2_prefs")

data class MaintenanceAlertItem(
    val title: String,
    val detail: String,
    val isUrgent: Boolean
)

data class CockpitPrefs(
    val isArabic: Boolean = true,
    val onboardingDone: Boolean = false,
    val ownerNameAr: String = "أهلاً بك، د. أمين",
    val ownerNameEn: String = "Welcome, Dr. Amin",
    val carName: String = "HAVAL H9",
    val carPhotoPath: String = "",
    val carPhotoVersion: Long = 0L,
    val preferredNavApp: String = "GOOGLE_MAPS",
    val customNavPackage: String = "com.google.android.apps.maps",
    val customNavLabel: String = "Google Maps",
    val mapWidgetId: Int = -1,
    val preferredMediaPkg: String = "com.google.android.apps.youtube.music",
    val prayerMethod: String = "UMM_AL_QURA",
    val prayerAsrHanafi: Boolean = false,
    val prayerVoiceAlerts: Boolean = true,
    val prayerOffsets: List<Int> = listOf(0, 0, 0, 0, 0),
    val useGpsLocation: Boolean = true,
    val manualCityName: String = "جدة",
    val manualLat: Double = 21.4858,
    val manualLon: Double = 39.1925,
    val moeWesternRegion: Boolean = true,
    val pod0CustomEnabled: Boolean = false,
    val pod0CustomTitle: String = "",
    val pod0CustomTargetMs: Long = 0L,
    val pod1CustomEnabled: Boolean = false,
    val pod1CustomTitle: String = "",
    val pod1CustomTargetMs: Long = 0L,
    val speedLimitKmh: Int = 125,
    val useMph: Boolean = false,
    val accentHex: Long = 0xFFE5B85BL,
    val glassAlpha: Float = 0.62f,
    val adaptiveSunsetDimming: Boolean = true,
    val inclinometerEnabled: Boolean = true,
    val startupDuaEnabled: Boolean = true,
    val autoResumeYtMusic: Boolean = false,
    val idleTimeoutMinutes: Int = 3,
    val odometerKm: Double = 0.0,
    val lastOilChangeKm: Double = 0.0,
    val oilIntervalKm: Int = 10000,
    val oilConfigured: Boolean = false,
    val otaRepoUrl: String = "",
    val extraThirdPage: Boolean = false,
    val aiProvider: String = "GEMINI_LIVE",
    val aiGeminiModel: String = "gemini-3.8-live",
    val aiVoiceName: String = "Aoede",
    val aiArabicStyle: String = "FUSHA",
    val aiCustomBaseUrl: String = "https://api.openai.com/v1",
    val aiCustomModel: String = "gpt-4o-mini",
    val tireChangeKm: Double = 0.0,
    val tireIntervalKm: Int = 50000,
    val fahasExpiryMs: Long = 0L,
    val insuranceExpiryMs: Long = 0L,
    val istimaraExpiryMs: Long = 0L,
    val batteryExpiryMs: Long = 0L,
    val licenseExpiryMs: Long = 0L,
    val currencyCode: String = "SAR",
    val prayerAlertStyle: String = "AZAN_MP3",
    val alertVoiceGender: String = "FEMALE",
    val iqamahAlertEnabled: Boolean = true,
    val preAzan10MinAlert: Boolean = true,
    val overspeedVoiceAlert: Boolean = false,
    val nightDimAuto: Boolean = false,
    val nightDimLevel: Float = 0.35f,
    val homeAddress: String = "",
    val homeLat: Double = 0.0,
    val homeLon: Double = 0.0,
    val workAddress: String = "",
    val workLat: Double = 0.0,
    val workLon: Double = 0.0,
    val restAlertMinutes: Int = 90,
    val parkedLat: Double = 0.0,
    val parkedLon: Double = 0.0,
    val parkedTimeMs: Long = 0L,
    val parkedCity: String = "",
    // Steering-wheel Tasbeeh button config (default: Haval H9 Next button)
    val tasbeehKeyCode: Int = KeyEvent.KEYCODE_MEDIA_NEXT,
    val tasbeehKeyLabel: String = "MEDIA_NEXT",
    val tasbeehSoundEnabled: Boolean = true,
    // Proportional resizable layout weights (Pages 1, 2 & 3)
    val p1LeftColWeight: Float = 0.28f,
    val p1MidColWeight: Float = 0.44f,
    val p1SpeedCarSplit: Float = 0.55f,
    val p1MapPrayerSplit: Float = 0.74f,
    val p1RightTopSplit: Float = 0.56f,
    val p1WeatherTasbeehSplit: Float = 0.62f,
    val p1PodsMusicSplit: Float = 0.42f,
    val p2HorizSplit: Float = 0.50f,
    val p3HorizSplit: Float = 0.50f,
    val ssShowDate: Boolean = true,
    val ssShowSpeedometer: Boolean = true,
    val ssShowWatch: Boolean = true,
    val ssShowSpeedLimit: Boolean = true,
    val ssShowTelemetryDials: Boolean = true,
    val ssShowLiveNav: Boolean = true,
    val ssShowPods: Boolean = true,
    val ssShowPrayer: Boolean = true,
    val mainShowSpeedBox: Boolean = true,
    val mainShowCarPhoto: Boolean = true,
    val mainShowOilBar: Boolean = true,
    val mainShowPrayer: Boolean = true,
    val mainShowMap: Boolean = true,
    val mainShowWeather: Boolean = true,
    val mainShowTasbeeh: Boolean = true,
    val mainShowPods: Boolean = true,
    val mainShowMusic: Boolean = true,
    val mainShowLiveNav: Boolean = true
) {
    val p1RightColWeight: Float get() = (1f - p1LeftColWeight - p1MidColWeight).coerceIn(0.18f, 0.50f)
    val oilUsedKm: Double get() = (odometerKm - lastOilChangeKm).coerceAtLeast(0.0)
    val oilRemainingKm: Double get() = oilIntervalKm.toDouble() - oilUsedKm
    val oilProgress: Float
        get() = if (oilIntervalKm <= 0) 0f else (oilRemainingKm / oilIntervalKm.toDouble()).toFloat().coerceIn(0f, 1f)

    val tireRemainingKm: Double get() = tireIntervalKm.toDouble() - (odometerKm - tireChangeKm).coerceAtLeast(0.0)
    val hasHomeSaved: Boolean get() = homeAddress.isNotBlank() || homeLat != 0.0 || homeLon != 0.0
    val hasWorkSaved: Boolean get() = workAddress.isNotBlank() || workLat != 0.0 || workLon != 0.0
    val hasParkedPin: Boolean get() = parkedTimeMs > 0L && (parkedLat != 0.0 || parkedLon != 0.0)

    fun upcomingAlerts(nowMs: Long): List<MaintenanceAlertItem> {
        val list = mutableListOf<MaintenanceAlertItem>()
        if (oilConfigured && oilRemainingKm <= 1000.0) {
            val rem = oilRemainingKm.toInt()
            list.add(
                MaintenanceAlertItem(
                    title = if (isArabic) "تغيير زيت المحرك" else "Engine Oil Service",
                    detail = if (rem <= 0) {
                        if (isArabic) "تجاوز الموعد بـ ${-rem} كم" else "Overdue by ${-rem} km"
                    } else {
                        if (isArabic) "متبقي $rem كم" else "$rem km remaining"
                    },
                    isUrgent = rem <= 300
                )
            )
        }
        if (oilConfigured && tireChangeKm > 0.0 && tireRemainingKm <= 2500.0) {
            val rem = tireRemainingKm.toInt()
            list.add(
                MaintenanceAlertItem(
                    title = if (isArabic) "الإطارات" else "Tires Replacement",
                    detail = if (rem <= 0) {
                        if (isArabic) "تجاوز الموعد بـ ${-rem} كم" else "Overdue by ${-rem} km"
                    } else {
                        if (isArabic) "متبقي $rem كم" else "$rem km remaining"
                    },
                    isUrgent = rem <= 500
                )
            )
        }
        val docs = listOf(
            Triple(fahasExpiryMs, "الفحص الدوري", "Periodic Inspection (Fahas)"),
            Triple(insuranceExpiryMs, "تأمين السيارة", "Car Insurance"),
            Triple(istimaraExpiryMs, "استمارة المركبة", "Registration (Istimara)"),
            Triple(batteryExpiryMs, "بطارية السيارة", "Car Battery"),
            Triple(licenseExpiryMs, "رخصة القيادة", "Driving License")
        )
        for ((expMs, arName, enName) in docs) {
            if (expMs > 0L) {
                val days = ((expMs - nowMs) / 86_400_000L).toInt()
                if (days <= 30) {
                    list.add(
                        MaintenanceAlertItem(
                            title = if (isArabic) arName else enName,
                            detail = if (days < 0) {
                                if (isArabic) "منتهي منذ ${-days} يوم" else "Expired ${-days} days ago"
                            } else if (days == 0) {
                                if (isArabic) "ينتهي اليوم" else "Expires today"
                            } else {
                                if (isArabic) "متبقي $days يوم" else "$days days remaining"
                            },
                            isUrgent = days <= 7
                        )
                    )
                }
            }
        }
        return list
    }
}

class UserPrefsRepository(private val context: Context) {

    private object Keys {
        val IS_ARABIC = booleanPreferencesKey("is_arabic")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val OWNER_AR = stringPreferencesKey("owner_ar")
        val OWNER_EN = stringPreferencesKey("owner_en")
        val CAR_NAME = stringPreferencesKey("car_name")
        val CAR_PHOTO_PATH = stringPreferencesKey("car_photo_path")
        val CAR_PHOTO_VER = longPreferencesKey("car_photo_ver")
        val NAV_APP = stringPreferencesKey("preferred_nav_app")
        val CUSTOM_NAV_PKG = stringPreferencesKey("custom_nav_pkg")
        val CUSTOM_NAV_LABEL = stringPreferencesKey("custom_nav_label")
        val MAP_WIDGET_ID = intPreferencesKey("map_widget_id")
        val MEDIA_PKG = stringPreferencesKey("preferred_media_pkg")
        val PRAYER_METHOD = stringPreferencesKey("prayer_method")
        val PRAYER_HANAFI = booleanPreferencesKey("prayer_hanafi")
        val PRAYER_VOICE = booleanPreferencesKey("prayer_voice_alerts")
        val PRAYER_OFFSETS = stringPreferencesKey("prayer_offsets")
        val USE_GPS = booleanPreferencesKey("use_gps")
        val CITY_NAME = stringPreferencesKey("city_name")
        val MANUAL_LAT = doublePreferencesKey("manual_lat")
        val MANUAL_LON = doublePreferencesKey("manual_lon")
        val MOE_WESTERN = booleanPreferencesKey("moe_western")
        val POD0_CUSTOM_ON = booleanPreferencesKey("pod0_custom_on")
        val POD0_CUSTOM_TITLE = stringPreferencesKey("pod0_custom_title")
        val POD0_CUSTOM_MS = longPreferencesKey("pod0_custom_ms")
        val POD1_CUSTOM_ON = booleanPreferencesKey("pod1_custom_on")
        val POD1_CUSTOM_TITLE = stringPreferencesKey("pod1_custom_title")
        val POD1_CUSTOM_MS = longPreferencesKey("pod1_custom_ms")
        val SPEED_LIMIT = intPreferencesKey("speed_limit")
        val USE_MPH = booleanPreferencesKey("use_mph")
        val ACCENT_HEX = longPreferencesKey("accent_hex")
        val GLASS_ALPHA = floatPreferencesKey("glass_alpha")
        val ADAPTIVE_DIM = booleanPreferencesKey("adaptive_dim")
        val INCLINOMETER = booleanPreferencesKey("inclinometer")
        val STARTUP_DUA = booleanPreferencesKey("startup_dua")
        val AUTO_YTM = booleanPreferencesKey("auto_ytm")
        val IDLE_MINS = intPreferencesKey("idle_mins")
        val ODOMETER_KM = doublePreferencesKey("odometer_km")
        val LAST_OIL_KM = doublePreferencesKey("last_oil_km")
        val OIL_INTERVAL_KM = intPreferencesKey("oil_interval_km")
        val OIL_CONFIGURED = booleanPreferencesKey("oil_configured")
        val OTA_REPO_URL = stringPreferencesKey("ota_repo_url")
        val EXTRA_THIRD_PAGE = booleanPreferencesKey("extra_third_page")
        val AI_PROVIDER = stringPreferencesKey("ai_provider")
        val AI_GEMINI_MODEL = stringPreferencesKey("ai_gemini_model")
        val AI_VOICE_NAME = stringPreferencesKey("ai_voice_name")
        val AI_ARABIC_STYLE = stringPreferencesKey("ai_arabic_style")
        val AI_CUSTOM_BASE_URL = stringPreferencesKey("ai_custom_base_url")
        val AI_CUSTOM_MODEL = stringPreferencesKey("ai_custom_model")
        val TIRE_CHANGE_KM = doublePreferencesKey("tire_change_km")
        val TIRE_INTERVAL_KM = intPreferencesKey("tire_interval_km")
        val FAHAS_EXP_MS = longPreferencesKey("fahas_exp_ms")
        val INS_EXP_MS = longPreferencesKey("ins_exp_ms")
        val ISTIMARA_EXP_MS = longPreferencesKey("istimara_exp_ms")
        val BATTERY_EXP_MS = longPreferencesKey("battery_exp_ms")
        val LICENSE_EXP_MS = longPreferencesKey("license_exp_ms")
        val CURRENCY_CODE = stringPreferencesKey("currency_code")
        val PRAYER_ALERT_STYLE = stringPreferencesKey("prayer_alert_style")
        val ALERT_VOICE_GENDER = stringPreferencesKey("alert_voice_gender")
        val IQAMAH_ALERT_ENABLED = booleanPreferencesKey("iqamah_alert_enabled")
        val PRE_AZAN_10M_ALERT = booleanPreferencesKey("pre_azan_10m_alert")
        val OVERSPEED_VOICE_ALERT = booleanPreferencesKey("overspeed_voice_alert")
        val NIGHT_DIM_AUTO = booleanPreferencesKey("night_dim_auto")
        val NIGHT_DIM_LEVEL = floatPreferencesKey("night_dim_level")
        val HOME_ADDR = stringPreferencesKey("home_addr")
        val HOME_LAT = doublePreferencesKey("home_lat")
        val HOME_LON = doublePreferencesKey("home_lon")
        val WORK_ADDR = stringPreferencesKey("work_addr")
        val WORK_LAT = doublePreferencesKey("work_lat")
        val WORK_LON = doublePreferencesKey("work_lon")
        val REST_ALERT_MINS = intPreferencesKey("rest_alert_mins")
        val PARKED_LAT = doublePreferencesKey("parked_lat")
        val PARKED_LON = doublePreferencesKey("parked_lon")
        val PARKED_TIME_MS = longPreferencesKey("parked_time_ms")
        val PARKED_CITY = stringPreferencesKey("parked_city")
        val TASBEEH_KEY_CODE = intPreferencesKey("tasbeeh_key_code")
        val TASBEEH_KEY_LABEL = stringPreferencesKey("tasbeeh_key_label")
        val TASBEEH_SOUND = booleanPreferencesKey("tasbeeh_sound")
        val P1_LEFT_COL = floatPreferencesKey("p1_left_col")
        val P1_MID_COL = floatPreferencesKey("p1_mid_col")
        val P1_SPEED_CAR = floatPreferencesKey("p1_speed_car")
        val P1_MAP_PRAYER = floatPreferencesKey("p1_map_prayer")
        val P1_RIGHT_TOP = floatPreferencesKey("p1_right_top")
        val P1_WEATHER_TASBEEH = floatPreferencesKey("p1_weather_tasbeeh")
        val P1_PODS_MUSIC = floatPreferencesKey("p1_pods_music")
        val P2_HORIZ_SPLIT = floatPreferencesKey("p2_horiz_split")
        val P3_HORIZ_SPLIT = floatPreferencesKey("p3_horiz_split")
        val SS_SHOW_DATE = booleanPreferencesKey("ss_show_date")
        val SS_SHOW_SPEED = booleanPreferencesKey("ss_show_speed")
        val SS_SHOW_WATCH = booleanPreferencesKey("ss_show_watch")
        val SS_SHOW_SPEED_LIMIT = booleanPreferencesKey("ss_show_speed_limit")
        val SS_SHOW_TELEMETRY = booleanPreferencesKey("ss_show_telemetry")
        val SS_SHOW_LIVE_NAV = booleanPreferencesKey("ss_show_live_nav")
        val SS_SHOW_PODS = booleanPreferencesKey("ss_show_pods")
        val SS_SHOW_PRAYER = booleanPreferencesKey("ss_show_prayer")
        val MAIN_SHOW_SPEED_BOX = booleanPreferencesKey("main_show_speed_box")
        val MAIN_SHOW_CAR_PHOTO = booleanPreferencesKey("main_show_car_photo")
        val MAIN_SHOW_OIL_BAR = booleanPreferencesKey("main_show_oil_bar")
        val MAIN_SHOW_PRAYER = booleanPreferencesKey("main_show_prayer")
        val MAIN_SHOW_MAP = booleanPreferencesKey("main_show_map")
        val MAIN_SHOW_WEATHER = booleanPreferencesKey("main_show_weather")
        val MAIN_SHOW_TASBEEH = booleanPreferencesKey("main_show_tasbeeh")
        val MAIN_SHOW_PODS = booleanPreferencesKey("main_show_pods")
        val MAIN_SHOW_MUSIC = booleanPreferencesKey("main_show_music")
        val MAIN_SHOW_LIVE_NAV = booleanPreferencesKey("main_show_live_nav")
    }

    val state: Flow<CockpitPrefs> = context.dataStore.data.map { p ->
        CockpitPrefs(
            isArabic = p[Keys.IS_ARABIC] ?: true,
            onboardingDone = p[Keys.ONBOARDING_DONE] ?: false,
            ownerNameAr = p[Keys.OWNER_AR] ?: "أهلاً بك، د. أمين",
            ownerNameEn = p[Keys.OWNER_EN] ?: "Welcome, Dr. Amin",
            carName = p[Keys.CAR_NAME] ?: "HAVAL H9",
            carPhotoPath = p[Keys.CAR_PHOTO_PATH] ?: "",
            carPhotoVersion = p[Keys.CAR_PHOTO_VER] ?: 0L,
            preferredNavApp = p[Keys.NAV_APP] ?: "GOOGLE_MAPS",
            customNavPackage = p[Keys.CUSTOM_NAV_PKG] ?: "com.google.android.apps.maps",
            customNavLabel = p[Keys.CUSTOM_NAV_LABEL] ?: "Google Maps",
            mapWidgetId = p[Keys.MAP_WIDGET_ID] ?: -1,
            preferredMediaPkg = p[Keys.MEDIA_PKG] ?: "com.google.android.apps.youtube.music",
            prayerMethod = p[Keys.PRAYER_METHOD] ?: "UMM_AL_QURA",
            prayerAsrHanafi = p[Keys.PRAYER_HANAFI] ?: false,
            prayerVoiceAlerts = p[Keys.PRAYER_VOICE] ?: true,
            prayerOffsets = parseOffsets(p[Keys.PRAYER_OFFSETS]),
            useGpsLocation = p[Keys.USE_GPS] ?: true,
            manualCityName = p[Keys.CITY_NAME] ?: "جدة",
            manualLat = p[Keys.MANUAL_LAT] ?: 21.4858,
            manualLon = p[Keys.MANUAL_LON] ?: 39.1925,
            moeWesternRegion = p[Keys.MOE_WESTERN] ?: true,
            pod0CustomEnabled = p[Keys.POD0_CUSTOM_ON] ?: false,
            pod0CustomTitle = p[Keys.POD0_CUSTOM_TITLE] ?: "",
            pod0CustomTargetMs = p[Keys.POD0_CUSTOM_MS] ?: 0L,
            pod1CustomEnabled = p[Keys.POD1_CUSTOM_ON] ?: false,
            pod1CustomTitle = p[Keys.POD1_CUSTOM_TITLE] ?: "",
            pod1CustomTargetMs = p[Keys.POD1_CUSTOM_MS] ?: 0L,
            speedLimitKmh = p[Keys.SPEED_LIMIT] ?: 125,
            useMph = p[Keys.USE_MPH] ?: false,
            accentHex = p[Keys.ACCENT_HEX] ?: 0xFFE5B85BL,
            glassAlpha = p[Keys.GLASS_ALPHA] ?: 0.62f,
            adaptiveSunsetDimming = p[Keys.ADAPTIVE_DIM] ?: true,
            inclinometerEnabled = p[Keys.INCLINOMETER] ?: true,
            startupDuaEnabled = p[Keys.STARTUP_DUA] ?: true,
            autoResumeYtMusic = p[Keys.AUTO_YTM] ?: false,
            idleTimeoutMinutes = p[Keys.IDLE_MINS] ?: 3,
            odometerKm = p[Keys.ODOMETER_KM] ?: 0.0,
            lastOilChangeKm = p[Keys.LAST_OIL_KM] ?: 0.0,
            oilIntervalKm = p[Keys.OIL_INTERVAL_KM] ?: 10000,
            oilConfigured = p[Keys.OIL_CONFIGURED] ?: false,
            otaRepoUrl = p[Keys.OTA_REPO_URL] ?: "",
            extraThirdPage = p[Keys.EXTRA_THIRD_PAGE] ?: false,
            aiProvider = p[Keys.AI_PROVIDER] ?: "GEMINI_LIVE",
            aiGeminiModel = p[Keys.AI_GEMINI_MODEL] ?: "gemini-3.8-live",
            aiVoiceName = p[Keys.AI_VOICE_NAME] ?: "Aoede",
            aiArabicStyle = p[Keys.AI_ARABIC_STYLE] ?: "FUSHA",
            aiCustomBaseUrl = p[Keys.AI_CUSTOM_BASE_URL] ?: "https://api.openai.com/v1",
            aiCustomModel = p[Keys.AI_CUSTOM_MODEL] ?: "gpt-4o-mini",
            tireChangeKm = p[Keys.TIRE_CHANGE_KM] ?: 0.0,
            tireIntervalKm = p[Keys.TIRE_INTERVAL_KM] ?: 50000,
            fahasExpiryMs = p[Keys.FAHAS_EXP_MS] ?: 0L,
            insuranceExpiryMs = p[Keys.INS_EXP_MS] ?: 0L,
            istimaraExpiryMs = p[Keys.ISTIMARA_EXP_MS] ?: 0L,
            batteryExpiryMs = p[Keys.BATTERY_EXP_MS] ?: 0L,
            licenseExpiryMs = p[Keys.LICENSE_EXP_MS] ?: 0L,
            currencyCode = p[Keys.CURRENCY_CODE] ?: "SAR",
            prayerAlertStyle = p[Keys.PRAYER_ALERT_STYLE] ?: "AZAN_MP3",
            alertVoiceGender = p[Keys.ALERT_VOICE_GENDER] ?: "FEMALE",
            iqamahAlertEnabled = p[Keys.IQAMAH_ALERT_ENABLED] ?: true,
            preAzan10MinAlert = p[Keys.PRE_AZAN_10M_ALERT] ?: true,
            overspeedVoiceAlert = p[Keys.OVERSPEED_VOICE_ALERT] ?: false,
            nightDimAuto = p[Keys.NIGHT_DIM_AUTO] ?: false,
            nightDimLevel = p[Keys.NIGHT_DIM_LEVEL] ?: 0.35f,
            homeAddress = p[Keys.HOME_ADDR] ?: "",
            homeLat = p[Keys.HOME_LAT] ?: 0.0,
            homeLon = p[Keys.HOME_LON] ?: 0.0,
            workAddress = p[Keys.WORK_ADDR] ?: "",
            workLat = p[Keys.WORK_LAT] ?: 0.0,
            workLon = p[Keys.WORK_LON] ?: 0.0,
            restAlertMinutes = p[Keys.REST_ALERT_MINS] ?: 90,
            parkedLat = p[Keys.PARKED_LAT] ?: 0.0,
            parkedLon = p[Keys.PARKED_LON] ?: 0.0,
            parkedTimeMs = p[Keys.PARKED_TIME_MS] ?: 0L,
            parkedCity = p[Keys.PARKED_CITY] ?: "",
            tasbeehKeyCode = p[Keys.TASBEEH_KEY_CODE] ?: KeyEvent.KEYCODE_MEDIA_NEXT,
            tasbeehKeyLabel = p[Keys.TASBEEH_KEY_LABEL] ?: "MEDIA_NEXT",
            tasbeehSoundEnabled = p[Keys.TASBEEH_SOUND] ?: true,
            p1LeftColWeight = p[Keys.P1_LEFT_COL] ?: 0.28f,
            p1MidColWeight = p[Keys.P1_MID_COL] ?: 0.44f,
            p1SpeedCarSplit = p[Keys.P1_SPEED_CAR] ?: 0.55f,
            p1MapPrayerSplit = p[Keys.P1_MAP_PRAYER] ?: 0.74f,
            p1RightTopSplit = p[Keys.P1_RIGHT_TOP] ?: 0.56f,
            p1WeatherTasbeehSplit = p[Keys.P1_WEATHER_TASBEEH] ?: 0.62f,
            p1PodsMusicSplit = p[Keys.P1_PODS_MUSIC] ?: 0.42f,
            p2HorizSplit = p[Keys.P2_HORIZ_SPLIT] ?: 0.50f,
            p3HorizSplit = p[Keys.P3_HORIZ_SPLIT] ?: 0.50f,
            ssShowDate = p[Keys.SS_SHOW_DATE] ?: true,
            ssShowSpeedometer = p[Keys.SS_SHOW_SPEED] ?: true,
            ssShowWatch = p[Keys.SS_SHOW_WATCH] ?: true,
            ssShowSpeedLimit = p[Keys.SS_SHOW_SPEED_LIMIT] ?: true,
            ssShowTelemetryDials = p[Keys.SS_SHOW_TELEMETRY] ?: true,
            ssShowLiveNav = p[Keys.SS_SHOW_LIVE_NAV] ?: true,
            ssShowPods = p[Keys.SS_SHOW_PODS] ?: true,
            ssShowPrayer = p[Keys.SS_SHOW_PRAYER] ?: true,
            mainShowSpeedBox = p[Keys.MAIN_SHOW_SPEED_BOX] ?: true,
            mainShowCarPhoto = p[Keys.MAIN_SHOW_CAR_PHOTO] ?: true,
            mainShowOilBar = p[Keys.MAIN_SHOW_OIL_BAR] ?: true,
            mainShowPrayer = p[Keys.MAIN_SHOW_PRAYER] ?: true,
            mainShowMap = p[Keys.MAIN_SHOW_MAP] ?: true,
            mainShowWeather = p[Keys.MAIN_SHOW_WEATHER] ?: true,
            mainShowTasbeeh = p[Keys.MAIN_SHOW_TASBEEH] ?: true,
            mainShowPods = p[Keys.MAIN_SHOW_PODS] ?: true,
            mainShowMusic = p[Keys.MAIN_SHOW_MUSIC] ?: true,
            mainShowLiveNav = p[Keys.MAIN_SHOW_LIVE_NAV] ?: true
        )
    }

    private fun parseOffsets(raw: String?): List<Int> {
        if (raw.isNullOrBlank()) return listOf(0, 0, 0, 0, 0)
        val list = raw.split(",").map { it.trim().toIntOrNull()?.coerceIn(-15, 15) ?: 0 }
        return List(5) { idx -> list.getOrElse(idx) { 0 } }
    }

    suspend fun toggleLanguage() { context.dataStore.edit { p -> p[Keys.IS_ARABIC] = !(p[Keys.IS_ARABIC] ?: true) } }
    suspend fun setArabic(isAr: Boolean) { context.dataStore.edit { p -> p[Keys.IS_ARABIC] = isAr } }

    suspend fun saveProfileAndFinishOnboarding(ownerAr: String, ownerEn: String, carName: String, navApp: String, startupDua: Boolean) {
        context.dataStore.edit { p ->
            if (ownerAr.isNotBlank()) p[Keys.OWNER_AR] = ownerAr.trim()
            if (ownerEn.isNotBlank()) p[Keys.OWNER_EN] = ownerEn.trim()
            if (carName.isNotBlank()) p[Keys.CAR_NAME] = carName.trim()
            p[Keys.NAV_APP] = navApp
            p[Keys.STARTUP_DUA] = startupDua
            p[Keys.ONBOARDING_DONE] = true
        }
    }

    suspend fun updateProfile(ownerAr: String, ownerEn: String, carName: String) {
        context.dataStore.edit { p ->
            if (ownerAr.isNotBlank()) p[Keys.OWNER_AR] = ownerAr.trim()
            if (ownerEn.isNotBlank()) p[Keys.OWNER_EN] = ownerEn.trim()
            if (carName.isNotBlank()) p[Keys.CAR_NAME] = carName.trim()
        }
    }

    suspend fun setCarPhotoPath(path: String) {
        context.dataStore.edit { p ->
            p[Keys.CAR_PHOTO_PATH] = path
            p[Keys.CAR_PHOTO_VER] = System.currentTimeMillis()
        }
    }

    suspend fun setPreferredNavApp(navApp: String) {
        context.dataStore.edit { p ->
            p[Keys.NAV_APP] = navApp
            if (navApp == "WAZE") {
                p[Keys.CUSTOM_NAV_PKG] = "com.waze"
                p[Keys.CUSTOM_NAV_LABEL] = "Waze"
            } else {
                p[Keys.CUSTOM_NAV_PKG] = "com.google.android.apps.maps"
                p[Keys.CUSTOM_NAV_LABEL] = "Google Maps"
            }
        }
    }

    suspend fun setCustomNavApp(pkg: String, label: String) {
        context.dataStore.edit { p ->
            p[Keys.CUSTOM_NAV_PKG] = pkg
            p[Keys.CUSTOM_NAV_LABEL] = label
            p[Keys.NAV_APP] = if (pkg == "com.waze") "WAZE" else "GOOGLE_MAPS"
        }
    }

    suspend fun setMapWidgetId(id: Int) { context.dataStore.edit { p -> p[Keys.MAP_WIDGET_ID] = id } }
    suspend fun setPreferredMediaPkg(pkg: String) { context.dataStore.edit { p -> p[Keys.MEDIA_PKG] = pkg } }
    suspend fun setPrayerMethod(methodId: String) { context.dataStore.edit { p -> p[Keys.PRAYER_METHOD] = methodId } }
    suspend fun setPrayerVoiceAlerts(enabled: Boolean) { context.dataStore.edit { p -> p[Keys.PRAYER_VOICE] = enabled } }
    suspend fun setPrayerHanafi(hanafi: Boolean) { context.dataStore.edit { p -> p[Keys.PRAYER_HANAFI] = hanafi } }

    suspend fun adjustPrayerOffset(index: Int, delta: Int) {
        if (index !in 0..4) return
        context.dataStore.edit { p ->
            val cur = parseOffsets(p[Keys.PRAYER_OFFSETS]).toMutableList()
            cur[index] = (cur[index] + delta).coerceIn(-15, 15)
            p[Keys.PRAYER_OFFSETS] = cur.joinToString(",")
        }
    }

    suspend fun resetPrayerOffsets() { context.dataStore.edit { p -> p[Keys.PRAYER_OFFSETS] = "0,0,0,0,0" } }
    suspend fun setUseGpsLocation(useGps: Boolean) { context.dataStore.edit { p -> p[Keys.USE_GPS] = useGps } }

    suspend fun setManualCity(name: String, lat: Double, lon: Double) {
        context.dataStore.edit { p ->
            p[Keys.CITY_NAME] = name
            p[Keys.MANUAL_LAT] = lat
            p[Keys.MANUAL_LON] = lon
        }
    }

    suspend fun setMoeWesternRegion(western: Boolean) { context.dataStore.edit { p -> p[Keys.MOE_WESTERN] = western } }

    suspend fun setCustomPod(index: Int, enabled: Boolean, title: String, targetMs: Long) {
        context.dataStore.edit { p ->
            if (index == 0) {
                p[Keys.POD0_CUSTOM_ON] = enabled
                p[Keys.POD0_CUSTOM_TITLE] = title
                p[Keys.POD0_CUSTOM_MS] = targetMs
            } else {
                p[Keys.POD1_CUSTOM_ON] = enabled
                p[Keys.POD1_CUSTOM_TITLE] = title
                p[Keys.POD1_CUSTOM_MS] = targetMs
            }
        }
    }

    suspend fun setSpeedLimit(limit: Int) { context.dataStore.edit { p -> p[Keys.SPEED_LIMIT] = limit.coerceIn(60, 220) } }
    suspend fun setUseMph(mph: Boolean) { context.dataStore.edit { p -> p[Keys.USE_MPH] = mph } }
    suspend fun setAccentHex(hex: Long) { context.dataStore.edit { p -> p[Keys.ACCENT_HEX] = hex } }
    suspend fun setGlassAlpha(alpha: Float) { context.dataStore.edit { p -> p[Keys.GLASS_ALPHA] = alpha.coerceIn(0.35f, 0.90f) } }
    suspend fun setAdaptiveDim(enabled: Boolean) { context.dataStore.edit { p -> p[Keys.ADAPTIVE_DIM] = enabled } }
    suspend fun setInclinometer(enabled: Boolean) { context.dataStore.edit { p -> p[Keys.INCLINOMETER] = enabled } }
    suspend fun setStartupDua(enabled: Boolean) { context.dataStore.edit { p -> p[Keys.STARTUP_DUA] = enabled } }
    suspend fun setAutoResumeMusic(enabled: Boolean) { context.dataStore.edit { p -> p[Keys.AUTO_YTM] = enabled } }
    suspend fun setExtraThirdPage(enabled: Boolean) { context.dataStore.edit { p -> p[Keys.EXTRA_THIRD_PAGE] = enabled } }
    suspend fun setOtaRepoUrl(url: String) { context.dataStore.edit { p -> p[Keys.OTA_REPO_URL] = url.trim() } }
    suspend fun setIdleTimeoutMinutes(mins: Int) { context.dataStore.edit { p -> p[Keys.IDLE_MINS] = mins.coerceIn(0, 15) } }

    suspend fun setAiConfig(
        provider: String,
        geminiModel: String,
        voiceName: String,
        arabicStyle: String,
        customBaseUrl: String,
        customModel: String
    ) {
        context.dataStore.edit { p ->
            p[Keys.AI_PROVIDER] = provider
            if (geminiModel.isNotBlank()) p[Keys.AI_GEMINI_MODEL] = geminiModel.trim()
            if (voiceName.isNotBlank()) p[Keys.AI_VOICE_NAME] = voiceName.trim()
            if (arabicStyle.isNotBlank()) p[Keys.AI_ARABIC_STYLE] = arabicStyle.trim()
            if (customBaseUrl.isNotBlank()) p[Keys.AI_CUSTOM_BASE_URL] = customBaseUrl.trim()
            if (customModel.isNotBlank()) p[Keys.AI_CUSTOM_MODEL] = customModel.trim()
        }
    }

    suspend fun saveOilMaintenance(odometerKm: Double, lastOilKm: Double, intervalKm: Int) {
        context.dataStore.edit { p ->
            p[Keys.ODOMETER_KM] = odometerKm.coerceAtLeast(0.0)
            p[Keys.LAST_OIL_KM] = lastOilKm.coerceAtLeast(0.0)
            p[Keys.OIL_INTERVAL_KM] = intervalKm.coerceIn(1000, 50000)
            p[Keys.OIL_CONFIGURED] = true
        }
    }

    suspend fun saveTireMaintenance(tireChangeKm: Double, intervalKm: Int) {
        context.dataStore.edit { p ->
            p[Keys.TIRE_CHANGE_KM] = tireChangeKm.coerceAtLeast(0.0)
            p[Keys.TIRE_INTERVAL_KM] = intervalKm.coerceIn(10000, 120000)
        }
    }

    suspend fun saveDocumentExpiry(docType: String, expiryMs: Long) {
        context.dataStore.edit { p ->
            when (docType) {
                "FAHAS" -> p[Keys.FAHAS_EXP_MS] = expiryMs
                "INSURANCE" -> p[Keys.INS_EXP_MS] = expiryMs
                "ISTIMARA" -> p[Keys.ISTIMARA_EXP_MS] = expiryMs
                "BATTERY" -> p[Keys.BATTERY_EXP_MS] = expiryMs
                "LICENSE" -> p[Keys.LICENSE_EXP_MS] = expiryMs
            }
        }
    }

    suspend fun setPrayerAlertStyle(style: String) {
        context.dataStore.edit { p -> p[Keys.PRAYER_ALERT_STYLE] = if (style == "VOICE_ALERT") "VOICE_ALERT" else "AZAN_MP3" }
    }

    suspend fun setAlertVoiceGender(gender: String) {
        context.dataStore.edit { p -> p[Keys.ALERT_VOICE_GENDER] = if (gender == "MALE") "MALE" else "FEMALE" }
    }

    suspend fun setIqamahAlertEnabled(enabled: Boolean) {
        context.dataStore.edit { p -> p[Keys.IQAMAH_ALERT_ENABLED] = enabled }
    }

    suspend fun setPreAzan10MinAlert(enabled: Boolean) {
        context.dataStore.edit { p -> p[Keys.PRE_AZAN_10M_ALERT] = enabled }
    }

    suspend fun setOverspeedVoiceAlert(enabled: Boolean) {
        context.dataStore.edit { p -> p[Keys.OVERSPEED_VOICE_ALERT] = enabled }
    }

    suspend fun setCurrencyCode(code: String) {
        val clean = code.trim().uppercase().take(6).ifBlank { "SAR" }
        context.dataStore.edit { p -> p[Keys.CURRENCY_CODE] = clean }
    }

    suspend fun updateOdometerIfHigher(km: Double) {
        if (km <= 0.0) return
        context.dataStore.edit { p ->
            val cur = p[Keys.ODOMETER_KM] ?: 0.0
            if (km > cur) p[Keys.ODOMETER_KM] = km
        }
    }

    suspend fun setNightDimAuto(enabled: Boolean) { context.dataStore.edit { p -> p[Keys.NIGHT_DIM_AUTO] = enabled } }
    suspend fun setNightDimLevel(level: Float) { context.dataStore.edit { p -> p[Keys.NIGHT_DIM_LEVEL] = level.coerceIn(0.15f, 0.60f) } }

    suspend fun saveQuickPlace(slot: String, address: String, lat: Double, lon: Double) {
        context.dataStore.edit { p ->
            if (slot == "HOME") {
                p[Keys.HOME_ADDR] = address.trim()
                p[Keys.HOME_LAT] = lat
                p[Keys.HOME_LON] = lon
            } else {
                p[Keys.WORK_ADDR] = address.trim()
                p[Keys.WORK_LAT] = lat
                p[Keys.WORK_LON] = lon
            }
        }
    }

    suspend fun setRestAlertMinutes(mins: Int) { context.dataStore.edit { p -> p[Keys.REST_ALERT_MINS] = mins.coerceIn(0, 240) } }

    suspend fun saveParkingPin(lat: Double, lon: Double, city: String) {
        context.dataStore.edit { p ->
            p[Keys.PARKED_LAT] = lat
            p[Keys.PARKED_LON] = lon
            p[Keys.PARKED_TIME_MS] = System.currentTimeMillis()
            p[Keys.PARKED_CITY] = city
        }
    }

    suspend fun setTasbeehKey(keyCode: Int, label: String) {
        context.dataStore.edit { p ->
            p[Keys.TASBEEH_KEY_CODE] = keyCode
            p[Keys.TASBEEH_KEY_LABEL] = label
        }
    }

    suspend fun setTasbeehSound(enabled: Boolean) {
        context.dataStore.edit { p -> p[Keys.TASBEEH_SOUND] = enabled }
    }

    suspend fun updatePage1Columns(leftWeight: Float, midWeight: Float) {
        val l = leftWeight.coerceIn(0.20f, 0.44f)
        val m = midWeight.coerceIn(0.26f, (0.80f - l).coerceAtLeast(0.26f))
        context.dataStore.edit { p ->
            p[Keys.P1_LEFT_COL] = l
            p[Keys.P1_MID_COL] = m
        }
    }

    suspend fun updatePage1SpeedCarSplit(ratio: Float) {
        context.dataStore.edit { p -> p[Keys.P1_SPEED_CAR] = ratio.coerceIn(0.38f, 0.72f) }
    }

    suspend fun updatePage1MapPrayerSplit(ratio: Float) {
        context.dataStore.edit { p -> p[Keys.P1_MAP_PRAYER] = ratio.coerceIn(0.45f, 0.82f) }
    }

    suspend fun updatePage1RightTopSplit(ratio: Float) {
        context.dataStore.edit { p -> p[Keys.P1_RIGHT_TOP] = ratio.coerceIn(0.32f, 0.72f) }
    }

    suspend fun updatePage1WeatherTasbeehSplit(ratio: Float) {
        context.dataStore.edit { p -> p[Keys.P1_WEATHER_TASBEEH] = ratio.coerceIn(0.32f, 0.75f) }
    }

    suspend fun updatePage1PodsMusicSplit(ratio: Float) {
        context.dataStore.edit { p -> p[Keys.P1_PODS_MUSIC] = ratio.coerceIn(0.24f, 0.68f) }
    }

    suspend fun updatePage2Split(ratio: Float) {
        context.dataStore.edit { p -> p[Keys.P2_HORIZ_SPLIT] = ratio.coerceIn(0.28f, 0.72f) }
    }

    suspend fun updatePage3Split(ratio: Float) {
        context.dataStore.edit { p -> p[Keys.P3_HORIZ_SPLIT] = ratio.coerceIn(0.28f, 0.72f) }
    }

    suspend fun setVisibilityFlag(flag: String, visible: Boolean) {
        context.dataStore.edit { p ->
            when (flag) {
                "ssShowDate" -> p[Keys.SS_SHOW_DATE] = visible
                "ssShowSpeedometer" -> p[Keys.SS_SHOW_SPEED] = visible
                "ssShowWatch" -> p[Keys.SS_SHOW_WATCH] = visible
                "ssShowSpeedLimit" -> p[Keys.SS_SHOW_SPEED_LIMIT] = visible
                "ssShowTelemetryDials" -> p[Keys.SS_SHOW_TELEMETRY] = visible
                "ssShowLiveNav" -> p[Keys.SS_SHOW_LIVE_NAV] = visible
                "ssShowPods" -> p[Keys.SS_SHOW_PODS] = visible
                "ssShowPrayer" -> p[Keys.SS_SHOW_PRAYER] = visible
                "mainShowSpeedBox" -> p[Keys.MAIN_SHOW_SPEED_BOX] = visible
                "mainShowCarPhoto" -> p[Keys.MAIN_SHOW_CAR_PHOTO] = visible
                "mainShowOilBar" -> p[Keys.MAIN_SHOW_OIL_BAR] = visible
                "mainShowPrayer" -> p[Keys.MAIN_SHOW_PRAYER] = visible
                "mainShowMap" -> p[Keys.MAIN_SHOW_MAP] = visible
                "mainShowWeather" -> p[Keys.MAIN_SHOW_WEATHER] = visible
                "mainShowTasbeeh" -> p[Keys.MAIN_SHOW_TASBEEH] = visible
                "mainShowPods" -> p[Keys.MAIN_SHOW_PODS] = visible
                "mainShowMusic" -> p[Keys.MAIN_SHOW_MUSIC] = visible
                "mainShowLiveNav" -> p[Keys.MAIN_SHOW_LIVE_NAV] = visible
            }
        }
    }

    suspend fun resetVisibilityFlags(screensaverOnly: Boolean) {
        context.dataStore.edit { p ->
            if (screensaverOnly) {
            p[Keys.SS_SHOW_DATE] = true
            p[Keys.SS_SHOW_SPEED] = true
            p[Keys.SS_SHOW_WATCH] = true
            p[Keys.SS_SHOW_SPEED_LIMIT] = true
            p[Keys.SS_SHOW_TELEMETRY] = true
            p[Keys.SS_SHOW_LIVE_NAV] = true
            p[Keys.SS_SHOW_PODS] = true
            p[Keys.SS_SHOW_PRAYER] = true
            } else {
            p[Keys.MAIN_SHOW_SPEED_BOX] = true
            p[Keys.MAIN_SHOW_CAR_PHOTO] = true
            p[Keys.MAIN_SHOW_OIL_BAR] = true
            p[Keys.MAIN_SHOW_PRAYER] = true
            p[Keys.MAIN_SHOW_MAP] = true
            p[Keys.MAIN_SHOW_WEATHER] = true
            p[Keys.MAIN_SHOW_TASBEEH] = true
            p[Keys.MAIN_SHOW_PODS] = true
            p[Keys.MAIN_SHOW_MUSIC] = true
            p[Keys.MAIN_SHOW_LIVE_NAV] = true
            }
        }
    }

    suspend fun resetAllLayoutWeights() {
        context.dataStore.edit { p ->
            p[Keys.P1_LEFT_COL] = 0.28f
            p[Keys.P1_MID_COL] = 0.44f
            p[Keys.P1_SPEED_CAR] = 0.55f
            p[Keys.P1_MAP_PRAYER] = 0.74f
            p[Keys.P1_RIGHT_TOP] = 0.56f
            p[Keys.P1_WEATHER_TASBEEH] = 0.62f
            p[Keys.P1_PODS_MUSIC] = 0.42f
            p[Keys.P2_HORIZ_SPLIT] = 0.50f
            p[Keys.P3_HORIZ_SPLIT] = 0.50f
        }
    }

    suspend fun markOilChangedNow() {
        context.dataStore.edit { p ->
            p[Keys.LAST_OIL_KM] = p[Keys.ODOMETER_KM] ?: 0.0
            p[Keys.OIL_CONFIGURED] = true
        }
    }

    suspend fun addOdometerDelta(deltaKm: Double) {
        if (deltaKm <= 0.0 || deltaKm > 20.0) return
        context.dataStore.edit { p ->
            if (p[Keys.OIL_CONFIGURED] == true) {
                p[Keys.ODOMETER_KM] = (p[Keys.ODOMETER_KM] ?: 0.0) + deltaKm
            }
        }
    }

    suspend fun exportJson(): String {
        val c = state.first()
        val o = JSONObject()
        o.put("version", 4)
        o.put("isArabic", c.isArabic)
        o.put("ownerNameAr", c.ownerNameAr)
        o.put("ownerNameEn", c.ownerNameEn)
        o.put("carName", c.carName)
        o.put("carPhotoPath", c.carPhotoPath)
        o.put("preferredNavApp", c.preferredNavApp)
        o.put("customNavPackage", c.customNavPackage)
        o.put("customNavLabel", c.customNavLabel)
        o.put("preferredMediaPkg", c.preferredMediaPkg)
        o.put("prayerMethod", c.prayerMethod)
        o.put("prayerAsrHanafi", c.prayerAsrHanafi)
        o.put("prayerVoiceAlerts", c.prayerVoiceAlerts)
        o.put("prayerOffsets", c.prayerOffsets.joinToString(","))
        o.put("useGpsLocation", c.useGpsLocation)
        o.put("manualCityName", c.manualCityName)
        o.put("manualLat", c.manualLat)
        o.put("manualLon", c.manualLon)
        o.put("moeWesternRegion", c.moeWesternRegion)
        o.put("pod0CustomEnabled", c.pod0CustomEnabled)
        o.put("pod0CustomTitle", c.pod0CustomTitle)
        o.put("pod0CustomTargetMs", c.pod0CustomTargetMs)
        o.put("pod1CustomEnabled", c.pod1CustomEnabled)
        o.put("pod1CustomTitle", c.pod1CustomTitle)
        o.put("pod1CustomTargetMs", c.pod1CustomTargetMs)
        o.put("speedLimitKmh", c.speedLimitKmh)
        o.put("useMph", c.useMph)
        o.put("accentHex", c.accentHex)
        o.put("glassAlpha", c.glassAlpha.toDouble())
        o.put("adaptiveSunsetDimming", c.adaptiveSunsetDimming)
        o.put("inclinometerEnabled", c.inclinometerEnabled)
        o.put("startupDuaEnabled", c.startupDuaEnabled)
        o.put("autoResumeYtMusic", c.autoResumeYtMusic)
        o.put("idleTimeoutMinutes", c.idleTimeoutMinutes)
        o.put("odometerKm", c.odometerKm)
        o.put("lastOilChangeKm", c.lastOilChangeKm)
        o.put("oilIntervalKm", c.oilIntervalKm)
        o.put("oilConfigured", c.oilConfigured)
        o.put("otaRepoUrl", c.otaRepoUrl)
        o.put("extraThirdPage", c.extraThirdPage)
        o.put("aiProvider", c.aiProvider)
        o.put("aiGeminiModel", c.aiGeminiModel)
        o.put("aiVoiceName", c.aiVoiceName)
        o.put("aiArabicStyle", c.aiArabicStyle)
        o.put("aiCustomBaseUrl", c.aiCustomBaseUrl)
        o.put("aiCustomModel", c.aiCustomModel)
        o.put("tireChangeKm", c.tireChangeKm)
        o.put("tireIntervalKm", c.tireIntervalKm)
        o.put("fahasExpiryMs", c.fahasExpiryMs)
        o.put("insuranceExpiryMs", c.insuranceExpiryMs)
        o.put("istimaraExpiryMs", c.istimaraExpiryMs)
        o.put("batteryExpiryMs", c.batteryExpiryMs)
        o.put("licenseExpiryMs", c.licenseExpiryMs)
        o.put("currencyCode", c.currencyCode)
        o.put("prayerAlertStyle", c.prayerAlertStyle)
        o.put("alertVoiceGender", c.alertVoiceGender)
        o.put("iqamahAlertEnabled", c.iqamahAlertEnabled)
        o.put("preAzan10MinAlert", c.preAzan10MinAlert)
        o.put("overspeedVoiceAlert", c.overspeedVoiceAlert)
        o.put("nightDimAuto", c.nightDimAuto)
        o.put("nightDimLevel", c.nightDimLevel.toDouble())
        o.put("homeAddress", c.homeAddress)
        o.put("homeLat", c.homeLat)
        o.put("homeLon", c.homeLon)
        o.put("workAddress", c.workAddress)
        o.put("workLat", c.workLat)
        o.put("workLon", c.workLon)
        o.put("restAlertMinutes", c.restAlertMinutes)
        o.put("tasbeehKeyCode", c.tasbeehKeyCode)
        o.put("tasbeehKeyLabel", c.tasbeehKeyLabel)
        o.put("tasbeehSoundEnabled", c.tasbeehSoundEnabled)
        o.put("p1LeftColWeight", c.p1LeftColWeight.toDouble())
        o.put("p1MidColWeight", c.p1MidColWeight.toDouble())
        o.put("p1SpeedCarSplit", c.p1SpeedCarSplit.toDouble())
        o.put("p1MapPrayerSplit", c.p1MapPrayerSplit.toDouble())
        o.put("p1RightTopSplit", c.p1RightTopSplit.toDouble())
        o.put("p1WeatherTasbeehSplit", c.p1WeatherTasbeehSplit.toDouble())
        o.put("p1PodsMusicSplit", c.p1PodsMusicSplit.toDouble())
        o.put("p2HorizSplit", c.p2HorizSplit.toDouble())
        o.put("p3HorizSplit", c.p3HorizSplit.toDouble())
        o.put("ssShowDate", c.ssShowDate)
        o.put("ssShowSpeedometer", c.ssShowSpeedometer)
        o.put("ssShowWatch", c.ssShowWatch)
        o.put("ssShowSpeedLimit", c.ssShowSpeedLimit)
        o.put("ssShowTelemetryDials", c.ssShowTelemetryDials)
        o.put("ssShowLiveNav", c.ssShowLiveNav)
        o.put("ssShowPods", c.ssShowPods)
        o.put("ssShowPrayer", c.ssShowPrayer)
        o.put("mainShowSpeedBox", c.mainShowSpeedBox)
        o.put("mainShowCarPhoto", c.mainShowCarPhoto)
        o.put("mainShowOilBar", c.mainShowOilBar)
        o.put("mainShowPrayer", c.mainShowPrayer)
        o.put("mainShowMap", c.mainShowMap)
        o.put("mainShowWeather", c.mainShowWeather)
        o.put("mainShowTasbeeh", c.mainShowTasbeeh)
        o.put("mainShowPods", c.mainShowPods)
        o.put("mainShowMusic", c.mainShowMusic)
        o.put("mainShowLiveNav", c.mainShowLiveNav)
        val fuelStore = FuelLogStore(context)
        o.put("masterBackupVersion", 3)
        o.put("savedAtMs", System.currentTimeMillis())
        o.put("fuelLogs", fuelStore.exportJsonArray())
        o.put("fuelCurrency", fuelStore.getCurrency())
        o.put("trips", TripHistoryStore(context).exportJsonArray())
        val tStore = TasbeehStore(context)
        o.put("tasbeeh", tStore.exportJsonObject())
        o.put("tasbeehRawPrefs", tStore.exportRawPrefsJson())
        o.put("weatherCities", WeatherCityStore(context).exportJsonArray())
        encodeCompactCarPhoto(c.carPhotoPath)?.let { o.put("carPhotoBase64", it) }
        return o.toString(2)
    }

    suspend fun importJson(raw: String): Boolean {
        return try {
            val root = JSONObject(raw)
            val o = if (root.has("prefs") && root.optJSONObject("prefs") != null) {
                root.getJSONObject("prefs")
            } else {
                root
            }
            context.dataStore.edit { p ->
                if (o.has("isArabic")) p[Keys.IS_ARABIC] = o.getBoolean("isArabic")
                if (o.has("ownerNameAr")) p[Keys.OWNER_AR] = o.getString("ownerNameAr")
                if (o.has("ownerNameEn")) p[Keys.OWNER_EN] = o.getString("ownerNameEn")
                if (o.has("carName")) p[Keys.CAR_NAME] = o.getString("carName")
                if (o.has("preferredNavApp")) p[Keys.NAV_APP] = o.getString("preferredNavApp")
                if (o.has("customNavPackage")) p[Keys.CUSTOM_NAV_PKG] = o.getString("customNavPackage")
                if (o.has("customNavLabel")) p[Keys.CUSTOM_NAV_LABEL] = o.getString("customNavLabel")
                if (o.has("preferredMediaPkg")) p[Keys.MEDIA_PKG] = o.getString("preferredMediaPkg")
                if (o.has("prayerMethod")) p[Keys.PRAYER_METHOD] = o.getString("prayerMethod")
                if (o.has("prayerAsrHanafi")) p[Keys.PRAYER_HANAFI] = o.getBoolean("prayerAsrHanafi")
                if (o.has("prayerVoiceAlerts")) p[Keys.PRAYER_VOICE] = o.getBoolean("prayerVoiceAlerts")
                if (o.has("prayerOffsets")) p[Keys.PRAYER_OFFSETS] = o.getString("prayerOffsets")
                if (o.has("useGpsLocation")) p[Keys.USE_GPS] = o.getBoolean("useGpsLocation")
                if (o.has("manualCityName")) p[Keys.CITY_NAME] = o.getString("manualCityName")
                if (o.has("manualLat")) p[Keys.MANUAL_LAT] = o.getDouble("manualLat")
                if (o.has("manualLon")) p[Keys.MANUAL_LON] = o.getDouble("manualLon")
                if (o.has("moeWesternRegion")) p[Keys.MOE_WESTERN] = o.getBoolean("moeWesternRegion")
                if (o.has("pod0CustomEnabled")) p[Keys.POD0_CUSTOM_ON] = o.getBoolean("pod0CustomEnabled")
                if (o.has("pod0CustomTitle")) p[Keys.POD0_CUSTOM_TITLE] = o.getString("pod0CustomTitle")
                if (o.has("pod0CustomTargetMs")) p[Keys.POD0_CUSTOM_MS] = o.getLong("pod0CustomTargetMs")
                if (o.has("pod1CustomEnabled")) p[Keys.POD1_CUSTOM_ON] = o.getBoolean("pod1CustomEnabled")
                if (o.has("pod1CustomTitle")) p[Keys.POD1_CUSTOM_TITLE] = o.getString("pod1CustomTitle")
                if (o.has("pod1CustomTargetMs")) p[Keys.POD1_CUSTOM_MS] = o.getLong("pod1CustomTargetMs")
                if (o.has("speedLimitKmh")) p[Keys.SPEED_LIMIT] = o.getInt("speedLimitKmh")
                if (o.has("useMph")) p[Keys.USE_MPH] = o.getBoolean("useMph")
                if (o.has("accentHex")) p[Keys.ACCENT_HEX] = o.getLong("accentHex")
                if (o.has("glassAlpha")) p[Keys.GLASS_ALPHA] = o.getDouble("glassAlpha").toFloat()
                if (o.has("adaptiveSunsetDimming")) p[Keys.ADAPTIVE_DIM] = o.getBoolean("adaptiveSunsetDimming")
                if (o.has("inclinometerEnabled")) p[Keys.INCLINOMETER] = o.getBoolean("inclinometerEnabled")
                if (o.has("startupDuaEnabled")) p[Keys.STARTUP_DUA] = o.getBoolean("startupDuaEnabled")
                if (o.has("autoResumeYtMusic")) p[Keys.AUTO_YTM] = o.getBoolean("autoResumeYtMusic")
                if (o.has("idleTimeoutMinutes")) p[Keys.IDLE_MINS] = o.getInt("idleTimeoutMinutes")
                if (o.has("odometerKm")) p[Keys.ODOMETER_KM] = o.getDouble("odometerKm")
                if (o.has("lastOilChangeKm")) p[Keys.LAST_OIL_KM] = o.getDouble("lastOilChangeKm")
                if (o.has("oilIntervalKm")) p[Keys.OIL_INTERVAL_KM] = o.getInt("oilIntervalKm")
                if (o.has("oilConfigured")) p[Keys.OIL_CONFIGURED] = o.getBoolean("oilConfigured")
                if (o.has("otaRepoUrl")) p[Keys.OTA_REPO_URL] = o.getString("otaRepoUrl")
                if (o.has("extraThirdPage")) p[Keys.EXTRA_THIRD_PAGE] = o.getBoolean("extraThirdPage")
                if (o.has("aiProvider")) p[Keys.AI_PROVIDER] = o.getString("aiProvider")
                if (o.has("aiGeminiModel")) p[Keys.AI_GEMINI_MODEL] = o.getString("aiGeminiModel")
                if (o.has("aiVoiceName")) p[Keys.AI_VOICE_NAME] = o.getString("aiVoiceName")
                if (o.has("aiArabicStyle")) p[Keys.AI_ARABIC_STYLE] = o.getString("aiArabicStyle")
                if (o.has("aiCustomBaseUrl")) p[Keys.AI_CUSTOM_BASE_URL] = o.getString("aiCustomBaseUrl")
                if (o.has("aiCustomModel")) p[Keys.AI_CUSTOM_MODEL] = o.getString("aiCustomModel")
                if (o.has("tireChangeKm")) p[Keys.TIRE_CHANGE_KM] = o.getDouble("tireChangeKm")
                if (o.has("tireIntervalKm")) p[Keys.TIRE_INTERVAL_KM] = o.getInt("tireIntervalKm")
                if (o.has("fahasExpiryMs")) p[Keys.FAHAS_EXP_MS] = o.getLong("fahasExpiryMs")
                if (o.has("insuranceExpiryMs")) p[Keys.INS_EXP_MS] = o.getLong("insuranceExpiryMs")
                if (o.has("istimaraExpiryMs")) p[Keys.ISTIMARA_EXP_MS] = o.getLong("istimaraExpiryMs")
                if (o.has("batteryExpiryMs")) p[Keys.BATTERY_EXP_MS] = o.getLong("batteryExpiryMs")
                if (o.has("licenseExpiryMs")) p[Keys.LICENSE_EXP_MS] = o.getLong("licenseExpiryMs")
                if (o.has("currencyCode")) p[Keys.CURRENCY_CODE] = o.getString("currencyCode")
                if (o.has("prayerAlertStyle")) p[Keys.PRAYER_ALERT_STYLE] = o.getString("prayerAlertStyle")
                if (o.has("alertVoiceGender")) p[Keys.ALERT_VOICE_GENDER] = o.getString("alertVoiceGender")
                if (o.has("iqamahAlertEnabled")) p[Keys.IQAMAH_ALERT_ENABLED] = o.getBoolean("iqamahAlertEnabled")
                if (o.has("preAzan10MinAlert")) p[Keys.PRE_AZAN_10M_ALERT] = o.getBoolean("preAzan10MinAlert")
                if (o.has("overspeedVoiceAlert")) p[Keys.OVERSPEED_VOICE_ALERT] = o.getBoolean("overspeedVoiceAlert")
                if (o.has("nightDimAuto")) p[Keys.NIGHT_DIM_AUTO] = o.getBoolean("nightDimAuto")
                if (o.has("nightDimLevel")) p[Keys.NIGHT_DIM_LEVEL] = o.getDouble("nightDimLevel").toFloat()
                if (o.has("homeAddress")) p[Keys.HOME_ADDR] = o.getString("homeAddress")
                if (o.has("homeLat")) p[Keys.HOME_LAT] = o.getDouble("homeLat")
                if (o.has("homeLon")) p[Keys.HOME_LON] = o.getDouble("homeLon")
                if (o.has("workAddress")) p[Keys.WORK_ADDR] = o.getString("workAddress")
                if (o.has("workLat")) p[Keys.WORK_LAT] = o.getDouble("workLat")
                if (o.has("workLon")) p[Keys.WORK_LON] = o.getDouble("workLon")
                if (o.has("restAlertMinutes")) p[Keys.REST_ALERT_MINS] = o.getInt("restAlertMinutes")
                if (o.has("tasbeehKeyCode")) p[Keys.TASBEEH_KEY_CODE] = o.getInt("tasbeehKeyCode")
                if (o.has("tasbeehKeyLabel")) p[Keys.TASBEEH_KEY_LABEL] = o.getString("tasbeehKeyLabel")
                if (o.has("tasbeehSoundEnabled")) p[Keys.TASBEEH_SOUND] = o.getBoolean("tasbeehSoundEnabled")
                if (o.has("p1LeftColWeight")) p[Keys.P1_LEFT_COL] = o.getDouble("p1LeftColWeight").toFloat()
                if (o.has("p1MidColWeight")) p[Keys.P1_MID_COL] = o.getDouble("p1MidColWeight").toFloat()
                if (o.has("p1SpeedCarSplit")) p[Keys.P1_SPEED_CAR] = o.getDouble("p1SpeedCarSplit").toFloat()
                if (o.has("p1MapPrayerSplit")) p[Keys.P1_MAP_PRAYER] = o.getDouble("p1MapPrayerSplit").toFloat()
                if (o.has("p1RightTopSplit")) p[Keys.P1_RIGHT_TOP] = o.getDouble("p1RightTopSplit").toFloat()
                if (o.has("p1WeatherTasbeehSplit")) p[Keys.P1_WEATHER_TASBEEH] = o.getDouble("p1WeatherTasbeehSplit").toFloat()
                if (o.has("p1PodsMusicSplit")) p[Keys.P1_PODS_MUSIC] = o.getDouble("p1PodsMusicSplit").toFloat()
                if (o.has("p2HorizSplit")) p[Keys.P2_HORIZ_SPLIT] = o.getDouble("p2HorizSplit").toFloat()
                if (o.has("p3HorizSplit")) p[Keys.P3_HORIZ_SPLIT] = o.getDouble("p3HorizSplit").toFloat()
                if (o.has("ssShowDate")) p[Keys.SS_SHOW_DATE] = o.getBoolean("ssShowDate")
                if (o.has("ssShowSpeedometer")) p[Keys.SS_SHOW_SPEED] = o.getBoolean("ssShowSpeedometer")
                if (o.has("ssShowWatch")) p[Keys.SS_SHOW_WATCH] = o.getBoolean("ssShowWatch")
                if (o.has("ssShowSpeedLimit")) p[Keys.SS_SHOW_SPEED_LIMIT] = o.getBoolean("ssShowSpeedLimit")
                if (o.has("ssShowTelemetryDials")) p[Keys.SS_SHOW_TELEMETRY] = o.getBoolean("ssShowTelemetryDials")
                if (o.has("ssShowLiveNav")) p[Keys.SS_SHOW_LIVE_NAV] = o.getBoolean("ssShowLiveNav")
                if (o.has("ssShowPods")) p[Keys.SS_SHOW_PODS] = o.getBoolean("ssShowPods")
                if (o.has("ssShowPrayer")) p[Keys.SS_SHOW_PRAYER] = o.getBoolean("ssShowPrayer")
                if (o.has("mainShowSpeedBox")) p[Keys.MAIN_SHOW_SPEED_BOX] = o.getBoolean("mainShowSpeedBox")
                if (o.has("mainShowCarPhoto")) p[Keys.MAIN_SHOW_CAR_PHOTO] = o.getBoolean("mainShowCarPhoto")
                if (o.has("mainShowOilBar")) p[Keys.MAIN_SHOW_OIL_BAR] = o.getBoolean("mainShowOilBar")
                if (o.has("mainShowPrayer")) p[Keys.MAIN_SHOW_PRAYER] = o.getBoolean("mainShowPrayer")
                if (o.has("mainShowMap")) p[Keys.MAIN_SHOW_MAP] = o.getBoolean("mainShowMap")
                if (o.has("mainShowWeather")) p[Keys.MAIN_SHOW_WEATHER] = o.getBoolean("mainShowWeather")
                if (o.has("mainShowTasbeeh")) p[Keys.MAIN_SHOW_TASBEEH] = o.getBoolean("mainShowTasbeeh")
                if (o.has("mainShowPods")) p[Keys.MAIN_SHOW_PODS] = o.getBoolean("mainShowPods")
                if (o.has("mainShowMusic")) p[Keys.MAIN_SHOW_MUSIC] = o.getBoolean("mainShowMusic")
                if (o.has("mainShowLiveNav")) p[Keys.MAIN_SHOW_LIVE_NAV] = o.getBoolean("mainShowLiveNav")
                val importedCur = root.optString("fuelCurrency", o.optString("fuelCurrency", ""))
                if (importedCur.isNotBlank() && !o.has("currencyCode")) {
                    p[Keys.CURRENCY_CODE] = importedCur.trim().uppercase().take(6)
                }
                p[Keys.ONBOARDING_DONE] = true
            }
            val fuelArr = root.optJSONArray("fuelLogs") ?: o.optJSONArray("fuelLogs")
            if (fuelArr != null) {
                FuelLogStore(context).importJsonArray(fuelArr)
            }
            val fuelCur = root.optString("fuelCurrency", o.optString("fuelCurrency", o.optString("currencyCode", "")))
            if (fuelCur.isNotBlank()) {
                FuelLogStore(context).setCurrency(fuelCur)
            }
            val tripsArr = root.optJSONArray("trips") ?: o.optJSONArray("trips")
            if (tripsArr != null) {
                TripHistoryStore(context).importJsonArray(tripsArr)
            }
            val tasbeehRaw = root.optJSONObject("tasbeehRawPrefs") ?: o.optJSONObject("tasbeehRawPrefs")
            val tasbeehObj = root.optJSONObject("tasbeeh") ?: o.optJSONObject("tasbeeh")
            if (tasbeehRaw != null) {
                TasbeehStore(context).importRawPrefsJson(tasbeehRaw)
            } else if (tasbeehObj != null) {
                TasbeehStore(context).importJsonObject(tasbeehObj)
            }
            val citiesArr = root.optJSONArray("weatherCities") ?: o.optJSONArray("weatherCities")
            if (citiesArr != null) {
                WeatherCityStore(context).importJsonArray(citiesArr)
            }
            val photoB64 = root.optString("carPhotoBase64", o.optString("carPhotoBase64", ""))
            if (photoB64.isNotBlank()) {
                try {
                    val bytes = Base64.decode(photoB64, Base64.DEFAULT)
                    val dest = File(context.filesDir, "car_photo_restored.jpg")
                    dest.writeBytes(bytes)
                    setCarPhotoPath(dest.absolutePath)
                } catch (_: Throwable) { }
            }
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun encodeCompactCarPhoto(savedPath: String): String? {
        return try {
            val photoFile = when {
                savedPath.isNotBlank() && File(savedPath).exists() -> File(savedPath)
                File(context.filesDir, "car_photo.jpg").exists() -> File(context.filesDir, "car_photo.jpg")
                File(context.filesDir, "car_photo_restored.jpg").exists() -> File(context.filesDir, "car_photo_restored.jpg")
                else -> context.filesDir.listFiles()?.firstOrNull {
                    it.isFile && (it.name.contains("car", ignoreCase = true) || it.name.contains("photo", ignoreCase = true)) &&
                        (it.name.endsWith(".jpg", true) || it.name.endsWith(".jpeg", true) || it.name.endsWith(".png", true))
                }
            } ?: return null
            if (!photoFile.exists() || photoFile.length() <= 0L) return null
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(photoFile.absolutePath, opts)
            var sample = 1
            while (opts.outWidth / sample > 800 || opts.outHeight / sample > 800) sample *= 2
            val bmp = BitmapFactory.decodeFile(
                photoFile.absolutePath,
                BitmapFactory.Options().apply { inSampleSize = sample }
            ) ?: return null
            val baos = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, 78, baos)
            bmp.recycle()
            val bytes = baos.toByteArray()
            if (bytes.size > 450_000) null else Base64.encodeToString(bytes, Base64.NO_WRAP)
        } catch (_: Throwable) {
            null
        }
    }
}
