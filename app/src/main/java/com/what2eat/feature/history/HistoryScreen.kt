package com.what2eat.feature.history

import com.what2eat.core.designsystem.icon.What2EatIcons
import com.what2eat.core.designsystem.component.TagChip

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.what2eat.R
import com.what2eat.domain.history.HistoryFilterState
import com.what2eat.domain.history.HistoryModeFilter
import com.what2eat.domain.history.HistoryStats
import com.what2eat.domain.history.HistoryTimeFilter
import com.what2eat.domain.history.MonthlyReport
import com.what2eat.domain.model.CollectionType
import com.what2eat.feature.common.MealFeedbackSheet
import com.what2eat.feature.common.PlatformSearchSheet

/**
 * 历史页面。
 *
 * Stage 2.2 封版：最小历史展示（最终分类、完成时间、decisionMode、参与人物）。
 * Stage 3.2：新增"再次搜索"按钮，复用决策完成页同一套平台承接 BottomSheet。
 * v0.8.1：顶部统计卡（总次数/本月/平均换一个/最常吃 Top5）+ 按日分组时间线；
 *         移除卡片上的 sessionId 调试信息。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val feedbackTarget by viewModel.feedbackTarget.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    // v1.3.0：月度报告 Sheet
    var showMonthlyReport by remember { mutableStateOf(false) }

    // 展示平台承接结果提示
    LaunchedEffect(uiState.searchMessage) {
        val msg = uiState.searchMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeSearchMessage()
    }

    // v1.10.0：展示吃后打卡结果提示
    LaunchedEffect(feedbackMessage) {
        val msg = feedbackMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeFeedbackMessage()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when {
                uiState.isLoading -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = "加载历史记录…",
                            modifier = Modifier.padding(top = 16.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                uiState.isEmpty -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = stringResource(R.string.history_title),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Icon(
                            imageVector = What2EatIcons.History,
                            contentDescription = null,
                            modifier = Modifier
                                .size(64.dp)
                                .padding(top = 24.dp),
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                        )
                        Text(
                            text = stringResource(R.string.history_empty),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 16.dp)
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 20.dp, end = 20.dp, top = 16.dp, bottom = 96.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item(key = "title") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.history_title),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                if (uiState.monthlyReport != null) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable { showMonthlyReport = true }
                                    ) {
                                        Text(
                                            text = "月度报告 ›",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // ── v1.3.0：三维筛选（时间/人物/模式；统计卡与月报保持全量口径） ──
                        item(key = "filters") {
                            HistoryFilterRow(
                                filter = uiState.filter,
                                personNames = uiState.personNames,
                                collectionFilters = uiState.collectionFilters,
                                tagFilters = uiState.tagFilters,
                                tagColors = uiState.tagColors,
                                onTime = viewModel::setTimeFilter,
                                onPerson = viewModel::setPersonFilter,
                                onMode = viewModel::setModeFilter,
                                onCollection = viewModel::setCollectionFilter,
                                onTag = viewModel::setTagFilter
                            )
                        }

                        // ── v0.8.1：V5 统计卡 ──
                        uiState.stats?.let { stats ->
                            item(key = "stats") {
                                StatsCard(stats = stats)
                            }
                        }

                        // ── v0.8.1：按日分组时间线 ──
                        uiState.groups.forEach { group ->
                            item(key = "header_${group.label}") {
                                Text(
                                    text = group.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                            }
                            items(group.items, key = { it.sessionId }) { item ->
                                HistoryCard(
                                    item = item,
                                    onSearchAgain = { viewModel.showSearchPanel(item.categoryName, item.areaText) },
                                    onCheckIn = if (item.optionId != null) {
                                        { viewModel.openFeedback(item) }
                                    } else null
                                )
                            }
                        }

                        // v1.3.0：筛选后无记录提示
                        if (uiState.groups.isEmpty()) {
                            item(key = "filtered_empty") {
                                Text(
                                    text = "没有符合当前筛选的记录",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Stage 3.2：再次搜索平台承接面板（复用统一组件）
    if (uiState.showSearchPanel) {
        PlatformSearchSheet(
            query = uiState.searchQuery,
            onDismiss = viewModel::hideSearchPanel,
            onPlatformSearch = viewModel::onPlatformSearch,
            onCopySearch = viewModel::onCopySearch
        )
    }

    // v1.3.0：月度吃饭报告
    if (showMonthlyReport) {
        uiState.monthlyReport?.let { report ->
            MonthlyReportSheet(report = report, onDismiss = { showMonthlyReport = false })
        }
    }

    // v1.10.0：吃后打卡 & 列表流转面板
    feedbackTarget?.let { target ->
        MealFeedbackSheet(
            target = target,
            onDismiss = viewModel::hideFeedback,
            onSubmit = viewModel::submitFeedback
        )
    }
}

/**
 * v1.3.0：历史三维筛选行（时间/模式/人物；全部默认时等价于不过滤）。
 * v1.4.0：新增所属列表/标签两行（无对应历史数据时不渲染）。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HistoryFilterRow(
    filter: HistoryFilterState,
    personNames: List<String>,
    collectionFilters: List<CollectionType>,
    tagFilters: List<String>,
    tagColors: Map<String, Int>,
    onTime: (HistoryTimeFilter) -> Unit,
    onPerson: (String?) -> Unit,
    onMode: (HistoryModeFilter) -> Unit,
    onCollection: (CollectionType?) -> Unit,
    onTag: (String?) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HistoryTimeFilter.entries.forEach { t ->
                FilterChip(
                    selected = filter.time == t,
                    onClick = { onTime(t) },
                    label = { Text(t.label) }
                )
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HistoryModeFilter.entries.forEach { m ->
                FilterChip(
                    selected = filter.mode == m,
                    onClick = { onMode(m) },
                    label = { Text(m.label) }
                )
            }
        }
        if (personNames.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = filter.personName == null,
                    onClick = { onPerson(null) },
                    label = { Text("全部人物") }
                )
                personNames.forEach { name ->
                    FilterChip(
                        selected = filter.personName == name,
                        onClick = { onPerson(name) },
                        label = { Text(name) }
                    )
                }
            }
        }
        // v1.4.0：所属列表维度（分类决策无列表，选中后自然只看池决策）
        if (collectionFilters.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = filter.collectionType == null,
                    onClick = { onCollection(null) },
                    label = { Text("全部列表") }
                )
                collectionFilters.forEach { c ->
                    FilterChip(
                        selected = filter.collectionType == c,
                        onClick = { onCollection(c) },
                        label = { Text(c.label) }
                    )
                }
            }
        }
        // v1.4.0：标签维度（同上）；v1.6.0：TagChip 着色
        if (tagFilters.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = filter.tagName == null,
                    onClick = { onTag(null) },
                    label = { Text("全部标签") }
                )
                tagFilters.forEach { name ->
                    TagChip(
                        name = name,
                        colorArgb = tagColors[name],
                        selected = filter.tagName == name,
                        onClick = { onTag(name) }
                    )
                }
            }
        }
    }
}

/**
 * v1.3.0：月度吃饭报告 Sheet（仿标签管理面板的 ModalBottomSheet 模式）。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MonthlyReportSheet(report: MonthlyReport, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            Text(
                text = "${report.monthLabel} 吃饭报告",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))
            if (report.totalDecisions == 0) {
                Text(
                    text = "本月还没有决定记录",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = "本月共决定 ${report.totalDecisions} 次" +
                        (report.prevMonthTotal?.let { "（上月 $it 次）" } ?: "")
                )
                Text(text = "换一个率 ${(report.swapRate * 100).toInt()}%")
                if (report.topItems.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = "最常吃：", fontWeight = FontWeight.SemiBold)
                    report.topItems.forEachIndexed { index, (name, count) ->
                        Text(
                            text = "${index + 1}. $name ×$count",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

/**
 * v0.8.1 统计卡：总决定 / 本月决定 / 平均换一个 + 最常吃 Top 5。
 */
