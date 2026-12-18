package com.weclean.wechatcleaner.core

import com.weclean.wechatcleaner.model.ExclusionRule
import com.weclean.wechatcleaner.model.RuleType
import com.weclean.wechatcleaner.model.ScannedFile
import java.util.Locale

enum class ProtectionSource { WHITELIST, CORE, RULE }

data class ProtectionHit(val reason: String, val source: ProtectionSource)

/** 聊天记录数据库文件：始终保护，用户不可关闭。 */
val CORE_PROTECTED_EXTENSIONS: Set<String> = setOf(
    "db", "sqlite", "sqlite3", "db-wal", "db-shm", "db-journal"
)

/** 首次启动时的默认排除规则，用户可在规则页删除或恢复。 */
val DEFAULT_RULES: List<ExclusionRule> = listOf(
    ExclusionRule("default-keyword-chatlog", RuleType.KEYWORD, "聊天记录", true),
    ExclusionRule("default-keyword-chatlog-en", RuleType.KEYWORD, "chatlog", true),
    ExclusionRule("default-keyword-important", RuleType.KEYWORD, "重要", true),
    ExclusionRule("default-folder-backup", RuleType.FOLDER, "Backup", true)
)

class ProtectionPolicy(
    whitelistPaths: Collection<String>,
    private val rules: List<ExclusionRule>
) {
    private val whitelist: Set<String> = whitelistPaths.toHashSet()

    fun check(file: ScannedFile): ProtectionHit? {
        if (file.path in whitelist) {
            return ProtectionHit("文件白名单", ProtectionSource.WHITELIST)
        }
        if (file.extension in CORE_PROTECTED_EXTENSIONS) {
            return ProtectionHit("聊天记录数据库（系统保护）", ProtectionSource.CORE)
        }
        for (rule in rules) {
            if (matches(rule, file)) {
                val reason = when (rule.type) {
                    RuleType.KEYWORD -> "排除规则：关键词「${rule.value}」"
                    RuleType.EXTENSION -> "排除规则：扩展名 .${rule.value}"
                    RuleType.FOLDER -> "排除规则：目录「${rule.value}」"
                }
                return ProtectionHit(reason, ProtectionSource.RULE)
            }
        }
        return null
    }

    fun isProtected(file: ScannedFile): Boolean = check(file) != null

    private fun matches(rule: ExclusionRule, file: ScannedFile): Boolean {
        val value = rule.value.trim()
        if (value.isEmpty()) return false
        return when (rule.type) {
            RuleType.KEYWORD -> {
                val needle = value.lowercase(Locale.ROOT)
                file.name.lowercase(Locale.ROOT).contains(needle) ||
                    file.relativePath.lowercase(Locale.ROOT).contains(needle)
            }
            RuleType.EXTENSION -> file.extension == value.lowercase(Locale.ROOT).removePrefix(".")
            RuleType.FOLDER -> {
                val target = value.lowercase(Locale.ROOT)
                val directory = file.relativePath.substringBeforeLast('/', "")
                directory.split('/').any { it.isNotEmpty() && it.lowercase(Locale.ROOT) == target }
            }
        }
    }
}
