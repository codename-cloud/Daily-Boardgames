package com.example.common

import android.content.Context
import android.net.Uri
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
        "daily_sweep_streak_prefs"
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
                ?: return BackupResult(false, "Could not open the selected file for writing.")
            output.bufferedWriter(Charsets.UTF_8).use { writer ->
                writer.write(root.toString(2))
            }
            BackupResult(true, "Backup saved successfully.")
        } catch (_: Exception) {
            BackupResult(false, "Failed to save backup file.")
        }
    }

    fun importFromUri(context: Context, uri: Uri): BackupResult {
        return try {
            val input = context.contentResolver.openInputStream(uri)
                ?: return BackupResult(false, "Could not read the selected file.")
            val rawText = readBoundedUtf8(input, MAX_BACKUP_BYTES)
                ?: return BackupResult(false, "Backup file is too large (max 5 MB).")
            if (rawText.isBlank()) {
                return BackupResult(false, "The selected backup file is empty.")
            }

            val root = JSONObject(rawText)
            if (root.optString("app") != BACKUP_APP_ID) {
                return BackupResult(false, "This file is not a Daily Boardgames backup.")
            }
            val version = root.optInt("version", 0)
            if (version != BACKUP_VERSION) {
                return BackupResult(false, "Unsupported backup version.")
            }
            val storesObj = root.optJSONObject("stores")
                ?: return BackupResult(false, "Backup file is missing saved data.")

            val knownStores = ALL_PREFS_STORES.toSet()
            var restoredStores = 0
            val keys = storesObj.keys()
            while (keys.hasNext()) {
                val storeName = keys.next()
                if (storeName !in knownStores) continue
                val storeObj = storesObj.optJSONObject(storeName) ?: continue
                val prefs = context.getSharedPreferences(storeName, Context.MODE_PRIVATE)
                val editor = prefs.edit().clear()
                val entryKeys = storeObj.keys()
                while (entryKeys.hasNext()) {
                    val key = entryKeys.next()
                    val encoded = storeObj.optJSONObject(key) ?: continue
                    applyEntry(editor, key, encoded)
                }
                editor.apply()
                restoredStores++
            }

            AppSettingsStore.init(context)
            AppSettingsStore.reloadFromPrefs()
            AppSettingsStore.syncLauncherIconAlias(context)

            if (restoredStores == 0) {
                BackupResult(false, "No valid data was found in this backup.")
            } else {
                BackupResult(true, "Backup restored ($restoredStores data sections).")
            }
        } catch (_: Exception) {
            BackupResult(false, "Could not parse the backup file.")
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

    private fun applyEntry(editor: android.content.SharedPreferences.Editor, key: String, obj: JSONObject) {
        when (obj.optString("t")) {
            "b" -> editor.putBoolean(key, obj.optBoolean("v"))
            "i" -> editor.putInt(key, obj.optInt("v"))
            "l" -> editor.putLong(key, obj.optLong("v"))
            "f" -> editor.putFloat(key, obj.optDouble("v", 0.0).toFloat())
            "s" -> editor.putString(key, obj.optString("v"))
            "ss" -> {
                val arr = obj.optJSONArray("v") ?: return
                val set = mutableSetOf<String>()
                for (idx in 0 until arr.length()) {
                    set.add(arr.optString(idx))
                }
                editor.putStringSet(key, set)
            }
        }
    }
}
