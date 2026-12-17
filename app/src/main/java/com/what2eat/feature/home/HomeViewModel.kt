package com.what2eat.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.what2eat.domain.fandraw.FanDrawCatalog
import com.what2eat.domain.model.AppUsageMode
import com.what2eat.domain.model.DecisionMode
import com.what2eat.domain.model.DecisionSession
import com.what2eat.domain.model.ImportStatus
import com.what2eat.domain.model.PersonProfile
import com.what2eat.domain.model.SavedOption
import com.what2eat.domain.model.SessionStatus
import com.what2eat.domain.repository.AppUsageModeRepository
import com.what2eat.domain.repository.DecisionSessionRepository
import com.what2eat.domain.repository.FoodCategoryRepository
import com.what2eat.domain.repository.PersonProfileRepository
import com.what2eat.domain.repository.SavedOptionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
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
    repository: PersonProfileRepository,
    private val sessionRepository: DecisionSessionRepository,
    savedOptionRepository: SavedOptionRepository,
    usageModeRepository: AppUsageModeRepository,
    foodCategoryRepository: FoodCategoryRepository
) : ViewModel() {

    private data class ProfileModeBundle(
        val profiles: List<PersonProfile>,
        val mode: AppUsageMode
    )

    private data class RecentSummary(
        val title: String?,
        val area: String?,
        val timeLabel: String?
    )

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
        foodCategoryRepository.observeAll().distinctUntilChanged()
    ) { sessions, options, categories ->
        val latest = sessions
            .filter { it.status == SessionStatus.COMPLETED }
            .maxByOrNull { it.completedAt ?: it.updatedAt }
        if (latest == null) {
            RecentSummary(null, null, null)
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
            RecentSummary(
                title = title,
                area = pickedOpt?.areaText?.takeIf { it.isNotBlank() },
                timeLabel = if (title != null) formatCantoneseRelativeDay(ts) else null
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
            recentTimeLabel = recent.timeLabel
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

    private fun formatCantoneseRelativeDay(epochMillis: Long): String {
        val zone = ZoneId.systemDefault()
        val date = Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDate()
        val today = LocalDate.now(zone)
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
