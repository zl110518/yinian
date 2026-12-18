package com.weclean.wechatcleaner.core

import android.content.Context
import android.os.Build
import android.os.Environment
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import android.Manifest

object StorageAccess {
    /** 仅供 JVM 单元测试注入权限状态；正式运行始终为 null。 */
    @Volatile
    internal var testOverride: Boolean? = null

    fun hasAccess(context: Context): Boolean {
        testOverride?.let { return it }
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        }
    }
}
