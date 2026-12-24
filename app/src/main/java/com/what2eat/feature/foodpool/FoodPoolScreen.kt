package com.what2eat.feature.foodpool

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.what2eat.R
import com.what2eat.core.designsystem.animation.bounceCombinedClickable
import com.what2eat.core.designsystem.animation.bouncyPress
import com.what2eat.core.designsystem.animation.entranceBounce
import com.what2eat.core.designsystem.animation.gentleBob
import com.what2eat.core.designsystem.component.TagChip
import com.what2eat.core.designsystem.icon.What2EatIcons
import com.what2eat.domain.model.CollectionType
import com.what2eat.domain.model.ImportStatus
import com.what2eat.domain.model.SavedOption
import kotlinx.coroutines.launch

/**
 * 吃饭池主页（V5 视觉升级：紧凑搜索/排序合一 + 暖奶油底衬纯白店铺卡 + 卡片直接透出列表徽章与彩色标签）。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodPoolScreen(
    onAddClick: () -> Unit,
    onOptionClick: (SavedOption) -> Unit,
    onEditOptionClick: (SavedOption) -> Unit = onOptionClick,
    initialTab: String? = null,
    viewModel: FoodPoolViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(initialTab) {
        if (!initialTab.isNullOrBlank()) {
            runCatching { PoolTab.valueOf(initialTab) }.getOrNull()?.let { target ->
                viewModel.selectTab(target)
            }
        }
    }

    var showTagManage by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showBatchApproveDialog by remember { mutableStateOf(false) }
    var reviewingOption by remember { mutableStateOf<SavedOption?>(null) }
    var pendingDeleteOption by remember { mutableStateOf<SavedOption?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val showSnack: (String) -> Unit = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (uiState.selectionMode) {
                TopAppBar(
                    title = { Text("已选 ${uiState.selectedIds.size} 项") },
                    navigationIcon = {
                        TextButton(onClick = viewModel::clearSelection) { Text("取消") }
                    },
                    actions = {
                        TextButton(onClick = viewModel::selectAllVisible) { Text("全选") }
                    }
                )
            }
        },
        bottomBar = {
            if (uiState.selectionMode) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showDeleteConfirm = true },
                            enabled = uiState.selectedIds.isNotEmpty(),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.weight(1f)
                        ) { Text("删除(${uiState.selectedIds.size})") }
                        Button(
                            onClick = { showBatchApproveDialog = true },
                            enabled = uiState.selectedIds.isNotEmpty(),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.weight(1.4f)
                        ) { Text("确认入库(${uiState.selectedIds.size})") }
                    }
                }
            }
        },
        floatingActionButton = {
            if (!uiState.selectionMode) {
                val fabInteraction = remember { MutableInteractionSource() }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primary,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .bouncyPress(fabInteraction)
                        .clip(RoundedCornerShape(50))
                        .clickable(
                            interactionSource = fabInteraction,
                            indication = null,
                            onClick = onAddClick
                        )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp)
                    ) {
                        Icon(
                            imageVector = What2EatIcons.Add,
                            contentDescription = "加铺头",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "加铺头",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // ── 顶部标题 + 标签管理圆形按钮（非多选态展示）──
            if (!uiState.selectionMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.food_pool_title),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${uiState.totalCount} 间正嘢",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .clickable { showTagManage = true }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = What2EatIcons.Tag,
                                contentDescription = "标签管理",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // ── 紧凑单行：胶囊搜索框 + 排序弹出胶囊 ──
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = What2EatIcons.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (uiState.query.isEmpty()) {
                                Text(
                                    text = "搵店名、商圈、标签…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                                )
                            }
                            BasicTextField(
                                value = uiState.query,
                                onValueChange = viewModel::onQueryChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (uiState.query.isNotEmpty()) {
                            Icon(
                                imageVector = What2EatIcons.Clear,
                                contentDescription = "清除",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable(onClick = viewModel::clearQuery)
                            )
                        }
                    }
                }

                Box {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .height(42.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { showSortMenu = true }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 13.dp)
                        ) {
                            Text(
                                text = "${uiState.sort.label} ⇅",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false }
                    ) {
                        PoolSort.entries.forEach { s ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = s.label,
                                        fontWeight = if (uiState.sort == s) FontWeight.Bold else FontWeight.Normal,
                                        color = if (uiState.sort == s) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                onClick = {
                                    viewModel.setSort(s)
                                    showSortMenu = false
                                }
                            )
                        }
                    }
                }
            }

            // ── 统一暖柿橘分类 Tab ──
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 6.dp, bottom = 4.dp)
            ) {
                items(PoolTab.entries) { tab ->
                    val isReviewTab = tab == PoolTab.NEEDS_REVIEW && uiState.reviewCount > 0
                    val tabLabel = if (isReviewTab) "${tab.label} ${uiState.reviewCount}" else tab.label
                    val isSelected = uiState.selectedTab == tab
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLowest
                        },
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { viewModel.selectTab(tab) }
                    ) {
                        Text(
                            text = tabLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected || isReviewTab) FontWeight.SemiBold else FontWeight.Normal,
                            color = when {
                                isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                                isReviewTab -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // ── 标签快捷筛选条 ──
            if (uiState.availableTags.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 6.dp)
                ) {
                    items(uiState.availableTags, key = { it.name }) { tag ->
                        TagChip(
                            name = tag.name,
                            colorArgb = tag.colorArgb,
                            selected = uiState.selectedTag == tag.name,
                            onClick = { viewModel.selectTag(tag.name) }
                        )
                    }
                }
            }

            when {
                uiState.isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                uiState.items.isEmpty() -> {
                    EmptyState(
                        tab = uiState.selectedTab,
                        isSearching = uiState.query.isNotBlank() || uiState.selectedTag != null
                    )
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 20.dp, end = 20.dp, top = 6.dp, bottom = 96.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val isReviewTab = uiState.selectedTab == PoolTab.NEEDS_REVIEW
                        if (isReviewTab && !uiState.selectionMode) {
                            item(key = "needs_review_header") {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "收件箱草稿暂不参与抽签，轻触卡片一步入库",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 10.dp)
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .clickable { viewModel.enterSelection() }
                                        ) {
                                            Text(
                                                text = "批量",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        itemsIndexed(uiState.items, key = { _, option -> option.id }) { index, option ->
                            OptionCard(
                                option = option,
                                badgeLabel = when {
                                    uiState.selectionMode -> null
                                    isReviewTab -> "去整理 ›"
                                    option.importStatus == ImportStatus.NEEDS_REVIEW -> "待整理"
                                    else -> uiState.primaryBadgeByOption[option.id]
                                },
                                isPrimaryAccentBadge = isReviewTab ||
                                    option.importStatus == ImportStatus.NEEDS_REVIEW ||
                                    uiState.primaryBadgeByOption[option.id] == "常吃",
                                tags = uiState.tagsByOption[option.id].orEmpty(),
                                selectionMode = uiState.selectionMode,
                                selected = uiState.selectionMode && option.id in uiState.selectedIds,
                                onClick = {
                                    when {
                                        uiState.selectionMode -> viewModel.toggleSelection(option.id)
                                        isReviewTab -> reviewingOption = option
                                        else -> onOptionClick(option)
                                    }
                                },
                                onLongClick = if (isReviewTab && !uiState.selectionMode) {
                                    { viewModel.enterSelection(option.id) }
                                } else {
                                    null
                                },
                                entranceDelayMillis = index.coerceAtMost(8) * 40
                            )
                        }
                    }
                }
            }
        }
    }

    if (showTagManage) {
        TagManageSheet(onDismiss = { showTagManage = false })
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("删除选中的 ${uiState.selectedIds.size} 项？") },
            text = { Text("被历史决策引用过的项会自动跳过；删除不可撤销") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    viewModel.batchDeleteSelected { deleted, skipped ->
                        val msg = if (skipped > 0) {
                            "已删除 $deleted 项，$skipped 项被历史引用已跳过"
                        } else {
                            "已删除 $deleted 项"
                        }
                        showSnack(msg)
                    }
                }) { Text("删除") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("取消") }
            }
        )
    }

    // 单条快速整理抽屉（改名 + 商圈 + 选列表 + 确认入库一步完成）
    reviewingOption?.let { option ->
        ReviewOptionSheet(
            option = option,
            onDismiss = { reviewingOption = null },
            onOpenFullEdit = {
                reviewingOption = null
                onEditOptionClick(option)
            },
            onDelete = {
                reviewingOption = null
                pendingDeleteOption = option
            },
            onConfirm = { newName, newArea, target ->
                reviewingOption = null
                viewModel.reviewAndComplete(option.id, newName, newArea, target) { savedName ->
                    showSnack("已收入「$savedName」到【${target.label}】，现在可参与抽签")
                }
            }
        )
    }

    // 批量确认入库归类弹窗
    if (showBatchApproveDialog) {
        val count = uiState.selectedIds.size
        ReviewApproveDialog(
            title = "将选中的 $count 间铺头收入边个列表？",
            confirmPrefix = "批量入库($count)",
            onConfirm = { target ->
                showBatchApproveDialog = false
                viewModel.batchCompleteSelected(target) { doneCount ->
                    showSnack("已将 $doneCount 间铺头收入【${target.label}】，现在可参与抽签")
                }
            },
            onDismiss = { showBatchApproveDialog = false }
        )
    }

    // 单条删除确认弹窗
    pendingDeleteOption?.let { option ->
        AlertDialog(
            onDismissRequest = { pendingDeleteOption = null },
            title = { Text("删除「${option.name}」？") },
            text = { Text("删除后不可撤销；若曾被历史记录引用会自动保留。") },
            confirmButton = {
                TextButton(onClick = {
                    pendingDeleteOption = null
                    viewModel.deleteSingle(option.id) { deleted ->
                        val msg = if (deleted) "已删除「${option.name}」" else "该铺头已被历史引用，无法删除"
                        showSnack(msg)
                    }
                }) { Text("删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteOption = null }) { Text("取消") }
            }
        )
    }
}

/**
 * V5 纯白悬浮店铺卡：直接透出右上角清单徽章 + 商圈/类型/预计时长 + 彩色标签胶囊。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OptionCard(
    option: SavedOption,
    badgeLabel: String?,
    isPrimaryAccentBadge: Boolean,
    tags: List<PoolTagChip>,
    onClick: () -> Unit,
    entranceDelayMillis: Int = 0,
    selectionMode: Boolean = false,
    selected: Boolean = false,
    onLongClick: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .entranceBounce(key = option.id, delayMillis = entranceDelayMillis)
            .bounceCombinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = option.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val meta = buildList {
                        option.areaText?.takeIf { it.isNotBlank() }?.let { add(it) }
                        add(option.optionType.label)
                        option.estimatedMinutes?.let { add("约${it}分钟") }
                    }.joinToString(" · ")
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (selectionMode) {
                    Surface(
                        shape = CircleShape,
                        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        border = BorderStroke(
                            1.5.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier.size(22.dp)
                    ) {
                        if (selected) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = What2EatIcons.Check,
                                    contentDescription = "已选",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                } else if (!badgeLabel.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isPrimaryAccentBadge) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        border = if (isPrimaryAccentBadge) {
                            BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                        } else null
                    ) {
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isPrimaryAccentBadge) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            if (tags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tags.take(4).forEach { tag ->
                        TagChip(
                            name = tag.name,
                            colorArgb = tag.colorArgb
                        )
                    }
                }
            }
        }
    }
}

/**
 * 待整理单条快速整理底部抽屉：改店名 + 选填商圈 + 选目标列表 + 一键确认入库。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ReviewOptionSheet(
    option: SavedOption,
    onDismiss: () -> Unit,
    onOpenFullEdit: () -> Unit,
    onDelete: () -> Unit,
    onConfirm: (name: String, area: String, target: CollectionType) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isPlaceholder = option.name.startsWith("待确认店铺") || option.name.startsWith("美团")
    var name by remember(option.id) { mutableStateOf(option.name) }
    var area by remember(option.id) { mutableStateOf(option.areaText.orEmpty()) }
    var selectedCollection by remember(option.id) { mutableStateOf(CollectionType.WANT_TO_TRY) }
    val choices = listOf(
        CollectionType.WANT_TO_TRY,
        CollectionType.FREQUENT,
        CollectionType.VISITED,
        CollectionType.TAKEOUT,
        CollectionType.HOME_COOK
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "快速整理入库",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "完整编辑 ›",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenFullEdit)
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                )
            }

            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 50) name = it },
                label = { Text("店名 / 菜名") },
                supportingText = if (isPlaceholder && name == option.name) {
                    { Text("当前为分享占位名，建议改成真实店名", color = MaterialTheme.colorScheme.primary) }
                } else null,
                trailingIcon = if (name.isNotEmpty()) {
                    {
                        Icon(
                            imageVector = What2EatIcons.Clear,
                            contentDescription = "清空",
                            modifier = Modifier
                                .size(18.dp)
                                .clickable { name = "" }
                        )
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = area,
                onValueChange = { if (it.length <= 30) area = it },
                label = { Text("商圈 / 区域（可选）") },
                placeholder = { Text("如：天河体育西、番禺万博") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "收入边个列表",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    choices.forEach { coll ->
                        val active = selectedCollection == coll
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                1.dp,
                                if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else Color.Transparent
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { selectedCollection = coll }
                        ) {
                            Text(
                                text = coll.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onDelete,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.height(46.dp)
                ) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
                Button(
                    onClick = { onConfirm(name, area, selectedCollection) },
                    enabled = name.isNotBlank(),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                ) {
                    Text("确认入库 · ${selectedCollection.label}", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReviewApproveDialog(
    title: String,
    confirmPrefix: String,
    onConfirm: (CollectionType) -> Unit,
    onDismiss: () -> Unit
) {
    val choices = listOf(
        CollectionType.WANT_TO_TRY,
        CollectionType.FREQUENT,
        CollectionType.VISITED,
        CollectionType.TAKEOUT,
        CollectionType.HOME_COOK
    )
    var selected by remember { mutableStateOf(CollectionType.WANT_TO_TRY) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "入库后会自动移出「待整理」，并加入抽签候选池。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    choices.forEach { coll ->
                        val active = selected == coll
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                1.dp,
                                if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else Color.Transparent
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { selected = coll }
                        ) {
                            Text(
                                text = coll.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selected) },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White
                )
            ) {
                Text("$confirmPrefix · ${selected.label}", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}

@Composable
private fun EmptyState(tab: PoolTab, isSearching: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = What2EatIcons.RestaurantMenu,
            contentDescription = null,
            modifier = Modifier
                .size(56.dp)
                .gentleBob(),
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = emptyMessage(tab, isSearching),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun emptyMessage(tab: PoolTab, isSearching: Boolean): String = when {
    isSearching -> "搵唔到匹配嘅铺头喎"
    tab == PoolTab.WANT_TO_TRY -> "仲未有想去试嘅新铺头"
    tab == PoolTab.TAKEOUT -> "仲未收藏常点嘅外卖"
    tab == PoolTab.AVOIDED -> "好嘢，暂时仲未有踩雷记录"
    tab == PoolTab.HOME_COOK -> "仲未保存在屋企煮嘅餸"
    tab == PoolTab.FREQUENT -> "仲未有常吃嘅私藏"
    tab == PoolTab.VISITED -> "仲未有吃过嘅记录"
    tab == PoolTab.NEEDS_REVIEW -> "从美团、大众点评分享入嚟嘅铺头\n会先收喺呢度，执好就归入吃饭池"
    else -> stringResource(R.string.food_pool_empty)
}