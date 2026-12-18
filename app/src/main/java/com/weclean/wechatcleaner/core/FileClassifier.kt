package com.weclean.wechatcleaner.core

import com.weclean.wechatcleaner.model.FileCategory
import java.util.Locale

object FileClassifier {
    private val IMAGE = setOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "heif", "avif", "tif", "tiff", "ico", "svg", "dng", "raw")
    private val VIDEO = setOf("mp4", "mov", "m4v", "3gp", "3g2", "mkv", "avi", "flv", "wmv", "webm", "ts", "rmvb", "mpg", "mpeg")
    private val VOICE = setOf("silk", "slk", "amr", "aud", "aac", "m4a", "mp3", "wav", "ogg", "oga", "opus", "flac", "ape", "wma", "pcm", "spx")
    private val DOCUMENT = setOf(
        "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "md", "csv", "rtf",
        "odt", "ods", "odp", "epub", "mobi", "wps", "et", "dps", "pages", "numbers", "key"
    )
    private val ARCHIVE = setOf("zip", "rar", "7z", "tar", "gz", "bz2", "xz", "tgz", "iso")
    private val APK = setOf("apk", "xapk", "apks")

    fun extensionOf(name: String): String {
        val index = name.lastIndexOf('.')
        if (index <= 0 || index == name.length - 1) return ""
        return name.substring(index + 1).lowercase(Locale.ROOT)
    }

    fun classify(extension: String): FileCategory {
        val ext = extension.lowercase(Locale.ROOT).removePrefix(".")
        return when {
            ext in IMAGE -> FileCategory.IMAGE
            ext in VIDEO -> FileCategory.VIDEO
            ext in VOICE -> FileCategory.VOICE
            ext in DOCUMENT -> FileCategory.DOCUMENT
            ext in ARCHIVE -> FileCategory.ARCHIVE
            ext in APK -> FileCategory.APK
            else -> FileCategory.OTHER
        }
    }

    fun categoryOf(name: String): FileCategory = classify(extensionOf(name))
}
