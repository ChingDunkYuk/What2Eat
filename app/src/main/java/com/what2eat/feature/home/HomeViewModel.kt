package com.what2eat.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.what2eat.domain.fandraw.FanDrawCatalog
import com.what2eat.domain.feedback.MealFeedbackPlanner
import com.what2eat.domain.feedback.MealFeedbackVerdict
import com.what2eat.domain.model.AppUsageMode
import com.what2eat.domain.model.CollectionType
import com.what2eat.domain.model.DecisionMode
import com.what2eat.domain.model.DecisionSession
import com.what2eat.domain.model.ImportStatus
import com.what2eat.domain.model.OptionPreferenceLevel
import com.what2eat.domain.model.PersonProfile
import com.what2eat.domain.model.SavedOption
import com.what2eat.domain.model.SessionStatus
import com.what2eat.domain.repository.AppUsageModeRepository
import com.what2eat.domain.repository.DecisionSessionRepository
import com.what2eat.domain.repository.FoodCategoryRepository
import com.what2eat.domain.repository.PersonProfileRepository
import com.what2eat.domain.repository.SavedOptionRepository
import com.what2eat.domain.usecase.ApplyMealFeedbackUseCase
import com.what2eat.feature.common.MealFeedbackTarget
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import javax.inject.Inject

/**
 * 首页 ViewModel（V5 升级：聚合情侣模式/档案、私藏池统计与最近帮衬记录）。
 */
