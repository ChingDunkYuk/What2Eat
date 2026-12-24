package com.what2eat.domain.usecase

import com.what2eat.domain.feedback.MealFeedbackPlanner
import com.what2eat.domain.feedback.MealFeedbackVerdict
import com.what2eat.domain.model.CollectionType
import com.what2eat.domain.model.OptionPreferenceLevel
import com.what2eat.domain.model.PersonOptionPreference
import com.what2eat.domain.repository.SavedOptionRepository
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import javax.inject.Inject

/**
 * 吃后反馈落库用例（首页「最近帮衬」与历史页共用）。
 *
 * 复用现有 `SavedOption`、`SavedOptionCollection`、`PersonOptionPreference`，零数据库迁移。
 */
class ApplyMealFeedbackUseCase @Inject constructor(
    private val savedOptionRepository: SavedOptionRepository
) {
    suspend operator fun invoke(
        optionId: String,
        verdict: MealFeedbackVerdict,
        preferences: Map<String, OptionPreferenceLevel>,
        rawNote: String
    ): String {
        val option = savedOptionRepository.getById(optionId)
            ?: return "该店铺已从吃饭池移除"
        val now = System.currentTimeMillis()

        // 1. 列表流转
        val currentCollections: Set<CollectionType> = savedOptionRepository
            .observeCollections(optionId)
            .first()
            .map { it.collectionType }
            .toSet()
        val nextCollections = MealFeedbackPlanner.nextCollections(currentCollections, verdict)
        if (nextCollections != currentCollections) {
            savedOptionRepository.setCollections(optionId, nextCollections)
        }

        // 2. 追加吃后感备注（不覆盖老备注）
        val today = LocalDate.now()
        val dateLabel = "${today.monthValue}/${today.dayOfMonth}"
        val updatedNotes = MealFeedbackPlanner.appendFeedbackNote(option.notes, rawNote, dateLabel)
        if (updatedNotes != option.notes) {
            savedOptionRepository.upsert(option.copy(notes = updatedNotes, updatedAt = now))
        }

        // 3. 更新参与人物偏好
        val existingPrefs = savedOptionRepository.getPreferences(optionId).associateBy { it.personId }
        for ((personId, level) in preferences) {
            val prev = existingPrefs[personId]
            if (prev?.preferenceLevel != level) {
                savedOptionRepository.setPreference(
                    PersonOptionPreference(
                        personId = personId,
                        savedOptionId = optionId,
                        preferenceLevel = level,
                        hardExcluded = prev?.hardExcluded ?: false,
                        updatedAt = now
                    )
                )
            }
        }

        val targetLabel = verdict.targetCollection?.label
        return if (targetLabel != null) {
            "已打卡！「${option.name}」已移入【$targetLabel】"
        } else {
            "已保存「${option.name}」的吃后打卡"
        }
    }
}
