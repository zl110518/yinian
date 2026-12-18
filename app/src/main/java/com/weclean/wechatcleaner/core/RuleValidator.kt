package com.weclean.wechatcleaner.core

import com.weclean.wechatcleaner.model.ExclusionRule
import com.weclean.wechatcleaner.model.RuleType
import java.util.Locale

sealed interface RuleValidation {
    data class Valid(val value: String) : RuleValidation
    data class Invalid(val message: String) : RuleValidation
}

object RuleValidator {
    const val MAX_RULES = 50
    private val EXTENSION_REGEX = Regex("^[a-z0-9]{1,10}$")

    fun validate(type: RuleType, raw: String, existing: List<ExclusionRule>): RuleValidation {
        if (existing.size >= MAX_RULES) {
            return RuleValidation.Invalid("最多添加 $MAX_RULES 条排除规则")
        }
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return RuleValidation.Invalid("请输入规则内容")

        val normalized: String
        when (type) {
            RuleType.KEYWORD -> {
                if (trimmed.length > 40) return RuleValidation.Invalid("关键词不能超过 40 个字符")
                normalized = trimmed
                val duplicate = existing.any {
                    it.type == RuleType.KEYWORD && it.value.equals(normalized, ignoreCase = true)
                }
                if (duplicate) return RuleValidation.Invalid("已存在相同的关键词规则")
            }
            RuleType.EXTENSION -> {
                normalized = trimmed.trimStart('.', '*').lowercase(Locale.ROOT)
                if (!EXTENSION_REGEX.matches(normalized)) {
                    return RuleValidation.Invalid("扩展名仅支持 1–10 位字母或数字，例如 zip")
                }
                if (normalized in CORE_PROTECTED_EXTENSIONS) {
                    return RuleValidation.Invalid("该扩展名已由系统强制保护，无需重复添加")
                }
                if (existing.any { it.type == RuleType.EXTENSION && it.value.lowercase(Locale.ROOT) == normalized }) {
                    return RuleValidation.Invalid("已存在相同的扩展名规则")
                }
            }
            RuleType.FOLDER -> {
                normalized = trimmed.trim('/', '\\', ' ')
                if (normalized.isEmpty() || normalized == "." || normalized == "..") {
                    return RuleValidation.Invalid("请输入有效的目录名")
                }
                if (normalized.contains('/') || normalized.contains('\\') || normalized.contains("..")) {
                    return RuleValidation.Invalid("目录名不能包含路径分隔符或 ..")
                }
                if (normalized.length > 40) return RuleValidation.Invalid("目录名不能超过 40 个字符")
                if (existing.any { it.type == RuleType.FOLDER && it.value.equals(normalized, ignoreCase = true) }) {
                    return RuleValidation.Invalid("已存在相同的目录名规则")
                }
            }
        }
        return RuleValidation.Valid(normalized)
    }
}
