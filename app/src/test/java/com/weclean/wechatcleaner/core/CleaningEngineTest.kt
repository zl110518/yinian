package com.weclean.wechatcleaner.core

import com.weclean.wechatcleaner.model.CleanupProgress
import com.weclean.wechatcleaner.model.CleanupSource
import com.weclean.wechatcleaner.model.ExclusionRule
import com.weclean.wechatcleaner.model.RuleType
import com.weclean.wechatcleaner.model.ScannedFile
import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CleaningEngineTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun scanned(root: File, file: File, relativeSub: String): ScannedFile {
        val name = file.name
        val ext = FileClassifier.extensionOf(name)
        return ScannedFile(
            path = file.canonicalPath,
            relativePath = "tencent/MicroMsg/$relativeSub",
            name = name,
            size = if (file.isFile) file.length() else 0L,
            lastModified = file.lastModified(),
            category = FileClassifier.classify(ext),
            extension = ext
        )
    }

    @Test
    fun deletesOnlyEligibleFilesInsideAllowedRoots() {
        val root = tempFolder.newFolder("wechat")
        val download = File(root, "Download").apply { mkdirs() }
        val victim = File(download, "victim.bin").apply { writeBytes(ByteArray(128) { 1 }) }
        val protectedFile = File(download, "聊天重要.pdf").apply { writeText("keep me") }
        val outsideDir = tempFolder.newFolder("outside")
        val outside = File(outsideDir, "outside.bin").apply { writeBytes(ByteArray(64) { 2 }) }
        val missing = File(download, "gone.bin")

        val files = listOf(
            scanned(root, victim, "Download/victim.bin"),
            scanned(root, protectedFile, "Download/聊天重要.pdf"),
            scanned(outsideDir, outside, "Download/outside.bin"),
            scanned(root, missing, "Download/gone.bin")
        )
        val policy = ProtectionPolicy(emptyList(), listOf(ExclusionRule("k1", RuleType.KEYWORD, "重要")))
        val engine = CleaningEngine(listOf(root.canonicalPath)) { policy.check(it) }
        val progress = ArrayList<CleanupProgress>()
        val deleted = ArrayList<String>()

        val outcome = engine.clean(
            files = files,
            source = CleanupSource.DUPLICATES,
            onProgress = { progress.add(it) },
            onDeleted = { deleted.add(it) }
        )

        assertFalse(victim.exists())
        assertTrue(protectedFile.exists())
        assertTrue(outside.exists())
        assertEquals(listOf(victim.canonicalPath), deleted)

        val result = outcome.result
        assertFalse(outcome.cancelled)
        assertEquals(CleanupSource.DUPLICATES, result.source)
        assertEquals(4, result.requestedCount)
        assertEquals(1, result.deletedCount)
        assertEquals(128L, result.freedBytes)
        assertEquals(3, result.skippedCount)
        assertTrue(result.failures.isEmpty())

        assertEquals(0, progress.first().done)
        assertEquals(4, progress.last().done)
        assertEquals(128L, progress.last().freedBytes)
    }

    @Test
    fun refusesDirectoriesAndCancellationStopsDeletion() {
        val root = tempFolder.newFolder("cancel")
        val folder = File(root, "folder").apply { mkdirs() }
        File(folder, "inside.txt").writeText("still here")
        val file = File(root, "a.bin").apply { writeText("abc") }
        val engine = CleaningEngine(listOf(root.canonicalPath)) { null }

        val dirOutcome = engine.clean(
            files = listOf(scanned(root, folder, "folder")),
            source = CleanupSource.EXPIRED
        )
        assertEquals(0, dirOutcome.result.deletedCount)
        assertEquals(1, dirOutcome.result.skippedCount)
        assertTrue(folder.exists())

        val cancelOutcome = engine.clean(
            files = listOf(scanned(root, file, "a.bin")),
            source = CleanupSource.EXPIRED,
            shouldCancel = { true }
        )
        assertTrue(cancelOutcome.cancelled)
        assertTrue(file.exists())
        assertEquals(0, cancelOutcome.result.deletedCount)
        assertTrue(cancelOutcome.result.failures.isEmpty())
    }

    @Test
    fun refusesSymlinkInsideRootThatPointsOutside() {
        val root = tempFolder.newFolder("symroot")
        val outside = tempFolder.newFolder("symtarget")
        val target = File(outside, "target.bin").apply { writeText("do not delete") }
        val link = File(root, "link.bin")
        val created = try {
            Files.createSymbolicLink(link.toPath(), target.toPath())
            true
        } catch (e: Exception) {
            false
        }
        assumeTrue("Symbolic links are not supported in this environment", created)

        val engine = CleaningEngine(listOf(root.canonicalPath)) { null }
        val outcome = engine.clean(listOf(scanned(root, link, "link.bin")), CleanupSource.DUPLICATES)

        assertTrue(target.exists())
        assertEquals(0, outcome.result.deletedCount)
        assertEquals(1, outcome.result.skippedCount)
    }

    @Test
    fun rechecksProtectionAtDeletionTime() {
        val root = tempFolder.newFolder("lateprotect")
        val file = File(root, "late.pdf").apply { writeText("protect me now") }
        val item = scanned(root, file, "late.pdf")
        // 预览之后、执行之前新增了白名单：删除入口必须再次拦截
        val engine = CleaningEngine(listOf(root.canonicalPath)) {
            ProtectionHit("文件白名单", ProtectionSource.WHITELIST)
        }
        val outcome = engine.clean(listOf(item), CleanupSource.EXPIRED)
        assertTrue(file.exists())
        assertEquals(0, outcome.result.deletedCount)
        assertEquals(1, outcome.result.skippedCount)
    }
}
