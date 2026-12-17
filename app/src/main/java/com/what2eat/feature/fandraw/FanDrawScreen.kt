package com.what2eat.feature.fandraw

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.what2eat.R
import com.what2eat.core.designsystem.animation.bounceClickable
import com.what2eat.core.designsystem.animation.gentleBob
import com.what2eat.core.designsystem.icon.What2EatBackIcon
import com.what2eat.core.designsystem.icon.What2EatIcons
import com.what2eat.domain.fandraw.FanCatalogDish
import com.what2eat.domain.fandraw.FanCuisineGroup
import com.what2eat.domain.fandraw.FanDrawCatalog
import com.what2eat.domain.search.SearchPlatform
import com.what2eat.feature.common.PlatformSearchSheet
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * 「扇形灵签牌阵」精雕特效版页面。
 *
 * 完整还原定稿动效链：
 * 1. 洗牌发牌扇面逐张弹簧展开（-27° ~ +27°）
 * 2. 双线内框 + 烫金流光扫光卡背（壹 ~ 柒 编号 + 原版饭团仔徽章）
 * 3. 抽牌升空 + 3D Y 轴翻转揭晓 + 签面暖香槟流光扫过
 * 4. 暖金/柿橘四角星芒粒子绽放 + 舞台呼吸柔光光晕
 * 5. 朱砂「上上食签」印章延时下砸盖印特效 + 震动反馈
 * 6. 偷睇余牌气泡小彩蛋 + 接签后记入历史与一键平台搜店闭环
 */
@Composable
fun FanDrawScreen(
    onExit: () -> Unit,
    onGoToFoodPool: () -> Unit,
    viewModel: FanDrawViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val haptic = LocalHapticFeedback.current

    // 反馈提示词
    LaunchedEffect(uiState.feedbackMessage) {
        uiState.feedbackMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeFeedbackMessage()
        }
    }

    // 偷睇余牌气泡自动消失计时
    LaunchedEffect(uiState.peekTriggerId) {
        if (uiState.peekTriggerId > 0) {
            delay(2400L)
            viewModel.dismissPeek()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            AnimatedContent(
                targetState = uiState.isConfirmed,
                transitionSpec = {
                    (fadeIn(tween(280)) + scaleIn(initialScale = 0.96f, animationSpec = tween(280)))
                        .togetherWith(fadeOut(tween(200)))
                },
                label = "fan_draw_stage_switch"
            ) { confirmed ->
                if (confirmed) {
                    ConfirmedSlipHandoffContent(
                        uiState = uiState,
                        onBack = onExit,
                        onLaunchPlatform = { platform ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.onLaunchPlatform(platform)
                        },
                        onCopyDish = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.onCopyDishQuery()
                        },
                        onOpenMoreSearch = { viewModel.openMoreSearchSheet() },
                        onDrawAgain = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.reshuffleDeck()
                        },
                        onFinish = onExit
                    )
                } else {
                    InteractiveFanDrawStage(
                        uiState = uiState,
                        onBack = onExit,
                        onSwitchSource = { source ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.setSource(source)
                        },
                        onSelectCuisine = { group ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.setCuisineGroup(group)
                        },
                        onOpenAddDish = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.openAddDishDialog()
                        },
                        onReshuffle = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.reshuffleDeck()
                        },
                        onTapCard = { idx ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.onTapCard(idx)
                        },
                        onConfirm = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.confirmSlip()
                        },
                        onGoToFoodPool = onGoToFoodPool
                    )
                }
            }

            // 全屏暖金 & 柿橘四角星芒粒子特效层（不拦截触控）
            StarburstVfxOverlay(
                burstId = uiState.particleBurstId,
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(50f)
            )
        }
    }

    if (uiState.showMoreSearchSheet) {
        PlatformSearchSheet(
            query = uiState.searchQuery,
            onDismiss = { viewModel.hideMoreSearchSheet() },
            onPlatformSearch = { viewModel.onLaunchPlatform(it) },
            onCopySearch = { viewModel.onCopyDishQuery() }
        )
    }

    if (uiState.showAddDishDialog) {
        AddCustomDishDialog(
            initialGroup = if (uiState.selectedCuisine == FanCuisineGroup.ALL) {
                FanCuisineGroup.CANTON
            } else {
                uiState.selectedCuisine
            },
            errorMessage = uiState.addDishError,
            customDishes = uiState.customDishes,
            onNameChanged = { viewModel.clearAddDishError() },
            onConfirmAdd = { name, group -> viewModel.addCustomDish(name, group) },
            onRemoveCustom = { id -> viewModel.removeCustomDish(id) },
            onDismiss = { viewModel.dismissAddDishDialog() }
        )
    }
}

