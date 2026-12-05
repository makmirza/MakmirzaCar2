package com.makmirza.car.data

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BackupPreviewInfo(
    val sourceLabel: String,
    val savedAtMs: Long,
    val carName: String,
    val tripCount: Int,
    val fuelCount: Int,
    val tasbeehTotal: Long,
    val cityCount: Int,
    val sizeKb: Int,
    val rawJson: String
)

data class BackupWriteResult(
    val internalOk: Boolean,
    val externalOk: Boolean,
    val pathLabel: String,
    val errorDetail: String = "",
    val fuelCount: Int = 0,
    val tripCount: Int = 0,
    val tasbeehTotal: Long = 0L,
    val cityCount: Int = 0
)

data class BackupRestoreResult(
    val ok: Boolean,
    val wasMasterBackup: Boolean = false,
    val fuelCount: Int = 0,
    val tripCount: Int = 0,
    val tasbeehTotal: Long = 0L,
    val cityCount: Int = 0
)

object AutoBackupManager {

    private const val INTERNAL_FILENAME = "makmirza_master_backup.json"
    private const val BASE_NAME = "makmirza_car_backup"
    private const val EXTERNAL_SUBDIR = "MakmirzaCar"
    private const val ONE_DAY_MS = 24 * 60 * 60_000L

    private fun metaPrefs(ctx: Context) =
        ctx.applicationContext.getSharedPreferences("makmirza_backup_meta", Context.MODE_PRIVATE)

    fun isDailyBackupEnabled(ctx: Context): Boolean =
        metaPrefs(ctx).getBoolean("daily_auto_backup_enabled", true)

    fun setDailyBackupEnabled(ctx: Context, enabled: Boolean) {
        metaPrefs(ctx).edit().putBoolean("daily_auto_backup_enabled", enabled).commit()
    }

    fun lastBackupTimestampMs(ctx: Context): Long =
        metaPrefs(ctx).getLong("last_daily_backup_ms", metaPrefs(ctx).getLong("last_backup_ms", 0L))

    fun lastSavedExternalPath(ctx: Context): String =
        metaPrefs(ctx).getString("last_ext_path", "") ?: ""

    fun shouldRunDailyBackup(ctx: Context): Boolean {
        if (!isDailyBackupEnabled(ctx)) return false
        val last = metaPrefs(ctx).getLong("last_daily_backup_ms", 0L)
        return last <= 0L || (System.currentTimeMillis() - last >= ONE_DAY_MS)
    }

    fun documentsInitialUri(): Uri =
        Uri.parse("content://com.android.externalstorage.documents/document/primary%3ADocuments%2F$EXTERNAL_SUBDIR")

    fun lastBackupLabel(ctx: Context, isArabic: Boolean): String {
        val ts = lastBackupTimestampMs(ctx)
        if (ts <= 0L) return if (isArabic) "لم يتم إنشاء نسخة بعد" else "No backup created yet"
        val loc = if (isArabic) Locale.forLanguageTag("ar-SA-u-nu-latn") else Locale.US
        return SimpleDateFormat("d MMM yyyy • HH:mm", loc).format(Date(ts))
    }

    // Both Manual Export and Daily Auto-Backup use this exact same unified JSON
    suspend fun buildMasterJson(ctx: Context, prefsRepo: UserPrefsRepository): String = withContext(Dispatchers.IO) {
        prefsRepo.exportJson()
    }

    suspend fun performCrashSafeInternalBackup(ctx: Context, prefsRepo: UserPrefsRepository): Boolean = withContext(Dispatchers.IO) {
        val appCtx = ctx.applicationContext
        try {
            val json = buildMasterJson(appCtx, prefsRepo)
            writeAtomicInternal(appCtx, json)
            metaPrefs(appCtx).edit().putLong("last_backup_ms", System.currentTimeMillis()).commit()
            true
        } catch (_: Throwable) {
            false
        }
    }

