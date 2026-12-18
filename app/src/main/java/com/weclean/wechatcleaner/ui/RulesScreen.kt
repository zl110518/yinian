package com.weclean.wechatcleaner.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.weclean.wechatcleaner.MainViewModel
import com.weclean.wechatcleaner.core.CORE_PROTECTED_EXTENSIONS
import com.weclean.wechatcleaner.core.DEFAULT_RULES
import com.weclean.wechatcleaner.core.FileClassifier
import com.weclean.wechatcleaner.model.ExclusionRule
import com.weclean.wechatcleaner.model.RuleType
import com.weclean.wechatcleaner.model.UiState
import com.weclean.wechatcleaner.model.WhitelistedFile
import com.weclean.wechatcleaner.ui.theme.Bg
import com.weclean.wechatcleaner.ui.theme.BlueSoft
import com.weclean.wechatcleaner.ui.theme.BlueTint
import com.weclean.wechatcleaner.ui.theme.Brand
import com.weclean.wechatcleaner.ui.theme.BrandSoft
import com.weclean.wechatcleaner.ui.theme.CardWhite
import com.weclean.wechatcleaner.ui.theme.Danger
import com.weclean.wechatcleaner.ui.theme.Ink
import com.weclean.wechatcleaner.ui.theme.InkFaint
import com.weclean.wechatcleaner.ui.theme.InkSoft
import com.weclean.wechatcleaner.ui.theme.Line
import com.weclean.wechatcleaner.ui.theme.Warning
import com.weclean.wechatcleaner.ui.theme.WarningSoft

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RulesScreen(
    state: UiState,
    viewModel: MainViewModel,
    snackbarHostState: SnackbarHostState
) {
    val focusManager = LocalFocusManager.current
    var ruleType by rememberSaveable { mutableStateOf(RuleType.KEYWORD) }
    var input by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var showResetDialog by remember { mutableStateOf(false) }

    val submitRule: () -> Unit = {
        val message = viewModel.addRule(ruleType, input)
        if (message == null) {
            input = ""
            error = null
            focusManager.clearFocus()
        } else {
            error = message
        }
    }

    Scaffold(
        containerColor = Bg,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Bg,
                    scrolledContainerColor = Bg,
                    titleContentColor = Ink,
                    navigationIconContentColor = Ink
                ),
                navigationIcon = {
                    IconButton(onClick = viewModel::closeRules) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "返回",
                            tint = Ink
                        )
                    }
                },
                title = {
                    Column {
                        Text("白名单与排除规则", color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold, lineHeight = 23.sp)
                        Text("受保护的文件永远不会被清理", color = InkSoft, fontSize = 10.sp, lineHeight = 13.sp)
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "rules_intro") {
                Surface(shape = RoundedCornerShape(22.dp), color = BrandSoft) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(CardWhite.copy(alpha = 0.75f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("盾", color = Brand, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("三重保护，避免误删", color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "系统强制保护 + 文件白名单 + 排除规则。受保护文件不会进入清理计划；在重复组中，它还会作为安全副本被保留。",
                                color = InkSoft,
                                fontSize = 12.sp,
                                lineHeight = 19.sp
                            )
                        }
                    }
                }
            }

            item(key = "core_protection") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = CardWhite,
                    border = BorderStroke(1.dp, Line)
                ) {
                    Column(modifier = Modifier.padding(15.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = Warning,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("聊天记录数据库 · 始终保护", color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CORE_PROTECTED_EXTENSIONS.sorted().forEach { ext ->
                                Surface(color = Bg, shape = RoundedCornerShape(9.dp)) {
                                    Text(
                                        text = ".$ext",
                                        color = InkSoft,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "以上扩展名由系统强制保护，不可关闭，防止误删微信聊天记录数据库。",
                            color = InkSoft,
                            fontSize = 11.sp,
                            lineHeight = 17.sp
                        )
                    }
                }
            }

            item(key = "whitelist_header") {
                SectionHeader(title = "文件白名单", trailing = "${state.whitelist.size} 个文件")
            }
            if (state.whitelist.isEmpty()) {
                item(key = "whitelist_empty") {
                    InlineHint(text = "在重复文件、过期文件或分类详情中点击星标，即可保护单个文件。")
                }
            } else {
                item(key = "whitelist_card") {
                    WhitelistCard(whitelist = state.whitelist, onRemove = viewModel::removeWhitelist)
                }
            }

            item(key = "rules_header") {
                SectionHeader(title = "排除规则", trailing = "${state.rules.size} 条")
            }
            if (state.rules.isEmpty()) {
                item(key = "rules_empty") {
                    InlineHint(text = "暂无排除规则。可添加关键词、扩展名或目录名，命中任一规则的文件都会被保护。")
                }
            } else {
                item(key = "rules_card") {
                    RulesCard(rules = state.rules, onRemove = viewModel::removeRule)
                }
            }

            item(key = "add_rule") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = CardWhite,
                    border = BorderStroke(1.dp, Line)
                ) {
                    Column(modifier = Modifier.padding(15.dp)) {
                        Text("添加排除规则", color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(4.dp))
                        Text("命中的文件会被保护，不会出现在清理计划中。", color = InkSoft, fontSize = 11.sp)
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            RuleType.entries.forEach { type ->
                                FilterChip(
                                    selected = ruleType == type,
                                    onClick = {
                                        ruleType = type
                                        input = ""
                                        error = null
                                    },
                                    label = { Text(type.label, fontSize = 12.sp) },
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
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = input,
                            onValueChange = {
                                input = it
                                if (error != null) error = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text(ruleType.hint, color = InkFaint, fontSize = 13.sp) },
                            singleLine = true,
                            isError = error != null,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { submitRule() }),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Brand,
                                unfocusedBorderColor = Line,
                                errorBorderColor = Danger,
                                cursorColor = Brand,
                                focusedContainerColor = CardWhite,
                                unfocusedContainerColor = CardWhite,
                                focusedTextColor = Ink,
                                unfocusedTextColor = Ink
                            )
                        )
                        Spacer(Modifier.height(5.dp))
                        if (error != null) {
                            Text(error.orEmpty(), color = Danger, fontSize = 11.sp, lineHeight = 16.sp)
                        } else {
                            Text(
                                text = ruleTypeDescription(ruleType),
                                color = InkFaint,
                                fontSize = 11.sp,
                                lineHeight = 16.sp
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = submitRule,
                            enabled = input.isNotBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Brand,
                                contentColor = Color.White,
                                disabledContainerColor = Color(0xFFDCE6E1),
                                disabledContentColor = Color(0xFF8A9992)
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("添加规则", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            item(key = "reset_rules") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    TextButton(
                        onClick = { showResetDialog = true },
                        colors = ButtonDefaults.textButtonColors(contentColor = InkSoft)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text("恢复默认排除规则", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            item(key = "rules_note") {
                SoftNote(
                    text = "保护规则只影响“是否允许清理”，不会把文件移出分类统计；在重复组中，受保护副本会作为保留副本，其余未受保护的重复副本仍可清理。",
                    icon = "i",
                    iconColor = InkSoft,
                    iconBackground = Bg
                )
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = CardWhite,
            shape = RoundedCornerShape(26.dp),
            title = { Text("恢复默认排除规则？", color = Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "将恢复 ${DEFAULT_RULES.size} 条默认规则并移除你添加的自定义规则，不会影响文件白名单。",
                    color = InkSoft,
                    fontSize = 13.sp,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetDialog = false
                        viewModel.resetRules()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Brand, contentColor = Color.White)
                ) {
                    Text("恢复默认")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("取消", color = InkSoft)
                }
            }
        )
    }
}

@Composable
private fun InlineHint(text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = CardWhite.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, Line)
    ) {
        Text(
            text = text,
            color = InkSoft,
            fontSize = 12.sp,
            lineHeight = 19.sp,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp)
        )
    }
}

@Composable
private fun WhitelistCard(
    whitelist: List<WhitelistedFile>,
    onRemove: (String) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = CardWhite,
        border = BorderStroke(1.dp, Line)
    ) {
        Column {
            whitelist.forEachIndexed { index, item ->
                if (index > 0) {
                    HorizontalDivider(color = Line, thickness = 1.dp, modifier = Modifier.padding(horizontal = 14.dp))
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CategoryBadge(category = FileClassifier.categoryOf(item.name), size = 36.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.name,
                            color = Ink,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = item.relativePath.ifBlank { item.path },
                            color = InkSoft,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(formatBytes(item.size), color = InkFaint, fontSize = 10.sp)
                    }
                    IconButton(onClick = { onRemove(item.path) }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "移出白名单",
                            tint = InkFaint,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RulesCard(
    rules: List<ExclusionRule>,
    onRemove: (String) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = CardWhite,
        border = BorderStroke(1.dp, Line)
    ) {
        Column {
            rules.forEachIndexed { index, rule ->
                if (index > 0) {
                    HorizontalDivider(color = Line, thickness = 1.dp, modifier = Modifier.padding(horizontal = 14.dp))
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val (foreground, background) = ruleTypeColors(rule.type)
                    InfoPill(text = rule.type.label, foreground = foreground, background = background)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = ruleDisplayValue(rule),
                            color = Ink,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = ruleTypeDescription(rule.type),
                            color = InkFaint,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (rule.isDefault) {
                        InfoPill(text = "默认", foreground = InkSoft, background = Bg)
                        Spacer(Modifier.width(4.dp))
                    }
                    IconButton(onClick = { onRemove(rule.id) }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "删除规则",
                            tint = InkFaint,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun ruleTypeColors(type: RuleType): Pair<Color, Color> = when (type) {
    RuleType.KEYWORD -> Brand to BrandSoft
    RuleType.EXTENSION -> BlueTint to BlueSoft
    RuleType.FOLDER -> Warning to WarningSoft
}

private fun ruleDisplayValue(rule: ExclusionRule): String = when (rule.type) {
    RuleType.KEYWORD -> "“${rule.value}”"
    RuleType.EXTENSION -> ".${rule.value}"
    RuleType.FOLDER -> "${rule.value}/"
}

private fun ruleTypeDescription(type: RuleType): String = when (type) {
    RuleType.KEYWORD -> "文件名或路径中包含该关键词（不区分大小写）"
    RuleType.EXTENSION -> "指定扩展名的文件会被保护，例如 zip、pdf"
    RuleType.FOLDER -> "任意层级中目录名匹配的文件会被保护，例如 Backup"
}
