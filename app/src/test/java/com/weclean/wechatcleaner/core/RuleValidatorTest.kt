package com.weclean.wechatcleaner.core

import com.weclean.wechatcleaner.model.ExclusionRule
import com.weclean.wechatcleaner.model.RuleType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RuleValidatorTest {

    private fun valid(type: RuleType, raw: String, existing: List<ExclusionRule> = emptyList()): RuleValidation.Valid {
        val result = RuleValidator.validate(type, raw, existing)
        assertTrue("expected valid but was $result", result is RuleValidation.Valid)
        return result as RuleValidation.Valid
    }

    private fun invalid(type: RuleType, raw: String, existing: List<ExclusionRule> = emptyList()): String {
        val result = RuleValidator.validate(type, raw, existing)
        assertTrue("expected invalid but was $result", result is RuleValidation.Invalid)
        return (result as RuleValidation.Invalid).message
    }

    @Test
    fun keywordIsTrimmedAndDeduplicated() {
        assertEquals("合同", valid(RuleType.KEYWORD, "  合同  ").value)
        val existing = listOf(ExclusionRule("1", RuleType.KEYWORD, "ChatLog"))
        assertTrue(invalid(RuleType.KEYWORD, "chatlog", existing).contains("已存在"))
        assertTrue(invalid(RuleType.KEYWORD, "   ", existing).contains("请输入"))
        assertTrue(invalid(RuleType.KEYWORD, "x".repeat(41), existing).contains("40"))
    }

    @Test
    fun extensionIsNormalizedAndValidated() {
        assertEquals("zip", valid(RuleType.EXTENSION, ".ZIP").value)
        assertEquals("rar", valid(RuleType.EXTENSION, "*.rar").value)
        assertTrue(invalid(RuleType.EXTENSION, "").contains("请输入"))
        assertTrue(invalid(RuleType.EXTENSION, "a/b").contains("1–10"))
        assertTrue(invalid(RuleType.EXTENSION, "toolongextension").contains("1–10"))
        assertTrue(invalid(RuleType.EXTENSION, "db").contains("系统强制保护"))
        assertTrue(invalid(RuleType.EXTENSION, "sqlite3").contains("系统强制保护"))
        val existing = listOf(ExclusionRule("1", RuleType.EXTENSION, "zip"))
        assertTrue(invalid(RuleType.EXTENSION, "ZIP", existing).contains("已存在"))
    }

    @Test
    fun folderNameRejectsPathSeparators() {
        assertEquals("工作资料", valid(RuleType.FOLDER, " /工作资料/ ").value)
        assertTrue(invalid(RuleType.FOLDER, "").contains("请输入"))
        assertTrue(invalid(RuleType.FOLDER, "a/b").contains("分隔符"))
        assertTrue(invalid(RuleType.FOLDER, "..").contains("有效"))
        assertTrue(invalid(RuleType.FOLDER, "a..b").contains("分隔符"))
        val existing = listOf(ExclusionRule("1", RuleType.FOLDER, "Backup"))
        assertTrue(invalid(RuleType.FOLDER, "backup", existing).contains("已存在"))
    }

    @Test
    fun enforcesMaximumRuleCount() {
        val existing = (1..RuleValidator.MAX_RULES).map { ExclusionRule("id-$it", RuleType.KEYWORD, "k$it") }
        assertTrue(invalid(RuleType.KEYWORD, "another", existing).contains("最多"))
    }
}
