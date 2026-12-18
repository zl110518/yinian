package com.weclean.wechatcleaner.core

import com.weclean.wechatcleaner.model.FileCategory
import com.weclean.wechatcleaner.model.RawDuplicateGroup
import com.weclean.wechatcleaner.model.ScannedFile

data class DuplicateCopyView(
    val file: ScannedFile,
    val protection: ProtectionHit?,
    val selected: Boolean,
    val isSoleKeeper: Boolean,
    val canSetKeeper: Boolean
)

data class DuplicateGroupView(
    val id: String,
    val sha256: String,
    val size: Long,
    val copies: List<DuplicateCopyView>
) {
    val selectedCopies: List<DuplicateCopyView> get() = copies.filter { it.protection == null && it.selected }
    val selectedCount: Int get() = selectedCopies.size
    val reclaimBytes: Long get() = selectedCopies.sumOf { it.file.size }
    val wastedBytes: Long get() = size * (copies.size - 1).coerceAtLeast(0)
}

data class ExpiredFileView(
    val file: ScannedFile,
    val ageDays: Long,
    val selected: Boolean
)

data class CategoryStat(
    val category: FileCategory,
    val count: Int,
    val bytes: Long
)

data class DerivedData(
    val protectedReasons: Map<String, ProtectionHit>,
    val duplicateGroups: List<DuplicateGroupView>,
    val recommendedDuplicateSelection: Set<String>,
    val recommendedDuplicateBytes: Long,
    val recommendedDuplicateCount: Int,
    val expiredFiles: List<ExpiredFileView>,
    val expiredBytes: Long,
    val expiredCount: Int,
    val categoryStats: List<CategoryStat>,
    val totalFiles: Int,
    val totalBytes: Long,
    val potentialReclaimBytes: Long,
    val duplicateSelectedBytes: Long,
    val duplicateSelectedCount: Int,
    val expiredSelectedBytes: Long,
    val expiredSelectedCount: Int
) {
    companion object {
        val EMPTY = DerivedData(
            protectedReasons = emptyMap(),
            duplicateGroups = emptyList(),
            recommendedDuplicateSelection = emptySet(),
            recommendedDuplicateBytes = 0L,
            recommendedDuplicateCount = 0,
            expiredFiles = emptyList(),
            expiredBytes = 0L,
            expiredCount = 0,
            categoryStats = FileCategory.displayOrder.map { CategoryStat(it, 0, 0L) },
            totalFiles = 0,
            totalBytes = 0L,
            potentialReclaimBytes = 0L,
            duplicateSelectedBytes = 0L,
            duplicateSelectedCount = 0,
            expiredSelectedBytes = 0L,
            expiredSelectedCount = 0
        )

        const val DAY_MS = 24L * 60L * 60L * 1000L
    }
}

object DerivedCalculator {

    fun compute(
        files: List<ScannedFile>,
        rawGroups: List<RawDuplicateGroup>,
        policy: ProtectionPolicy,
        duplicateSelection: Set<String>,
        expiredSelection: Set<String>,
        expiryDays: Int,
        now: Long
    ): DerivedData {
        val protectedReasons = HashMap<String, ProtectionHit>()
        for (file in files) {
            policy.check(file)?.let { protectedReasons[file.path] = it }
        }
        val fileByPath = files.associateBy { it.path }

        val groups = ArrayList<DuplicateGroupView>(rawGroups.size)
        val recommended = HashSet<String>()

        for (raw in rawGroups) {
            val members = raw.paths.mapNotNull { fileByPath[it] }.distinctBy { it.path }
            if (members.size < 2) continue

            val unprotected = members.filter { it.path !in protectedReasons }
            val hasProtected = unprotected.size < members.size

            var selectedPaths = unprotected.filter { it.path in duplicateSelection }.map { it.path }.toSet()
            if (!hasProtected && unprotected.isNotEmpty() && selectedPaths.size >= unprotected.size) {
                // 安全兜底：任何一组重复文件都不允许被全部选中删除。
                selectedPaths = selectedPaths - unprotected.first().path
            }

            val recommendedForGroup = if (hasProtected) {
                unprotected.map { it.path }.toSet()
            } else {
                unprotected.drop(1).map { it.path }.toSet()
            }
            recommended.addAll(recommendedForGroup)

            val unselectedUnprotected = unprotected.count { it.path !in selectedPaths }
            val soleKeeper = if (!hasProtected && unselectedUnprotected == 1) {
                unprotected.firstOrNull { it.path !in selectedPaths }
            } else {
                null
            }

            val copies = members.map { file ->
                val protection = protectedReasons[file.path]
                val selected = protection == null && file.path in selectedPaths
                DuplicateCopyView(
                    file = file,
                    protection = protection,
                    selected = selected,
                    isSoleKeeper = protection == null && !selected && soleKeeper?.path == file.path,
                    canSetKeeper = protection == null && selected && soleKeeper != null
                )
            }
            groups.add(DuplicateGroupView(raw.id, raw.sha256, raw.size, copies))
        }

        val recommendedBytes = recommended.sumOf { fileByPath[it]?.size ?: 0L }
        val duplicateSelectedCopies = groups.flatMap { it.selectedCopies }

        val threshold = now - expiryDays.toLong() * DerivedData.DAY_MS
        val expired = files.asSequence()
            .filter { it.path !in protectedReasons && it.lastModified <= threshold }
            .sortedWith(compareBy<ScannedFile>({ it.lastModified }, { it.path }))
            .map { file ->
                ExpiredFileView(
                    file = file,
                    ageDays = ((now - file.lastModified).coerceAtLeast(0L)) / DerivedData.DAY_MS,
                    selected = file.path in expiredSelection
                )
            }
            .toList()
        val expiredSelectedFiles = expired.filter { it.selected }

        val categoryStats = FileCategory.displayOrder.map { category ->
            var count = 0
            var bytes = 0L
            for (file in files) {
                if (file.category == category) {
                    count++
                    bytes += file.size
                }
            }
            CategoryStat(category, count, bytes)
        }

        val potentialPaths = HashSet<String>(recommended.size + expired.size)
        potentialPaths.addAll(recommended)
        for (item in expired) potentialPaths.add(item.file.path)
        val potentialReclaimBytes = potentialPaths.sumOf { fileByPath[it]?.size ?: 0L }

        return DerivedData(
            protectedReasons = protectedReasons,
            duplicateGroups = groups,
            recommendedDuplicateSelection = recommended,
            recommendedDuplicateBytes = recommendedBytes,
            recommendedDuplicateCount = recommended.size,
            expiredFiles = expired,
            expiredBytes = expired.sumOf { it.file.size },
            expiredCount = expired.size,
            categoryStats = categoryStats,
            totalFiles = files.size,
            totalBytes = files.sumOf { it.size },
            potentialReclaimBytes = potentialReclaimBytes,
            duplicateSelectedBytes = duplicateSelectedCopies.sumOf { it.file.size },
            duplicateSelectedCount = duplicateSelectedCopies.size,
            expiredSelectedBytes = expiredSelectedFiles.sumOf { it.file.size },
            expiredSelectedCount = expiredSelectedFiles.size
        )
    }
}