@HiltViewModel
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel @Inject constructor(
    private val repository: PersonProfileRepository,
    private val sessionRepository: DecisionSessionRepository,
    private val savedOptionRepository: SavedOptionRepository,
    private val usageModeRepository: AppUsageModeRepository,
    foodCategoryRepository: FoodCategoryRepository,
    private val applyMealFeedback: ApplyMealFeedbackUseCase
) : ViewModel() {

    private data class ProfileModeBundle(
        val profiles: List<PersonProfile>,
        val mode: AppUsageMode
    )

    private data class RecentSummary(
        val sessionId: String? = null,
        val optionId: String? = null,
        val title: String? = null,
        val area: String? = null,
        val timeLabel: String? = null,
        val collections: Set<CollectionType> = emptySet(),
        val showFeedbackPrompt: Boolean = false
    )

    private val dismissedFeedbackSessions = MutableStateFlow<Set<String>>(emptySet())
    private val clockMillisFlow = MutableStateFlow(System.currentTimeMillis())

    /** 回到首页（如挂后台跨午夜后恢复）时刷新相对日期与 48 小时打卡窗口 */
    fun refreshClock() {
        clockMillisFlow.value = System.currentTimeMillis()
    }

    private val sessionWithCount: Flow<Pair<DecisionSession?, Int>> =
        sessionRepository.observeActiveSession().flatMapLatest { session ->
            if (session?.status == SessionStatus.READY) {
                flow {
                    val count = try {
                        sessionRepository.generateCandidates(session.id).size
                    } catch (e: Exception) {
                        0
                    }
                    emit(Pair(session, count))
                }
            } else {
                flowOf(Pair(session, 0))
            }
        }

    private val profileModeFlow: Flow<ProfileModeBundle> = combine(
        repository.observeAll().distinctUntilChanged(),
        usageModeRepository.observe().distinctUntilChanged()
    ) { profiles, mode -> ProfileModeBundle(profiles, mode) }

    private val recentSummaryFlow: Flow<RecentSummary> = combine(
        sessionRepository.observeAllSessions().distinctUntilChanged(),
        savedOptionRepository.observeAll().distinctUntilChanged(),
        savedOptionRepository.observeAllCollections().distinctUntilChanged(),
        foodCategoryRepository.observeAll().distinctUntilChanged(),
        combine(dismissedFeedbackSessions, clockMillisFlow) { d, now -> d to now }
    ) { sessions, options, collections, categories, (dismissed, nowMillis) ->
        val latest = sessions
            .filter { it.status == SessionStatus.COMPLETED }
            .maxByOrNull { it.completedAt ?: it.updatedAt }
        if (latest == null) {
            RecentSummary()
        } else {
            val optMap = options.associateBy { it.id }
            val catMap = categories.associateBy { it.id }
            val pickedOpt: SavedOption? = latest.selectedOptionId?.let { optMap[it] }
                ?: latest.selectedCategoryId?.let { optMap[it] }
            val title = pickedOpt?.name
                ?: if (latest.decisionMode == DecisionMode.CATEGORY_FIRST) {
                    latest.selectedCategoryId?.let { catMap[it]?.name }
                } else null
            val ts = latest.completedAt ?: latest.updatedAt
            val optCollections = pickedOpt?.let { opt ->
                collections.filter { it.savedOptionId == opt.id }.map { it.collectionType }.toSet()
            }.orEmpty()
            val showPrompt = MealFeedbackPlanner.shouldSuggestHomeCheckIn(
                sessionId = latest.id,
                optionId = pickedOpt?.id,
                dismissedSessionIds = dismissed,
                completedAt = ts,
                nowMillis = nowMillis
            )
            RecentSummary(
                sessionId = latest.id,
                optionId = pickedOpt?.id,
                title = title,
                area = pickedOpt?.areaText?.takeIf { it.isNotBlank() },
                timeLabel = if (title != null) formatCantoneseRelativeDay(ts, nowMillis) else null,
                collections = optCollections,
                showFeedbackPrompt = showPrompt
            )
        }
    }

    val uiState: StateFlow<HomeUiState> = combine(
        profileModeFlow,
        sessionWithCount,
        savedOptionRepository.observeAll().distinctUntilChanged(),
        recentSummaryFlow,
        foodCategoryRepository.observeAll().distinctUntilChanged()
    ) { profileMode, sessionAndCount, options, recent, categories ->
        val primary = profileMode.profiles.firstOrNull { it.isPrimary }
        val secondary = profileMode.profiles.firstOrNull { !it.isPrimary }
        val reviewCount = options.count { it.importStatus == ImportStatus.NEEDS_REVIEW }
        val poolCount = options.count { it.enabled && it.importStatus != ImportStatus.NEEDS_REVIEW }
        val customCount = categories.count {
            !it.isSystemPreset && it.parentId != null && it.enabled && it.id !in FanDrawCatalog.allDishIds
        }

        HomeUiState(
            primaryUserName = primary?.name,
            secondaryUserName = secondary?.name,
            usageMode = profileMode.mode,
            isLoading = false,
            hasActiveSession = sessionAndCount.first != null,
            candidateCount = sessionAndCount.second,
            catalogDishCount = FanDrawCatalog.allDishes.size + customCount,
            poolCount = poolCount,
            needsReviewCount = reviewCount,
            recentTitle = recent.title,
            recentArea = recent.area,
            recentTimeLabel = recent.timeLabel,
            recentOptionId = recent.optionId,
            recentSessionId = recent.sessionId,
            recentCollections = recent.collections,
            showFeedbackPrompt = recent.showFeedbackPrompt
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = HomeUiState()
    )

    private val _voiceoverIndex = MutableStateFlow(0)
    val voiceoverIndex: StateFlow<Int> = _voiceoverIndex.asStateFlow()

    /** 离开首页时推进粤语旁白下标，下次返回首页自动切换下一句 */
    fun advanceVoiceover() {
        _voiceoverIndex.value += 1
    }

    private val _feedbackTarget = MutableStateFlow<MealFeedbackTarget?>(null)
    val feedbackTarget: StateFlow<MealFeedbackTarget?> = _feedbackTarget.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    fun openRecentFeedback() {
        val state = uiState.value
        val optionId = state.recentOptionId ?: return
        viewModelScope.launch {
            val option = savedOptionRepository.getById(optionId) ?: return@launch
            val mode = usageModeRepository.observe().first()
            val allProfiles = repository.observeAll().first()
            val profiles = if (mode == AppUsageMode.SINGLE) {
                listOfNotNull(allProfiles.firstOrNull { it.isPrimary })
            } else {
                allProfiles.filter { it.enabled }.ifEmpty { allProfiles }
            }
            val initialPrefs = savedOptionRepository.getPreferences(optionId)
                .associate { it.personId to it.preferenceLevel }
            _feedbackTarget.value = MealFeedbackTarget(
                sessionId = state.recentSessionId,
                optionId = option.id,
                optionName = option.name,
                areaText = option.areaText,
                currentCollections = state.recentCollections,
                profiles = profiles,
                initialPreferences = initialPrefs
            )
        }
    }

    fun hideFeedbackSheet() {
        _feedbackTarget.value = null
    }

    fun dismissRecentFeedbackPrompt() {
        val sessionId = _feedbackTarget.value?.sessionId ?: uiState.value.recentSessionId
        if (sessionId != null) {
            dismissedFeedbackSessions.value = dismissedFeedbackSessions.value + sessionId
        }
        _feedbackTarget.value = null
    }

    fun submitRecentFeedback(
        verdict: MealFeedbackVerdict,
        preferences: Map<String, OptionPreferenceLevel>,
        note: String
    ) {
        val target = _feedbackTarget.value ?: return
        viewModelScope.launch {
            val msg = applyMealFeedback(target.optionId, verdict, preferences, note)
            target.sessionId?.let { sid ->
                dismissedFeedbackSessions.value = dismissedFeedbackSessions.value + sid
            }
            _feedbackTarget.value = null
            _feedbackMessage.value = msg
        }
    }

    fun consumeFeedbackMessage() {
        _feedbackMessage.value = null
    }

    private fun formatCantoneseRelativeDay(epochMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val zone = ZoneId.systemDefault()
        val date = Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate()
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        val diff = ChronoUnit.DAYS.between(date, today)
        return when {
            diff <= 0L -> "今日"
            diff == 1L -> "寻日"
            diff == 2L -> "前日"
            diff < 7L -> "${diff}日前"
            else -> "${date.monthValue}月${date.dayOfMonth}日"
        }
    }
}
