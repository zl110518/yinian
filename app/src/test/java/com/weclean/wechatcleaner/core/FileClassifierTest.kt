package com.weclean.wechatcleaner.core

import com.weclean.wechatcleaner.model.FileCategory
import org.junit.Assert.assertEquals
import org.junit.Test

class FileClassifierTest {

    @Test
    fun classifiesCommonWechatFileTypes() {
        assertEquals(FileCategory.IMAGE, FileClassifier.categoryOf("photo.JPG"))
        assertEquals(FileCategory.IMAGE, FileClassifier.categoryOf("wx_camera_123.heic"))
        assertEquals(FileCategory.VIDEO, FileClassifier.categoryOf("clip.MP4"))
        assertEquals(FileCategory.VIDEO, FileClassifier.categoryOf("video.mov"))
        assertEquals(FileCategory.VOICE, FileClassifier.categoryOf("msg_123.amr"))
        assertEquals(FileCategory.VOICE, FileClassifier.categoryOf("voice.silk"))
        assertEquals(FileCategory.VOICE, FileClassifier.categoryOf("voice.aud"))
        assertEquals(FileCategory.DOCUMENT, FileClassifier.categoryOf("report.pdf"))
        assertEquals(FileCategory.DOCUMENT, FileClassifier.categoryOf("预算.xlsx"))
        assertEquals(FileCategory.ARCHIVE, FileClassifier.categoryOf("files.zip"))
        assertEquals(FileCategory.ARCHIVE, FileClassifier.categoryOf("archive.tar.gz"))
        assertEquals(FileCategory.APK, FileClassifier.categoryOf("app-release.apk"))
        assertEquals(FileCategory.OTHER, FileClassifier.categoryOf("data.dat"))
        assertEquals(FileCategory.OTHER, FileClassifier.categoryOf("README"))
    }

    @Test
    fun handlesEdgeCaseFileNames() {
        assertEquals("", FileClassifier.extensionOf(".nomedia"))
        assertEquals("", FileClassifier.extensionOf("trailing."))
        assertEquals("db-wal", FileClassifier.extensionOf("message.db-wal"))
        assertEquals(FileCategory.OTHER, FileClassifier.categoryOf(".nomedia"))
        assertEquals(FileCategory.VOICE, FileClassifier.categoryOf("A.SILK"))
    }
}
