package com.weclean.wechatcleaner.model

import com.weclean.wechatcleaner.core.DEFAULT_RULES
import com.weclean.wechatcleaner.core.DerivedData

data class UiState(
    val permissionGranted: Boolean = false,
    val scan: ScanState = ScanState.Idle,
    val snapshot: ScanSnapshot? = null,
    val expiryDays: Int = 30,
    val whitelist: List<WhitelistedFile> = emptyList(),
    val rules: List<ExclusionRule> = DEFAULT_RULES,
    val duplicateSelection: Set<String> = emptySet(),
    val expiredSelection: Set<String> = emptySet(),
    val activeTab: HomeTab = HomeTab.OVERVIEW,
    val screen: AppScreen = AppScreen.HOME,
    val cleanupPreview: CleanupPreview? = null,
    val confirmVisible: Boolean = false,
    val cleanupProgress: CleanupProgress? = null,
    val cleanupResult: CleanupResult? = null,
    val now: Long = System.currentTimeMillis(),
    val derived: DerivedData = DerivedData.EMPTY
)
