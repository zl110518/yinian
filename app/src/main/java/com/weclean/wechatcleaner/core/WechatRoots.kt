package com.weclean.wechatcleaner.core

import com.weclean.wechatcleaner.model.ScanRoot
import java.io.File

object WechatRoots {
    data class Blueprint(
        val id: String,
        val label: String,
        val relativePath: String,
        val restrictedFromSdk: Int? = null
    )

    /**
     * 唯一的扫描范围定义：全部是微信专属目录。
     * tencent/MicroMsg 已包含 Download、WeiXin 等聊天文件子目录。
     */
    val blueprints: List<Blueprint> = listOf(
        Blueprint("micromsg", "微信聊天文件（含 Download）", "tencent/MicroMsg"),
        Blueprint("pictures", "微信保存的图片", "Pictures/WeiXin"),
        Blueprint("dcim", "微信保存的视频/图片", "DCIM/WeiXin"),
        Blueprint("download_legacy", "微信旧版下载目录", "Download/WeiXin"),
        Blueprint(
            id = "app_external",
            label = "微信应用外部目录",
            relativePath = "Android/data/com.tencent.mm",
            restrictedFromSdk = 30
        )
    )

    fun discover(storageBase: File, sdkInt: Int): List<ScanRoot> = blueprints.map { spec ->
        ScanRoot(
            id = spec.id,
            label = spec.label,
            relativePath = spec.relativePath,
            directory = File(storageBase, spec.relativePath),
            restricted = spec.restrictedFromSdk != null && sdkInt >= spec.restrictedFromSdk
        )
    }
}
