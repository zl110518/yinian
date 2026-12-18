package com.weclean.wechatcleaner.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.weclean.wechatcleaner.MainViewModel
import com.weclean.wechatcleaner.core.CategoryStat
import com.weclean.wechatcleaner.model.FileCategory
import com.weclean.wechatcleaner.model.HomeTab
import com.weclean.wechatcleaner.model.RootScanResult
import com.weclean.wechatcleaner.model.RootStatus
import com.weclean.wechatcleaner.model.ScannedFile
import com.weclean.wechatcleaner.model.UiState
import com.weclean.wechatcleaner.ui.theme.AccentGold
import com.weclean.wechatcleaner.ui.theme.Bg
import com.weclean.wechatcleaner.ui.theme.Brand
import com.weclean.wechatcleaner.ui.theme.BrandBright
import com.weclean.wechatcleaner.ui.theme.BrandDeep
import com.weclean.wechatcleaner.ui.theme.BrandSoft
import com.weclean.wechatcleaner.ui.theme.CardWhite
import com.weclean.wechatcleaner.ui.theme.Danger
import com.weclean.wechatcleaner.ui.theme.DangerSoft
import com.weclean.wechatcleaner.ui.theme.Ink
import com.weclean.wechatcleaner.ui.theme.InkFaint
import com.weclean.wechatcleaner.ui.theme.InkSoft
import com.weclean.wechatcleaner.ui.theme.Line
import com.weclean.wechatcleaner.ui.theme.StarGold
import com.weclean.wechatcleaner.ui.theme.Warning
import com.weclean.wechatcleaner.ui.theme.WarningSoft

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OverviewTab(
    state: UiState,
    viewModel: MainViewModel
) {
    val snapshot = state.snapshot ?: return
    val derived = state.derived
    var detailCategory by remember { mutableStateOf<FileCategory?>(null) }
    val visibleCategories = derived.categoryStats.filter { it.count > 0 }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "hero") {
            HeroCard(
                totalBytes = derived.totalBytes,
                totalFiles = derived.totalFiles,
                potentialReclaimBytes = derived.potentialReclaimBytes,
                scannedAt = snapshot.scannedAt
            )
        }
        item(key = "quick") {
            QuickActionRow(
                duplicateBytes = derived.recommendedDuplicateBytes,
                duplicateCount = derived.recommendedDuplicateCount,
                expiredBytes = derived.expiredBytes,
                expiredCount = derived.expiredCount,
                expiryDays = state.expiryDays,
                onOpenDuplicates = { viewModel.selectTab(HomeTab.DUPLICATES) },
                onOpenExpired = { viewModel.selectTab(HomeTab.EXPIRED) }
            )
        }
        if (derived.totalFiles == 0) {
            item(key = "empty") {
                EmptyHintCard(
                    badge = "空",
                    title = "未发现可清理的微信文件",
                    message = "已检查全部微信专属目录，但没有找到文件。请确认微信已在本机使用并产生过聊天文件；部分 Android 11+ 机型的微信下载目录位于系统受限的 Android/data 下，第三方应用无法读取。",
                    badgeForeground = InkSoft,
                    badgeBackground = Bg
                )
            }
        } else {
            item(key = "category_header") {
                SectionHeader(title = "文件类型分布", trailing = "共 ${formatCount(derived.totalFiles)} 个文件")
            }
            item(key = "category_bar") {
                CategoryStackedBar(stats = visibleCategories, totalBytes = derived.totalBytes)
            }
            items(items = visibleCategories, key = { "category_${it.category.name}" }) { stat ->
                CategoryRow(
                    stat = stat,
                    totalBytes = derived.totalBytes,
                    onClick = { detailCategory = stat.category }
                )
            }
        }
        item(key = "scope_header") {
            SectionHeader(title = "扫描范围", trailing = "仅访问以下微信目录")
        }
        item(key = "scope") {
            RootScopeCard(
                rootResults = snapshot.rootResults,
                scannedAt = snapshot.scannedAt,
                unreadableCount = snapshot.unreadableCount
            )
        }
        item(key = "safety") {
            SoftNote(text = "所有识别与删除均在手机本地完成；删除前会展示可释放空间并二次确认。白名单、默认排除规则与聊天记录数据库保护始终生效。")
        }
    }

    val category = detailCategory
    if (category != null) {
        CategoryDetailSheet(
            category = category,
            files = snapshot.files.filter { it.category == category }.sortedWith(compareByDescending<ScannedFile> { it.size }.thenBy { it.name }),
            state = state,
            viewModel = viewModel,
            onDismiss = { detailCategory = null }
        )
    }
}

