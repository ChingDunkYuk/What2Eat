package com.what2eat.feature.pooldecision

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.what2eat.R
import com.what2eat.core.designsystem.animation.bouncyPress
import com.what2eat.core.designsystem.animation.entranceBounce
import com.what2eat.core.designsystem.animation.gentleBob
import com.what2eat.core.designsystem.component.TagChip
import com.what2eat.core.designsystem.icon.What2EatBackIcon
import com.what2eat.core.designsystem.icon.What2EatIcons
import com.what2eat.domain.engine.MatchLevel
import com.what2eat.domain.engine.PoolReasonType
import com.what2eat.domain.model.MealMode
import com.what2eat.feature.common.PlatformSearchSheet

/**
 * 「吃饭池抽签」页面（V5 视觉升级：原版饭团仔粤语点评 + 3D 层叠白卡 + 统一暖柿橘胶囊体系）。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PoolDecisionScreen(
    onExit: () -> Unit,
    onGoToPool: () -> Unit,
    onSwitchToFanDraw: () -> Unit = {},
    viewModel: PoolDecisionViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.searchMessage) {
        uiState.searchMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeSearchMessage()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // ── 极简顶栏 ──
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onExit)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        What2EatBackIcon(contentDescription = "返回")
                    }
                }
                Text(
                    text = "吃饭池抽签",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onSwitchToFanDraw)
                    ) {
                        Text(
                            text = "灵签翻牌 ›",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .clickable(onClick = viewModel::resetLists)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = What2EatIcons.Refresh,
                                contentDescription = "重置筛选",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            when {
                uiState.isLoading -> LoadingContent()

                uiState.poolIsEmpty -> EmptyPoolContent(onGoToPool = onGoToPool)

                else -> {
                    FilterSection(uiState = uiState, viewModel = viewModel)

                    when {
                        uiState.isExhausted -> ExhaustedContent(
                            onReset = viewModel::resetRejected
                        )

                        uiState.recommendation == null -> NoMatchContent(
                            onAdjust = viewModel::resetLists
                        )

                        else -> RecommendationContent(
                            uiState = uiState,
                            viewModel = viewModel,
                            onExit = onExit
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (uiState.showSearchPanel) {
        PlatformSearchSheet(
            query = uiState.searchQuery,
            onDismiss = viewModel::hideSearchPanel,
            onPlatformSearch = viewModel::onPlatformSearch,
            onCopySearch = viewModel::onCopySearch
        )
    }
}

// ── 统一暖柿橘筛选条 ──

@Composable
private fun FilterSection(
    uiState: PoolDecisionUiState,
    viewModel: PoolDecisionViewModel
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            items(PoolListFilter.entries) { filter ->
                WarmFilterPill(
                    label = filter.label,
                    selected = filter in uiState.selectedLists,
                    onClick = { viewModel.toggleList(filter) }
                )
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            items(mealModeOptions) { mode ->
                WarmFilterPill(
                    label = mode.label,
                    selected = uiState.mealMode == mode,
                    onClick = { viewModel.setMealMode(mode) }
                )
            }
            item {
                WarmFilterPill(
                    label = "30分钟内快吃",
                    selected = uiState.quickOnly,
                    onClick = viewModel::toggleQuickOnly
                )
            }
        }

        if (uiState.availableTags.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(uiState.availableTags, key = { it.name }) { tag ->
                    TagChip(
                        name = tag.name,
                        colorArgb = tag.colorArgb,
                        selected = tag.name in uiState.selectedTags,
                        onClick = { viewModel.toggleTag(tag.name) }
                    )
                }
            }
        }
    }
}

@Composable
private fun WarmFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
        )
    }
}

private val mealModeOptions = listOf(
    MealMode.ANY,
    MealMode.DINE_OUT,
    MealMode.TAKEOUT,
    MealMode.PACK,
    MealMode.COOK_HOME
)

// ── 结果区：饭团仔粤语点评 + 3D 层叠卡片 + 操作栏 ──

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecommendationContent(
    uiState: PoolDecisionUiState,
    viewModel: PoolDecisionViewModel,
    onExit: () -> Unit
) {
    val recommendation = uiState.recommendation ?: return
    val option = uiState.currentOption ?: return

    // 饭团仔即时粤语旁白条
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.mascot_onigiri),
                contentDescription = "饭团仔",
                modifier = Modifier.size(28.dp)
            )
            Text(
                text = cantoneseCommentaryFor(recommendation.reasons),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }

    // 3D 层叠抽签卡堆叠效果
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp)
    ) {
        // 底层背卡 2
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.50f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .height(210.dp)
        ) {}

        // 中层背卡 1
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.80f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp)
                .height(210.dp)
        ) {}

        // 顶层主推荐卡
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp)
                .entranceBounce(key = option.id)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 顶部：情侣契合度胶囊 + 上次选中时间
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = matchLevelLabel(recommendation.matchLevel),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = lastChosenText(option.lastChosenAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // 店名 + 商圈与预计用时
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = option.name,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    val subMeta = buildList {
                        option.areaText?.takeIf { it.isNotBlank() }?.let { add(it) }
                        option.estimatedMinutes?.let { add("预计 $it 分钟") }
                    }.joinToString(" · ")
                    if (subMeta.isNotEmpty()) {
                        Text(
                            text = subMeta,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // 三列内嵌指标条（类型 | 所属清单 | 参考人均）
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                            .padding(vertical = 10.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MetricCell(
                            label = "类型",
                            value = option.optionType.label,
                            modifier = Modifier.weight(1f)
                        )
                        VerticalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.fillMaxHeight().padding(vertical = 4.dp)
                        )
                        MetricCell(
                            label = "所属清单",
                            value = uiState.currentCollections.firstOrNull()?.label ?: "未分类",
                            modifier = Modifier.weight(1f)
                        )
                        VerticalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.fillMaxHeight().padding(vertical = 4.dp)
                        )
                        MetricCell(
                            label = "参考人均",
                            value = option.priceLevel?.let { "¥$it" } ?: "未填",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // 推荐理由柔和胶囊
                if (recommendation.reasons.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        recommendation.reasons.take(4).forEach { reason ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = reasonText(reason),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }

                // 竖线引言备注
                if (!option.notes.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(2.5.dp)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.7f))
                        )
                        Text(
                            text = "“${option.notes}”",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (uiState.isConfirmed) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "✨ 已记入历史，今晚就开开心心去食呢间啦！",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }

    // 底部操作按钮
    if (!uiState.isConfirmed) {
        val rerollInteraction = remember { MutableInteractionSource() }
        val confirmInteraction = remember { MutableInteractionSource() }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .bouncyPress(rerollInteraction)
                    .clip(RoundedCornerShape(50))
                    .clickable(
                        interactionSource = rerollInteraction,
                        indication = null,
                        onClick = viewModel::reroll
                    )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "↻ 换一间",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Button(
                onClick = viewModel::confirmPick,
                interactionSource = confirmInteraction,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .weight(1.45f)
                    .height(50.dp)
                    .bouncyPress(confirmInteraction)
            ) {
                Text(
                    text = "就食呢间 →",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = viewModel::showSearchPanel)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = What2EatIcons.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "去美团 / 点评搵呢间铺",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }
            Button(
                onClick = onExit,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("搞掂返回", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun MetricCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// ── 空态 / 耗尽态 ──

@Composable
private fun LoadingContent() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 64.dp),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun EmptyPoolContent(onGoToPool: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Image(
            painter = painterResource(R.drawable.mascot_onigiri),
            contentDescription = null,
            modifier = Modifier
                .size(80.dp)
                .gentleBob()
        )
        Text(
            text = "吃饭池仲系空嘅",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Text(
            text = "先将想食嘅铺头收埋入嚟，再交俾饭团仔同你哋抽签啦～",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        val goPoolInteraction = remember { MutableInteractionSource() }
        Button(
            onClick = onGoToPool,
            shape = RoundedCornerShape(50),
            interactionSource = goPoolInteraction,
            modifier = Modifier.bouncyPress(goPoolInteraction)
        ) {
            Text("去吃饭池加铺头")
        }
    }
}

@Composable
private fun ExhaustedContent(onReset: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Image(
            painter = painterResource(R.drawable.mascot_onigiri),
            contentDescription = null,
            modifier = Modifier
                .size(72.dp)
                .gentleBob()
        )
        Text(
            text = "全部抽匀晒啦",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "要唔要洗牌重新睇多次？",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Button(
            onClick = onReset,
            shape = RoundedCornerShape(50)
        ) {
            Text("重新洗牌")
        }
    }
}

@Composable
private fun NoMatchContent(onAdjust: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = What2EatIcons.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
            modifier = Modifier
                .size(56.dp)
                .gentleBob()
        )
        Text(
            text = "呢个条件搵唔到铺头喎",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "试吓放宽啲清单或者标签条件啦",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Button(
            onClick = onAdjust,
            shape = RoundedCornerShape(50)
        ) {
            Text("恢复默认条件")
        }
    }
}

// ── 文案辅助 ──

private fun cantoneseCommentaryFor(reasons: List<PoolReasonType>): String = when {
    PoolReasonType.POOL_LIKED in reasons -> "「呢间你哋都畀咗高分，一齐去食准冇错！」"
    PoolReasonType.POOL_WANT_TO_TRY in reasons -> "「收埋喺待尝试咁耐，今晚一于去试吓新嘢啦！」"
    PoolReasonType.POOL_QUICK_MEAL in reasons -> "「快靓正！半个钟内搞掂唔使饿亲肚仔～」"
    PoolReasonType.POOL_NEVER_CHOSEN in reasons -> "「呢间之前未抽中过喎，不如俾个机会佢？」"
    else -> "「抽中呢间正嘢，睇吓啱唔啱今晚心水？」"
}

private fun matchLevelLabel(level: MatchLevel): String = when (level) {
    MatchLevel.HIGH -> "情侣契合度 · 很高"
    MatchLevel.MEDIUM -> "情侣契合度 · 较高"
    MatchLevel.LOW -> "情侣契合度 · 一般"
}

private fun reasonText(reason: PoolReasonType): String = when (reason) {
    PoolReasonType.POOL_LIKED -> "两人都钟意"
    PoolReasonType.POOL_NEVER_CHOSEN -> "未去帮衬过"
    PoolReasonType.POOL_RECENTLY_CHOSEN -> "最近先食过"
    PoolReasonType.POOL_WANT_TO_TRY -> "在待尝试清单里"
    PoolReasonType.POOL_MATCH_TAG -> "符合所选标签"
    PoolReasonType.POOL_QUICK_MEAL -> "省时快吃"
    PoolReasonType.POOL_MATCH_BUDGET -> "符合预算"
}

private fun lastChosenText(lastChosenAt: Long?): String {
    if (lastChosenAt == null) return "从未选中过"
    val days = (System.currentTimeMillis() - lastChosenAt) / (24L * 60 * 60 * 1000)
    return when {
        days <= 0L -> "今日先选中过"
        days == 1L -> "寻日选中过"
        days < 30L -> "${days}日前选中过"
        else -> "好耐之前选中过"
    }
}
