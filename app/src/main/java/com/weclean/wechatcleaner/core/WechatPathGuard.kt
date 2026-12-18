package com.weclean.wechatcleaner.core

/**
 * 词法级路径边界校验，不访问文件系统。
 * 运行时传入的路径均为 canonicalPath，因此可以防御 ".."、前缀伪造与跨根目录访问。
 */
object WechatPathGuard {

    private data class NormalizedPath(val prefix: String, val segments: List<String>)

    private fun normalize(raw: String): NormalizedPath? {
        if (raw.isBlank() || raw.indexOf('\u0000') >= 0) return null
        val path = raw.replace('\\', '/').trim()
        val prefix: String
        val rest: String
        when {
            path.startsWith("/") -> {
                prefix = "/"
                rest = path.trimStart('/')
            }
            path.length >= 2 && path[1] == ':' && path[0].isLetter() -> {
                prefix = path.substring(0, 1).lowercase() + ":"
                rest = path.substring(2).trimStart('/')
            }
            else -> return null // 只接受绝对路径
        }

        val segments = ArrayList<String>()
        for (part in rest.split('/')) {
            when (part) {
                "", "." -> Unit
                ".." -> {
                    if (segments.isEmpty()) return null // 越出根路径，直接拒绝
                    segments.removeAt(segments.size - 1)
                }
                else -> segments.add(part)
            }
        }
        return NormalizedPath(prefix, segments)
    }

    /** 判断该路径是否与 root 相同，或位于 root 之内。 */
    fun isSameOrWithinRoot(root: String, candidate: String): Boolean {
        val r = normalize(root) ?: return false
        val c = normalize(candidate) ?: return false
        if (r.prefix != c.prefix) return false
        if (c.segments.size < r.segments.size) return false
        for (i in r.segments.indices) {
            if (r.segments[i] != c.segments[i]) return false
        }
        return true
    }

    /** 文件必须严格位于某个根目录内部（不能是根本身）。 */
    fun isStrictlyWithinRoot(root: String, candidate: String): Boolean {
        val r = normalize(root) ?: return false
        val c = normalize(candidate) ?: return false
        if (r.prefix != c.prefix) return false
        if (c.segments.size <= r.segments.size) return false
        for (i in r.segments.indices) {
            if (r.segments[i] != c.segments[i]) return false
        }
        return true
    }

    fun isStrictlyWithinAnyRoot(candidate: String, roots: Collection<String>): Boolean =
        roots.any { isStrictlyWithinRoot(it, candidate) }
}
