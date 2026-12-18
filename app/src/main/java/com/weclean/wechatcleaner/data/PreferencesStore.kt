package com.weclean.wechatcleaner.data

import android.content.Context
import com.weclean.wechatcleaner.core.DEFAULT_RULES
import com.weclean.wechatcleaner.model.ExclusionRule
import com.weclean.wechatcleaner.model.RuleType
import com.weclean.wechatcleaner.model.WhitelistedFile
import org.json.JSONArray
import org.json.JSONObject

class PreferencesStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var expiryDays: Int
        get() = prefs.getInt(KEY_EXPIRY_DAYS, DEFAULT_EXPIRY_DAYS).coerceIn(1, 3650)
        set(value) = prefs.edit().putInt(KEY_EXPIRY_DAYS, value.coerceIn(1, 3650)).apply()

    fun loadWhitelist(): List<WhitelistedFile> {
        val raw = prefs.getString(KEY_WHITELIST, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            val result = ArrayList<WhitelistedFile>(array.length())
            val seen = HashSet<String>()
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val path = item.optString("path")
                if (path.isBlank() || !seen.add(path)) continue
                result.add(
                    WhitelistedFile(
                        path = path,
                        name = item.optString("name", path.substringAfterLast('/')),
                        relativePath = item.optString("relativePath", ""),
                        size = item.optLong("size", 0L),
                        addedAt = item.optLong("addedAt", 0L)
                    )
                )
            }
            result
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun saveWhitelist(files: List<WhitelistedFile>) {
        val array = JSONArray()
        for (file in files) {
            array.put(
                JSONObject()
                    .put("path", file.path)
                    .put("name", file.name)
                    .put("relativePath", file.relativePath)
                    .put("size", file.size)
                    .put("addedAt", file.addedAt)
            )
        }
        prefs.edit().putString(KEY_WHITELIST, array.toString()).apply()
    }

    fun loadRules(): List<ExclusionRule> {
        val raw = prefs.getString(KEY_RULES, null) ?: return DEFAULT_RULES
        return try {
            val array = JSONArray(raw)
            val result = ArrayList<ExclusionRule>(array.length())
            val seenIds = HashSet<String>()
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val id = item.optString("id")
                val type = runCatching { RuleType.valueOf(item.optString("type")) }.getOrNull() ?: continue
                val value = item.optString("value").trim()
                if (id.isBlank() || value.isBlank() || !seenIds.add(id)) continue
                result.add(ExclusionRule(id, type, value, item.optBoolean("isDefault", false)))
            }
            result
        } catch (e: Exception) {
            DEFAULT_RULES
        }
    }

    fun saveRules(rules: List<ExclusionRule>) {
        val array = JSONArray()
        for (rule in rules) {
            array.put(
                JSONObject()
                    .put("id", rule.id)
                    .put("type", rule.type.name)
                    .put("value", rule.value)
                    .put("isDefault", rule.isDefault)
            )
        }
        prefs.edit().putString(KEY_RULES, array.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "weclean_prefs"
        private const val KEY_EXPIRY_DAYS = "expiry_days"
        private const val KEY_WHITELIST = "whitelist"
        private const val KEY_RULES = "rules"
        const val DEFAULT_EXPIRY_DAYS = 30
        val EXPIRY_PRESETS: List<Int> = listOf(7, 30, 90, 180, 365)
    }
}
