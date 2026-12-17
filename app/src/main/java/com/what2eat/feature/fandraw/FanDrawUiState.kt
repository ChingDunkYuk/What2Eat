package com.what2eat.feature.fandraw

import com.what2eat.domain.fandraw.FanCatalogDish
import com.what2eat.domain.fandraw.FanCuisineGroup
import com.what2eat.domain.fandraw.FanDrawCatalog
import com.what2eat.domain.fandraw.FanFortuneVerse

/**
 * 灵签抽卡池来源：72 款全菜系 vs 我的吃饭池。
 */
enum class FanDrawSource {
    ALL_DISHES,
    FOOD_POOL
}

/**
 * 单张扇形灵签承载的数据。
 */
data class FanSlipItem(
    val id: String,
    val name: String,
    val categoryBadge: String,
    val extraMeta: String,
    val areaText: String? = null,
    val isFromPool: Boolean = false,
    val fortune: FanFortuneVerse
)

/**
 * 扇形灵签牌阵 UI 状态。
 */
data class FanDrawUiState(
    val isLoading: Boolean = true,
    val source: FanDrawSource = FanDrawSource.ALL_DISHES,
    val selectedCuisine: FanCuisineGroup = FanCuisineGroup.ALL,
    /** 内置菜色总数（默认 72） */
    val totalCatalogCount: Int = FanDrawCatalog.allDishes.size,
    /** 当前筛选池总候选数 */
    val activePoolCount: Int = FanDrawCatalog.allDishes.size,
    /** 我的吃饭池有效私藏数量 */
    val savedPoolCount: Int = 0,
    /** 当前洗出的最多 7 支扇形灵签 */
    val deck: List<FanSlipItem> = emptyList(),
    /** 每次洗牌递增，用于触发扇面逐张发牌弹簧动画 */
    val dealId: Int = 0,
    /** 已揭晓的灵签下标（null 表示尚未抽牌） */
    val selectedIndex: Int? = null,
    /** 偷睇余牌彩蛋：被偷看的暗牌下标与菜名 */
    val peekedIndex: Int? = null,
    val peekedDishName: String? = null,
    val peekTriggerId: Int = 0,
    /** 签头副标题，如 "Klaus & 晴 · 情侣合食签" */
    val coupleSignSubtitle: String = "今日合食签",
    /** 锁定页人物署名，如 "Klaus & 晴" */
    val participantLabel: String = "我",
    /** 饭团仔实时粤语旁白 */
    val mascotCommentary: String = "「七张灵签洗好晒，凭第一眼缘分抽一张！」",
    /** 星芒粒子绽放触发计数（>0 时触发一次全屏星芒爆发） */
    val particleBurstId: Int = 0,
    /** 洗牌重抽次数（计入会话历史统计） */
    val rerollCount: Int = 0,
    /** 是否已点「接签开餐」进入锁定承接态 */
    val isConfirmed: Boolean = false,
    /** 平台搜店关键词 */
    val searchQuery: String = "",
    /** 更多搜索方式底部面板开关 */
    val showMoreSearchSheet: Boolean = false,
    /** 自定义加菜弹窗状态 */
    val showAddDishDialog: Boolean = false,
    val addDishError: String? = null,
    /** 用户已启用的自定义菜色列表 */
    val customDishes: List<FanCatalogDish> = emptyList(),
    /** 复制/唤起平台提示消息 */
    val feedbackMessage: String? = null
) {
    val selectedSlip: FanSlipItem?
        get() = selectedIndex?.let { deck.getOrNull(it) }
}
