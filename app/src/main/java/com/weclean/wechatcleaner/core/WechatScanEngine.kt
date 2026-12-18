package com.weclean.wechatcleaner.core

import com.weclean.wechatcleaner.model.RawDuplicateGroup
import com.weclean.wechatcleaner.model.RootScanResult
import com.weclean.wechatcleaner.model.RootStatus
import com.weclean.wechatcleaner.model.ScanRoot
import com.weclean.wechatcleaner.model.ScannedFile
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.nio.file.FileVisitResult
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.SimpleFileVisitor
import java.nio.file.attribute.BasicFileAttributes
import java.security.MessageDigest

class WechatScanEngine {

    data class RootEnumeration(
        val result: RootScanResult,
        val files: List<ScannedFile>,
        val unreadable: Int,
        val cancelled: Boolean
    )

    /**
     * 遍历单个微信根目录。使用 walkFileTree 默认不跟随符号链接，并二次校验 canonicalPath，
     * 确保任何情况下都不会越出 root 边界。
     */
    fun enumerateRoot(
        root: ScanRoot,
        onFileFound: (ScannedFile) -> Unit = {},
        shouldCancel: () -> Boolean = { false }
    ): RootEnumeration {
        if (root.restricted) {
            return RootEnumeration(
                RootScanResult(
                    id = root.id,
                    label = root.label,
                    relativePath = root.relativePath,
                    status = RootStatus.RESTRICTED,
                    note = "Android 11 及以上系统禁止第三方应用访问 Android/data，已跳过"
                ),
                emptyList(), 0, false
            )
        }

        val dir = root.directory
        if (!dir.exists()) {
            return RootEnumeration(
                RootScanResult(root.id, root.label, root.relativePath, RootStatus.NOT_FOUND),
                emptyList(), 0, false
            )
        }
        if (!dir.isDirectory) {
            return RootEnumeration(
                RootScanResult(root.id, root.label, root.relativePath, RootStatus.NO_ACCESS, note = "路径不是目录"),
                emptyList(), 0, false
            )
        }

        val rootPath: Path = try {
            dir.toPath().toRealPath()
        } catch (e: Exception) {
            return RootEnumeration(
                RootScanResult(root.id, root.label, root.relativePath, RootStatus.NO_ACCESS, note = "无法读取目录"),
                emptyList(), 0, false
            )
        }
        if (!Files.isDirectory(rootPath) || !Files.isReadable(rootPath)) {
            return RootEnumeration(
                RootScanResult(root.id, root.label, root.relativePath, RootStatus.NO_ACCESS, note = "没有读取权限"),
                emptyList(), 0, false
            )
        }

        val rootCanonical = rootPath.toString()
        val files = ArrayList<ScannedFile>()
        var unreadable = 0
        var totalBytes = 0L
        var cancelled = false

        try {
            Files.walkFileTree(
                rootPath,
                emptySet(),
                64,
                object : SimpleFileVisitor<Path>() {
                    override fun preVisitDirectory(dir: Path, attrs: BasicFileAttributes): FileVisitResult {
                        if (shouldCancel()) {
                            cancelled = true
                            return FileVisitResult.TERMINATE
                        }
                        if (dir != rootPath) {
                            if (attrs.isSymbolicLink) return FileVisitResult.SKIP_SUBTREE
                            val real = try {
                                dir.toRealPath().toString()
                            } catch (e: Exception) {
                                unreadable++
                                return FileVisitResult.SKIP_SUBTREE
                            }
                            if (!WechatPathGuard.isSameOrWithinRoot(rootCanonical, real)) {
                                return FileVisitResult.SKIP_SUBTREE
                            }
                        }
                        return FileVisitResult.CONTINUE
                    }

                    override fun visitFile(file: Path, attrs: BasicFileAttributes): FileVisitResult {
                        if (shouldCancel()) {
                            cancelled = true
                            return FileVisitResult.TERMINATE
                        }
                        if (attrs.isSymbolicLink || !attrs.isRegularFile) return FileVisitResult.CONTINUE
                        val canonical = try {
                            file.toRealPath().toString()
                        } catch (e: Exception) {
                            unreadable++
                            return FileVisitResult.CONTINUE
                        }
                        if (!WechatPathGuard.isStrictlyWithinRoot(rootCanonical, canonical)) {
                            return FileVisitResult.CONTINUE
                        }
                        val name = file.fileName?.toString() ?: return FileVisitResult.CONTINUE
                        val extension = FileClassifier.extensionOf(name)
                        val subPath = rootPath.relativize(file).toString().replace('\\', '/')
                        val scanned = ScannedFile(
                            path = canonical,
                            relativePath = root.relativePath + "/" + subPath,
                            name = name,
                            size = attrs.size().coerceAtLeast(0L),
                            lastModified = attrs.lastModifiedTime().toMillis(),
                            category = FileClassifier.classify(extension),
                            extension = extension
                        )
                        files.add(scanned)
                        totalBytes += scanned.size
                        onFileFound(scanned)
                        return FileVisitResult.CONTINUE
                    }

                    override fun visitFileFailed(file: Path, exc: IOException): FileVisitResult {
                        unreadable++
                        return FileVisitResult.CONTINUE
                    }
                }
            )
        } catch (e: Exception) {
            if (files.isEmpty()) {
                return RootEnumeration(
                    RootScanResult(
                        root.id, root.label, root.relativePath, RootStatus.NO_ACCESS,
                        canonicalPath = rootCanonical,
                        note = "读取失败：${e.message ?: "没有权限"}"
                    ),
                    emptyList(), unreadable + 1, cancelled
                )
            }
            unreadable++
        }

        val status = when {
            cancelled -> RootStatus.OK
            files.isNotEmpty() -> RootStatus.OK
            unreadable > 0 -> RootStatus.NO_ACCESS
            else -> RootStatus.EMPTY
        }
        val note = when {
            cancelled -> "扫描已停止"
            unreadable > 0 -> "$unreadable 个项目无法读取"
            else -> null
        }
        return RootEnumeration(
            result = RootScanResult(
                id = root.id,
                label = root.label,
                relativePath = root.relativePath,
                status = status,
                fileCount = files.size,
                totalBytes = totalBytes,
                canonicalPath = rootCanonical,
                note = note
            ),
            files = files,
            unreadable = unreadable,
            cancelled = cancelled
        )
    }
}

