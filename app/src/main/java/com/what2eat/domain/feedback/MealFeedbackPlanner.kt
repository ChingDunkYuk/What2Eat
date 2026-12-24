package com.what2eat.domain.feedback

import com.what2eat.domain.model.CollectionType
import com.what2eat.domain.model.OptionPreferenceLevel

/**
 * 吃后反馈结论（控制店铺在吃饭池中的快速列表流转）。
 */
enum class MealFeedbackVerdict(
    val label: String,
    val subtitle: String,
    val targetCollection: CollectionType?,
    val suggestedPreference: OptionPreferenceLevel?
) {
    FREQUENT(
        label = "好吃！移入常吃",
        subtitle = "下次优先想起它",
        targetCollection = CollectionType.FREQUENT,
        suggestedPreference = OptionPreferenceLevel.VERY_LIKE
    ),
    VISITED(
        label = "还行，移入吃过",
        subtitle = "日常稳阵备选",
        targetCollection = CollectionType.VISITED,
        suggestedPreference = OptionPreferenceLevel.LIKE
    ),
    AVOIDED(
        label = "踩雷了，移入踩雷",
        subtitle = "以后抽签自动避开",
        targetCollection = CollectionType.AVOIDED,
        suggestedPreference = OptionPreferenceLevel.VERY_DISLIKE
    ),
    KEEP(
        label = "保持原列表",
        subtitle = "只补备注或偏好",
        targetCollection = null,
        suggestedPreference = null
    )
}

/**
 * 吃后反馈纯领域规划器（零 Android / Room 依赖，可直接 JVM 单测）。
 */
object MealFeedbackPlanner {

    /** 首页「最近帮衬」轻打卡提醒有效期（48 小时） */
    const val HOME_PROMPT_WINDOW_MILLIS = 48L * 60L * 60L * 1000L

    /**
     * 计算列表流转后的目标所属列表集合。
     *
     * 规则：
     * - [MealFeedbackVerdict.KEEP]：原样保留
     * - [MealFeedbackVerdict.FREQUENT]：移除「待尝试 / 踩雷」，加入「常吃」（保留外卖/在家做等渠道属性）
     * - [MealFeedbackVerdict.VISITED]：移除「待尝试 / 踩雷」，加入「吃过」
     * - [MealFeedbackVerdict.AVOIDED]：移除「待尝试 / 常吃 / 吃过」，加入「踩雷」（避免踩雷店继续被正向推荐）
     */
    fun nextCollections(
        current: Set<CollectionType>,
        verdict: MealFeedbackVerdict
    ): Set<CollectionType> = when (verdict) {
        MealFeedbackVerdict.KEEP -> current
        MealFeedbackVerdict.FREQUENT ->
            (current - CollectionType.WANT_TO_TRY - CollectionType.AVOIDED) + CollectionType.FREQUENT
        MealFeedbackVerdict.VISITED ->
            (current - CollectionType.WANT_TO_TRY - CollectionType.AVOIDED) + CollectionType.VISITED
        MealFeedbackVerdict.AVOIDED ->
            (current - CollectionType.WANT_TO_TRY - CollectionType.FREQUENT - CollectionType.VISITED) +
                CollectionType.AVOIDED
    }

    /**
     * 将一句简短吃后感无损追加到既有备注末尾。
     * 若新吃后感为空白，则原样返回既有备注。
     */
    fun appendFeedbackNote(
        existingNotes: String?,
        rawFeedback: String,
        dateLabel: String
    ): String? {
        val trimmed = rawFeedback.trim()
        if (trimmed.isEmpty()) return existingNotes
        val entry = "【${dateLabel} 吃后感】$trimmed"
        return if (existingNotes.isNullOrBlank()) {
            entry
        } else {
            "${existingNotes.trimEnd()}\n$entry"
        }
    }

    /**
     * 判断首页「最近帮衬」是否展示轻量打卡入口。
     */
    fun shouldSuggestHomeCheckIn(
        sessionId: String?,
        optionId: String?,
        dismissedSessionIds: Set<String>,
        completedAt: Long?,
        nowMillis: Long
    ): Boolean {
        if (sessionId.isNullOrBlank() || optionId.isNullOrBlank()) return false
        if (sessionId in dismissedSessionIds) return false
        if (completedAt == null) return false
        val elapsed = nowMillis - completedAt
        return elapsed in 0L..HOME_PROMPT_WINDOW_MILLIS
    }

    /**
     * 打开反馈面板时的默认建议结论：
     * 若店铺目前还在「待尝试」，默认预选「还行，移入吃过」方便一键流转；否则默认「保持原列表」。
     */
    fun defaultVerdict(currentCollections: Set<CollectionType>): MealFeedbackVerdict =
        if (CollectionType.WANT_TO_TRY in currentCollections) {
            MealFeedbackVerdict.VISITED
        } else {
            MealFeedbackVerdict.KEEP
        }
}
