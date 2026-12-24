package com.what2eat.feature.home

import com.what2eat.domain.fandraw.FanDrawCatalog
import com.what2eat.domain.model.AppUsageMode
import com.what2eat.domain.model.CollectionType

/**
 * 首页 UI 状态（V5 Bento 升级）。
 */
data class HomeUiState(
    val primaryUserName: String? = null,
    val secondaryUserName: String? = null,
    val usageMode: AppUsageMode = AppUsageMode.SINGLE,
    val isLoading: Boolean = true,
    val hasActiveSession: Boolean = false,
    /** 活动会话的候选数量（READY 会话才有，用于"继续本次决定"卡片文案） */
    val candidateCount: Int = 0,
    /** 灵签全菜系总数（内置 140 款 + 用户自定义启用的私房菜） */
    val catalogDishCount: Int = FanDrawCatalog.allDishes.size,
    /** 吃饭池可用私藏数（启用且非待整理） */
    val poolCount: Int = 0,
    /** 待整理条目数量 */
    val needsReviewCount: Int = 0,
    /** 最近一次已完成决定摘要 */
    val recentTitle: String? = null,
    val recentArea: String? = null,
    val recentTimeLabel: String? = null,
    /** v1.10.0：最近帮衬吃后打卡轻提醒 */
    val recentOptionId: String? = null,
    val recentSessionId: String? = null,
    val recentCollections: Set<CollectionType> = emptySet(),
    val showFeedbackPrompt: Boolean = false
) {
    /** 是否已设置主要用户名称 */
    val hasUserName: Boolean get() = !primaryUserName.isNullOrBlank()
}