package com.example.common

import android.content.Context
import android.content.SharedPreferences
import android.net.Uri
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class BackupResult(
    val success: Boolean,
    val message: String
)

object BackupRestoreManager {
    private const val BACKUP_APP_ID = "daily_boardgames"
    private const val BACKUP_VERSION = 1
    private const val MAX_BACKUP_BYTES = 5 * 1024 * 1024
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun exportAsync(context: Context, uri: Uri, onComplete: (BackupResult) -> Unit) {
        val appContext = context.applicationContext
        ioScope.launch {
            val result = exportToUri(appContext, uri)
            withContext(Dispatchers.Main) {
                onComplete(result)
            }
        }
    }

    fun importAsync(context: Context, uri: Uri, onComplete: (BackupResult) -> Unit) {
        val appContext = context.applicationContext
        ioScope.launch {
            val result = importFromUri(appContext, uri)
            withContext(Dispatchers.Main) {
                onComplete(result)
            }
        }
    }

    private val ALL_PREFS_STORES = listOf(
        "minesweeper_settings_prefs",
        "minesweeper_stats_prefs",
        "word_guess_stats_prefs",
        "nonogram_stats_prefs",
        "spider_stats_prefs",
        "solitaire_stats_prefs",
        "freecell_stats_prefs",
        "word_connect_stats_prefs",
        "sudoku_stats_prefs",
        "minesweeper_daily_streak_prefs",
        "solitaire_daily_streak_prefs",
        "freecell_daily_streak_prefs",
        "spider_daily_streak_prefs",
        "sudoku_daily_streak_prefs",
        "word_guess_daily_streak_prefs",
        "word_connect_daily_streak_prefs",
        "nonogram_daily_streak_prefs",
        "daily_sweep_streak_prefs",
        DailyChallengeStore.PREFS_NAME
    )

    fun suggestedFileName(): String {
        val stamp = EpochDayCalendar.epochDayToDateString(EpochDayCalendar.currentLocalEpochDay())
        return "daily-boardgames-backup-$stamp.json"
    }