@Composable
private fun StatsCard(stats: HistoryStats) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = What2EatIcons.Schedule,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "吃饭小统计",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            // 三个统计数字
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StatBlock(
                    value = stats.totalDecisions.toString(),
                    label = "总决定",
                    modifier = Modifier.weight(1f)
                )
                StatBlock(
                    value = stats.thisMonthDecisions.toString(),
                    label = "本月",
                    modifier = Modifier.weight(1f)
                )
                StatBlock(
                    value = formatReroll(stats.averageRerollCount),
                    label = "平均换一个",
                    modifier = Modifier.weight(1f)
                )
            }

            // 最常吃 Top 5
            if (stats.topFoods.isNotEmpty()) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.15f)
                )
                Text(
                    text = "最常吃",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                stats.topFoods.forEachIndexed { index, entry ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = What2EatIcons.Restaurant,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${index + 1}. ${entry.name}",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "×${entry.count}次",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

/** 单个统计数字块 */
@Composable
private fun StatBlock(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

/** 平均换一个格式化：整数省略小数，非整数保留 1 位 */
private fun formatReroll(value: Double): String {
    return if (value == value.toLong().toDouble()) {
        "${value.toLong()}次"
    } else {
        "${value}次"
    }
}

@Composable
private fun HistoryCard(
    item: HistoryItem,
    onSearchAgain: () -> Unit,
    onCheckIn: (() -> Unit)? = null
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = What2EatIcons.Restaurant,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = item.categoryName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f, fill = false)
                )
                item.collections.firstOrNull()?.let { firstColl ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = firstColl.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "完成时间：${item.completedAtText}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "模式：${item.decisionModeText}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "参与人物：${item.participants.joinToString("、")}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            // Stage 3.2：再次搜索 + v1.10.0：吃后打卡
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.End
            ) {
                if (onCheckIn != null) {
                    TextButton(onClick = onCheckIn) {
                        Icon(
                            imageVector = What2EatIcons.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Text("吃后打卡", modifier = Modifier.padding(start = 4.dp))
                    }
                }
                TextButton(onClick = onSearchAgain) {
                    Icon(
                        imageVector = What2EatIcons.Search,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Text("再次搜索", modifier = Modifier.padding(start = 4.dp))
                }
            }
        }
    }
}
