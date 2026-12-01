package com.what2eat.feature.foodpool

import com.what2eat.core.designsystem.animation.bounceClickable
import com.what2eat.core.designsystem.animation.bounceCombinedClickable
import com.what2eat.core.designsystem.animation.bouncyPress
import com.what2eat.core.designsystem.animation.entranceBounce
import com.what2eat.core.designsystem.animation.gentleBob
import com.what2eat.core.designsystem.component.TagChip
import com.what2eat.core.designsystem.icon.What2EatIcons

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.what2eat.R
import com.what2eat.domain.model.ImportStatus
import com.what2eat.domain.model.SavedOption

/**
 * 吃饭池主页：分类 Tab 筛选 + 搜索 + 排序 + FAB 新增 + 空状态。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodPoolScreen(
    onAddClick: () -> Unit,
    onOptionClick: (SavedOption) -> Unit,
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

    // v0.9.2：标签管理面板
    var showTagManage by remember { mutableStateOf(false) }
    // v1.3.0：批量删除二次确认 + 结果 Toast
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Scaffold(
        topBar = {
            if (uiState.selectionMode) {
                // v1.3.0：待整理多选态顶栏
                TopAppBar(
                    title = { Text("已选 ${uiState.selectedIds.size} 项") },
                    navigationIcon = {
                        TextButton(onClick = viewModel::clearSelection) { Text("取消") }
                    },
                    actions = {
                        TextButton(onClick = viewModel::selectAllVisible) { Text("全选") }
                    }
                )
            } else {
                TopAppBar(
                    title = { Text(stringResource(R.string.food_pool_title)) },
                    actions = {
                        IconButton(onClick = { showTagManage = true }) {
                            Icon(What2EatIcons.Tag, contentDescription = "标签管理")
                        }
                    }
                )
            }
        },
        // v1.3.0：多选态底栏（批量确认入库/删除）
        bottomBar = {
            if (uiState.selectionMode) {
                Surface(shadowElevation = 8.dp) {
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
                            modifier = Modifier.weight(1f)
                        ) { Text("删除(${uiState.selectedIds.size})") }
                        Button(
                            onClick = viewModel::batchCompleteSelected,
                            enabled = uiState.selectedIds.isNotEmpty(),
                            modifier = Modifier.weight(1.4f)
                        ) { Text("确认入库(${uiState.selectedIds.size})") }
                    }
                }
            }
        },
        floatingActionButton = {
            if (!uiState.selectionMode) {
                // v0.9.4：FAB 按压弹性回缩
                val fabInteraction = remember { MutableInteractionSource() }
                FloatingActionButton(
                    onClick = onAddClick,
                    interactionSource = fabInteraction,
                    modifier = Modifier.bouncyPress(fabInteraction)
                ) {
                    Icon(What2EatIcons.Add, contentDescription = "添加")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // 搜索框
            OutlinedTextField(
                value = uiState.query,
                onValueChange = viewModel::onQueryChange,
                placeholder = { Text("搜索名称、区域、标签") },
                leadingIcon = { Icon(What2EatIcons.Search, contentDescription = null) },
                trailingIcon = {
                    if (uiState.query.isNotEmpty()) {
                        IconButton(onClick = viewModel::clearQuery) {
                            Icon(What2EatIcons.Clear, contentDescription = "清除")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            )

            // 分类 Tab
            LazyRow(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 4.dp)
            ) {
                items(PoolTab.entries) { tab ->
                    // 待整理 Tab 显示数量角标，提醒有分享收件待处理
                    val tabLabel = if (tab == PoolTab.NEEDS_REVIEW && uiState.reviewCount > 0) {
                        "${tab.label} ${uiState.reviewCount}"
                    } else {
                        tab.label
                    }
                    FilterChip(
                        selected = uiState.selectedTab == tab,
                        onClick = { viewModel.selectTab(tab) },
                        label = { Text(tabLabel) }
                    )
                }
            }

            // 排序行
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Text("排序：", style = MaterialTheme.typography.bodyMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PoolSort.entries) { s ->
                        FilterChip(
                            selected = uiState.sort == s,
                            onClick = { viewModel.setSort(s) },
                            label = { Text(s.label) }
                        )
                    }
                }
            }

            // v1.7.0：标签快捷筛选（共享 TagChip，复用标签色板）
            if (uiState.availableTags.isNotEmpty()) {
                LazyRow(
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(vertical = 4.dp)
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
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(
                            start = 16.dp, end = 16.dp, top = 4.dp, bottom = 88.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // v0.9.4：交错入场（首屏最多 8 项参与 stagger，长列表不拖沓）
                        itemsIndexed(uiState.items, key = { _, option -> option.id }) { index, option ->
                            // v1.3.0：待整理 Tab 长按进选择态；选择态下单击切换勾选
                            val reviewTab = uiState.selectedTab == PoolTab.NEEDS_REVIEW
                            OptionCard(
                                option = option,
                                selected = uiState.selectionMode && option.id in uiState.selectedIds,
                                onClick = {
                                    if (uiState.selectionMode) {
                                        viewModel.toggleSelection(option.id)
                                    } else {
                                        onOptionClick(option)
                                    }
                                },
                                onLongClick = if (reviewTab && !uiState.selectionMode) {
                                    { viewModel.enterSelection(option.id) }
                                } else {
                                    null
                                },
                                entranceDelayMillis = index.coerceAtMost(8) * 45
                            )
                        }
                    }
                }
            }
        }
    }

    // v0.9.2：标签管理面板（重命名/合并/删除）
    if (showTagManage) {
        TagManageSheet(onDismiss = { showTagManage = false })
    }

    // v1.3.0：批量删除二次确认（被历史引用项自动跳过并 Toast 汇总）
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
                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                    }
                }) { Text("删除") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("取消") }
            }
        )
    }
}

/**
 * v0.9.4：卡片入场弹跳（交错延迟）+ 按压缩放回弹。
 */
@Composable
private fun OptionCard(
    option: SavedOption,
    onClick: () -> Unit,
    entranceDelayMillis: Int = 0,
    selected: Boolean = false,
    onLongClick: (() -> Unit)? = null
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .entranceBounce(key = option.id, delayMillis = entranceDelayMillis)
            .bounceCombinedClickable(onClick = onClick, onLongClick = onLongClick),
        // v1.3.0：多选态选中高亮（主色描边 + 浅主色底）
        border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        colors = CardDefaults.cardColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = What2EatIcons.RestaurantMenu,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Column(modifier = Modifier.padding(start = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = option.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    // 分享收件尚未整理的项挂「待整理」徽章
                    if (option.importStatus == ImportStatus.NEEDS_REVIEW) {
                        Text(
                            text = "待整理",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(start = 8.dp)
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = option.optionType.label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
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
                .size(64.dp)
                .gentleBob(),
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = emptyMessage(tab, isSearching),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun emptyMessage(tab: PoolTab, isSearching: Boolean): String = when {
    isSearching -> "没有找到匹配的结果"
    tab == PoolTab.WANT_TO_TRY -> "还没有想去试试的店"
    tab == PoolTab.TAKEOUT -> "还没有保存常点的外卖"
    tab == PoolTab.AVOIDED -> "不错，目前还没有踩雷记录"
    tab == PoolTab.HOME_COOK -> "还没有保存在家做的菜"
    tab == PoolTab.FREQUENT -> "还没有常吃的选项"
    tab == PoolTab.VISITED -> "还没有吃过的记录"
    tab == PoolTab.NEEDS_REVIEW -> "从美团、大众点评分享进来的店\n会先收在这里，整理好就归入吃饭池"
    else -> stringResource(R.string.food_pool_empty)
}