// ─────────────────────────────────────────────────────────────
// Stage 01：抽签互动主舞台
// ─────────────────────────────────────────────────────────────

@Composable
private fun InteractiveFanDrawStage(
    uiState: FanDrawUiState,
    onBack: () -> Unit,
    onSwitchSource: (FanDrawSource) -> Unit,
    onSelectCuisine: (FanCuisineGroup) -> Unit,
    onOpenAddDish: () -> Unit,
    onReshuffle: () -> Unit,
    onTapCard: (Int) -> Unit,
    onConfirm: () -> Unit,
    onGoToFoodPool: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // ── 顶栏：返回 + 池源双切胶囊 + 洗牌 ──
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircleIconCardButton(onClick = onBack) {
                    What2EatBackIcon(
                        contentDescription = "返回",
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                // 来源切换器：72 款菜色 | 我的吃饭池
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.width(204.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        SourceSegmentItem(
                            text = "${uiState.totalCatalogCount} 款菜色",
                            selected = uiState.source == FanDrawSource.ALL_DISHES,
                            onClick = { onSwitchSource(FanDrawSource.ALL_DISHES) },
                            modifier = Modifier.weight(1f)
                        )
                        SourceSegmentItem(
                            text = "我的吃饭池",
                            selected = uiState.source == FanDrawSource.FOOD_POOL,
                            onClick = { onSwitchSource(FanDrawSource.FOOD_POOL) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                CircleIconCardButton(onClick = onReshuffle) {
                    Icon(
                        imageVector = What2EatIcons.Refresh,
                        contentDescription = "重新洗牌",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // ── 8 大菜系快捷筛选条 + 固定「+ 加菜」入口（全菜系模式下显示）──
            AnimatedVisibility(visible = uiState.source == FanDrawSource.ALL_DISHES) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        contentPadding = PaddingValues(vertical = 2.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(FanCuisineGroup.entries, key = { it.name }) { group ->
                            val active = uiState.selectedCuisine == group
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (active) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLowest
                                },
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (active) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.38f)
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    }
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onSelectCuisine(group) }
                            ) {
                                Text(
                                    text = group.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    // 固定在右侧的「+ 加菜」快捷入口，无需横滑即可发现
                    val accent = MaterialTheme.colorScheme.primary
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onOpenAddDish)
                    ) {
                        Text(
                            text = "+ 加菜",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // ── 饭团仔粤语实时旁白栏 ──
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
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = uiState.mascotCommentary,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // ── 中央揭晓舞台（待抽祭坛 / 3D 翻转上上食签）──
            CenterRevealStage(
                uiState = uiState,
                onSwitchToAllDishes = { onSwitchSource(FanDrawSource.ALL_DISHES) },
                onGoToFoodPool = onGoToFoodPool
            )

            // ── 底部 7 支扇形灵签牌阵 ──
            if (uiState.deck.isNotEmpty()) {
                FannedSlipDeckArea(
                    uiState = uiState,
                    onTapCard = onTapCard
                )
            }
        }

        // ── 底部双按钮：洗牌重抽 + 接签开餐 ──
        if (uiState.deck.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .weight(2f)
                        .height(48.dp)
                        .bounceClickable(onReshuffle)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "↻ 洗牌重抽",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                PersimmonGradientButton(
                    text = if (uiState.selectedIndex == null) "随缘抽签 →" else "接签开餐 →",
                    onClick = onConfirm,
                    modifier = Modifier
                        .weight(3f)
                        .height(48.dp)
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────
// 中央揭晓舞台（呼吸柔光 + 待抽祭坛 + 3D 翻转上上食签 + 朱砂印章下砸）
// ─────────────────────────────────────────────────────────────

@Composable
private fun CenterRevealStage(
    uiState: FanDrawUiState,
    onSwitchToAllDishes: () -> Unit,
    onGoToFoodPool: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.35f
    val primaryColor = MaterialTheme.colorScheme.primary
    val selectedSlip = uiState.selectedSlip

    // 舞台中央呼吸柔光光晕
    val infiniteTransition = rememberInfiniteTransition(label = "stage_aura")
    val auraScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aura_scale"
    )
    val auraAlpha by infiniteTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aura_alpha"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(294.dp),
        contentAlignment = Alignment.Center
    ) {
        if (selectedSlip != null) {
            // 暖柿橘呼吸聚光灯
            Box(
                modifier = Modifier
                    .size(260.dp)
                    .graphicsLayer {
                        scaleX = auraScale
                        scaleY = auraScale
                        alpha = auraAlpha
                    }
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    primaryColor.copy(alpha = if (isDark) 0.28f else 0.22f),
                                    Color(0xFFFFBE8C).copy(alpha = 0.08f),
                                    Color.Transparent
                                )
                            )
                        )
                    }
            )

            RevealedFortuneSlipCard(
                slip = selectedSlip,
                subtitle = uiState.coupleSignSubtitle,
                revealKey = "${uiState.dealId}_${uiState.selectedIndex}",
                isDark = isDark
            )
        } else if (uiState.deck.isEmpty() && uiState.source == FanDrawSource.FOOD_POOL) {
            // 吃饭池为空时的温和引导台
            EmptyPoolStageCard(
                totalCatalogCount = uiState.totalCatalogCount,
                onSwitchToAllDishes = onSwitchToAllDishes,
                onGoToFoodPool = onGoToFoodPool
            )
        } else {
            // 抽签前虚线待抽祭坛
            val dashBorderColor = if (isDark) {
                primaryColor.copy(alpha = 0.38f)
            } else {
                Color(0xFFF3C7B0)
            }
            val altarFill = if (isDark) {
                MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.45f)
            } else {
                Color.White.copy(alpha = 0.34f)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(272.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(altarFill)
                    .drawBehind {
                        drawRoundRect(
                            color = dashBorderColor,
                            cornerRadius = CornerRadius(24.dp.toPx()),
                            style = Stroke(
                                width = 1.3.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f), 0f)
                            )
                        )
                    }
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = 2.dp,
                        modifier = Modifier.size(66.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Image(
                                painter = painterResource(R.drawable.mascot_onigiri),
                                contentDescription = "饭团仔",
                                modifier = Modifier
                                    .size(48.dp)
                                    .gentleBob()
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = "轻触下方灵签揭晓",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        text = buildAnnotatedString {
                            append("已从 ")
                            withStyle(
                                SpanStyle(
                                    color = primaryColor,
                                    fontWeight = FontWeight.Bold
                                )
                            ) {
                                append("${uiState.activePoolCount}")
                            }
                            append(" 款美味中洗出 ${uiState.deck.size} 支今日有缘签")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun RevealedFortuneSlipCard(
    slip: FanSlipItem,
    subtitle: String,
    revealKey: String,
    isDark: Boolean
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val foilColor = if (isDark) Color(0xFF4A392C) else Color(0xFFE2C3A3)
    val outerBorderColor = if (isDark) primaryColor.copy(alpha = 0.42f) else Color(0xFFF3C7B0)
    val sheenColor = if (isDark) Color(0x38FF965F) else Color(0xA6FFECDA)

    // 1. 3D 升空翻转动画（0f -> 1f）
    val flipAnim = remember(revealKey) { Animatable(0f) }
    // 2. 签面斜向流光扫过（-0.6f -> 1.6f）
    val sheenAnim = remember(revealKey) { Animatable(-0.65f) }
    // 3. 朱砂「上上食签」印章延时下砸盖印（0f -> 1f）
    val stampAnim = remember(revealKey) { Animatable(0f) }

    LaunchedEffect(revealKey) {
        launch {
            flipAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 620,
                    easing = FastOutSlowInEasing
                )
            )
        }
        launch {
            delay(200L)
            sheenAnim.animateTo(
                targetValue = 1.65f,
                animationSpec = tween(durationMillis = 820, easing = FastOutSlowInEasing)
            )
        }
        launch {
            delay(310L)
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            stampAnim.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.56f,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }
    }

    val p = flipAnim.value
    val rotY = -180f * (1f - p)
    val transY = with(density) { (64.dp * (1f - p)).toPx() }
    val cardScale = 0.56f + 0.44f * p
    val cardAlpha = (p * 2.4f).coerceIn(0f, 1f)
    val showFront = rotY >= -90f

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, outerBorderColor),
        shadowElevation = 10.dp,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                cameraDistance = 14f * density.density
                rotationY = rotY
                translationY = transY
                scaleX = cardScale
                scaleY = cardScale
                alpha = cardAlpha
            }
    ) {
        if (!showFront) {
            // 翻转前半程（-180° ~ -90°）：展示真实灵签卡背质感，避免文字镜像
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(266.dp)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.surfaceContainerLowest,
                                MaterialTheme.colorScheme.primaryContainer
                            )
                        )
                    )
                    .padding(12.dp)
                    .border(1.dp, foilColor, RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.mascot_onigiri),
                    contentDescription = null,
                    modifier = Modifier.size(54.dp)
                )
            }
        } else {
            val sheenX = sheenAnim.value
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawBehind {
                        // 顶部淡淡暖橘灵气晕染
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(primaryColor.copy(alpha = 0.11f), Color.Transparent),
                                center = Offset(size.width * 0.5f, 0f),
                                radius = size.width * 0.55f
                            ),
                            radius = size.width * 0.55f,
                            center = Offset(size.width * 0.5f, 0f)
                        )
                    }
                    .drawWithContent {
                        drawContent()
                        // 斜向流光扫过签面
                        if (sheenX in -0.6f..1.6f) {
                            val centerX = size.width * sheenX
                            val bandHalf = size.width * 0.24f
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(Color.Transparent, sheenColor, Color.Transparent),
                                    start = Offset(centerX - bandHalf, 0f),
                                    end = Offset(centerX + bandHalf, size.height * 0.38f)
                                )
                            )
                        }
                    }
                    .padding(12.dp)
            ) {
                // 双线烫金内框 + 四角装饰圆点
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, foilColor, RoundedCornerShape(18.dp))
                        .padding(15.dp)
                ) {
                    // 四角精致圆点
                    val dotColor = primaryColor.copy(alpha = 0.36f)
                    CornerDot(dotColor, Modifier.align(Alignment.TopStart).offset((-7).dp, (-7).dp))
                    CornerDot(dotColor, Modifier.align(Alignment.TopEnd).offset(7.dp, (-7).dp))
                    CornerDot(dotColor, Modifier.align(Alignment.BottomStart).offset((-7).dp, 7.dp))
                    CornerDot(dotColor, Modifier.align(Alignment.BottomEnd).offset(7.dp, 7.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                        // 1. 签头编号 + 朱砂「上上食签」印章下砸
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "今日食签 · ${slip.fortune.slipNumber}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryColor,
                                    letterSpacing = 0.6.sp
                                )
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            val sp = stampAnim.value
                            val stampScale = 2.15f - 1.15f * sp
                            val stampRot = -15f + 11f * sp
                            val stampAlpha = sp.coerceIn(0f, 1f)

                            Surface(
                                shape = RoundedCornerShape(7.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(1.5.dp, primaryColor),
                                shadowElevation = 2.dp,
                                modifier = Modifier.graphicsLayer {
                                    scaleX = stampScale
                                    scaleY = stampScale
                                    rotationZ = stampRot
                                    alpha = stampAlpha
                                }
                            ) {
                                Text(
                                    text = "上上食签",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryColor,
                                    letterSpacing = 1.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // 2. 居中主菜名与所属分类胶囊
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(primaryColor)
                                    )
                                    Text(
                                        text = "${slip.categoryBadge} ${slip.extraMeta}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Text(
                                text = slip.name,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        // 3. 粤语食签「宜 / 忌 / 签解」
                        Surface(
                            shape = RoundedCornerShape(13.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = buildAnnotatedString {
                                            withStyle(
                                                SpanStyle(
                                                    color = primaryColor,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            ) {
                                                append("宜 ")
                                            }
                                            append(slip.fortune.yi)
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )

                                    Text(
                                        text = buildAnnotatedString {
                                            withStyle(
                                                SpanStyle(
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            ) {
                                                append("忌 ")
                                            }
                                            append(slip.fortune.ji)
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                )

                                Text(
                                    text = "签解：${slip.fortune.poem}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CornerDot(color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(6.dp)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
private fun EmptyPoolStageCard(
    totalCatalogCount: Int,
    onSwitchToAllDishes: () -> Unit,
    onGoToFoodPool: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.mascot_onigiri),
                contentDescription = "饭团仔",
                modifier = Modifier
                    .size(56.dp)
                    .gentleBob()
            )
            Text(
                text = "吃饭池仲未有可抽嘅铺头",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "可以先用内置 $totalCatalogCount 款菜色抽灵签，或者去吃饭池收藏几间心水餐厅再来翻牌～",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(top = 4.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onGoToFoodPool)
                ) {
                    Text(
                        text = "去加私藏店",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                    )
                }
                PersimmonGradientButton(
                    text = "抽 $totalCatalogCount 款菜色",
                    onClick = onSwitchToAllDishes,
                    modifier = Modifier.height(36.dp)
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────
// 7 支扇形灵签牌阵（逐张发牌扇面展开 + 烫金流光扫光 + 偷睇余牌气泡）
// ─────────────────────────────────────────────────────────────

@Composable
private fun FannedSlipDeckArea(
    uiState: FanDrawUiState,
    onTapCard: (Int) -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.35f
    val foilColor = if (isDark) Color(0xFF4A392C) else Color(0xFFE2C3A3)
    val cardOuterBorder = if (isDark) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.38f)
    } else {
        Color(0xFFF3C7B0)
    }
    val foilGlintColor = if (isDark) Color(0x33FFBE91) else Color(0x8CFFFFFF)

    // 卡背烫金循环流光扫光相位
    val shimmerInfinite = rememberInfiniteTransition(label = "card_foil_shimmer")
    val shimmerPhase by shimmerInfinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_phase"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(166.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        // 偷睇余牌悬浮气泡彩蛋
        androidx.compose.animation.AnimatedVisibility(
            visible = uiState.peekedDishName != null,
            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.9f, animationSpec = tween(180)),
            exit = fadeOut(tween(160)) + scaleOut(targetScale = 0.92f, animationSpec = tween(160)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(40f)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 6.dp
            ) {
                Text(
                    text = buildAnnotatedString {
                        append("偷睇：呢支系 ")
                        withStyle(
                            SpanStyle(
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        ) {
                            append("【${uiState.peekedDishName.orEmpty()}】")
                        }
                        append("（第一支作数呀）")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        // 7 张扇形灵签卡
        val count = uiState.deck.size
        uiState.deck.forEachIndexed { index, item ->
            val baseAngle = (index - (count - 1) / 2f) * 9f
            FanSlipBackCard(
                keyId = "${uiState.dealId}_$index",
                index = index,
                numeral = FanDrawCatalog.cardNumerals.getOrElse(index) { "${index + 1}" },
                baseAngle = baseAngle,
                isSelected = uiState.selectedIndex == index,
                hasAnySelection = uiState.selectedIndex != null,
                isPeeked = uiState.peekedIndex == index,
                shimmerPhase = shimmerPhase,
                foilColor = foilColor,
                outerBorderColor = cardOuterBorder,
                foilGlintColor = foilGlintColor,
                contentDesc = "第${index + 1}支灵签 ${item.name}",
                onClick = { onTapCard(index) },
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }
    }
}

@Composable
private fun FanSlipBackCard(
    keyId: String,
    index: Int,
    numeral: String,
    baseAngle: Float,
    isSelected: Boolean,
    hasAnySelection: Boolean,
    isPeeked: Boolean,
    shimmerPhase: Float,
    foilColor: Color,
    outerBorderColor: Color,
    foilGlintColor: Color,
    contentDesc: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val primaryColor = MaterialTheme.colorScheme.primary

    // 洗牌发牌逐张扇开弹簧动画（0f -> 1f）
    val dealAnim = remember(keyId) { Animatable(0f) }
    LaunchedEffect(keyId) {
        delay(35L + index * 48L)
        dealAnim.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.68f,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    // 抽牌后的升空 / 俯身退让动画
    val targetAngle = if (isSelected) baseAngle * 0.25f else baseAngle
    val targetOffsetYDp = when {
        isSelected -> -24f
        isPeeked -> -10f
        hasAnySelection -> 12f
        else -> 0f
    }
    val targetScale = when {
        isSelected -> 1.08f
        isPeeked -> 1.02f
        hasAnySelection -> 0.94f
        else -> 1f
    }
    val targetAlpha = when {
        isSelected -> 1f
        isPeeked -> 0.86f
        hasAnySelection -> 0.44f
        else -> 1f
    }

    val animAngle by animateFloatAsState(
        targetValue = targetAngle,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow),
        label = "fan_angle"
    )
    val animOffsetYDp by animateFloatAsState(
        targetValue = targetOffsetYDp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "fan_offset_y"
    )
    val animScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "fan_scale"
    )
    val animAlpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = tween(260),
        label = "fan_alpha"
    )

    val dp = dealAnim.value
    val finalRotation = animAngle * dp
    val finalTransY = with(density) { ((30f * (1f - dp)) + animOffsetYDp * dp).dp.toPx() }
    val finalScale = 0.86f + (animScale - 0.86f) * dp
    val finalAlpha = (dp * 1.4f).coerceIn(0f, 1f) * animAlpha

    val cardShape = RoundedCornerShape(16.dp)
    val activeBorder = if (isSelected) primaryColor else outerBorderColor
    val localShimmer = (shimmerPhase + (7 - index) * 0.11f) % 1f

    Box(
        modifier = modifier
            .zIndex(if (isSelected) 30f else (index + 1).toFloat())
            .size(width = 84.dp, height = 136.dp)
            .graphicsLayer {
                transformOrigin = TransformOrigin(0.5f, 1.42f)
                rotationZ = finalRotation
                translationY = finalTransY
                scaleX = finalScale
                scaleY = finalScale
                alpha = finalAlpha
            }
            .shadow(
                elevation = if (isSelected) 14.dp else 6.dp,
                shape = cardShape,
                ambientColor = primaryColor.copy(alpha = if (isSelected) 0.45f else 0.18f),
                spotColor = primaryColor.copy(alpha = if (isSelected) 0.45f else 0.22f)
            )
            .clip(cardShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.surfaceContainerLowest,
                        MaterialTheme.colorScheme.primaryContainer
                    )
                )
            )
            .border(
                width = if (isSelected) 1.6.dp else 1.dp,
                color = activeBorder,
                shape = cardShape
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .drawWithContent {
                // 中心淡橘底纹光晕
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(primaryColor.copy(alpha = 0.11f), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.45f),
                        radius = size.width * 0.65f
                    ),
                    radius = size.width * 0.65f,
                    center = Offset(size.width * 0.5f, size.height * 0.45f)
                )
                drawContent()
                // 烫金斜向扫光流光（周期前 38% 划过卡面）
                if (localShimmer < 0.38f) {
                    val t = localShimmer / 0.38f
                    val sweepCenter = -size.width * 0.5f + t * (size.width * 2.1f)
                    val band = size.width * 0.36f
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.Transparent, foilGlintColor, Color.Transparent),
                            start = Offset(sweepCenter - band, 0f),
                            end = Offset(sweepCenter + band, size.height * 0.42f)
                        )
                    )
                }
            }
            .padding(5.dp)
    ) {
        // 双线烫金内框
        Column(
            modifier = Modifier
                .fillMaxSize()
                .border(1.dp, foilColor, RoundedCornerShape(11.dp))
                .padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = numeral,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = primaryColor.copy(alpha = 0.86f)
            )

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(primaryColor.copy(alpha = 0.09f)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.mascot_onigiri),
                    contentDescription = contentDesc,
                    modifier = Modifier.size(30.dp)
                )
            }

            Box(
                modifier = Modifier
                    .width(16.dp)
                    .height(1.6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(primaryColor.copy(alpha = 0.45f))
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────
// Stage 02：点「接签开餐」后的锁定态（记入历史 + 一键平台搜店闭环）
// ─────────────────────────────────────────────────────────────

@Composable
private fun ConfirmedSlipHandoffContent(
    uiState: FanDrawUiState,
    onBack: () -> Unit,
    onLaunchPlatform: (SearchPlatform) -> Unit,
    onCopyDish: () -> Unit,
    onOpenMoreSearch: () -> Unit,
    onDrawAgain: () -> Unit,
    onFinish: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.35f
    val primaryColor = MaterialTheme.colorScheme.primary
    val foilColor = if (isDark) Color(0xFF4A392C) else Color(0xFFE2C3A3)
    val outerBorderColor = if (isDark) primaryColor.copy(alpha = 0.42f) else Color(0xFFF3C7B0)
    val slip = uiState.selectedSlip

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            // ── 顶栏 ──
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircleIconCardButton(onClick = onBack) {
                    What2EatBackIcon(
                        contentDescription = "返回",
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                Text(
                    text = "已接食签",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.size(36.dp))
            }

            // ── 已锁定食签卡 ──
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, outerBorderColor),
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .drawBehind {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(primaryColor.copy(alpha = 0.10f), Color.Transparent),
                                    center = Offset(size.width * 0.5f, 0f),
                                    radius = size.width * 0.6f
                                ),
                                radius = size.width * 0.6f,
                                center = Offset(size.width * 0.5f, 0f)
                            )
                        }
                        .padding(14.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, foilColor, RoundedCornerShape(20.dp))
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.size(66.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Image(
                                    painter = painterResource(R.drawable.mascot_onigiri),
                                    contentDescription = "饭团仔",
                                    modifier = Modifier
                                        .size(52.dp)
                                        .gentleBob()
                                )
                            }
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.35f))
                            ) {
                                Text(
                                    text = "已记入历史 · 今晚食呢味",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(2.dp))

                            Text(
                                text = slip?.name ?: uiState.searchQuery,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )

                            val fortuneNo = slip?.fortune?.slipNumber ?: "第拾捌签"
                            Text(
                                text = "$fortuneNo · 上上食签 · ${uiState.participantLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "「食签落定唔准反悔啦！快啲去下面拣个平台睇吓附近边间免排队～」",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                lineHeight = 19.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(14.dp)
                            )
                        }

                        // ── 一键去平台搵铺头（2x2 快捷网格）──
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "一键去平台搵铺头",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "更多方式 ›",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = primaryColor,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable(onClick = onOpenMoreSearch)
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PlatformQuickTile(
                                    title = "大众点评搜店",
                                    trailing = "›",
                                    accentTrailing = true,
                                    onClick = { onLaunchPlatform(SearchPlatform.DIANPING) },
                                    modifier = Modifier.weight(1f)
                                )
                                PlatformQuickTile(
                                    title = "美团搵团购",
                                    trailing = "›",
                                    accentTrailing = true,
                                    onClick = { onLaunchPlatform(SearchPlatform.MEITUAN) },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PlatformQuickTile(
                                    title = "地图睇路线",
                                    trailing = "›",
                                    accentTrailing = true,
                                    onClick = { onLaunchPlatform(SearchPlatform.MAP) },
                                    modifier = Modifier.weight(1f)
                                )
                                PlatformQuickTile(
                                    title = "复制菜名",
                                    trailing = "⎘",
                                    accentTrailing = false,
                                    onClick = onCopyDish,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PersimmonGradientButton(
                text = "搞掂，出发开餐！",
                onClick = onFinish,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            )

            Text(
                text = "再抽一签试试手气",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onDrawAgain)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun PlatformQuickTile(
    title: String,
    trailing: String,
    accentTrailing: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 1.dp,
        modifier = modifier.bounceClickable(onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 13.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (accentTrailing) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────
// 通用子组件：圆形顶栏按钮 / 胶囊切换项 / 柿橘渐变主按钮
// ─────────────────────────────────────────────────────────────

@Composable
private fun CircleIconCardButton(
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 1.dp,
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

@Composable
private fun SourceSegmentItem(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) MaterialTheme.colorScheme.surfaceContainerLowest else Color.Transparent,
        shadowElevation = if (selected) 1.dp else 0.dp,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp)
        )
    }
}

@Composable
private fun PersimmonGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .shadow(
                elevation = 8.dp,
                shape = shape,
                ambientColor = Color(0xFFE8632B).copy(alpha = 0.45f),
                spotColor = Color(0xFFE8632B).copy(alpha = 0.48f)
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFFF06D35), Color(0xFFE25A22))
                )
            )
            .bounceClickable(onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = Color.White
        )
    }
}

