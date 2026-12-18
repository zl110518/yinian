package com.weclean.wechatcleaner.core

import com.weclean.wechatcleaner.model.ExclusionRule
import com.weclean.wechatcleaner.model.RuleType
import com.weclean.wechatcleaner.model.ScannedFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProtectionPolicyTest {

    private fun file(name: String, directory: String = "tencent/MicroMsg/Download"): ScannedFile {
        val ext = FileClassifier.extensionOf(name)
        val rel = "$directory/$name"
        return ScannedFile(
            path = "/storage/emulated/0/$rel",
            relativePath = rel,
            name = name,
            size = 16,
            lastModified = 0L,
            category = FileClassifier.classify(ext),
            extension = ext
        )
    }

    @Test
    fun whitelistProtectsSingleFileFirst() {
        val db = file("message.db")
        val policy = ProtectionPolicy(listOf(db.path), emptyList())
        val hit = policy.check(db)
        assertNotNull(hit)
        assertEquals(ProtectionSource.WHITELIST, hit!!.source)
        assertEquals("文件白名单", hit.reason)
    }

    @Test
    fun coreDatabaseExtensionsAreAlwaysProtected() {
        val policy = ProtectionPolicy(emptyList(), emptyList())
        for (name in listOf("msg.db", "msg.DB", "cache.sqlite", "cache.sqlite3", "msg.db-wal", "msg.db-shm", "msg.db-journal")) {
            val hit = policy.check(file(name))
            assertNotNull("$name should be protected", hit)
            assertEquals(ProtectionSource.CORE, hit!!.source)
        }
        assertNull(policy.check(file("msg.db.bak")))
        assertNull(policy.check(file("notes.txt")))
    }

    @Test
    fun keywordRulesMatchNameAndPathIgnoringCase() {
        val policy = ProtectionPolicy(emptyList(), DEFAULT_RULES)
        assertEquals(ProtectionSource.RULE, policy.check(file("2024聊天记录.pdf"))!!.source)
        assertEquals(ProtectionSource.RULE, policy.check(file("CHATLOG_01.txt"))!!.source)
        assertEquals(ProtectionSource.RULE, policy.check(file("重要合同.docx"))!!.source)
        // 关键词命中相对路径中的目录名
        assertEquals(ProtectionSource.RULE, policy.check(file("notes.txt", "tencent/MicroMsg/重要资料"))!!.source)
        assertNull(policy.check(file("普通合同.pdf")))
    }

    @Test
    fun folderRuleMatchesWholeDirectorySegmentOnly() {
        val policy = ProtectionPolicy(emptyList(), DEFAULT_RULES)
        assertNotNull(policy.check(file("data.bin", "tencent/MicroMsg/Backup")))
        assertNotNull(policy.check(file("data.bin", "tencent/MicroMsg/Download/backup/2024")))
        // 仅目录段匹配，文件名相似不触发目录规则
        assertNull(policy.check(file("Backup.zip")))
        assertNull(policy.check(file("data.bin", "tencent/MicroMsg/MyBackup")))
    }

    @Test
    fun customExtensionAndKeywordRulesWork() {
        val rules = listOf(
            ExclusionRule("k1", RuleType.KEYWORD, "合同"),
            ExclusionRule("e1", RuleType.EXTENSION, "zip")
        )
        val policy = ProtectionPolicy(emptyList(), rules)
        assertNotNull(policy.check(file("合同扫描件.pdf")))
        assertNotNull(policy.check(file("a.ZIP")))
        assertNotNull(policy.check(file("a.zip")))
        assertNull(policy.check(file("a.zip.txt")))
        assertNull(policy.check(file("普通.pdf")))
    }

    @Test
    fun emptyRulesProtectNothingExceptWhitelistAndCore() {
        val policy = ProtectionPolicy(emptyList(), emptyList())
        assertNull(policy.check(file("important_chatlog.zip")))
        assertNotNull(policy.check(file("x.db")))
        assertTrue(DEFAULT_RULES.isNotEmpty())
    }
}
