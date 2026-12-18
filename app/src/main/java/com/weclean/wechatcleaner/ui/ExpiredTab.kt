package com.weclean.wechatcleaner.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.weclean.wechatcleaner.MainViewModel
import com.weclean.wechatcleaner.core.ExpiredFileView
import com.weclean.wechatcleaner.data.PreferencesStore
import com.weclean.wechatcleaner.model.UiState
import com.weclean.wechatcleaner.ui.theme.Bg
import com.weclean.wechatcleaner.ui.theme.Brand
import com.weclean.wechatcleaner.ui.theme.CardWhite
import com.weclean.wechatcleaner.ui.theme.Ink
import com.weclean.wechatcleaner.ui.theme.InkFaint
import com.weclean.wechatcleaner.ui.theme.InkSoft
import com.weclean.wechatcleaner.ui.theme.Line
import com.weclean.wechatcleaner.ui.theme.SelectedRow
import com.weclean.wechatcleaner.ui.theme.StarGold
import com.weclean.wechatcleaner.ui.theme.Warning
import com.weclean.wechatcleaner.ui.theme.WarningSoft

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExpiredTab(
    state: UiState,
    viewModel: MainViewModel
) {
    val derived = state.derived
    val expired = derived.expiredFiles
    val allSelected = expired.isNotEmpty() && derived.expiredSelectedCount == expired.size

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "expired_header") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = CardWhite,
                border = BorderStroke(1.dp, Line)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(WarningSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("期", color = Warning, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("过期文件", color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "超过设定天数未修改的文件，由你勾选后清理",
                                color = InkSoft,
                                fontSize = 12.sp
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text("时间阈值", color = InkSoft, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PreferencesStore.EXPIRY_PRESETS.forEach { days ->
                            FilterChip(
                                selected = state.expiryDays == days,
                                onClick = { viewModel.setExpiryDays(days) },
                                label = { Text("$days 天", fontSize = 13.sp) },
                                shape = RoundedCornerShape(50),
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = Bg,
                                    labelColor = InkSoft,
                                    selectedContainerColor = Brand,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = Line, thickness = 1.dp)
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (expired.isEmpty()) {
                                    "没有超过 ${state.expiryDays} 天的文件"
                                } else {
                                    "共 ${expired.size} 个过期文件 · 占用 ${formatBytes(derived.expiredBytes)}"
                                },
                                color = Ink,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "已选 ${derived.expiredSelectedCount} 个 · 预计释放 ${formatBytes(derived.expiredSelectedBytes)}",
                                color = if (derived.expiredSelectedCount > 0) Brand else InkSoft,
                                fontSize = 11.sp
                            )
                        }
                        if (expired.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    if (allSelected) viewModel.clearExpiredSelection() else viewModel.selectAllExpired()
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                colors = ButtonDefaults.textButtonColors(contentColor = Brand)
                            ) {
                                Text(if (allSelected) "取消全选" else "全选", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        if (expired.isEmpty()) {
            item(key = "expired_empty") {
                EmptyHintCard(
                    badge = "期",
                    title = "暂无超过 ${state.expiryDays} 天的过期文件",
                    message = "可以把时间阈值调短一些，或等文件存放时间更长后再来清理。",
                    badgeForeground = Warning,
                    badgeBackground = WarningSoft
                )
            }
        } else {
            items(items = expired, key = { it.file.path }) { item ->
                ExpiredFileRow(
                    item = item,
                    whitelisted = state.whitelist.any { it.path == item.file.path },
                    onToggle = { viewModel.toggleExpiredFile(item.file.path) },
                    onToggleWhitelist = { viewModel.toggleWhitelist(item.file) }
                )
            }
        }
    }
}

@Composable
private fun ExpiredFileRow(
    item: ExpiredFileView,
    whitelisted: Boolean,
    onToggle: () -> Unit,
    onToggleWhitelist: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp),
        color = CardWhite,
        border = BorderStroke(1.dp, Line)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (item.selected) SelectedRow else Color.Transparent)
                .clickable(onClick = onToggle)
                .padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = item.selected,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(
                    checkedColor = Brand,
                    uncheckedColor = InkFaint,
                    checkmarkColor = Color.White
                )
            )
            CategoryBadge(category = item.file.category, size = 38.dp)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.file.name,
                    color = Ink,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = item.file.relativePath,
                    color = InkSoft,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(5.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    InfoPill(
                        text = "已存放 ${item.ageDays} 天",
                        foreground = Warning,
                        background = WarningSoft,
                        fontSize = 10.sp
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${formatBytes(item.file.size)} · ${formatDate(item.file.lastModified)}",
                        color = InkFaint,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            IconButton(onClick = onToggleWhitelist) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = if (whitelisted) "移出白名单" else "加入白名单",
                    tint = if (whitelisted) StarGold else InkFaint,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