// ─────────────────────────────────────────────────────────────
// 全屏暖金 & 柿橘四角星芒粒子引擎（Canvas 60/120fps，空闲零开销）
// ─────────────────────────────────────────────────────────────

private class StarParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val radius: Float,
    var rotationDeg: Float,
    val vRotationDeg: Float,
    var alpha: Float,
    val decay: Float,
    val color: Color
)

private val starburstPalette = listOf(
    Color(0xFFE8632B),
    Color(0xFFF59E56),
    Color(0xFFF4C587),
    Color(0xFFFFE3C2),
    Color(0xFFD94E1F)
)

@Composable
private fun StarburstVfxOverlay(
    burstId: Int,
    modifier: Modifier = Modifier
) {
    val particles = remember { mutableListOf<StarParticle>() }
    var frameTick by remember { mutableIntStateOf(0) }
    val starPath = remember { Path() }

    LaunchedEffect(burstId) {
        if (burstId <= 0) return@LaunchedEffect

        // 以归一化坐标 (0..1000) 建模，绘制时按真实画布宽高映射，适配任意分辨率屏幕
        val count = 38
        repeat(count) { i ->
            val angle = (2.0 * PI * i / count) + (Random.nextDouble(-0.22, 0.22))
            val speed = Random.nextFloat() * 11f + 5.5f
            particles += StarParticle(
                x = 500f + Random.nextFloat() * 70f - 35f,
                y = 415f + Random.nextFloat() * 50f - 25f,
                vx = (cos(angle) * speed).toFloat(),
                vy = (sin(angle) * speed).toFloat() - 3.2f,
                radius = Random.nextFloat() * 9.5f + 6.5f,
                rotationDeg = Random.nextFloat() * 180f,
                vRotationDeg = Random.nextFloat() * 10f - 5f,
                alpha = 1f,
                decay = Random.nextFloat() * 0.015f + 0.014f,
                color = starburstPalette[i % starburstPalette.size]
            )
        }

        var lastNanos = 0L
        while (particles.isNotEmpty()) {
            withFrameNanos { nowNanos ->
                val dtScale = if (lastNanos == 0L) {
                    1f
                } else {
                    ((nowNanos - lastNanos) / 16_666_667f).coerceIn(0.4f, 2.4f)
                }
                lastNanos = nowNanos

                val iterator = particles.iterator()
                while (iterator.hasNext()) {
                    val p = iterator.next()
                    p.x += p.vx * dtScale
                    p.y += p.vy * dtScale
                    p.vy += 0.25f * dtScale
                    p.vx *= 0.975f
                    p.rotationDeg += p.vRotationDeg * dtScale
                    p.alpha -= p.decay * dtScale
                    if (p.alpha <= 0.02f) {
                        iterator.remove()
                    }
                }
                frameTick++
            }
        }
    }

    if (particles.isNotEmpty() || frameTick < 0) {
        Canvas(modifier = modifier) {
            // 读取 frameTick 触发每帧重绘
            if (frameTick < 0) return@Canvas
            val scaleX = size.width / 1000f
            val scaleY = size.height / 1000f
            val unitScale = minOf(size.width, size.height) / 390f

            for (p in particles) {
                val px = p.x * scaleX
                val py = p.y * scaleY
                val r = p.radius * unitScale
                val innerR = r * 0.32f

                starPath.reset()
                for (k in 0 until 4) {
                    val outerRad = k * (PI / 2.0)
                    val ox = (cos(outerRad) * r).toFloat()
                    val oy = (sin(outerRad) * r).toFloat()
                    if (k == 0) starPath.moveTo(ox, oy) else starPath.lineTo(ox, oy)

                    val innerRad = outerRad + (PI / 4.0)
                    starPath.lineTo(
                        (cos(innerRad) * innerR).toFloat(),
                        (sin(innerRad) * innerR).toFloat()
                    )
                }
                starPath.close()

                translate(left = px, top = py) {
                    rotate(degrees = p.rotationDeg, pivot = Offset.Zero) {
                        drawPath(
                            path = starPath,
                            color = p.color.copy(alpha = p.alpha.coerceIn(0f, 1f))
                        )
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────
// 自定义加菜与私房菜管理弹窗
// ─────────────────────────────────────────────────────────────

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddCustomDishDialog(
    initialGroup: FanCuisineGroup,
    errorMessage: String?,
    customDishes: List<FanCatalogDish>,
    onNameChanged: () -> Unit,
    onConfirmAdd: (String, FanCuisineGroup) -> Unit,
    onRemoveCustom: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var dishName by remember { mutableStateOf("") }
    var selectedGroup by remember { mutableStateOf(initialGroup) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(
                text = "新增灵签菜色",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = dishName,
                    onValueChange = {
                        dishName = it
                        onNameChanged()
                    },
                    label = { Text("菜名（如：咸蛋黄鸡翅、顺德鱼生）") },
                    singleLine = true,
                    isError = errorMessage != null,
                    supportingText = errorMessage?.let { msg ->
                        { Text(msg, color = MaterialTheme.colorScheme.error) }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "放入菜系分组",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FanCuisineGroup.selectableGroups.forEach { group ->
                        val active = selectedGroup == group
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (active) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (active) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                } else {
                                    Color.Transparent
                                }
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { selectedGroup = group }
                        ) {
                            Text(
                                text = group.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                if (customDishes.isNotEmpty()) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Text(
                        text = "已加私房菜（${customDishes.size}）",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        customDishes.forEach { dish ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 4.dp, bottom = 4.dp)
                                ) {
                                    Text(
                                        text = "${dish.name} · ${dish.group.label}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "×",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable { onRemoveCustom(dish.categoryId) }
                                            .padding(horizontal = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmAdd(dishName, selectedGroup) },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White
                )
            ) {
                Text("加入灵签池", fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}
