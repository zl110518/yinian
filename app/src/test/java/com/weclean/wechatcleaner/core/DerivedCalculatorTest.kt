package com.weclean.wechatcleaner.core

import com.weclean.wechatcleaner.model.FileCategory
import com.weclean.wechatcleaner.model.RawDuplicateGroup
import com.weclean.wechatcleaner.model.ScannedFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DerivedCalculatorTest {

    private val day = DerivedData.DAY_MS
    private val now = 1_700_000_000_000L

    private fun file(
        name: String,
        size: Long,
        daysAgo: Long,
        directory: String = "tencent/MicroMsg/Download",
        sha: String? = null,
        extraMs: Long = 0L
    ): ScannedFile {
        val ext = FileClassifier.extensionOf(name)
        val rel = "$directory/$name"
        return ScannedFile(
            path = "/storage/emulated/0/$rel",
            relativePath = rel,
            name = name,
            size = size,
            lastModified = now - daysAgo * day + extraMs,
            category = FileClassifier.classify(ext),
            extension = ext,
            sha256 = sha
        )
    }

    private val oldJpg = file("old.jpg", 100, 100, sha = "h1")
    private val copy1 = file("copy1.jpg", 100, 50, sha = "h1")
    private val copy2 = file("copy2.jpg", 100, 10, sha = "h1")
    private val doc = file("doc.pdf", 200, 40)
    private val chatDb = file("chat.db", 300, 200)
    private val important = file("重要合同.pdf", 50, 200)
    private val recent = file("recent.png", 30, 5)
    private val backup = file("backup.zip", 400, 200, directory = "tencent/MicroMsg/Backup")

    private val files = listOf(oldJpg, copy1, copy2, doc, chatDb, important, recent, backup)
    private val rawGroups = listOf(
        RawDuplicateGroup("g1", "h1", 100, listOf(oldJpg.path, copy1.path, copy2.path))
    )

    private fun compute(
        duplicateSelection: Set<String> = emptySet(),
        expiredSelection: Set<String> = emptySet(),
        expiryDays: Int = 30,
        policy: ProtectionPolicy = ProtectionPolicy(emptyList(), DEFAULT_RULES)
    ): DerivedData = DerivedCalculator.compute(
        files = files,
        rawGroups = rawGroups,
        policy = policy,
        duplicateSelection = duplicateSelection,
        expiredSelection = expiredSelection,
        expiryDays = expiryDays,
        now = now
    )

    @Test
    fun recommendsDeletingNewerCopiesAndKeepsOldest() {
        val derived = compute()
        assertEquals(1, derived.duplicateGroups.size)
        val group = derived.duplicateGroups[0]
        assertEquals(3, group.copies.size)
        assertEquals(setOf(copy1.path, copy2.path), derived.recommendedDuplicateSelection)
        assertEquals(2, derived.recommendedDuplicateCount)
        assertEquals(200L, derived.recommendedDuplicateBytes)
        assertEquals(0, derived.duplicateSelectedCount)
        assertEquals(200L, group.wastedBytes)

        val selected = compute(duplicateSelection = derived.recommendedDuplicateSelection)
        val selectedGroup = selected.duplicateGroups[0]
        assertEquals(2, selected.duplicateSelectedCount)
        assertEquals(200L, selected.duplicateSelectedBytes)
        assertTrue(selectedGroup.copies.first { it.file.path == oldJpg.path }.isSoleKeeper)
        assertTrue(selectedGroup.copies.first { it.file.path == copy1.path }.canSetKeeper)
        assertTrue(selectedGroup.copies.first { it.file.path == copy2.path }.selected)
    }

    @Test
    fun neverAllowsSelectingEveryCopyInAGroup() {
        // 即使上层传入“全选”，也会强制保留最旧的一份
        val derived = compute(duplicateSelection = setOf(oldJpg.path, copy1.path, copy2.path))
        assertEquals(2, derived.duplicateGroups[0].selectedCount)
        assertFalse(derived.duplicateGroups[0].copies.first { it.file.path == oldJpg.path }.selected)
    }

    @Test
    fun expiredFilesRespectThresholdAndProtectionRules() {
        val derived = compute()
        assertEquals(listOf("old.jpg", "copy1.jpg", "doc.pdf"), derived.expiredFiles.map { it.file.name })
        assertEquals(listOf(100L, 50L, 40L), derived.expiredFiles.map { it.ageDays })
        assertEquals(3, derived.expiredCount)
        assertEquals(400L, derived.expiredBytes)
        assertFalse(derived.expiredFiles.any { it.file.name == "chat.db" })
        assertFalse(derived.expiredFiles.any { it.file.name == "重要合同.pdf" })
        assertFalse(derived.expiredFiles.any { it.file.name == "backup.zip" })
        assertFalse(derived.expiredFiles.any { it.file.name == "recent.png" })

        val protectedKeys = derived.protectedReasons.keys
        assertTrue(chatDb.path in protectedKeys)
        assertTrue(important.path in protectedKeys)
        assertTrue(backup.path in protectedKeys)
        assertFalse(copy1.path in protectedKeys)

        val derived90 = compute(expiryDays = 90)
        assertEquals(listOf("old.jpg"), derived90.expiredFiles.map { it.file.name })
        assertEquals(100L, derived90.expiredBytes)
    }

    @Test
    fun expiryThresholdIsInclusiveAtExactlyNDays() {
        val edge = file("edge.txt", 10, 30, extraMs = 0)
        val fresh = file("fresh.txt", 10, 30, extraMs = 1)
        val derived = DerivedCalculator.compute(
            files = listOf(edge, fresh),
            rawGroups = emptyList(),
            policy = ProtectionPolicy(emptyList(), DEFAULT_RULES),
            duplicateSelection = emptySet(),
            expiredSelection = setOf(edge.path, fresh.path),
            expiryDays = 30,
            now = now
        )
        assertEquals(listOf("edge.txt"), derived.expiredFiles.map { it.file.name })
        assertEquals(1, derived.expiredSelectedCount)
        assertEquals(10L, derived.expiredSelectedBytes)
    }

    @Test
    fun potentialReclaimIsUnionOfRecommendedDuplicatesAndExpiredFiles() {
        val d30 = compute()
        // 推荐副本 {copy1, copy2} ∪ 过期 {old, copy1, doc}，copy1 只计一次
        assertEquals(500L, d30.potentialReclaimBytes)

        val d90 = compute(expiryDays = 90)
        assertEquals(300L, d90.potentialReclaimBytes)
    }

    @Test
    fun summarizesCategoryStatsAndTotals() {
        val derived = compute()
        assertEquals(8, derived.totalFiles)
        assertEquals(1280L, derived.totalBytes)
        val byCategory = derived.categoryStats.associateBy { it.category }
        assertEquals(4, byCategory[FileCategory.IMAGE]!!.count)
        assertEquals(330L, byCategory[FileCategory.IMAGE]!!.bytes)
        assertEquals(2, byCategory[FileCategory.DOCUMENT]!!.count)
        assertEquals(250L, byCategory[FileCategory.DOCUMENT]!!.bytes)
        assertEquals(1, byCategory[FileCategory.OTHER]!!.count)
        assertEquals(300L, byCategory[FileCategory.OTHER]!!.bytes)
        assertEquals(1, byCategory[FileCategory.ARCHIVE]!!.count)
        assertEquals(400L, byCategory[FileCategory.ARCHIVE]!!.bytes)
        assertEquals(0, byCategory[FileCategory.VIDEO]!!.count)
        assertEquals(listOf(FileCategory.IMAGE, FileCategory.VIDEO, FileCategory.VOICE, FileCategory.DOCUMENT, FileCategory.ARCHIVE, FileCategory.APK, FileCategory.OTHER), derived.categoryStats.map { it.category })
    }

    @Test
    fun whitelistedCopyBecomesSafeKeeperAndItsOtherCopiesRemainCleanable() {
        val policy = ProtectionPolicy(listOf(oldJpg.path), DEFAULT_RULES)
        val derived = compute(policy = policy)
        // old.jpg 受保护后，copy1/copy2 都可安全清理
        assertEquals(setOf(copy1.path, copy2.path), derived.recommendedDuplicateSelection)
        assertEquals(2, derived.recommendedDuplicateCount)
        assertEquals(200L, derived.recommendedDuplicateBytes)

        val selected = compute(policy = policy, duplicateSelection = derived.recommendedDuplicateSelection)
        val copies = selected.duplicateGroups[0].copies
        val protectedCopy = copies.first { it.file.path == oldJpg.path }
        assertEquals(ProtectionSource.WHITELIST, protectedCopy.protection!!.source)
        assertFalse(protectedCopy.selected)
        assertFalse(protectedCopy.isSoleKeeper)
        assertTrue(copies.first { it.file.path == copy1.path }.selected)
        assertFalse(copies.first { it.file.path == copy1.path }.canSetKeeper)
        // old.jpg 已受保护，不再计入过期；过期只剩 copy1 与 doc
        assertEquals(listOf("copy1.jpg", "doc.pdf"), selected.expiredFiles.map { it.file.name })
        assertEquals(400L, selected.potentialReclaimBytes)
    }

    @Test
    fun groupWithAllCopiesProtectedCannotBeCleaned() {
        val policy = ProtectionPolicy(listOf(oldJpg.path, copy1.path, copy2.path), emptyList())
        val derived = compute(policy = policy, duplicateSelection = setOf(oldJpg.path, copy1.path, copy2.path))
        assertEquals(0, derived.recommendedDuplicateCount)
        assertEquals(0L, derived.recommendedDuplicateBytes)
        assertEquals(0, derived.duplicateSelectedCount)
        assertEquals(0L, derived.duplicateSelectedBytes)
        assertTrue(derived.duplicateGroups[0].copies.all { it.protection?.source == ProtectionSource.WHITELIST })
    }

    @Test
    fun soleKeeperActionsOnlyExistWhenExactlyOneUnprotectedCopyIsKept() {
        val oneKept = compute(duplicateSelection = setOf(copy2.path))
        val copies = oneKept.duplicateGroups[0].copies
        // old 与 copy1 都未选中，不存在唯一保留者，不显示“设为保留”
        assertTrue(copies.none { it.isSoleKeeper })
        assertFalse(copies.first { it.file.path == copy2.path }.canSetKeeper)
        assertEquals(1, oneKept.duplicateSelectedCount)
        assertNull(copies.first { it.file.path == copy1.path }.protection)
    }
}
