package com.weclean.wechatcleaner.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import com.weclean.wechatcleaner.core.DerivedData
import com.weclean.wechatcleaner.core.DuplicateCopyView
import com.weclean.wechatcleaner.core.DuplicateGroupView
import com.weclean.wechatcleaner.model.UiState
import com.weclean.wechatcleaner.ui.theme.Bg
import com.weclean.wechatcleaner.ui.theme.Brand
import com.weclean.wechatcleaner.ui.theme.BrandSoft
import com.weclean.wechatcleaner.ui.theme.CardWhite
import com.weclean.wechatcleaner.ui.theme.Ink
import com.weclean.wechatcleaner.ui.theme.InkFaint
import com.weclean.wechatcleaner.ui.theme.InkSoft
import com.weclean.wechatcleaner.ui.theme.Line
import com.weclean.wechatcleaner.ui.theme.SelectedRow
import com.weclean.wechatcleaner.ui.theme.Warning
import com.weclean.wechatcleaner.ui.theme.WarningSoft

@Composable
fun DuplicatesTab(
    state: UiState,
    viewModel: MainViewModel
) {
    val derived = state.derived
    val groups = derived.duplicateGroups

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "duplicate_summary") {
            DuplicateSummaryCard(
                derived = derived,
                onClean = viewModel::openDuplicateCleanup,
                onSelectAll = viewModel::selectAllDuplicates,
                onClearAll = viewModel::clearDuplicateSelection
            )
        }
        if (groups.isEmpty()) {
            item(key = "duplicate_empty") {
                EmptyHintCard(
                    badge = "✓",
                    title = "没有发现重复文件",
                    message = "内容完全相同的文件会在这里按组展示，并自动为你保留一份。"
                )
            }
        } else {
            itemsIndexed(items = groups, key = { _, group -> group.id }) { index, group ->
                DuplicateGroupCard(
                    index = index,
                    group = group,
                    onToggle = viewModel::toggleDuplicateCopy,
                    onSetKeeper = viewModel::setDuplicateKeeper
                )
            }
        }
    }
}

@Composable
private fun DuplicateSummaryCard(
    derived: DerivedData,
    onClean: () -> Unit,
    onSelectAll: () -> Unit,
    onClearAll: () -> Unit
) {
    val groups = derived.duplicateGroups
    val selectedCount = derived.duplicateSelectedCount
    val selectedBytes = derived.duplicateSelectedBytes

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
                        .background(BrandSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Text("重", color = Brand, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (groups.isEmpty()) "未发现重复文件" else "发现 ${groups.size} 组重复文件",
                        color = Ink,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = if (groups.isEmpty()) {
                            "已按完整 SHA-256 精确比对全部文件"
                        } else {
                            "推荐清理 ${derived.recommendedDuplicateCount} 个副本，最多释放 ${formatBytes(derived.recommendedDuplicateBytes)}"
                        },
                        color = InkSoft,
                        fontSize = 12.sp,
                        lineHeight = 18.sp
                    )
                }
            }

            if (groups.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = onClean,
                    enabled = selectedCount > 0,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Brand,
                        contentColor = Color.White,
                        disabledContainerColor = Color(0xFFDCE6E1),
                        disabledContentColor = Color(0xFF8A9992)
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = if (selectedCount > 0) {
                            "一键清理 $selectedCount 个副本 · 释放 ${formatBytes(selectedBytes)}"
                        } else {
                            "请选择要清理的副本"
                        },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onSelectAll,
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        colors = ButtonDefaults.textButtonColors(contentColor = Brand)
                    ) {
                        Text("全选推荐副本", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    TextButton(
                        onClick = onClearAll,
                        enabled = selectedCount > 0,
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = InkSoft,
                            disabledContentColor = InkFaint.copy(alpha = 0.5f)
                        )
                    ) {
                        Text("清空选择", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.weight(1f))
                    Text("每组至少保留 1 个", color = InkFaint, fontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
private fun DuplicateGroupCard(
    index: Int,
    group: DuplicateGroupView,
    onToggle: (String) -> Unit,
    onSetKeeper: (String, String) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = CardWhite,
        border = BorderStroke(1.dp, Line)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, top = 13.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                InfoPill(text = "重复组 ${index + 1}", foreground = Brand, background = BrandSoft)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${group.copies.size} 个相同文件",
                    color = InkSoft,
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "多占 ${formatBytes(group.wastedBytes)}",
                    color = Warning,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            HorizontalDivider(color = Line, thickness = 1.dp)
            group.copies.forEachIndexed { copyIndex, copy ->
                if (copyIndex > 0) {
                    HorizontalDivider(
                        color = Line.copy(alpha = 0.65f),
                        thickness = 1.dp,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    )
                }
                DuplicateCopyRow(
                    copy = copy,
                    groupId = group.id,
                    onToggle = onToggle,
                    onSetKeeper = onSetKeeper
                )
            }
            Spacer(Modifier.height(2.dp))
        }
    }
}

@Composable
private fun DuplicateCopyRow(
    copy: DuplicateCopyView,
    groupId: String,
    onToggle: (String) -> Unit,
    onSetKeeper: (String, String) -> Unit
) {
    val protected = copy.protection != null
    val baseModifier = Modifier
        .fillMaxWidth()
        .background(if (copy.selected) SelectedRow else Color.Transparent)
    val clickableModifier = if (protected) baseModifier else baseModifier.clickable { onToggle(copy.file.path) }

    Row(
        modifier = clickableModifier.padding(start = 6.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (protected) {
            Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(WarningSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "受保护文件",
                        tint = Warning,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        } else {
            Checkbox(
                checked = copy.selected,
                onCheckedChange = { onToggle(copy.file.path) },
                colors = CheckboxDefaults.colors(
                    checkedColor = Brand,
                    uncheckedColor = InkFaint,
                    checkmarkColor = Color.White
                )
            )
        }
        CategoryBadge(category = copy.file.category, size = 38.dp)
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = copy.file.name,
                color = Ink,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = copy.file.relativePath,
                color = InkSoft,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = "${formatBytes(copy.file.size)} · ${formatDate(copy.file.lastModified)}",
                color = InkFaint,
                fontSize = 10.sp
            )
            if (protected) {
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    InfoPill(text = "已保护", foreground = Warning, background = WarningSoft, fontSize = 10.sp)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = copy.protection?.reason.orEmpty(),
                        color = Warning,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        Spacer(Modifier.width(4.dp))
        when {
            protected -> Unit
            copy.selected && copy.canSetKeeper -> {
                TextButton(
                    onClick = { onSetKeeper(groupId, copy.file.path) },
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = Brand)
                ) {
                    Text("设为保留", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            !copy.selected -> {
                InfoPill(
                    text = if (copy.isSoleKeeper) "保留中" else "保留",
                    foreground = Brand,
                    background = BrandSoft
                )
            }
        }
    }
}
