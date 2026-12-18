package com.weclean.wechatcleaner.model

import java.io.File

enum class FileCategory(val label: String, val badge: String) {
    IMAGE("图片", "图"),
    VIDEO("视频", "视"),
    VOICE("语音", "语"),
    DOCUMENT("文档", "文"),
    ARCHIVE("压缩包", "压"),
    APK("安装包", "装"),
    OTHER("其他", "他");

    companion object {
        val displayOrder: List<FileCategory> = listOf(IMAGE, VIDEO, VOICE, DOCUMENT, ARCHIVE, APK, OTHER)
    }
}

data class ScannedFile(
    val path: String,
    val relativePath: String,
    val name: String,
    val size: Long,
    val lastModified: Long,
    val category: FileCategory,
    val extension: String,
    val sha256: String? = null
)

data class WhitelistedFile(
    val path: String,
    val name: String,
    val relativePath: String,
    val size: Long,
    val addedAt: Long
)

enum class RuleType(val label: String, val hint: String) {
    KEYWORD("关键词", "例如：合同、身份证、发票"),
    EXTENSION("扩展名", "例如：zip（无需输入点号）"),
    FOLDER("目录名", "例如：工作资料（任意层级的目录名）")
}

data class ExclusionRule(
    val id: String,
    val type: RuleType,
    val value: String,
    val isDefault: Boolean = false
)

enum class RootStatus(val label: String) {
    OK("已扫描"),
    EMPTY("空目录"),
    NOT_FOUND("未发现"),
    NO_ACCESS("无法访问"),
    RESTRICTED("系统限制")
}

data class ScanRoot(
    val id: String,
    val label: String,
    val relativePath: String,
    val directory: File,
    val restricted: Boolean = false
)

data class RootScanResult(
    val id: String,
    val label: String,
    val relativePath: String,
    val status: RootStatus,
    val fileCount: Int = 0,
    val totalBytes: Long = 0L,
    val canonicalPath: String? = null,
    val note: String? = null
)

enum class ScanPhase { ENUMERATING, HASHING, FINISHING }

data class ScanProgress(
    val phase: ScanPhase,
    val rootName: String = "",
    val current: Int = 0,
    val total: Int = 0,
    val filesFound: Int = 0,
    val bytesFound: Long = 0L
)

sealed interface ScanState {
    data object Idle : ScanState
    data class Running(val progress: ScanProgress) : ScanState
    data class Success(val scannedAt: Long, val fileCount: Int, val totalBytes: Long) : ScanState
    data object Cancelled : ScanState
    data class Failed(val message: String) : ScanState
}

data class RawDuplicateGroup(
    val id: String,
    val sha256: String,
    val size: Long,
    val paths: List<String>
) {
    val wastedBytes: Long get() = size * (paths.size - 1).coerceAtLeast(0)
}

data class ScanSnapshot(
    val files: List<ScannedFile>,
    val rootResults: List<RootScanResult>,
    val rawDuplicateGroups: List<RawDuplicateGroup>,
    val scannedAt: Long,
    val unreadableCount: Int = 0,
    val duplicateCandidates: Int = 0
)

enum class CleanupSource { DUPLICATES, EXPIRED }

data class CleanupPreview(
    val source: CleanupSource,
    val files: List<ScannedFile>
) {
    val totalBytes: Long get() = files.sumOf { it.size }
}

data class CleanupProgress(
    val done: Int,
    val total: Int,
    val currentName: String,
    val freedBytes: Long
)

data class CleanupFailure(val name: String, val reason: String)

data class CleanupResult(
    val source: CleanupSource,
    val requestedCount: Int,
    val deletedCount: Int,
    val freedBytes: Long,
    val skippedCount: Int,
    val failures: List<CleanupFailure>
)

enum class AppScreen { HOME, RULES }

enum class HomeTab(val label: String) {
    OVERVIEW("概览"),
    DUPLICATES("重复"),
    EXPIRED("过期")
}
