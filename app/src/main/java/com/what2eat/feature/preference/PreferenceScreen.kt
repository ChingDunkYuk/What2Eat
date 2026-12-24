package com.what2eat.feature.preference

import com.what2eat.core.designsystem.icon.What2EatBackIcon
import com.what2eat.core.designsystem.icon.What2EatIcons

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.what2eat.R

/**
 * 偏好设置页面（V5 暖奶油极简风 + 140+ 菜色一级分类折叠/展开）。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreferenceScreen(
    onBack: () -> Unit,
    viewModel: PreferenceViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val personName = uiState.person?.name ?: "用户"

    // 折叠状态：记录已收起的一级分类 ID（默认仅前 2 个大类展开，避免 140+ 菜色一次铺开过长）
    var collapsedIds by remember { mutableStateOf<Set<String>?>(null) }
    val allRootIds = remember(uiState.categoryGroups) {
        uiState.categoryGroups.map { it.rootCategory.id }.toSet()
    }
    val effectiveCollapsed: Set<String> = when {
        uiState.searchQuery.isNotBlank() || uiState.filter != PreferenceFilter.ALL -> emptySet()
        collapsedIds != null -> collapsedIds!!
        else -> uiState.categoryGroups.drop(2).map { it.rootCategory.id }.toSet()
    }
    val allExpanded = effectiveCollapsed.isEmpty()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // ── V5 极简顶栏（统一返回箭头 + 一键展开/收起）──
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onBack)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            What2EatBackIcon(contentDescription = "返回")
                        }
                    }
                    Text(
                        text = "${personName}的饮食偏好",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                if (uiState.categoryGroups.isNotEmpty() && uiState.searchQuery.isBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                collapsedIds = if (allExpanded) allRootIds else emptySet()
                            }
                    ) {
                        Text(
                            text = if (allExpanded) "全部收起" else "全部展开",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // ── 搜索栏 ──
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = viewModel::onSearchQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                shape = RoundedCornerShape(16.dp),
                placeholder = { Text(stringResource(R.string.preference_search_hint)) },
                leadingIcon = { Icon(What2EatIcons.Search, contentDescription = null) },
                trailingIcon = {
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.onSearchQueryChange("") }) {
                            Icon(What2EatIcons.Close, contentDescription = "清除")
                        }
                    }
                },
                singleLine = true
            )

            // ── 筛选 Chips ──
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = uiState.filter == PreferenceFilter.ALL,
                    onClick = { viewModel.setFilter(PreferenceFilter.ALL) },
                    label = { Text(stringResource(R.string.preference_filter_all)) }
                )
                FilterChip(
                    selected = uiState.filter == PreferenceFilter.SET_ONLY,
                    onClick = { viewModel.setFilter(PreferenceFilter.SET_ONLY) },
                    label = { Text(stringResource(R.string.preference_filter_set)) }
                )
                FilterChip(
                    selected = uiState.filter == PreferenceFilter.EXCLUDED_ONLY,
                    onClick = { viewModel.setFilter(PreferenceFilter.EXCLUDED_ONLY) },
                    label = { Text(stringResource(R.string.preference_filter_excluded)) }
                )
            }

            // ── 分类列表 ──
            if (uiState.isLoading) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(stringResource(R.string.preference_loading))
                }
            } else if (uiState.categoryGroups.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = stringResource(R.string.preference_no_results),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(uiState.categoryGroups, key = { it.rootCategory.id }) { group ->
                        val rootId = group.rootCategory.id
                        val isExpanded = rootId !in effectiveCollapsed
                        PreferenceGroupCard(
                            group = group,
                            expanded = isExpanded,
                            onToggleExpand = {
                                val current = effectiveCollapsed
                                collapsedIds = if (isExpanded) current + rootId else current - rootId
                            },
                            viewModel = viewModel
                        )
                    }
                }
            }
        }
    }
}

/**
 * 一级分类分组卡片（V5 纯白悬浮卡 + 可折叠/展开）。
 */
@Composable
private fun PreferenceGroupCard(
    group: CategoryPreferenceGroup,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    viewModel: PreferenceViewModel
) {
    val configuredCount = group.items.count { it.preferenceLevel != 0 || it.isHardExcluded }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = group.rootCategory.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${group.items.size} 款",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (configuredCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "已设 $configuredCount",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Text(
                    text = if (expanded) "收起 ▲" else "展开 ▼",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                    group.items.forEach { item ->
                        PreferenceItemRow(item, viewModel)
                    }
                }
            }
        }
    }
}

/**
 * 单个分类偏好行。
 * 包含分类名称、五档偏好选择和硬排除开关。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PreferenceItemRow(
    item: CategoryPreferenceItem,
    viewModel: PreferenceViewModel
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = item.category.name,
                style = MaterialTheme.typography.bodyLarge,
                color = if (item.isHardExcluded) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                fontWeight = if (item.isHardExcluded) FontWeight.Bold else FontWeight.Normal
            )

            // 硬排除开关
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = What2EatIcons.Block,
                    contentDescription = null,
                    tint = if (item.isHardExcluded) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.outline
                    },
                    modifier = Modifier.padding(end = 2.dp)
                )
                Text(
                    text = stringResource(R.string.preference_hard_exclude),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (item.isHardExcluded) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                Switch(
                    checked = item.isHardExcluded,
                    onCheckedChange = { excluded ->
                        viewModel.setHardExcluded(item.category.id, excluded)
                    }
                )
            }
        }

        // 硬排除时禁用偏好选择（心情脸小表情：大哭 → 眯眼大笑）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
        ) {
            MoodFaceSelector(
                selectedLevel = item.preferenceLevel,
                enabled = !item.isHardExcluded,
                onLevelChange = { level ->
                    viewModel.setPreferenceLevel(item.category.id, level)
                }
            )
        }

        // 硬排除时显示提示
        if (item.isHardExcluded) {
            Text(
                text = stringResource(R.string.preference_hard_excluded_hint),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}