@Composable
private fun HeroCard(
    totalBytes: Long,
    totalFiles: Int,
    potentialReclaimBytes: Long,
    scannedAt: Long
) {
    val fraction = if (totalBytes > 0L) {
        (potentialReclaimBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(listOf(BrandDeep, BrandBright)))
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.06f),
                radius = size.width * 0.42f,
                center = Offset(size.width * 0.94f, size.height * 0.04f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.045f),
                radius = size.width * 0.27f,
                center = Offset(size.width * 0.06f, size.height * 1.08f)
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("微信文件占用", color = Color.White.copy(alpha = 0.78f), fontSize = 12.sp)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = formatBytes(totalBytes),
                    color = Color.White,
                    fontSize = 33.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 39.sp,
                    maxLines = 1
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${formatCount(totalFiles)} 个文件 · 扫描于 ${formatClock(scannedAt)}",
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 11.sp
                )
                Spacer(Modifier.height(14.dp))
                Surface(color = Color.White.copy(alpha = 0.16f), shape = RoundedCornerShape(50)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(AccentGold)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "预计可释放 ${formatBytes(potentialReclaimBytes)}",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            Box(modifier = Modifier.size(104.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 9.dp.toPx()
                    val inset = stroke / 2f
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    drawArc(
                        color = Color.White.copy(alpha = 0.18f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    if (fraction > 0f) {
                        drawArc(
                            color = AccentGold,
                            startAngle = -90f,
                            sweepAngle = 360f * fraction,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("可释放", color = Color.White.copy(alpha = 0.78f), fontSize = 10.sp)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = formatPercent(potentialReclaimBytes, totalBytes),
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickActionRow(
    duplicateBytes: Long,
    duplicateCount: Int,
    expiredBytes: Long,
    expiredCount: Int,
    expiryDays: Int,
    onOpenDuplicates: () -> Unit,
    onOpenExpired: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        QuickActionCard(
            modifier = Modifier.weight(1f),
            badge = "重",
            badgeForeground = Brand,
            badgeBackground = BrandSoft,
            title = "重复文件",
            value = formatBytes(duplicateBytes),
            caption = if (duplicateCount > 0) "$duplicateCount 个可清理副本" else "暂无重复副本",
            onClick = onOpenDuplicates
        )
        QuickActionCard(
            modifier = Modifier.weight(1f),
            badge = "期",
            badgeForeground = Warning,
            badgeBackground = WarningSoft,
            title = "过期文件",
            value = formatBytes(expiredBytes),
            caption = if (expiredCount > 0) "$expiredCount 个超过 $expiryDays 天" else "暂无过期文件",
            onClick = onOpenExpired
        )
    }
}

@Composable
private fun QuickActionCard(
    modifier: Modifier,
    badge: String,
    badgeForeground: Color,
    badgeBackground: Color,
    title: String,
    value: String,
    caption: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = CardWhite,
        border = BorderStroke(1.dp, Line)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(badgeBackground),
                    contentAlignment = Alignment.Center
                ) {
                    Text(badge, color = badgeForeground, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(8.dp))
                Text(title, color = InkSoft, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(12.dp))
            Text(value, color = Ink, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Spacer(Modifier.height(4.dp))
            Text(caption, color = InkSoft, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun CategoryStackedBar(stats: List<CategoryStat>, totalBytes: Long) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(RoundedCornerShape(50))
            .background(Line)
    ) {
        if (totalBytes > 0L) {
            stats.filter { it.bytes > 0L }.forEach { stat ->
                Box(
                    modifier = Modifier
                        .weight(stat.bytes.toFloat())
                        .fillMaxHeight()
                        .background(stat.category.tint())
                )
            }
        }
    }
}

@Composable
private fun CategoryRow(
    stat: CategoryStat,
    totalBytes: Long,
    onClick: () -> Unit
) {
    val fraction = if (totalBytes > 0L) {
        (stat.bytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = CardWhite,
        border = BorderStroke(1.dp, Line)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryBadge(category = stat.category, size = 42.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stat.category.label, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(6.dp))
                    Text("${stat.count} 个", color = InkFaint, fontSize = 11.sp)
                    Spacer(Modifier.weight(1f))
                    Text(formatBytes(stat.bytes), color = Ink, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(7.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Line)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .background(stat.category.tint())
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "占微信文件 ${formatPercent(stat.bytes, totalBytes)}",
                        color = InkSoft,
                        fontSize = 11.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = InkFaint,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RootScopeCard(
    rootResults: List<RootScanResult>,
    scannedAt: Long,
    unreadableCount: Int
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = CardWhite,
        border = BorderStroke(1.dp, Line)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            rootResults.forEachIndexed { index, root ->
                if (index > 0) {
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = Line, thickness = 1.dp)
                    Spacer(Modifier.height(10.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(statusDotColor(root.status))
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = root.label,
                            color = Ink,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = root.relativePath,
                                color = InkFaint,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (root.status == RootStatus.OK) {
                                Spacer(Modifier.width(6.dp))
                                Text("· ${root.fileCount} 个", color = InkSoft, fontSize = 11.sp)
                            }
                        }
                        if ((root.status == RootStatus.RESTRICTED || root.status == RootStatus.NO_ACCESS) && !root.note.isNullOrBlank()) {
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = root.note,
                                color = if (root.status == RootStatus.RESTRICTED) Warning else Danger,
                                fontSize = 10.sp,
                                lineHeight = 14.sp
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    InfoPill(
                        text = root.status.label,
                        foreground = statusForeground(root.status),
                        background = statusBackground(root.status)
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = Line, thickness = 1.dp)
            Spacer(Modifier.height(10.dp))
            val extra = if (unreadableCount > 0) " · $unreadableCount 个项目无法读取已跳过" else ""
            Text(
                text = "不会读取上述目录以外的任何文件$extra · 扫描于 ${formatClock(scannedAt)}",
                color = InkFaint,
                fontSize = 10.sp,
                lineHeight = 15.sp
            )
        }
    }
}

private fun statusDotColor(status: RootStatus): Color = when (status) {
    RootStatus.OK -> Brand
    RootStatus.EMPTY, RootStatus.NOT_FOUND -> InkFaint
    RootStatus.NO_ACCESS -> Danger
    RootStatus.RESTRICTED -> Warning
}

private fun statusForeground(status: RootStatus): Color = when (status) {
    RootStatus.OK -> Brand
    RootStatus.EMPTY, RootStatus.NOT_FOUND -> InkSoft
    RootStatus.NO_ACCESS -> Danger
    RootStatus.RESTRICTED -> Warning
}

private fun statusBackground(status: RootStatus): Color = when (status) {
    RootStatus.OK -> BrandSoft
    RootStatus.EMPTY, RootStatus.NOT_FOUND -> Bg
    RootStatus.NO_ACCESS -> DangerSoft
    RootStatus.RESTRICTED -> WarningSoft
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryDetailSheet(
    category: FileCategory,
    files: List<ScannedFile>,
    state: UiState,
    viewModel: MainViewModel,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
                CategoryBadge(category = category, size = 46.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${category.label} · ${files.size} 个文件",
                        color = Ink,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "共 ${formatBytes(files.sumOf { it.size })} · 点击星标可保护文件",
                        color = InkSoft,
                        fontSize = 11.sp
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            if (files.isEmpty()) {
                Text(
                    text = "该分类下暂无文件",
                    color = InkSoft,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(items = files, key = { it.path }) { file ->
                        val whitelisted = state.whitelist.any { it.path == file.path }
                        val hit = state.derived.protectedReasons[file.path]
                        Surface(shape = RoundedCornerShape(16.dp), color = Bg) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 10.dp, top = 9.dp, bottom = 9.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CategoryBadge(category = category, size = 36.dp)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = file.name,
                                        color = Ink,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = file.relativePath,
                                        color = InkSoft,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "${formatBytes(file.size)} · ${formatDate(file.lastModified)}",
                                        color = InkFaint,
                                        fontSize = 10.sp
                                    )
                                    if (hit != null && !whitelisted) {
                                        Spacer(Modifier.height(3.dp))
                                        Text(
                                            text = hit.reason,
                                            color = Warning,
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                IconButton(onClick = { viewModel.toggleWhitelist(file) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = if (whitelisted) "移出白名单" else "加入白名单",
                                        tint = if (whitelisted || hit != null) StarGold else InkFaint,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
