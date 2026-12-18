package com.weclean.wechatcleaner.ui

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.weclean.wechatcleaner.MainViewModel
import com.weclean.wechatcleaner.model.HomeTab
import com.weclean.wechatcleaner.model.ScanPhase
import com.weclean.wechatcleaner.model.ScanProgress
import com.weclean.wechatcleaner.model.ScanState
import com.weclean.wechatcleaner.model.UiState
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
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: UiState,
    viewModel: MainViewModel,
    snackbarHostState: SnackbarHostState,
    onRequestPermission: () -> Unit
) {
    val showBottomBar = state.permissionGranted && state.snapshot != null

    Scaffold(
        containerColor = Bg,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Bg,
                    scrolledContainerColor = Bg,
                    titleContentColor = Ink,
                    actionIconContentColor = Ink
                ),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(Brand),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("净", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(9.dp))
                        Column {
                            Text("微净", color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold, lineHeight = 22.sp)
                            Text("微信文件清理", color = InkSoft, fontSize = 10.sp, lineHeight = 12.sp)
                        }
                    }
                },
                actions = {
                    if (state.snapshot != null && state.scan !is ScanState.Running) {
                        IconButton(onClick = viewModel::rescan) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "重新扫描",
                                tint = Ink,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    TextButton(
                        onClick = viewModel::openRules,
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        colors = ButtonDefaults.textButtonColors(contentColor = Ink)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("保护", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.width(6.dp))
                }
            )
        },
        bottomBar = {
            if (showBottomBar) {
                Column {
                    if (state.activeTab == HomeTab.EXPIRED && state.derived.expiredFiles.isNotEmpty()) {
                        ExpiredActionBar(
                            selectedCount = state.derived.expiredSelectedCount,
                            selectedBytes = state.derived.expiredSelectedBytes,
                            onClean = viewModel::openExpiredCleanup
                        )
                    }
                    HomeNavigationBar(
                        selectedTab = state.activeTab,
                        duplicateBadge = state.derived.recommendedDuplicateCount,
                        expiredBadge = state.derived.expiredCount,
                        onSelect = viewModel::selectTab
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when {
                !state.permissionGranted -> PermissionContent(
                    sdkInt = Build.VERSION.SDK_INT,
                    onRequestPermission = onRequestPermission
                )

                state.snapshot == null && state.scan is ScanState.Running -> {
                    val progress = (state.scan as ScanState.Running).progress
                    ScanningContent(progress = progress, onCancel = viewModel::cancelScan)
                }

                state.snapshot == null -> ScanProblemContent(
                    scan = state.scan,
                    onRetry = viewModel::rescan
                )

                else -> when (state.activeTab) {
                    HomeTab.OVERVIEW -> OverviewTab(state = state, viewModel = viewModel)
                    HomeTab.DUPLICATES -> DuplicatesTab(state = state, viewModel = viewModel)
                    HomeTab.EXPIRED -> ExpiredTab(state = state, viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
private fun HomeNavigationBar(
    selectedTab: HomeTab,
    duplicateBadge: Int,
    expiredBadge: Int,
    onSelect: (HomeTab) -> Unit
) {
    NavigationBar(
        containerColor = CardWhite,
        tonalElevation = 0.dp
    ) {
        HomeTab.entries.forEach { tab ->
            val count = when (tab) {
                HomeTab.OVERVIEW -> 0
                HomeTab.DUPLICATES -> duplicateBadge
                HomeTab.EXPIRED -> expiredBadge
            }
            val icon = when (tab) {
                HomeTab.OVERVIEW -> Icons.Rounded.Home
                HomeTab.DUPLICATES -> Icons.AutoMirrored.Rounded.List
                HomeTab.EXPIRED -> Icons.Rounded.DateRange
            }
            NavigationBarItem(
                selected = selectedTab == tab,
                onClick = { onSelect(tab) },
                icon = {
                    BadgedBox(
                        badge = {
                            if (count > 0) {
                                Badge(containerColor = Danger, contentColor = Color.White) {
                                    Text(
                                        text = if (count > 99) "99+" else count.toString(),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    ) {
                        Icon(imageVector = icon, contentDescription = tab.label)
                    }
                },
                label = { Text(tab.label, fontSize = 11.sp) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Brand,
                    selectedTextColor = Brand,
                    indicatorColor = BrandSoft,
                    unselectedIconColor = InkFaint,
                    unselectedTextColor = InkFaint
                )
            )
        }
    }
}

@Composable
private fun ExpiredActionBar(
    selectedCount: Int,
    selectedBytes: Long,
    onClean: () -> Unit
) {
    Surface(
        color = CardWhite,
        border = BorderStroke(1.dp, Line)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (selectedCount > 0) "已选 $selectedCount 个过期文件" else "勾选要清理的过期文件",
                    color = Ink,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "预计释放 ${formatBytes(selectedBytes)}",
                    color = if (selectedCount > 0) Brand else InkSoft,
                    fontSize = 11.sp
                )
            }
            Button(
                onClick = onClean,
                enabled = selectedCount > 0,
                modifier = Modifier.height(44.dp),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 22.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Brand,
                    contentColor = Color.White,
                    disabledContainerColor = Color(0xFFDCE6E1),
                    disabledContentColor = Color(0xFF8A9992)
                )
            ) {
                Text("清理所选", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun PermissionContent(
    sdkInt: Int,
    onRequestPermission: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(14.dp))
        Box(modifier = Modifier.size(132.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(color = BrandSoft, radius = size.minDimension / 2f)
                drawCircle(
                    color = Brand.copy(alpha = 0.22f),
                    radius = size.minDimension * 0.455f,
                    style = Stroke(width = 2.dp.toPx())
                )
                drawCircle(color = Brand.copy(alpha = 0.10f), radius = size.minDimension * 0.37f)
            }
            Box(
                modifier = Modifier
                    .size(70.dp)
                    .clip(RoundedCornerShape(23.dp))
                    .background(Brand),
                contentAlignment = Alignment.Center
            ) {
                Text("净", color = Color.White, fontSize = 29.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = "只清理微信目录，不碰其他文件",
            color = Ink,
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = "微净需要存储访问权限，用于扫描微信聊天文件、图片、视频、语音和文档，并在你确认后删除所选文件。",
            color = InkSoft,
            fontSize = 13.sp,
            lineHeight = 21.sp,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(22.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = CardWhite,
            border = BorderStroke(1.dp, Line)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                PermissionBullet(
                    number = "01",
                    title = "仅限微信目录",
                    description = "只扫描 tencent/MicroMsg、Pictures/WeiXin 等微信专属目录"
                )
                Spacer(Modifier.height(14.dp))
                PermissionBullet(
                    number = "02",
                    title = "内容精确去重",
                    description = "按文件大小 + 完整 SHA-256 比对，内容完全一致才算重复"
                )
                Spacer(Modifier.height(14.dp))
                PermissionBullet(
                    number = "03",
                    title = "本地处理，不联网",
                    description = "应用未申请网络权限，所有扫描与删除均在手机本地完成"
                )
            }
        }
        Spacer(Modifier.height(22.dp))
        Button(
            onClick = onRequestPermission,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(17.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Brand, contentColor = Color.White)
        ) {
            Text(
                text = if (sdkInt >= Build.VERSION_CODES.R) "前往开启「所有文件访问权限」" else "允许访问存储",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = if (sdkInt >= Build.VERSION_CODES.R) {
                "Android 11 及以上需要“所有文件访问权限”。\n系统会跳转到本应用的权限设置页，请选择允许。"
            } else {
                "仅申请读取与写入存储权限，用于扫描并清理微信目录。"
            },
            color = InkSoft,
            fontSize = 11.sp,
            lineHeight = 17.sp,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun PermissionBullet(number: String, title: String, description: String) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(BrandSoft),
            contentAlignment = Alignment.Center
        ) {
            Text(number, color = Brand, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(11.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(2.dp))
            Text(description, color = InkSoft, fontSize = 12.sp, lineHeight = 18.sp)
        }
    }
}

@Composable
private fun ScanningContent(
    progress: ScanProgress,
    onCancel: () -> Unit
) {
    val hashingDeterminate = progress.phase == ScanPhase.HASHING && progress.total > 0
    val fraction = if (hashingDeterminate) {
        (progress.current.toFloat() / progress.total.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val title = when (progress.phase) {
        ScanPhase.ENUMERATING -> if (progress.rootName.isBlank()) "准备扫描微信目录" else "正在扫描 · ${progress.rootName}"
        ScanPhase.HASHING -> "正在比对重复文件内容"
        ScanPhase.FINISHING -> "正在整理扫描结果"
    }
    val subtitle = when (progress.phase) {
        ScanPhase.ENUMERATING -> "正在检查微信专属目录，只读取文件名、大小与修改时间"
        ScanPhase.HASHING -> "仅对大小相同的候选文件计算 SHA-256，精确识别内容完全相同的文件"
        ScanPhase.FINISHING -> "正在汇总分类统计与可释放空间"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 26.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(modifier = Modifier.size(146.dp), contentAlignment = Alignment.Center) {
            if (hashingDeterminate) {
                CircularProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier.size(146.dp),
                    color = Brand,
                    trackColor = BrandSoft,
                    strokeWidth = 9.dp,
                    strokeCap = StrokeCap.Round
                )
            } else {
                CircularProgressIndicator(
                    modifier = Modifier.size(146.dp),
                    color = Brand,
                    trackColor = BrandSoft,
                    strokeWidth = 9.dp,
                    strokeCap = StrokeCap.Round
                )
            }
            Box(
                modifier = Modifier
                    .size(82.dp)
                    .clip(RoundedCornerShape(27.dp))
                    .background(BrandSoft),
                contentAlignment = Alignment.Center
            ) {
                Text("净", color = Brand, fontSize = 29.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(30.dp))
        Text(text = title, color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(
            text = subtitle,
            color = InkSoft,
            fontSize = 13.sp,
            lineHeight = 20.sp,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MiniStat(label = "已发现文件", value = formatCount(progress.filesFound))
            MiniStat(label = "已统计大小", value = formatBytes(progress.bytesFound))
        }
        Spacer(Modifier.height(14.dp))
        if (hashingDeterminate) {
            Text(
                text = "已比对 ${progress.current} / ${progress.total} 个候选文件",
                color = InkFaint,
                fontSize = 12.sp
            )
        } else {
            Text(text = "正在逐层遍历，遇到无权限目录会自动跳过", color = InkFaint, fontSize = 12.sp)
        }
        Spacer(Modifier.height(28.dp))
        OutlinedButton(
            onClick = onCancel,
            modifier = Modifier
                .width(140.dp)
                .height(46.dp),
            shape = RoundedCornerShape(15.dp),
            border = BorderStroke(1.dp, Line),
            colors = ButtonDefaults.outlinedButtonColors(containerColor = CardWhite, contentColor = InkSoft)
        ) {
            Text("停止扫描", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(14.dp))
        Text("扫描只在本地进行 · 不会上传任何文件", color = InkFaint, fontSize = 11.sp)
    }
}

@Composable
private fun MiniStat(label: String, value: String) {
    Surface(shape = RoundedCornerShape(16.dp), color = CardWhite, border = BorderStroke(1.dp, Line)) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            Text(label, color = InkFaint, fontSize = 10.sp)
        }
    }
}

@Composable
private fun ScanProblemContent(
    scan: ScanState,
    onRetry: () -> Unit
) {
    val cancelled = scan is ScanState.Cancelled
    val failed = scan as? ScanState.Failed
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        EmptyHintCard(
            badge = if (cancelled) "停" else "!",
            title = if (cancelled) "扫描已停止" else "扫描没有完成",
            message = when {
                cancelled -> "你已停止本次扫描，没有删除任何文件。随时可以重新开始。"
                failed != null && failed.message.isNotBlank() -> failed.message
                else -> "请确认已授予文件访问权限，或稍后重试。"
            },
            badgeForeground = if (cancelled) InkSoft else Danger,
            badgeBackground = if (cancelled) Bg else DangerSoft
        )
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = onRetry,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Brand, contentColor = Color.White)
        ) {
            Text("重新扫描", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

fun formatCount(count: Int): String = String.format(Locale.CHINA, "%,d", count)
