package com.weclean.wechatcleaner.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.weclean.wechatcleaner.model.CleanupPreview
import com.weclean.wechatcleaner.model.CleanupProgress
import com.weclean.wechatcleaner.model.CleanupResult
import com.weclean.wechatcleaner.model.CleanupSource
import com.weclean.wechatcleaner.ui.theme.Bg
import com.weclean.wechatcleaner.ui.theme.Brand
import com.weclean.wechatcleaner.ui.theme.BrandSoft
import com.weclean.wechatcleaner.ui.theme.CardWhite
import com.weclean.wechatcleaner.ui.theme.Danger
import com.weclean.wechatcleaner.ui.theme.DangerSoft
import com.weclean.wechatcleaner.ui.theme.Ink
import com.weclean.wechatcleaner.ui.theme.InkFaint
import com.weclean.wechatcleaner.ui.theme.InkSoft
import com.weclean.wechatcleaner.ui.theme.Line
import com.weclean.wechatcleaner.ui.theme.Warning
import com.weclean.wechatcleaner.ui.theme.WarningSoft
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CleanupPreviewSheet(
    preview: CleanupPreview,
    onDismiss: () -> Unit,
    onContinue: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isDuplicate = preview.source == CleanupSource.DUPLICATES
    val breakdown = preview.files
        .groupBy { it.category }
        .map { entry -> Triple(entry.key, entry.value.size, entry.value.sumOf { it.size }) }
        .sortedByDescending { it.third }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CardWhite,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = Line) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 22.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(if (isDuplicate) BrandSoft else WarningSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isDuplicate) "重" else "期",
                        color = if (isDuplicate) Brand else Warning,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isDuplicate) "清理重复副本" else "清理过期文件",
                        color = Ink,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "共 ${preview.files.size} 个文件 · 删除后不可恢复",
                        color = InkSoft,
                        fontSize = 11.sp
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), color = BrandSoft) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("预计释放空间", color = InkSoft, fontSize = 11.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = formatBytes(preview.totalBytes),
                        color = Brand,
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 40.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (isDuplicate) "按推荐规则每组至少保留一份，可返回调整勾选" else "仅包含你在过期列表中勾选的文件",
                        color = InkSoft,
                        fontSize = 11.sp
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Text("文件构成", color = InkSoft, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = Bg) {
                Column(modifier = Modifier.padding(12.dp)) {
                    breakdown.forEachIndexed { index, entry ->
                        val (category, count, bytes) = entry
                        if (index > 0) Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CategoryBadge(category = category, size = 30.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = category.label,
                                color = Ink,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Text("$count 个", color = InkSoft, fontSize = 11.sp)
                            Spacer(Modifier.width(10.dp))
                            Text(formatBytes(bytes), color = Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Text("部分文件", color = InkSoft, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = Bg) {
                Column(modifier = Modifier.padding(12.dp)) {
                    preview.files.take(4).forEachIndexed { index, file ->
                        if (index > 0) Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CategoryBadge(category = file.category, size = 26.dp)
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = file.name,
                                    color = Ink,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = file.relativePath,
                                    color = InkFaint,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(formatBytes(file.size), color = InkSoft, fontSize = 11.sp)
                        }
                    }
                    if (preview.files.size > 4) {
                        Spacer(Modifier.height(8.dp))
                        Text("另有 ${preview.files.size - 4} 个文件", color = InkFaint, fontSize = 10.sp)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            SoftNote(
                text = "受白名单、排除规则和系统保护的文件已自动排除。点击“继续清理”后还需再次确认，才会真正删除。",
                icon = "i",
                iconColor = InkSoft,
                iconBackground = CardWhite
            )

            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Line),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = CardWhite, contentColor = InkSoft)
                ) {
                    Text("取消", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = onContinue,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Brand, contentColor = Color.White)
                ) {
                    Text("继续清理", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun CleanupConfirmDialog(
    preview: CleanupPreview,
    onCancel: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCancel,
        containerColor = CardWhite,
        shape = RoundedCornerShape(26.dp),
        icon = {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(DangerSoft),
                contentAlignment = Alignment.Center
            ) {
                Text("删", color = Danger, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        },
        title = {
            Text("再次确认删除？", color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "即将永久删除 ${preview.files.size} 个文件，预计释放 ${formatBytes(preview.totalBytes)}。",
                    color = InkSoft,
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(10.dp))
                Surface(color = DangerSoft, shape = RoundedCornerShape(12.dp)) {
                    Text(
                        text = "删除后无法恢复，也不经过回收站。请确认重要文件已保留。",
                        color = Danger,
                        fontSize = 11.sp,
                        lineHeight = 17.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(13.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Danger, contentColor = Color.White)
            ) {
                Text("确认删除", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel) {
                Text("我再想想", color = InkSoft, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
fun CleanupProgressOverlay(progress: CleanupProgress) {
    val fraction = if (progress.total > 0) {
        (progress.done.toFloat() / progress.total.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp),
            shape = RoundedCornerShape(28.dp),
            color = CardWhite
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(modifier = Modifier.size(104.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        progress = { fraction },
                        modifier = Modifier.size(104.dp),
                        color = Brand,
                        trackColor = BrandSoft,
                        strokeWidth = 8.dp,
                        strokeCap = StrokeCap.Round
                    )
                    Text(
                        text = "${(fraction * 100f).roundToInt()}%",
                        color = Brand,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(18.dp))
                Text("正在清理文件", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "已处理 ${progress.done} / ${progress.total} · 已释放 ${formatBytes(progress.freedBytes)}",
                    color = InkSoft,
                    fontSize = 13.sp
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = progress.currentName,
                    color = InkFaint,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(16.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(BrandSoft)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .background(Brand)
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "请勿关闭应用或锁屏，删除完成后会自动重新扫描",
                    color = InkFaint,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun CleanupResultDialog(
    result: CleanupResult,
    onDismiss: () -> Unit
) {
    val success = result.deletedCount > 0
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardWhite,
        shape = RoundedCornerShape(26.dp),
        icon = {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (success) BrandSoft else WarningSoft),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (success) "✓" else "!",
                    color = if (success) Brand else Warning,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        title = {
            Text(
                text = if (success) "清理完成" else "没有文件被删除",
                color = Ink,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = formatBytes(result.freedBytes),
                    color = if (success) Brand else InkSoft,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 38.sp
                )
                Spacer(Modifier.height(2.dp))
                Text("已释放空间", color = InkSoft, fontSize = 11.sp)
                Spacer(Modifier.height(12.dp))
                Surface(color = Bg, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp)
                    ) {
                        ResultStat(label = "成功删除", value = result.deletedCount.toString())
                        ResultStat(label = "安全跳过", value = result.skippedCount.toString())
                        ResultStat(label = "删除失败", value = result.failures.size.toString())
                    }
                }
                if (result.failures.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Surface(color = DangerSoft, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            result.failures.take(3).forEach { failure ->
                                Text(
                                    text = "${failure.name}：${failure.reason}",
                                    color = Danger,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (result.failures.size > 3) {
                                Text(
                                    text = "另有 ${result.failures.size - 3} 个失败项",
                                    color = Danger,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }
                if (result.deletedCount > 0) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "已自动重新扫描微信目录，结果即将更新",
                        color = InkFaint,
                        fontSize = 10.sp,
                        textAlign = TextAlign.Center
                    )
                }
                if (result.skippedCount > 0) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "跳过的文件受保护或已不存在，未被改动",
                        color = InkFaint,
                        fontSize = 10.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Brand, contentColor = Color.White)
            ) {
                Text("完成", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
private fun RowScope.ResultStat(label: String, value: String) {
    Column(
        modifier = Modifier.weight(1f),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(2.dp))
        Text(label, color = InkFaint, fontSize = 10.sp)
    }
}
