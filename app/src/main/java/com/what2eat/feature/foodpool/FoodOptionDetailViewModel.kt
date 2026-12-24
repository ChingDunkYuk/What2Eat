package com.what2eat.feature.foodpool

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.what2eat.domain.feedback.MealFeedbackVerdict
import com.what2eat.domain.model.CollectionType
import com.what2eat.domain.model.OptionPreferenceLevel
import com.what2eat.domain.model.PersonOptionPreference
import com.what2eat.domain.model.SavedOption
import com.what2eat.domain.repository.PersonProfileRepository
import com.what2eat.domain.repository.SavedOptionRepository
import com.what2eat.domain.search.PlatformSearchLauncher
import com.what2eat.domain.search.SearchLauncher
import com.what2eat.domain.search.SearchPlatform
import com.what2eat.domain.search.SearchQueryBuilder
import com.what2eat.domain.usecase.ApplyMealFeedbackUseCase
import com.what2eat.feature.common.MealFeedbackTarget
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

data class OptionPreferenceUi(
    val personId: String,
    val personName: String,
    val level: OptionPreferenceLevel,
    val hardExcluded: Boolean
)

data class FoodOptionDetailState(
    val option: SavedOption? = null,
    val collections: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    /** v1.6.0：标签颜色（无行 = 默认色，map 中不出现） */
    val tagColors: Map<String, Int> = emptyMap(),
    val preferences: List<OptionPreferenceUi> = emptyList(),
    val message: String? = null,
    val deleted: Boolean = false,
    /** 是否已成功加载过数据（用于区分首次加载与删除后 option 为空） */
    val loaded: Boolean = false
)

