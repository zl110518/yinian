package com.weclean.wechatcleaner.core

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WechatRootsTest {

    private val base = File("/storage/emulated/0")

    @Test
    fun rootsCoverOnlyWechatDirectories() {
        val roots = WechatRoots.discover(base, 29)
        assertEquals(5, roots.size)
        assertEquals("tencent/MicroMsg", roots.first().relativePath)
        assertEquals("Android/data/com.tencent.mm", roots.first { it.id == "app_external" }.relativePath)
        assertEquals(File(base, "Android/data/com.tencent.mm"), roots.first { it.id == "app_external" }.directory)
        assertTrue(roots.any { it.relativePath == "Pictures/WeiXin" })
        assertTrue(roots.any { it.relativePath == "DCIM/WeiXin" })
        assertTrue(roots.any { it.relativePath == "Download/WeiXin" })

        // 绝不能把整个存储根目录或泛化的 Download/DCIM 目录纳入扫描范围
        assertTrue(roots.none { it.relativePath.isBlank() })
        assertTrue(roots.none { it.relativePath == "Download" || it.relativePath == "DCIM" || it.relativePath == "Pictures" || it.relativePath == "Android/data" })
        assertTrue(roots.all { root ->
            root.relativePath == "tencent/MicroMsg" ||
                root.relativePath == "Pictures/WeiXin" ||
                root.relativePath == "DCIM/WeiXin" ||
                root.relativePath == "Download/WeiXin" ||
                root.relativePath == "Android/data/com.tencent.mm"
        })
        assertTrue(roots.none { it.restricted })
    }

    @Test
    fun android11AndAboveMarksAppExternalDirectoryRestricted() {
        val roots30 = WechatRoots.discover(base, 30)
        assertTrue(roots30.first { it.id == "app_external" }.restricted)
        assertTrue(roots30.filter { it.id != "app_external" }.none { it.restricted })

        val roots35 = WechatRoots.discover(base, 35)
        assertTrue(roots35.first { it.id == "app_external" }.restricted)
        assertFalse(roots35.first { it.id == "micromsg" }.restricted)
    }
}
