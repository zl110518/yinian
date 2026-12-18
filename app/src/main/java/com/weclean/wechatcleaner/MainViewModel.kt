package com.weclean.wechatcleaner

import android.app.Application
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.weclean.wechatcleaner.core.CleaningEngine
import com.weclean.wechatcleaner.core.DEFAULT_RULES
import com.weclean.wechatcleaner.core.DerivedCalculator
import com.weclean.wechatcleaner.core.DerivedData
import com.weclean.wechatcleaner.core.DuplicateFinder
import com.weclean.wechatcleaner.core.ProtectionHit
import com.weclean.wechatcleaner.core.ProtectionPolicy
import com.weclean.wechatcleaner.core.RuleValidation
import com.weclean.wechatcleaner.core.RuleValidator
import com.weclean.wechatcleaner.core.StorageAccess
import com.weclean.wechatcleaner.core.WechatRoots
import com.weclean.wechatcleaner.core.WechatScanEngine
import com.weclean.wechatcleaner.data.PreferencesStore
import com.weclean.wechatcleaner.model.AppScreen
import com.weclean.wechatcleaner.model.CleanupFailure
import com.weclean.wechatcleaner.model.CleanupPreview
import com.weclean.wechatcleaner.model.CleanupProgress
import com.weclean.wechatcleaner.model.CleanupResult
import com.weclean.wechatcleaner.model.CleanupSource
import com.weclean.wechatcleaner.model.ExclusionRule
import com.weclean.wechatcleaner.model.HomeTab
import com.weclean.wechatcleaner.model.RootScanResult
import com.weclean.wechatcleaner.model.RootStatus
import com.weclean.wechatcleaner.model.RuleType
import com.weclean.wechatcleaner.model.ScanPhase as ModelScanPhase
import com.weclean.wechatcleaner.model.ScanProgress
import com.weclean.wechatcleaner.model.ScanSnapshot
import com.weclean.wechatcleaner.model.ScanState
import com.weclean.wechatcleaner.model.ScannedFile
import com.weclean.wechatcleaner.model.UiState
import com.weclean.wechatcleaner.model.WhitelistedFile
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val store = PreferencesStore(application)

    private val _uiState = MutableStateFlow(createInitialState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private var scanJob: Job? = null
    private var cleanupJob: Job? = null

    private fun createInitialState(): UiState {
        return UiState(
            permissionGranted = StorageAccess.hasAccess(getApplication()),
            expiryDays = store.expiryDays,
            whitelist = store.loadWhitelist(),
            rules = store.loadRules(),
            now = System.currentTimeMillis()
        )
    }

    private fun computeDerived(state: UiState): DerivedData {
        val snapshot = state.snapshot ?: return DerivedData.EMPTY
        val policy = ProtectionPolicy(state.whitelist.map { it.path }, state.rules)
        return DerivedCalculator.compute(
            files = snapshot.files,
            rawGroups = snapshot.rawDuplicateGroups,
            policy = policy,
            duplicateSelection = state.duplicateSelection,
            expiredSelection = state.expiredSelection,
            expiryDays = state.expiryDays,
            now = state.now
        )
    }

    /** 所有影响派生结果的更新都走这里，保证 UI 状态与统计口径一致。 */
    private fun updateState(transform: (UiState) -> UiState) {
        _uiState.update { current ->
            val next = transform(current)
            next.copy(derived = computeDerived(next))
        }
    }

    // ---------- 权限与生命周期 ----------

    fun onHostResume() {
        val granted = StorageAccess.hasAccess(getApplication())
        val state = _uiState.value
        if (!granted) {
            if (state.permissionGranted || state.snapshot != null || scanJob?.isActive == true) {
                scanJob?.cancel()
                scanJob = null
                _uiState.update {
                    it.copy(
                        permissionGranted = false,
                        scan = ScanState.Idle,
                        snapshot = null,
                        duplicateSelection = emptySet(),
                        expiredSelection = emptySet(),
                        cleanupPreview = null,
                        confirmVisible = false,
                        cleanupProgress = null,
                        cleanupResult = null,
                        derived = DerivedData.EMPTY
                    )
                }
            }
            return
        }
        if (!state.permissionGranted) {
            _uiState.update { it.copy(permissionGranted = true) }
        }
        if (state.snapshot == null && scanJob?.isActive != true && cleanupJob?.isActive != true) {
            startScan()
        }
    }

    // ---------- 扫描 ----------

    fun startScan() {
        if (cleanupJob?.isActive == true) {
            _events.tryEmit("正在清理文件，请稍候")
            return
        }
        launchScan(preserveResult = false)
    }

    fun rescan() {
        if (cleanupJob?.isActive == true) {
            _events.tryEmit("正在清理文件，请稍候")
            return
        }
        launchScan(preserveResult = false)
    }

    fun cancelScan() {
        scanJob?.cancel()
    }

    private fun launchScan(preserveResult: Boolean) {
        if (scanJob?.isActive == true) return
        if (!StorageAccess.hasAccess(getApplication())) {
            _uiState.update { it.copy(permissionGranted = false) }
            return
        }
        scanJob = viewModelScope.launch(Dispatchers.IO) {
            val startedAt = System.currentTimeMillis()
            _uiState.update { s ->
                s.copy(
                    permissionGranted = true,
                    scan = ScanState.Running(ScanProgress(ModelScanPhase.ENUMERATING, rootName = "准备扫描微信目录")),
                    snapshot = null,
                    duplicateSelection = emptySet(),
                    expiredSelection = emptySet(),
                    cleanupPreview = null,
                    confirmVisible = false,
                    cleanupResult = if (preserveResult) s.cleanupResult else null,
                    now = startedAt,
                    derived = DerivedData.EMPTY
                )
            }
            try {
                val base = Environment.getExternalStorageDirectory()
                val roots = WechatRoots.discover(base, Build.VERSION.SDK_INT)
                val engine = WechatScanEngine()
                val allFiles = ArrayList<ScannedFile>()
                val rootResults = ArrayList<RootScanResult>()
                var unreadable = 0
                var totalBytes = 0L
                var lastEmit = 0L
                val totalRoots = roots.size

                for ((index, root) in roots.withIndex()) {
                    ensureActive()
                    _uiState.update { s ->
                        val progress = ScanProgress(
                            phase = ModelScanPhase.ENUMERATING,
                            rootName = root.label,
                            current = index,
                            total = totalRoots,
                            filesFound = allFiles.size,
                            bytesFound = totalBytes
                        )
                        if (s.scan is ScanState.Running) s.copy(scan = ScanState.Running(progress)) else s
                    }
                    val enumeration = engine.enumerateRoot(
                        root = root,
                        onFileFound = { file ->
                            allFiles.add(file)
                            totalBytes += file.size
                            val now = SystemClock.elapsedRealtime()
                            if (now - lastEmit >= 100L) {
                                lastEmit = now
                                val progress = ScanProgress(
                                    phase = ModelScanPhase.ENUMERATING,
                                    rootName = root.label,
                                    current = index,
                                    total = totalRoots,
                                    filesFound = allFiles.size,
                                    bytesFound = totalBytes
                                )
                                _uiState.update { s ->
                                    if (s.scan is ScanState.Running) s.copy(scan = ScanState.Running(progress)) else s
                                }
                            }
                        },
                        shouldCancel = { !isActive }
                    )
                    if (enumeration.cancelled) {
                        ensureActive()
                    }
                    rootResults.add(enumeration.result)
                    unreadable += enumeration.unreadable
                }
                ensureActive()

                _uiState.update { s ->
                    val progress = ScanProgress(
                        phase = ModelScanPhase.HASHING,
                        rootName = "正在比对重复文件内容",
                        current = 0,
                        total = 0,
                        filesFound = allFiles.size,
                        bytesFound = totalBytes
                    )
                    if (s.scan is ScanState.Running) s.copy(scan = ScanState.Running(progress)) else s
                }
                var lastHashEmit = 0L
                val outcome = DuplicateFinder.hashCandidates(
                    files = allFiles,
                    onProgress = { done, total ->
                        val now = SystemClock.elapsedRealtime()
                        if (done == total || done == 0 || now - lastHashEmit >= 80L) {
                            lastHashEmit = now
                            val progress = ScanProgress(
                                phase = ModelScanPhase.HASHING,
                                rootName = "正在比对重复文件内容",
                                current = done,
                                total = total,
                                filesFound = allFiles.size,
                                bytesFound = totalBytes
                            )
                            _uiState.update { s ->
                                if (s.scan is ScanState.Running) s.copy(scan = ScanState.Running(progress)) else s
                            }
                        }
                    },
                    shouldCancel = { !isActive }
                )
                ensureActive()

                val finishedAt = System.currentTimeMillis()
                val snapshot = ScanSnapshot(
                    files = outcome.files,
                    rootResults = rootResults.toList(),
                    rawDuplicateGroups = outcome.groups,
                    scannedAt = finishedAt,
                    unreadableCount = unreadable + outcome.unreadable,
                    duplicateCandidates = outcome.candidates
                )
                updateState { s ->
                    val policy = ProtectionPolicy(s.whitelist.map { it.path }, s.rules)
                    val basis = DerivedCalculator.compute(
                        files = snapshot.files,
                        rawGroups = snapshot.rawDuplicateGroups,
                        policy = policy,
                        duplicateSelection = emptySet(),
                        expiredSelection = emptySet(),
                        expiryDays = s.expiryDays,
                        now = finishedAt
                    )
                    s.copy(
                        permissionGranted = true,
                        scan = ScanState.Success(finishedAt, snapshot.files.size, snapshot.files.sumOf { it.size }),
                        snapshot = snapshot,
                        now = finishedAt,
                        duplicateSelection = basis.recommendedDuplicateSelection,
                        expiredSelection = emptySet(),
                        cleanupPreview = null,
                        confirmVisible = false
                    )
                }
            } catch (ce: CancellationException) {
                _uiState.update { s ->
                    s.copy(
                        scan = ScanState.Cancelled,
                        snapshot = null,
                        duplicateSelection = emptySet(),
                        expiredSelection = emptySet(),
                        cleanupPreview = null,
                        confirmVisible = false,
                        derived = DerivedData.EMPTY
                    )
                }
                throw ce
            } catch (t: Throwable) {
                _uiState.update { s ->
                    s.copy(
                        scan = ScanState.Failed(t.message ?: "未知错误"),
                        snapshot = null,
                        derived = DerivedData.EMPTY
                    )
                }
            }
        }
    }

    // ---------- 导航（不改变派生数据） ----------

    fun selectTab(tab: HomeTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun openRules() {
        _uiState.update { it.copy(screen = AppScreen.RULES) }
    }

    fun closeRules() {
        _uiState.update { it.copy(screen = AppScreen.HOME) }
    }

    // ---------- 重复文件选择 ----------

    fun toggleDuplicateCopy(path: String) {
        val state = _uiState.value
        val group = state.derived.duplicateGroups.firstOrNull { g -> g.copies.any { it.file.path == path } } ?: return
        val copy = group.copies.firstOrNull { it.file.path == path } ?: return
        if (copy.protection != null) return

        if (copy.selected) {
            updateState { it.copy(duplicateSelection = it.duplicateSelection - path) }
        } else {
            val hasProtected = group.copies.any { it.protection != null }
            val unprotectedUnselected = group.copies.count { it.protection == null && !it.selected }
            if (!hasProtected && unprotectedUnselected <= 1) {
                _events.tryEmit("每组重复文件至少要保留一个，不能全部清理")
                return
            }
            updateState { it.copy(duplicateSelection = it.duplicateSelection + path) }
        }
    }

    fun setDuplicateKeeper(groupId: String, path: String) {
        val state = _uiState.value
        val group = state.derived.duplicateGroups.firstOrNull { it.id == groupId } ?: return
        if (group.copies.any { it.protection != null }) return
        val target = group.copies.firstOrNull { it.file.path == path } ?: return
        if (target.protection != null || !target.selected) return
        val soleKeeper = group.copies.firstOrNull { it.isSoleKeeper } ?: return
        val newSelection = (state.duplicateSelection - path) + soleKeeper.file.path
        updateState { it.copy(duplicateSelection = newSelection) }
    }

    fun selectAllDuplicates() {
        val recommended = _uiState.value.derived.recommendedDuplicateSelection
        updateState { it.copy(duplicateSelection = recommended) }
    }

    fun clearDuplicateSelection() {
        updateState { it.copy(duplicateSelection = emptySet()) }
    }

    // ---------- 过期文件选择 ----------

    fun setExpiryDays(days: Int) {
        if (days !in PreferencesStore.EXPIRY_PRESETS) return
        store.expiryDays = days
        updateState {
            it.copy(
                expiryDays = days,
                expiredSelection = emptySet(),
                now = System.currentTimeMillis()
            )
        }
    }

    fun toggleExpiredFile(path: String) {
        val state = _uiState.value
        if (state.derived.expiredFiles.none { it.file.path == path }) return
        updateState { s ->
            val selection = if (path in s.expiredSelection) s.expiredSelection - path else s.expiredSelection + path
            s.copy(expiredSelection = selection)
        }
    }

    fun selectAllExpired() {
        val paths = _uiState.value.derived.expiredFiles.map { it.file.path }.toSet()
        updateState { it.copy(expiredSelection = paths) }
    }

    fun clearExpiredSelection() {
        updateState { it.copy(expiredSelection = emptySet()) }
    }

    // ---------- 白名单与排除规则 ----------

    fun toggleWhitelist(file: ScannedFile) {
        val state = _uiState.value
        val exists = state.whitelist.any { it.path == file.path }
        val newWhitelist: List<WhitelistedFile>
        val message: String
        if (exists) {
            newWhitelist = state.whitelist.filterNot { it.path == file.path }
            message = "已移出白名单"
        } else {
            newWhitelist = state.whitelist + WhitelistedFile(
                path = file.path,
                name = file.name,
                relativePath = file.relativePath,
                size = file.size,
                addedAt = System.currentTimeMillis()
            )
            message = "已加入白名单，清理时始终跳过"
        }
        store.saveWhitelist(newWhitelist)
        applyPolicyChange(newWhitelist, state.rules)
        _events.tryEmit(message)
    }

    fun removeWhitelist(path: String) {
        val state = _uiState.value
        if (state.whitelist.none { it.path == path }) return
        val newWhitelist = state.whitelist.filterNot { it.path == path }
        store.saveWhitelist(newWhitelist)
        applyPolicyChange(newWhitelist, state.rules)
        _events.tryEmit("已移出白名单")
    }

    /** 返回 null 表示添加成功，否则返回错误提示。 */
    fun addRule(type: RuleType, raw: String): String? {
        val state = _uiState.value
        return when (val result = RuleValidator.validate(type, raw, state.rules)) {
            is RuleValidation.Invalid -> result.message
            is RuleValidation.Valid -> {
                val newRules = state.rules + ExclusionRule(
                    id = "custom-${UUID.randomUUID()}",
                    type = type,
                    value = result.value,
                    isDefault = false
                )
                store.saveRules(newRules)
                applyPolicyChange(state.whitelist, newRules)
                _events.tryEmit("已添加${type.label}规则")
                null
            }
        }
    }

    fun removeRule(id: String) {
        val state = _uiState.value
        if (state.rules.none { it.id == id }) return
        val newRules = state.rules.filterNot { it.id == id }
        store.saveRules(newRules)
        applyPolicyChange(state.whitelist, newRules)
        _events.tryEmit("已删除排除规则")
    }

    fun resetRules() {
        val state = _uiState.value
        store.saveRules(DEFAULT_RULES)
        applyPolicyChange(state.whitelist, DEFAULT_RULES)
        _events.tryEmit("已恢复默认排除规则")
    }

    /**
     * 保护策略变化后：按新策略重新计算推荐选择，清理过期选择中已不合法的路径。
     * 不触发磁盘重扫，也不改变重复组的哈希结果。
     */
    private fun applyPolicyChange(whitelist: List<WhitelistedFile>, rules: List<ExclusionRule>) {
        updateState { s ->
            val snapshot = s.snapshot
            if (snapshot == null) {
                s.copy(whitelist = whitelist, rules = rules, cleanupPreview = null, confirmVisible = false)
            } else {
                val policy = ProtectionPolicy(whitelist.map { it.path }, rules)
                val basis = DerivedCalculator.compute(
                    files = snapshot.files,
                    rawGroups = snapshot.rawDuplicateGroups,
                    policy = policy,
                    duplicateSelection = emptySet(),
                    expiredSelection = emptySet(),
                    expiryDays = s.expiryDays,
                    now = s.now
                )
                val allowedExpired = basis.expiredFiles.map { it.file.path }.toSet()
                s.copy(
                    whitelist = whitelist,
                    rules = rules,
                    duplicateSelection = basis.recommendedDuplicateSelection,
                    expiredSelection = s.expiredSelection.intersect(allowedExpired),
                    cleanupPreview = null,
                    confirmVisible = false
                )
            }
        }
    }

    // ---------- 清理流程 ----------

    fun openDuplicateCleanup() {
        val state = _uiState.value
        val files = state.derived.duplicateGroups
            .flatMap { it.selectedCopies }
            .map { it.file }
            .distinctBy { it.path }
        if (files.isEmpty()) {
            _events.tryEmit("请先选择要清理的重复副本")
            return
        }
        _uiState.update {
            it.copy(
                cleanupPreview = CleanupPreview(CleanupSource.DUPLICATES, files),
                confirmVisible = false,
                cleanupResult = null
            )
        }
    }

    fun openExpiredCleanup() {
        val state = _uiState.value
        val files = state.derived.expiredFiles.filter { it.selected }.map { it.file }.distinctBy { it.path }
        if (files.isEmpty()) {
            _events.tryEmit("请先勾选要清理的过期文件")
            return
        }
        _uiState.update {
            it.copy(
                cleanupPreview = CleanupPreview(CleanupSource.EXPIRED, files),
                confirmVisible = false,
                cleanupResult = null
            )
        }
    }

    fun dismissCleanupPreview() {
        if (cleanupJob?.isActive == true) return
        _uiState.update { it.copy(cleanupPreview = null, confirmVisible = false) }
    }

    /** 第一次确认：从预览面板进入二次确认弹窗。 */
    fun requestCleanupConfirmation() {
        if (_uiState.value.cleanupPreview == null) return
        _uiState.update { it.copy(confirmVisible = true) }
    }

    /** 取消二次确认：回到可释放空间预览。 */
    fun cancelCleanupConfirmation() {
        _uiState.update { it.copy(confirmVisible = false) }
    }

    /** 第二次确认：真正开始删除。 */
    fun confirmCleanup() {
        val state = _uiState.value
        val preview = state.cleanupPreview ?: return
        val snapshot = state.snapshot ?: return
        if (cleanupJob?.isActive == true) return

        val policy = ProtectionPolicy(state.whitelist.map { it.path }, state.rules)
        val protection: (ScannedFile) -> ProtectionHit? = { policy.check(it) }
        val allowedRoots = snapshot.rootResults
            .filter { it.status == RootStatus.OK || it.status == RootStatus.EMPTY }
            .mapNotNull { it.canonicalPath }

        cleanupJob = viewModelScope.launch(Dispatchers.IO) {
            _uiState.update {
                it.copy(
                    confirmVisible = false,
                    cleanupResult = null,
                    cleanupProgress = CleanupProgress(
                        done = 0,
                        total = preview.files.size,
                        currentName = preview.files.firstOrNull()?.name ?: "",
                        freedBytes = 0L
                    )
                )
            }
            try {
                val deletedPaths = ArrayList<String>()
                val engine = CleaningEngine(allowedRoots, protection)
                val outcome = engine.clean(
                    files = preview.files,
                    source = preview.source,
                    onProgress = { progress -> _uiState.update { s -> s.copy(cleanupProgress = progress) } },
                    onDeleted = { path -> deletedPaths.add(path) }
                )
                val result = outcome.result
                if (deletedPaths.isNotEmpty()) {
                    runCatching {
                        MediaScannerConnection.scanFile(
                            getApplication(),
                            deletedPaths.toTypedArray(),
                            null,
                            null
                        )
                    }
                }
                val shouldRescan = result.deletedCount > 0 || result.failures.isNotEmpty()
                _uiState.update {
                    it.copy(
                        cleanupProgress = null,
                        cleanupPreview = null,
                        confirmVisible = false,
                        cleanupResult = result
                    )
                }
                if (shouldRescan) {
                    cleanupJob = null
                    launchScan(preserveResult = true)
                }
            } catch (ce: CancellationException) {
                _uiState.update { it.copy(cleanupProgress = null, cleanupPreview = null, confirmVisible = false) }
                throw ce
            } catch (t: Throwable) {
                val result = CleanupResult(
                    source = preview.source,
                    requestedCount = preview.files.size,
                    deletedCount = 0,
                    freedBytes = 0L,
                    skippedCount = 0,
                    failures = listOf(CleanupFailure("清理任务", t.message ?: "未知错误"))
                )
                _uiState.update {
                    it.copy(cleanupProgress = null, cleanupPreview = null, confirmVisible = false, cleanupResult = result)
                }
            }
        }
    }

    fun dismissCleanupResult() {
        _uiState.update { it.copy(cleanupResult = null) }
    }
}