    fun exportToUri(context: Context, uri: Uri): BackupResult {
        return try {
            val root = JSONObject().apply {
                put("app", BACKUP_APP_ID)
                put("version", BACKUP_VERSION)
                put("exportedAt", System.currentTimeMillis())
                val storesObj = JSONObject()
                ALL_PREFS_STORES.forEach { storeName ->
                    val prefs = context.getSharedPreferences(storeName, Context.MODE_PRIVATE)
                    val entries = prefs.all
                    if (entries.isNotEmpty()) {
                        val storeObj = JSONObject()
                        entries.forEach { (key, value) ->
                            encodeEntry(value)?.let { storeObj.put(key, it) }
                        }
                        if (storeObj.length() > 0) {
                            storesObj.put(storeName, storeObj)
                        }
                    }
                }
                put("stores", storesObj)
            }

            val output = context.contentResolver.openOutputStream(uri)
                ?: return BackupResult(false, context.getString(R.string.backup_error_open_write))
            output.bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write(root.toString(2))
            }
            BackupResult(true, context.getString(R.string.backup_save_success))
        } catch (_: Exception) {
            BackupResult(false, context.getString(R.string.backup_error_save_failed))
        }
    }

    fun importFromUri(context: Context, uri: Uri): BackupResult {
        return try {
            val input = context.contentResolver.openInputStream(uri)
                ?: return BackupResult(false, context.getString(R.string.backup_error_read))
            val rawText = readBoundedUtf8(input, MAX_BACKUP_BYTES)
                ?: return BackupResult(false, context.getString(R.string.backup_error_too_large))
            if (rawText.isBlank()) {
                return BackupResult(false, context.getString(R.string.backup_error_empty))
            }

            val root = JSONObject(rawText)
            if (root.optString("app") != BACKUP_APP_ID) {
                return BackupResult(false, context.getString(R.string.backup_error_wrong_app))
            }
            val version = root.optInt("version", 0)
            if (version != BACKUP_VERSION) {
                return BackupResult(false, context.getString(R.string.backup_error_unsupported_version))
            }
            val storesObj = root.optJSONObject("stores")
                ?: return BackupResult(false, context.getString(R.string.backup_error_missing_data))

            val knownStores = ALL_PREFS_STORES.toSet()
            var restoredStores = 0
            val keys = storesObj.keys()
            while (keys.hasNext()) {
                val storeName = keys.next()
                if (storeName !in knownStores) continue
                val storeObj = storesObj.optJSONObject(storeName) ?: continue
                val ops = mutableListOf<(SharedPreferences.Editor) -> Unit>()
                val entryKeys = storeObj.keys()
                while (entryKeys.hasNext()) {
                    val key = entryKeys.next()
                    val encoded = storeObj.optJSONObject(key) ?: continue
                    parseEntryOp(key, encoded)?.let { ops.add(it) }
                }
                if (ops.isEmpty()) continue
                val prefs = context.getSharedPreferences(storeName, Context.MODE_PRIVATE)
                val editor = prefs.edit().clear()
                ops.forEach { it(editor) }
                editor.commit()
                restoredStores++
            }

            if (restoredStores == 0) {
                BackupResult(false, context.getString(R.string.backup_error_no_valid_data))
            } else {
                AppSettingsStore.init(context)
                AppSettingsStore.reloadFromPrefs()
                AppSettingsStore.syncLauncherIconAlias(context)
                AppSettingsStore.refreshAllStreaks(context)
                DailyChallengeStore.init(context)
                DailyChallengeStore.reloadFromPrefs()
                StreakReminderManager.syncSchedule(context)
                BackupResult(true, context.getString(R.string.backup_restore_success, restoredStores))
            }
        } catch (_: Exception) {
            BackupResult(false, context.getString(R.string.backup_error_parse))
        }
    }

    private fun readBoundedUtf8(input: java.io.InputStream, maxBytes: Int): String? {
        input.use { stream ->
            val out = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            var total = 0
            while (true) {
                val read = stream.read(buffer)
                if (read == -1) break
                total += read
                if (total > maxBytes) return null
                out.write(buffer, 0, read)
            }
            return out.toString(Charsets.UTF_8.name())
        }
    }

    private fun encodeEntry(value: Any?): JSONObject? = when (value) {
        is Boolean -> JSONObject().put("t", "b").put("v", value)
        is Int -> JSONObject().put("t", "i").put("v", value)
        is Long -> JSONObject().put("t", "l").put("v", value)
        is Float -> JSONObject().put("t", "f").put("v", value.toDouble())
        is String -> JSONObject().put("t", "s").put("v", value)
        is Set<*> -> {
            val arr = JSONArray()
            value.filterIsInstance<String>().forEach { arr.put(it) }
            JSONObject().put("t", "ss").put("v", arr)
        }
        else -> null
    }

    private fun parseEntryOp(key: String, obj: JSONObject): ((SharedPreferences.Editor) -> Unit)? {
        if (!obj.has("v") || obj.isNull("v")) return null
        val raw = obj.opt("v") ?: return null
        return when (obj.optString("t")) {
            "b" -> (raw as? Boolean)?.let { value -> { editor -> editor.putBoolean(key, value) } }
            "i" -> (raw as? Number)?.let { num ->
                val intVal = num.toInt()
                if (raw is Int || raw is Short || raw is Byte || (raw is Long && raw == intVal.toLong())) {
                    { editor -> editor.putInt(key, intVal) }
                } else null
            }
            "l" -> (raw as? Number)?.let { num ->
                val longVal = num.toLong()
                if (raw is Long || raw is Int || raw is Short || raw is Byte) {
                    { editor -> editor.putLong(key, longVal) }
                } else null
            }
            "f" -> (raw as? Number)?.let { num ->
                val floatVal = num.toDouble().toFloat()
                if (floatVal.isFinite()) {
                    { editor -> editor.putFloat(key, floatVal) }
                } else null
            }
            "s" -> (raw as? String)?.let { value -> { editor -> editor.putString(key, value) } }
            "ss" -> (raw as? JSONArray)?.let { arr ->
                val set = mutableSetOf<String>()
                for (idx in 0 until arr.length()) {
                    val item = arr.opt(idx) as? String ?: return null
                    set.add(item)
                }
                val op: (SharedPreferences.Editor) -> Unit = { editor -> editor.putStringSet(key, set) }
                op
            }
            else -> null
        }
    }
}