    suspend fun performFullBackup(ctx: Context, prefsRepo: UserPrefsRepository): BackupWriteResult = withContext(Dispatchers.IO) {
        val appCtx = ctx.applicationContext
        var internalOk = false
        var externalOk = false
        var pathLabel = ""
        var errMsg = ""
        var fuelCount = 0
        var tripCount = 0
        var tasbeehTotal = 0L
        var cityCount = 0

        try {
            val json = buildMasterJson(appCtx, prefsRepo)
            writeAtomicInternal(appCtx, json)
            internalOk = true

            val parsed = JSONObject(json)
            fuelCount = parsed.optJSONArray("fuelLogs")?.length() ?: 0
            tripCount = parsed.optJSONArray("trips")?.length() ?: 0
            tasbeehTotal = parsed.optJSONObject("tasbeeh")?.optLong("lifetimeTotal", 0L) ?: 0L
            cityCount = parsed.optJSONArray("weatherCities")?.length() ?: 0

            val (savedPath, writeErr) = writeExternalSingleOrNumbered(appCtx, json)
            if (savedPath != null) {
                externalOk = true
                pathLabel = savedPath
            } else {
                errMsg = writeErr
            }

            val now = System.currentTimeMillis()
            val ed = metaPrefs(appCtx).edit().putLong("last_backup_ms", now)
            if (externalOk) {
                ed.putLong("last_daily_backup_ms", now)
                ed.putString("last_ext_path", pathLabel)
            }
            ed.commit()
        } catch (t: Throwable) {
            errMsg = t.message ?: "Backup exception"
        }

        BackupWriteResult(internalOk, externalOk, pathLabel, errMsg, fuelCount, tripCount, tasbeehTotal, cityCount)
    }

    suspend fun restoreDetailed(ctx: Context, prefsRepo: UserPrefsRepository, raw: String): BackupRestoreResult = withContext(Dispatchers.IO) {
        try {
            val ok = prefsRepo.importJson(raw)
            if (!ok) return@withContext BackupRestoreResult(ok = false)

            val root = JSONObject(raw)
            val o = if (root.has("prefs") && root.optJSONObject("prefs") != null) root.getJSONObject("prefs") else root
            val fuelArr = root.optJSONArray("fuelLogs") ?: o.optJSONArray("fuelLogs")
            val tripsArr = root.optJSONArray("trips") ?: o.optJSONArray("trips")
            val tasbeehObj = root.optJSONObject("tasbeeh") ?: o.optJSONObject("tasbeeh")
            val citiesArr = root.optJSONArray("weatherCities") ?: o.optJSONArray("weatherCities")

            writeAtomicInternal(ctx.applicationContext, raw)
            BackupRestoreResult(
                ok = true,
                wasMasterBackup = fuelArr != null || tripsArr != null || tasbeehObj != null || root.has("masterBackupVersion"),
                fuelCount = fuelArr?.length() ?: 0,
                tripCount = tripsArr?.length() ?: 0,
                tasbeehTotal = tasbeehObj?.optLong("lifetimeTotal", 0L) ?: 0L,
                cityCount = citiesArr?.length() ?: 0
            )
        } catch (_: Throwable) {
            BackupRestoreResult(ok = false)
        }
    }

    suspend fun restoreFromRawJson(ctx: Context, prefsRepo: UserPrefsRepository, raw: String): Boolean {
        return restoreDetailed(ctx, prefsRepo, raw).ok
    }

    private fun writeAtomicInternal(ctx: Context, json: String) {
        val tmp = File(ctx.filesDir, "$INTERNAL_FILENAME.tmp")
        val dest = File(ctx.filesDir, INTERNAL_FILENAME)
        tmp.writeText(json, Charsets.UTF_8)
        if (!tmp.renameTo(dest)) {
            dest.writeText(json, Charsets.UTF_8)
            tmp.delete()
        }
    }

