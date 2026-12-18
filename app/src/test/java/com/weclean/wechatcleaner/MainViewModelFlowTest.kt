package com.weclean.wechatcleaner

import android.app.Application
import android.content.Context
import android.os.Environment
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.weclean.wechatcleaner.core.StorageAccess
import com.weclean.wechatcleaner.model.CleanupSource
import com.weclean.wechatcleaner.model.HomeTab
import com.weclean.wechatcleaner.model.ScanState
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MainViewModelFlowTest {

    private lateinit var app: Application

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        app.getSharedPreferences("weclean_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        // Robolectric 4.14 在 SDK 34 下 Environment.isExternalStorageManager() 会因空权限数组抛 AIOOBE，
        // 这里通过测试注入口模拟「已授予所有文件访问权限」。
        StorageAccess.testOverride = true
    }

    @After
    fun tearDown() {
        StorageAccess.testOverride = null
    }

    private fun waitFor(timeoutMs: Long = 20_000L, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            if (condition()) return
            Thread.sleep(20)
        }
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue("Condition was not met within ${timeoutMs}ms", condition())
    }

    @Test
    fun scanProtectConfirmAndCleanEndToEnd() {
        val storage = Environment.getExternalStorageDirectory()
        val download = File(storage, "tencent/MicroMsg/Download").apply { mkdirs() }
        val original = File(download, "photo.jpg").apply { writeBytes(ByteArray(1024) { 1 }) }
        val duplicate = File(download, "photo_copy.jpg").apply { writeBytes(ByteArray(1024) { 1 }) }
        val expiredFile = File(download, "old-note.txt").apply { writeText("an old chat attachment") }
        val protectedDb = File(download, "message.db").apply { writeText("sqlite database placeholder") }
        val now = System.currentTimeMillis()
        original.setLastModified(now - 60_000L)
        duplicate.setLastModified(now - 10_000L)
        expiredFile.setLastModified(now - 40L * 24 * 60 * 60 * 1000)
        protectedDb.setLastModified(now - 200L * 24 * 60 * 60 * 1000)

        val viewModel = MainViewModel(app)
        assertTrue(viewModel.uiState.value.permissionGranted)
        viewModel.onHostResume()
        waitFor { viewModel.uiState.value.scan is ScanState.Success && viewModel.uiState.value.snapshot != null }

        val first = viewModel.uiState.value
        assertEquals(4, first.snapshot!!.files.size)
        assertEquals(1, first.derived.duplicateGroups.size)
        val group = first.derived.duplicateGroups.first()
        assertEquals(2, group.copies.size)
        assertTrue(group.copies.first { it.file.name == "photo.jpg" }.isSoleKeeper)
        val copyView = group.copies.first { it.file.name == "photo_copy.jpg" }
        assertTrue(copyView.selected)

        assertEquals(listOf("old-note.txt"), first.derived.expiredFiles.map { it.file.name })
        assertTrue(first.derived.protectedReasons.containsKey(protectedDb.canonicalPath))
        assertNotNull(first.snapshot!!.rootResults.firstOrNull { it.relativePath == "tencent/MicroMsg" && it.canonicalPath != null })
        assertTrue(first.snapshot!!.rootResults.any { it.relativePath == "Android/data/com.tencent.mm" && it.status.name == "RESTRICTED" })

        // 白名单：加入后立即从过期列表消失，移出后恢复
        viewModel.toggleWhitelist(first.snapshot!!.files.first { it.name == "old-note.txt" })
        assertEquals(1, viewModel.uiState.value.whitelist.size)
        assertTrue(viewModel.uiState.value.derived.expiredFiles.isEmpty())
        viewModel.removeWhitelist(expiredFile.canonicalPath)
        assertEquals(listOf("old-note.txt"), viewModel.uiState.value.derived.expiredFiles.map { it.file.name })

        // 重复文件一键清理：预览 → 二次确认 → 删除 → 自动重扫
        viewModel.openDuplicateCleanup()
        val preview = viewModel.uiState.value.cleanupPreview
        assertNotNull(preview)
        assertEquals(CleanupSource.DUPLICATES, preview!!.source)
        assertEquals(1, preview.files.size)
        assertEquals(1024L, preview.totalBytes)
        viewModel.requestCleanupConfirmation()
        assertTrue(viewModel.uiState.value.confirmVisible)
        viewModel.confirmCleanup()

        waitFor {
            val s = viewModel.uiState.value
            val result = s.cleanupResult
            s.cleanupProgress == null && s.scan is ScanState.Success && s.snapshot != null &&
                result != null && result.source == CleanupSource.DUPLICATES && result.deletedCount == 1 &&
                s.snapshot!!.files.none { it.name == "photo_copy.jpg" }
        }
        val afterDup = viewModel.uiState.value
        assertFalse(duplicate.exists())
        assertTrue(original.exists())
        assertEquals(1024L, afterDup.cleanupResult!!.freedBytes)
        assertEquals(0, afterDup.cleanupResult!!.failures.size)
        assertEquals(3, afterDup.snapshot!!.files.size)
        assertTrue(afterDup.derived.duplicateGroups.isEmpty())

        // 过期文件选择性清理
        viewModel.dismissCleanupResult()
        viewModel.selectTab(HomeTab.EXPIRED)
        viewModel.toggleExpiredFile(expiredFile.canonicalPath)
        assertEquals(1, viewModel.uiState.value.derived.expiredSelectedCount)
        viewModel.openExpiredCleanup()
        viewModel.requestCleanupConfirmation()
        viewModel.confirmCleanup()

        waitFor {
            val s = viewModel.uiState.value
            val result = s.cleanupResult
            s.cleanupProgress == null && s.scan is ScanState.Success && s.snapshot != null &&
                result != null && result.source == CleanupSource.EXPIRED && result.deletedCount == 1 &&
                s.snapshot!!.files.none { it.name == "old-note.txt" }
        }
        val afterExpired = viewModel.uiState.value
        assertFalse(expiredFile.exists())
        assertTrue(protectedDb.exists())
        assertTrue(original.exists())
        assertEquals(2, afterExpired.snapshot!!.files.size)
        assertEquals(0, afterExpired.derived.expiredCount)

        // 规则校验：添加与重复拦截
        assertNotNull(viewModel.addRule(com.weclean.wechatcleaner.model.RuleType.EXTENSION, "db"))
        assertEquals(null, viewModel.addRule(com.weclean.wechatcleaner.model.RuleType.EXTENSION, ".pdf"))
        assertTrue(viewModel.uiState.value.rules.any { it.type == com.weclean.wechatcleaner.model.RuleType.EXTENSION && it.value == "pdf" && !it.isDefault })
    }
}