object DuplicateFinder {
    private const val BUFFER_SIZE = 128 * 1024
    private val HEX = "0123456789abcdef".toCharArray()

    data class HashOutcome(
        val files: List<ScannedFile>,
        val groups: List<RawDuplicateGroup>,
        val candidates: Int,
        val unreadable: Int,
        val cancelled: Boolean
    )

    /**
     * 仅对“存在相同大小伙伴”的文件计算完整 SHA-256，避免对全部文件做无谓读取。
     * 分组按 (size, sha256) 精确匹配，不做任何模糊判断。
     */
    fun hashCandidates(
        files: List<ScannedFile>,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
        shouldCancel: () -> Boolean = { false }
    ): HashOutcome {
        val sizeCounts = HashMap<Long, Int>()
        for (file in files) {
            if (file.size > 0 && file.sha256 == null) {
                sizeCounts[file.size] = (sizeCounts[file.size] ?: 0) + 1
            }
        }
        val candidates = files.filter { it.sha256 == null && it.size > 0 && (sizeCounts[it.size] ?: 0) > 1 }
        val hashed = HashMap<String, String>()
        var done = 0
        var unreadable = 0
        var cancelled = false
        onProgress(0, candidates.size)

        for (file in candidates) {
            if (shouldCancel()) {
                cancelled = true
                break
            }
            val digest = hashFile(file.path, file.size)
            if (digest == null) unreadable++ else hashed[file.path] = digest
            done++
            onProgress(done, candidates.size)
        }

        if (cancelled) {
            return HashOutcome(files, emptyList(), candidates.size, unreadable, true)
        }

        val updatedFiles = files.map { file ->
            val digest = hashed[file.path]
            if (digest != null) file.copy(sha256 = digest) else file
        }
        return HashOutcome(
            files = updatedFiles,
            groups = buildGroups(updatedFiles),
            candidates = candidates.size,
            unreadable = unreadable,
            cancelled = false
        )
    }

    fun buildGroups(files: List<ScannedFile>): List<RawDuplicateGroup> {
        val grouped = files.asSequence()
            .filter { it.sha256 != null && it.size > 0 }
            .groupBy { it.size to it.sha256!! }
            .values
            .filter { it.size > 1 }

        return grouped.map { members ->
            val sorted = members.sortedWith(compareBy<ScannedFile>({ it.lastModified }, { it.path }))
            val size = sorted[0].size
            val sha = sorted[0].sha256!!
            RawDuplicateGroup(
                id = "$size-${sha.take(12)}",
                sha256 = sha,
                size = size,
                paths = sorted.map { it.path }
            )
        }.sortedWith(compareByDescending<RawDuplicateGroup> { it.wastedBytes }.thenBy { it.id })
    }

    fun hashFile(path: String, expectedSize: Long? = null): String? {
        return try {
            val file = File(path)
            if (!file.isFile || Files.isSymbolicLink(file.toPath())) return null
            if (expectedSize != null && file.length() != expectedSize) return null
            val digest = MessageDigest.getInstance("SHA-256")
            FileInputStream(file).use { input ->
                val buffer = ByteArray(BUFFER_SIZE)
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    if (read > 0) digest.update(buffer, 0, read)
                }
            }
            toHex(digest.digest())
        } catch (e: Exception) {
            null
        }
    }

    private fun toHex(bytes: ByteArray): String {
        val out = CharArray(bytes.size * 2)
        for (i in bytes.indices) {
            val value = bytes[i].toInt() and 0xFF
            out[i * 2] = HEX[value ushr 4]
            out[i * 2 + 1] = HEX[value and 0x0F]
        }
        return String(out)
    }
}
