package com.weclean.wechatcleaner.core

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WechatPathGuardTest {

    private val root = "/storage/emulated/0/tencent/MicroMsg"

    @Test
    fun acceptsFilesStrictlyInsideRoot() {
        assertTrue(WechatPathGuard.isStrictlyWithinRoot(root, "$root/Download/a.pdf"))
        assertTrue(WechatPathGuard.isStrictlyWithinRoot(root, "$root/Download/sub/deep/b.jpg"))
        assertTrue(WechatPathGuard.isSameOrWithinRoot(root, root))
        assertFalse(WechatPathGuard.isStrictlyWithinRoot(root, root))
    }

    @Test
    fun rejectsSiblingPrefixForgery() {
        assertFalse(WechatPathGuard.isStrictlyWithinRoot(root, "/storage/emulated/0/tencent/MicroMsg_backup/a.pdf"))
        assertFalse(WechatPathGuard.isStrictlyWithinRoot(root, "/storage/emulated/0/tencent/MicroMsg2/a.pdf"))
        assertFalse(WechatPathGuard.isStrictlyWithinRoot(root, "/storage/emulated/0/tencent/Other/a.pdf"))
        assertFalse(WechatPathGuard.isStrictlyWithinRoot(root, "/storage/emulated/0/Pictures/WeiXin/a.jpg"))
    }

    @Test
    fun rejectsDotDotTraversalOutOfRoot() {
        assertFalse(WechatPathGuard.isStrictlyWithinRoot(root, "$root/../Other/a.pdf"))
        assertFalse(WechatPathGuard.isStrictlyWithinRoot(root, "$root/Download/../../Other/a.pdf"))
        assertFalse(WechatPathGuard.isSameOrWithinRoot(root, "/storage/emulated/0/tencent/MicroMsg/../MicroMsg_backup"))
        // 仍在 root 内部的 ".." 归一化后是合法路径
        assertTrue(WechatPathGuard.isStrictlyWithinRoot(root, "$root/Download/../WeiXin/a.jpg"))
    }

    @Test
    fun rejectsRelativeBlankAndMalformedPaths() {
        assertFalse(WechatPathGuard.isStrictlyWithinRoot(root, "tencent/MicroMsg/a.txt"))
        assertFalse(WechatPathGuard.isStrictlyWithinRoot(root, ""))
        assertFalse(WechatPathGuard.isStrictlyWithinRoot(root, root + "/a" + 0.toChar() + "b"))
        assertFalse(WechatPathGuard.isStrictlyWithinRoot("", "$root/a"))
        assertFalse(WechatPathGuard.isStrictlyWithinRoot(root, "/storage/emulated/0/Pictures/WeiXin/a.jpg"))
    }

    @Test
    fun handlesWindowsDrivePaths() {
        val winRoot = "C:\\Users\\tester\\wechat-root"
        assertTrue(WechatPathGuard.isStrictlyWithinRoot(winRoot, "C:\\Users\\tester\\wechat-root\\Download\\a.txt"))
        assertTrue(WechatPathGuard.isStrictlyWithinRoot(winRoot, "C:/Users/tester/wechat-root/Download/a.txt"))
        assertFalse(WechatPathGuard.isStrictlyWithinRoot(winRoot, "C:\\Users\\tester\\wechat-root2\\a.txt"))
        assertFalse(WechatPathGuard.isStrictlyWithinRoot(winRoot, "C:\\Users\\tester\\wechat-root\\..\\other\\a.txt"))
        assertFalse(WechatPathGuard.isStrictlyWithinRoot(winRoot, "D:\\Users\\tester\\wechat-root\\a.txt"))
    }

    @Test
    fun checksMultipleRoots() {
        val roots = listOf(root, "/storage/emulated/0/Pictures/WeiXin")
        assertTrue(WechatPathGuard.isStrictlyWithinAnyRoot("/storage/emulated/0/Pictures/WeiXin/a.jpg", roots))
        assertTrue(WechatPathGuard.isStrictlyWithinAnyRoot("$root/Download/a.pdf", roots))
        assertFalse(WechatPathGuard.isStrictlyWithinAnyRoot("/storage/emulated/0/DCIM/Camera/a.jpg", roots))
    }
}
