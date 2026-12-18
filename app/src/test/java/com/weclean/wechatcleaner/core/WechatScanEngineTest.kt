package com.weclean.wechatcleaner.core

import com.weclean.wechatcleaner.model.FileCategory
import com.weclean.wechatcleaner.model.RootStatus
import com.weclean.wechatcleaner.model.ScanRoot
import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class WechatScanEngineTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val engine = WechatScanEngine()

    private fun writeFile(file: File, content: String): File {
        file.parentFile?.mkdirs()
        file.writeText(content)
        return file
    }

    @Test
    fun enumeratesFilesWithScopedRelativePathsAndCategories() {
        val root = tempFolder.newFolder("micro")
        File(root, "Download/a.pdf").apply { parentFile?.mkdirs(); writeText("hello") }
        File(root, "Download/sub/pic.JPG").apply { parentFile?.mkdirs(); writeBytes(ByteArray(2048) { 1 }) }

        val outcome = engine.enumerateRoot(ScanRoot("t", "测试目录", "tencent/MicroMsg", root))

        assertEquals(RootStatus.OK, outcome.result.status)
        assertEquals(2, outcome.result.fileCount)
        assertEquals(2053L, outcome.result.totalBytes)
        assertEquals(2, outcome.files.size)
        assertFalse(outcome.cancelled)
        assertEquals(0, outcome.unreadable)

        val pdf = outcome.files.first { it.name == "a.pdf" }
        assertEquals("tencent/MicroMsg/Download/a.pdf", pdf.relativePath)
        assertEquals(FileCategory.DOCUMENT, pdf.category)
        assertEquals("pdf", pdf.extension)
        assertEquals(5L, pdf.size)
        assertTrue(WechatPathGuard.isStrictlyWithinRoot(root.canonicalPath, pdf.path))

        val image = outcome.files.first { it.name == "pic.JPG" }
        assertEquals("tencent/MicroMsg/Download/sub/pic.JPG", image.relativePath)
        assertEquals(FileCategory.IMAGE, image.category)
        assertEquals("jpg", image.extension)
    }

    @Test
    fun returnsTypedStatusForMissingEmptyRestrictedAndNonDirectoryRoots() {
        val missing = File(tempFolder.root, "tencent/MicroMsg")
        assertEquals(RootStatus.NOT_FOUND, engine.enumerateRoot(ScanRoot("m", "缺失", "tencent/MicroMsg", missing)).result.status)

        val empty = tempFolder.newFolder("empty")
        assertEquals(RootStatus.EMPTY, engine.enumerateRoot(ScanRoot("e", "空", "tencent/MicroMsg", empty)).result.status)

        val fileAsRoot = tempFolder.newFile("not-a-dir")
        assertEquals(RootStatus.NO_ACCESS, engine.enumerateRoot(ScanRoot("f", "文件", "tencent/MicroMsg", fileAsRoot)).result.status)

        val restrictedDir = tempFolder.newFolder("app_external")
        File(restrictedDir, "Download/a.pdf").apply { parentFile?.mkdirs(); writeText("x") }
        val restricted = engine.enumerateRoot(ScanRoot("a", "受限", "Android/data/com.tencent.mm", restrictedDir, restricted = true))
        assertEquals(RootStatus.RESTRICTED, restricted.result.status)
        assertTrue(restricted.files.isEmpty())
        assertNotNull(restricted.result.note)
    }

    @Test
    fun skipsSymbolicLinksThatEscapeRoot() {
        val root = tempFolder.newFolder("symroot")
        val download = File(root, "Download").apply { mkdirs() }
        val outside = tempFolder.newFolder("outside")
        File(outside, "secret.jpg").writeText("top-secret")
        val link = File(download, "escape")
        val created = try {
            Files.createSymbolicLink(link.toPath(), outside.toPath())
            true
        } catch (e: Exception) {
            false
        }
        assumeTrue("Symbolic links are not supported in this environment", created)

        val outcome = engine.enumerateRoot(ScanRoot("t", "测试", "tencent/MicroMsg", root))
        assertTrue(outcome.files.none { it.name == "secret.jpg" })
        assertTrue(outcome.files.isEmpty())
    }

    @Test
    fun findsExactDuplicatesAndIgnoresSameSizeDifferentContentAndEmptyFiles() {
        val root = tempFolder.newFolder("dup")
        val a = writeFile(File(root, "Download/a.bin"), "same-content-12345")
        val b = writeFile(File(root, "Download/sub/b_copy.bin"), "same-content-12345")
        val c = writeFile(File(root, "Download/c.bin"), "same-content-12346")
        writeFile(File(root, "Download/unique.bin"), "unique")
        writeFile(File(root, "Download/e1.txt"), "")
        writeFile(File(root, "Download/e2.txt"), "")
        a.setLastModified(1_600_000_000_000L)
        b.setLastModified(1_700_000_000_000L)

        val files = engine.enumerateRoot(ScanRoot("t", "测试", "tencent/MicroMsg", root)).files
        val progress = ArrayList<Pair<Int, Int>>()
        val outcome = DuplicateFinder.hashCandidates(
            files = files,
            onProgress = { done, total -> progress.add(done to total) }
        )

        assertEquals(3, outcome.candidates) // a、b、c 大小相同；unique 与空文件不参与哈希
        assertFalse(outcome.cancelled)
        assertEquals(0, outcome.unreadable)
        assertEquals(1, outcome.groups.size)

        val group = outcome.groups[0]
        assertEquals(18L, group.size)
        assertEquals(listOf(a.canonicalPath, b.canonicalPath), group.paths)
        assertEquals(18L, group.wastedBytes)
        assertEquals(64, group.sha256.length)
        assertEquals("${group.size}-${group.sha256.take(12)}", group.id)
        assertEquals(0 to 3, progress.first())
        assertEquals(3 to 3, progress.last())

        val byName = outcome.files.associateBy { it.name }
        assertNotNull(byName["a.bin"]?.sha256)
        assertEquals(byName["a.bin"]?.sha256, byName["b_copy.bin"]?.sha256)
        assertNotNull(byName["c.bin"]?.sha256)
        assertNotEquals(byName["a.bin"]?.sha256, byName["c.bin"]?.sha256)
        assertNull(byName["unique.bin"]?.sha256)
        assertNull(byName["e1.txt"]?.sha256)
        assertNull(byName["e2.txt"]?.sha256)
    }

    @Test
    fun sortsDuplicateGroupsByWastedBytesDescending() {
        val bigPath = "/fake/big1.bin"
        val bigCopy = "/fake/big2.bin"
        val small1 = "/fake/s1.txt"
        val small2 = "/fake/s2.txt"
        val files = listOf(
            fakeFile(small1, "s.txt", 10, "aaa"),
            fakeFile(small2, "s2.txt", 10, "aaa"),
            fakeFile(bigPath, "b1.bin", 1000, "bbb"),
            fakeFile(bigCopy, "b2.bin", 1000, "bbb"),
            fakeFile("/fake/b3.bin", "b3.bin", 1000, "bbb")
        )
        val groups = DuplicateFinder.buildGroups(files)
        assertEquals(2, groups.size)
        assertEquals(1000L, groups[0].size)
        assertEquals(2000L, groups[0].wastedBytes)
        assertEquals(10L, groups[1].size)
    }

    @Test
    fun hashCancellationReturnsNoGroupsAndMissingFileReturnsNull() {
        val root = tempFolder.newFolder("cancel")
        val a = writeFile(File(root, "a.txt"), "same")
        writeFile(File(root, "b.txt"), "same")
        val files = engine.enumerateRoot(ScanRoot("t", "测试", "tencent/MicroMsg", root)).files

        val outcome = DuplicateFinder.hashCandidates(files, shouldCancel = { true })
        assertTrue(outcome.cancelled)
        assertTrue(outcome.groups.isEmpty())
        assertNull(DuplicateFinder.hashFile(File(tempFolder.root, "missing.bin").absolutePath))
    }

    private fun fakeFile(path: String, name: String, size: Long, sha: String): com.weclean.wechatcleaner.model.ScannedFile {
        val ext = FileClassifier.extensionOf(name)
        return com.weclean.wechatcleaner.model.ScannedFile(
            path = path,
            relativePath = "tencent/MicroMsg/Download/$name",
            name = name,
            size = size,
            lastModified = 0L,
            category = FileClassifier.classify(ext),
            extension = ext,
            sha256 = sha
        )
    }
}
