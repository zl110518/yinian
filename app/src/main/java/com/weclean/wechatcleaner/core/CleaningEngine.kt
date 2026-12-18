package com.weclean.wechatcleaner.core

import com.weclean.wechatcleaner.model.CleanupFailure
import com.weclean.wechatcleaner.model.CleanupProgress
import com.weclean.wechatcleaner.model.CleanupResult
import com.weclean.wechatcleaner.model.CleanupSource
import com.weclean.wechatcleaner.model.ScannedFile
import java.io.File
import java.nio.file.Files
import java.nio.file.Paths

/**
 * 实际删除入口。三重防线：
 * 1. 保护策略（白名单 / 系统保护 / 排除规则）在删除前重新校验；
 * 2. canonicalPath 必须严格位于本次已确认的微信根目录内；
 * 3. 拒绝符号链接、目录和已不存在的文件。
 */
class CleaningEngine(
    private val allowedRoots: Collection<String>,
    private val protection: (ScannedFile) -> ProtectionHit?
) {
    data class Outcome(
        val result: CleanupResult,
        val cancelled: Boolean
    )

    fun clean(
        files: List<ScannedFile>,
        source: CleanupSource,
        onProgress: (CleanupProgress) -> Unit = {},
        onDeleted: (String) -> Unit = {},
        shouldCancel: () -> Boolean = { false }
    ): Outcome {
        val uniqueFiles = files.distinctBy { it.path }
        var deleted = 0
        var skipped = 0
        var freed = 0L
        var cancelled = false
        val failures = ArrayList<CleanupFailure>()

        onProgress(CleanupProgress(0, uniqueFiles.size, uniqueFiles.firstOrNull()?.name ?: "", 0L))

        for ((index, scanned) in uniqueFiles.withIndex()) {
            if (shouldCancel()) {
                cancelled = true
                break
            }
            val hit = protection(scanned)
            if (hit != null) {
                skipped++
            } else {
                try {
                    val file = File(scanned.path)
                    val canonical = file.canonicalPath
                    when {
                        !WechatPathGuard.isStrictlyWithinAnyRoot(canonical, allowedRoots) -> skipped++
                        Files.isSymbolicLink(Paths.get(canonical)) -> skipped++
                        !file.exists() || !file.isFile -> skipped++
                        file.delete() -> {
                            deleted++
                            freed += scanned.size
                            onDeleted(canonical)
                        }
                        else -> failures.add(CleanupFailure(scanned.name, "系统拒绝删除或文件被占用"))
                    }
                } catch (e: Exception) {
                    failures.add(CleanupFailure(scanned.name, e.message ?: "删除失败"))
                }
            }
            val nextName = uniqueFiles.getOrNull(index + 1)?.name ?: scanned.name
            onProgress(CleanupProgress(index + 1, uniqueFiles.size, nextName, freed))
        }

        return Outcome(
            result = CleanupResult(
                source = source,
                requestedCount = uniqueFiles.size,
                deletedCount = deleted,
                freedBytes = freed,
                skippedCount = skipped,
                failures = failures
            ),
            cancelled = cancelled
        )
    }
}