    /**
     * Overwrites the single existing backup file whenever possible;
     * if Android 13 blocks overwriting a file owned by a previous install,
     * cleanly creates the next sequential numbered file (makmirza_car_backup_2.json, _3.json, ...).
     */
    private fun writeExternalSingleOrNumbered(ctx: Context, json: String): Pair<String?, String> {
        val bytes = json.toByteArray(Charsets.UTF_8)
        val mp = metaPrefs(ctx)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val cr = ctx.contentResolver

            // 1. Overwrite our own previously saved MediaStore URI in-place (keeps strictly 1 file!)
            val savedUriStr = mp.getString("owned_backup_uri", null)
            val savedName = mp.getString("owned_backup_name", "$BASE_NAME.json") ?: "$BASE_NAME.json"
            if (!savedUriStr.isNullOrBlank()) {
                try {
                    val uri = Uri.parse(savedUriStr)
                    cr.openOutputStream(uri, "rwt")?.use { out ->
                        out.write(bytes)
                        out.flush()
                    }
                    return "Documents/$EXTERNAL_SUBDIR/$savedName" to ""
                } catch (_: Throwable) {
                    // URI was deleted or revoked; fall through to re-create
                }
            }

            // 2. Check if our app already owns makmirza_car_backup.json in Documents/MakmirzaCar
            val ownedUri = findOwnedMediaStoreBackup(ctx)
            if (ownedUri != null) {
                try {
                    cr.openOutputStream(ownedUri.first, "rwt")?.use { out ->
                        out.write(bytes)
                        out.flush()
                    }
                    mp.edit()
                        .putString("owned_backup_uri", ownedUri.first.toString())
                        .putString("owned_backup_name", ownedUri.second)
                        .commit()
                    return "Documents/$EXTERNAL_SUBDIR/${ownedUri.second}" to ""
                } catch (_: Throwable) { }
            }

            // 3. Create new file in Documents/MakmirzaCar/ — try base name first, then numbered _2, _3...
            val relPath = "${Environment.DIRECTORY_DOCUMENTS}/$EXTERNAL_SUBDIR/"
            val collection = MediaStore.Files.getContentUri("external")
            val dirOnDisk = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), EXTERNAL_SUBDIR)

            for (num in 1..99) {
                val candidateName = if (num == 1) "$BASE_NAME.json" else "${BASE_NAME}_$num.json"
                val diskFile = File(dirOnDisk, candidateName)
                if (diskFile.exists()) {
                    // If file already exists from a previous install and we can't overwrite directly, move to next number
                    if (diskFile.canWrite()) {
                        try {
                            diskFile.writeBytes(bytes)
                            return "Documents/$EXTERNAL_SUBDIR/$candidateName" to ""
                        } catch (_: Throwable) {
                            continue
                        }
                    } else {
                        continue
                    }
                }
                try {
                    val values = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, candidateName)
                        put(MediaStore.MediaColumns.MIME_TYPE, "application/json")
                        put(MediaStore.MediaColumns.RELATIVE_PATH, relPath)
                    }
                    val createdUri = cr.insert(collection, values)
                    if (createdUri != null) {
                        cr.openOutputStream(createdUri, "wt")?.use { out ->
                            out.write(bytes)
                            out.flush()
                        }
                        val actualName = queryDisplayName(ctx, createdUri) ?: candidateName
                        mp.edit()
                            .putString("owned_backup_uri", createdUri.toString())
                            .putString("owned_backup_name", actualName)
                            .commit()
                        return "Documents/$EXTERNAL_SUBDIR/$actualName" to ""
                    }
                } catch (_: Throwable) { }
            }

            // 4. Secondary fallback: Download/MakmirzaCar/
            val dlRel = "${Environment.DIRECTORY_DOWNLOADS}/$EXTERNAL_SUBDIR/"
            for (num in 1..99) {
                val candidateName = if (num == 1) "$BASE_NAME.json" else "${BASE_NAME}_$num.json"
                try {
                    val values = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, candidateName)
                        put(MediaStore.MediaColumns.MIME_TYPE, "application/json")
                        put(MediaStore.MediaColumns.RELATIVE_PATH, dlRel)
                    }
                    val createdUri = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    if (createdUri != null) {
                        cr.openOutputStream(createdUri, "wt")?.use { out ->
                            out.write(bytes)
                            out.flush()
                        }
                        val actualName = queryDisplayName(ctx, createdUri) ?: candidateName
                        mp.edit()
                            .putString("owned_backup_uri", createdUri.toString())
                            .putString("owned_backup_name", actualName)
                            .commit()
                        return "Download/$EXTERNAL_SUBDIR/$actualName" to ""
                    }
                } catch (_: Throwable) { }
            }
        }

        // Legacy direct file write fallback
        return try {
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS), EXTERNAL_SUBDIR)
            if (!dir.exists()) dir.mkdirs()
            val f = File(dir, "$BASE_NAME.json")
            f.writeBytes(bytes)
            "Documents/$EXTERNAL_SUBDIR/$BASE_NAME.json" to ""
        } catch (t: Throwable) {
            null to (t.message ?: "External write blocked by Android storage policy")
        }
    }

    private fun findOwnedMediaStoreBackup(ctx: Context): Pair<Uri, String>? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        return try {
            val collection = MediaStore.Files.getContentUri("external")
            val proj = arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME)
            val sel = "${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ? AND ${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?"
            val args = arrayOf("${BASE_NAME}%.json", "%$EXTERNAL_SUBDIR%")
            ctx.contentResolver.query(collection, proj, sel, args, "${MediaStore.MediaColumns.DATE_MODIFIED} DESC")?.use { cur ->
                if (cur.moveToFirst()) {
                    val id = cur.getLong(0)
                    val name = cur.getString(1) ?: "$BASE_NAME.json"
                    ContentUris.withAppendedId(collection, id) to name
                } else null
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun queryDisplayName(ctx: Context, uri: Uri): String? {
        return try {
            ctx.contentResolver.query(uri, arrayOf(MediaStore.MediaColumns.DISPLAY_NAME), null, null, null)?.use { cur ->
                if (cur.moveToFirst()) cur.getString(0) else null
            }
        } catch (_: Throwable) {
            null
        }
    }
}