@HiltViewModel
class FoodOptionDetailViewModel @Inject constructor(
    private val optionRepository: SavedOptionRepository,
    private val personRepository: PersonProfileRepository,
    private val platformSearchLauncher: PlatformSearchLauncher,
    private val searchLauncher: SearchLauncher,
    private val applyMealFeedback: ApplyMealFeedbackUseCase
) : ViewModel() {

    private val optionIdFlow = MutableStateFlow<String?>(null)

    private val _uiState = MutableStateFlow(FoodOptionDetailState())
    val uiState: StateFlow<FoodOptionDetailState> = _uiState.asStateFlow()

    private val _searchQuery = MutableStateFlow<String?>(null)
    val searchQuery: StateFlow<String?> = _searchQuery.asStateFlow()

    private val _feedbackTarget = MutableStateFlow<MealFeedbackTarget?>(null)
    val feedbackTarget: StateFlow<MealFeedbackTarget?> = _feedbackTarget.asStateFlow()

    fun load(optionId: String) {
        if (optionIdFlow.value == optionId) return
        optionIdFlow.value = optionId
        viewModelScope.launch {
            combine(
                optionRepository.observeById(optionId),
                optionRepository.observeCollections(optionId),
                optionRepository.observeTags(optionId),
                optionRepository.observePreferences(optionId),
                combine(
                    personRepository.observeEnabled(),
                    optionRepository.observeTagColors()
                ) { profiles, colors -> profiles to colors }
            ) { option, cols, tags, prefs, (profiles, colors) ->
                val profileByName = profiles.associateBy { it.id }
                val prefByPerson = prefs.associateBy { it.personId }
                // 为每个已启用人物都生成一行偏好（未设置时回退默认值），保证能分别点击设置
                val prefUi = profiles.map { profile ->
                    val existing = prefByPerson[profile.id]
                    OptionPreferenceUi(
                        personId = profile.id,
                        personName = profileByName[profile.id]?.name ?: profile.name,
                        level = existing?.preferenceLevel ?: OptionPreferenceLevel.NEUTRAL,
                        hardExcluded = existing?.hardExcluded ?: false
                    )
                }
                FoodOptionDetailState(
                    option = option,
                    collections = cols.map { it.collectionType.label },
                    tags = tags,
                    tagColors = colors,
                    preferences = prefUi
                )
            }.collect { state ->
                // 保留瞬时状态（message/deleted），并标记已加载
                _uiState.value = state.copy(
                    loaded = true,
                    message = _uiState.value.message,
                    deleted = _uiState.value.deleted
                )
            }
        }
    }

    fun setPreference(personId: String, level: OptionPreferenceLevel) {
        val optionId = parseOptionId() ?: return
        viewModelScope.launch {
            val existing = optionRepository.getPreferences(optionId)
                .firstOrNull { it.personId == personId }
            optionRepository.setPreference(
                PersonOptionPreference(
                    personId = personId,
                    savedOptionId = optionId,
                    preferenceLevel = level,
                    hardExcluded = existing?.hardExcluded ?: false
                )
            )
        }
    }

    fun setHardExcluded(personId: String, value: Boolean) {
        val optionId = parseOptionId() ?: return
        viewModelScope.launch {
            val existing = optionRepository.getPreferences(optionId)
                .firstOrNull { it.personId == personId }
            optionRepository.setPreference(
                PersonOptionPreference(
                    personId = personId,
                    savedOptionId = optionId,
                    preferenceLevel = existing?.preferenceLevel ?: OptionPreferenceLevel.NEUTRAL,
                    hardExcluded = value
                )
            )
        }
    }

    fun disable() {
        val id = parseOptionId() ?: return
        viewModelScope.launch {
            optionRepository.setEnabled(id, false)
            _uiState.value = _uiState.value.copy(message = "已停用")
        }
    }

    fun enable() {
        val id = parseOptionId() ?: return
        viewModelScope.launch {
            optionRepository.setEnabled(id, true)
            _uiState.value = _uiState.value.copy(message = "已启用")
        }
    }

    fun delete() {
        val id = parseOptionId() ?: return
        viewModelScope.launch {
            val referenced = optionRepository.isReferencedByHistory(id)
            if (referenced) {
                // 已被历史引用：不允许物理删除，改为停用
                optionRepository.setEnabled(id, false)
                _uiState.value = _uiState.value.copy(
                    message = "该选项已有历史记录，不能删除，已改为停用"
                )
            } else {
                optionRepository.delete(id)
                _uiState.value = _uiState.value.copy(
                    deleted = true,
                    message = "已删除"
                )
            }
        }
    }

    // ── 快捷闭环：一键平台搜店 & 吃后打卡 ──

    fun openSearchPanel() {
        val option = _uiState.value.option ?: return
        _searchQuery.value = SearchQueryBuilder.build(option.name, option.areaText).query
    }

    fun hideSearchPanel() {
        _searchQuery.value = null
    }

    fun onPlatformSearch(platform: SearchPlatform) {
        val query = _searchQuery.value ?: return
        val result = platformSearchLauncher.launch(platform, query)
        _uiState.value = _uiState.value.copy(message = result.message)
    }

    fun onCopySearch() {
        val query = _searchQuery.value ?: return
        val result = searchLauncher.copyQuery(query)
        _uiState.value = _uiState.value.copy(
            message = if (result.success) "已复制：$query" else result.message
        )
    }

    fun openFeedback() {
        val option = _uiState.value.option ?: return
        viewModelScope.launch {
            val profiles = personRepository.observeEnabled().first()
            val initialPrefs = optionRepository.getPreferences(option.id)
                .associate { it.personId to it.preferenceLevel }
            val currentCollections: Set<CollectionType> = optionRepository
                .observeCollections(option.id)
                .first()
                .map { it.collectionType }
                .toSet()
            _feedbackTarget.value = MealFeedbackTarget(
                sessionId = null,
                optionId = option.id,
                optionName = option.name,
                areaText = option.areaText,
                currentCollections = currentCollections,
                profiles = profiles,
                initialPreferences = initialPrefs
            )
        }
    }

    fun hideFeedback() {
        _feedbackTarget.value = null
    }

    fun submitFeedback(
        verdict: MealFeedbackVerdict,
        preferences: Map<String, OptionPreferenceLevel>,
        note: String
    ) {
        val target = _feedbackTarget.value ?: return
        viewModelScope.launch {
            val msg = applyMealFeedback(target.optionId, verdict, preferences, note)
            _feedbackTarget.value = null
            _uiState.value = _uiState.value.copy(message = msg)
        }
    }

    fun consumeMessage() {
        _uiState.value = _uiState.value.copy(message = null)
    }

    private fun parseOptionId(): String? {
        return _uiState.value.option?.id
    }
}