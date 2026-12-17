package com.what2eat.feature.fandraw

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.what2eat.domain.fandraw.FanCatalogDish
import com.what2eat.domain.fandraw.FanCuisineGroup
import com.what2eat.domain.fandraw.FanDrawCatalog
import com.what2eat.domain.model.AppUsageMode
import com.what2eat.domain.model.CollectionType
import com.what2eat.domain.model.DecisionMode
import com.what2eat.domain.model.DecisionSession
import com.what2eat.domain.model.FoodCategory
import com.what2eat.domain.model.ImportStatus
import com.what2eat.domain.model.PersonProfile
import com.what2eat.domain.model.SavedOption
import com.what2eat.domain.model.SavedOptionCollection
import com.what2eat.domain.model.SessionParticipant
import com.what2eat.domain.model.SessionStatus
import com.what2eat.domain.repository.AppUsageModeRepository
import com.what2eat.domain.repository.DecisionSessionRepository
import com.what2eat.domain.repository.FoodCategoryRepository
import com.what2eat.domain.repository.PersonCategoryPreferenceRepository
import com.what2eat.domain.repository.PersonProfileRepository
import com.what2eat.domain.repository.SavedOptionRepository
import com.what2eat.domain.search.PlatformSearchLauncher
import com.what2eat.domain.search.SearchLauncher
import com.what2eat.domain.search.SearchPlatform
import com.what2eat.domain.search.SearchQueryBuilder
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject
import kotlin.random.Random

/**
 * 扇形灵签牌阵 ViewModel。
 *
 * 支持：
 * 1. 「72 款菜色」（含 6 大菜系快捷筛选，自动联动人物硬排除与分类偏好权重）
 * 2. 「我的吃饭池」（联动私藏店铺、区域信息与吃过时间更新）
 * 3. 7 张扇形灵签洗牌发牌、第一眼抽签锁定、偷睇余牌彩蛋、接签记入历史与一键平台搜店。
 */
@HiltViewModel
class FanDrawViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val foodCategoryRepository: FoodCategoryRepository,
    private val categoryPreferenceRepository: PersonCategoryPreferenceRepository,
    private val savedOptionRepository: SavedOptionRepository,
    private val personProfileRepository: PersonProfileRepository,
    private val usageModeRepository: AppUsageModeRepository,
    private val sessionRepository: DecisionSessionRepository,
    private val platformSearchLauncher: PlatformSearchLauncher,
    private val searchLauncher: SearchLauncher
) : ViewModel() {

    private val initialSource: FanDrawSource =
        if (savedStateHandle.get<String>("source")?.equals("POOL", ignoreCase = true) == true) {
            FanDrawSource.FOOD_POOL
        } else {
            FanDrawSource.ALL_DISHES
        }

    private val _uiState = MutableStateFlow(FanDrawUiState(source = initialSource))
    val uiState: StateFlow<FanDrawUiState> = _uiState.asStateFlow()

    // 内存数据快照
    private var categoriesById: Map<String, FoodCategory> = emptyMap()
    private var savedOptions: List<SavedOption> = emptyList()
    private var collectionsByOption: Map<String, Set<CollectionType>> = emptyMap()
    private var allProfiles: List<PersonProfile> = emptyList()
    private var usageMode: AppUsageMode = AppUsageMode.COUPLE
    private var hardExcludedCategoryIds: Set<String> = emptySet()
    private var likedCategoryBoost: Map<String, Double> = emptyMap()
    private var hardExcludedOptionIds: Set<String> = emptySet()
    private var hasInitialDealt: Boolean = false

    init {
        observeData()
    }

    private data class Snapshot(
        val categories: List<FoodCategory>,
        val options: List<SavedOption>,
        val collections: List<SavedOptionCollection>,
        val profiles: List<PersonProfile>,
        val mode: AppUsageMode
    )

    private fun observeData() {
        viewModelScope.launch {
            combine(
                foodCategoryRepository.observeAll().distinctUntilChanged(),
                savedOptionRepository.observeAll().distinctUntilChanged(),
                savedOptionRepository.observeAllCollections().distinctUntilChanged(),
                personProfileRepository.observeAll().distinctUntilChanged(),
                usageModeRepository.observe().distinctUntilChanged()
            ) { cats, opts, colls, profiles, mode ->
                Snapshot(cats, opts, colls, profiles, mode)
            }.collect { snap ->
                categoriesById = snap.categories.associateBy { it.id }
                savedOptions = snap.options
                collectionsByOption = snap.collections.groupBy { it.savedOptionId }
                    .mapValues { (_, list) -> list.map { it.collectionType }.toSet() }
                allProfiles = snap.profiles
                usageMode = snap.mode

                refreshPreferenceFilters()

                val signLabels = computeSignLabels()
                val validSavedPool = buildValidSavedPool()
                val customDishes = buildCustomDishes()
                val mergedCount = FanDrawCatalog.allDishes.size + customDishes.size

                if (!hasInitialDealt) {
                    hasInitialDealt = true
                    // 若从 POOL 入口进入但池子为空，保留 POOL 状态展示温和引导；否则正常发牌
                    dealInternal(
                        source = _uiState.value.source,
                        cuisine = _uiState.value.selectedCuisine,
                        countAsReroll = false,
                        signSubtitle = signLabels.first,
                        participantLabel = signLabels.second,
                        savedPoolSize = validSavedPool.size
                    )
                } else {
                    // 仅刷新人数/署名、自定义菜色与池子计数，不打断用户正在抽的牌面
                    val current = _uiState.value
                    val updatedActiveCount = if (current.source == FanDrawSource.FOOD_POOL) {
                        validSavedPool.size
                    } else {
                        filteredDishesFor(current.selectedCuisine).size
                    }
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            totalCatalogCount = mergedCount,
                            activePoolCount = updatedActiveCount,
                            savedPoolCount = validSavedPool.size,
                            customDishes = customDishes,
                            coupleSignSubtitle = signLabels.first,
                            participantLabel = signLabels.second
                        )
                    }
                }
            }
        }
    }

    private fun activeParticipants(): List<PersonProfile> {
        val enabled = allProfiles.filter { it.enabled }
        return if (usageMode == AppUsageMode.SINGLE) {
            listOfNotNull(enabled.firstOrNull { it.isPrimary } ?: allProfiles.firstOrNull { it.isPrimary })
        } else {
            enabled.ifEmpty { allProfiles }
        }
    }

    private suspend fun refreshPreferenceFilters() {
        val participants = activeParticipants()
        val excludedCats = mutableSetOf<String>()
        val catScoreSum = mutableMapOf<String, Int>()
        for (p in participants) {
            val prefs = categoryPreferenceRepository.getByPerson(p.id)
            for (pref in prefs) {
                if (pref.hardExcluded) excludedCats += pref.categoryId
                catScoreSum[pref.categoryId] = (catScoreSum[pref.categoryId] ?: 0) + pref.preferenceLevel
            }
        }
        hardExcludedCategoryIds = excludedCats
        likedCategoryBoost = catScoreSum.mapValues { (_, sum) ->
            // 轻微偏好加权（0.7x ~ 1.5x），既尊重口味又保持抽签惊喜感
            (1.0 + sum * 0.12).coerceIn(0.65, 1.65)
        }

        val activeIds = participants.map { it.id }.toSet()
        hardExcludedOptionIds = savedOptionRepository.getAllPreferences()
            .filter { it.personId in activeIds && it.hardExcluded }
            .map { it.savedOptionId }
            .toSet()
    }

    private fun computeSignLabels(): Pair<String, String> {
        val primary = allProfiles.firstOrNull { it.isPrimary }?.name?.takeIf { it.isNotBlank() } ?: "我"
        return if (usageMode == AppUsageMode.COUPLE) {
            val secondary = allProfiles.firstOrNull { !it.isPrimary }?.name?.takeIf { it.isNotBlank() } ?: "另一半"
            val pair = "$primary & $secondary"
            "$pair · 情侣合食签" to pair
        } else {
            "$primary · 今日独享食签" to primary
        }
    }

    private fun buildValidSavedPool(): List<SavedOption> {
        return savedOptions.filter { opt ->
            val colls = collectionsByOption[opt.id].orEmpty()
            opt.enabled &&
                opt.importStatus != ImportStatus.NEEDS_REVIEW &&
                CollectionType.AVOIDED !in colls &&
                opt.id !in hardExcludedOptionIds
        }
    }

    // ── 切换来源与菜系 ──

    fun setSource(source: FanDrawSource) {
        if (_uiState.value.source == source && !_uiState.value.isConfirmed) return
        val signLabels = computeSignLabels()
        dealInternal(
            source = source,
            cuisine = _uiState.value.selectedCuisine,
            countAsReroll = false,
            signSubtitle = signLabels.first,
            participantLabel = signLabels.second,
            savedPoolSize = buildValidSavedPool().size
        )
    }

    fun setCuisineGroup(group: FanCuisineGroup) {
        if (_uiState.value.selectedCuisine == group &&
            _uiState.value.source == FanDrawSource.ALL_DISHES &&
            !_uiState.value.isConfirmed
        ) return
        val signLabels = computeSignLabels()
        dealInternal(
            source = FanDrawSource.ALL_DISHES,
            cuisine = group,
            countAsReroll = false,
            signSubtitle = signLabels.first,
            participantLabel = signLabels.second,
            savedPoolSize = buildValidSavedPool().size
        )
    }

    /** 洗牌重抽 */
    fun reshuffleDeck() {
        val current = _uiState.value
        val wasDrawnBeforeConfirm = current.selectedIndex != null && !current.isConfirmed
        val signLabels = computeSignLabels()
        dealInternal(
            source = current.source,
            cuisine = current.selectedCuisine,
            countAsReroll = wasDrawnBeforeConfirm,
            signSubtitle = signLabels.first,
            participantLabel = signLabels.second,
            savedPoolSize = buildValidSavedPool().size
        )
    }

    private fun dealInternal(
        source: FanDrawSource,
        cuisine: FanCuisineGroup,
        countAsReroll: Boolean,
        signSubtitle: String,
        participantLabel: String,
        savedPoolSize: Int
    ) {
        val fortunes = FanDrawCatalog.fortuneVerses.shuffled()
        val (poolCount, dealtDeck) = if (source == FanDrawSource.FOOD_POOL) {
            val pool = buildValidSavedPool()
            val picked = pool.shuffled().take(MAX_FAN_CARDS).mapIndexed { index, opt ->
                val badge = formatOptionBadge(opt)
                val meta = opt.estimatedMinutes?.let { "· 约${it}分钟" }
                    ?: if (usageMode == AppUsageMode.COUPLE) "· 私藏合心水" else "· 私藏好店"
                FanSlipItem(
                    id = opt.id,
                    name = opt.name,
                    categoryBadge = badge,
                    extraMeta = meta,
                    areaText = opt.areaText,
                    isFromPool = true,
                    fortune = fortunes[index % fortunes.size]
                )
            }
            pool.size to picked
        } else {
            val filtered = filteredDishesFor(cuisine)

            val pickedDishes = weightedSampleWithoutReplacement(filtered, MAX_FAN_CARDS) { dish ->
                likedCategoryBoost[dish.categoryId] ?: 1.0
            }
            val metaSuffix = if (usageMode == AppUsageMode.COUPLE) "情侣契合推荐" else "精选美味"
            val items = pickedDishes.mapIndexed { index, dish ->
                FanSlipItem(
                    id = dish.categoryId,
                    name = categoriesById[dish.categoryId]?.name ?: dish.name,
                    categoryBadge = dish.group.label,
                    extraMeta = "· ${dish.highlightTag.ifBlank { metaSuffix }}",
                    areaText = null,
                    isFromPool = false,
                    fortune = fortunes[index % fortunes.size]
                )
            }
            filtered.size to items
        }

        val customDishes = buildCustomDishes()
        val totalCatalogCount = FanDrawCatalog.allDishes.size + customDishes.size
        val countWord = chineseCountWord(dealtDeck.size)
        val idleLine = if (dealtDeck.isEmpty()) {
            "「吃饭池仲未有私藏铺头喎～不如先切去 $totalCatalogCount 款菜色抽一签？」"
        } else {
            "「${countWord}张灵签洗好晒，凭第一眼缘分抽一张！」"
        }

        _uiState.update { prev ->
            prev.copy(
                isLoading = false,
                source = source,
                selectedCuisine = cuisine,
                totalCatalogCount = totalCatalogCount,
                activePoolCount = poolCount,
                savedPoolCount = savedPoolSize,
                customDishes = customDishes,
                deck = dealtDeck,
                dealId = prev.dealId + 1,
                selectedIndex = null,
                peekedIndex = null,
                peekedDishName = null,
                coupleSignSubtitle = signSubtitle,
                participantLabel = participantLabel,
                mascotCommentary = idleLine,
                rerollCount = if (prev.isConfirmed) 0 else if (countAsReroll) prev.rerollCount + 1 else prev.rerollCount,
                isConfirmed = false,
                showMoreSearchSheet = false
            )
        }
    }

    private fun buildCustomDishes(): List<FanCatalogDish> {
        return categoriesById.values
            .filter { !it.isSystemPreset && it.parentId != null && it.enabled && it.id !in FanDrawCatalog.allDishIds }
            .sortedByDescending { it.createdAt }
            .map { cat ->
                FanCatalogDish(
                    categoryId = cat.id,
                    name = cat.name,
                    group = FanCuisineGroup.fromCustomCategoryId(cat.id, cat.parentId),
                    highlightTag = "自加私房菜",
                    isCustom = true
                )
            }
    }

    private fun filteredDishesFor(cuisine: FanCuisineGroup): List<FanCatalogDish> {
        val merged = FanDrawCatalog.allDishes + buildCustomDishes()
        val rawGroup = if (cuisine == FanCuisineGroup.ALL) merged else merged.filter { it.group == cuisine }
        return rawGroup.filter { dish ->
            val dbCat = categoriesById[dish.categoryId]
            val catEnabled = dbCat?.enabled ?: true
            catEnabled && dish.categoryId !in hardExcludedCategoryIds
        }.ifEmpty { rawGroup }
    }

    private fun formatOptionBadge(option: SavedOption): String {
        val colls = collectionsByOption[option.id].orEmpty()
        val listLabel = when {
            CollectionType.FREQUENT in colls -> "常吃"
            CollectionType.WANT_TO_TRY in colls -> "待尝试"
            CollectionType.VISITED in colls -> "吃过"
            CollectionType.TAKEOUT in colls -> "外卖"
            CollectionType.HOME_COOK in colls -> "在家做"
            else -> "吃饭池"
        }
        val area = option.areaText?.trim()?.takeIf { it.isNotEmpty() }
        return if (area != null) "$listLabel · $area" else listLabel
    }

    private fun <T> weightedSampleWithoutReplacement(
        items: List<T>,
        count: Int,
        weightOf: (T) -> Double
    ): List<T> {
        if (items.size <= count) return items.shuffled()
        val pool = items.toMutableList()
        val result = ArrayList<T>(count)
        repeat(count) {
            val totalWeight = pool.sumOf { weightOf(it).coerceAtLeast(0.05) }
            var r = Random.nextDouble() * totalWeight
            var pickedIdx = pool.lastIndex
            for (i in pool.indices) {
                r -= weightOf(pool[i]).coerceAtLeast(0.05)
                if (r <= 0.0) {
                    pickedIdx = i
                    break
                }
            }
            result += pool.removeAt(pickedIdx)
        }
        return result
    }

    private fun chineseCountWord(n: Int): String = when (n) {
        1 -> "一"
        2 -> "两"
        3 -> "三"
        4 -> "四"
        5 -> "五"
        6 -> "六"
        else -> "七"
    }

    // ── 抽签 & 偷睇余牌 & 接签确认 ──

    fun onTapCard(index: Int) {
        val state = _uiState.value
        val item = state.deck.getOrNull(index) ?: return
        if (state.isConfirmed) return

        // 已锁定第一张后点其余暗牌 → 触发「偷睇余牌」彩蛋
        if (state.selectedIndex != null && state.selectedIndex != index) {
            _uiState.update {
                it.copy(
                    peekedIndex = index,
                    peekedDishName = item.name,
                    peekTriggerId = it.peekTriggerId + 1,
                    mascotCommentary = "「偷偷睇咗眼咋，第一支灵签先至最灵㗎～」"
                )
            }
            return
        }

        if (state.selectedIndex == index) return

        _uiState.update {
            it.copy(
                selectedIndex = index,
                peekedIndex = null,
                peekedDishName = null,
                particleBurstId = it.particleBurstId + 1,
                mascotCommentary = "「哇！抽中上上食签【${item.name}】，天意指路呀～」"
            )
        }
    }

    fun dismissPeek() {
        _uiState.update { it.copy(peekedIndex = null, peekedDishName = null) }
    }

    /**
     * 点「接签开餐 →」：
     * - 若尚未抽牌，自动帮抽正中间有缘签揭晓；
     * - 若已揭晓，单事务记入历史记录并切换至「已接食签」一键搜店承接页。
     */
    fun confirmSlip() {
        val state = _uiState.value
        if (state.deck.isEmpty() || state.isConfirmed) return

        if (state.selectedIndex == null) {
            onTapCard(state.deck.size / 2)
            return
        }

        val slip = state.selectedSlip ?: return
        val query = SearchQueryBuilder.build(slip.name, slip.areaText).query

        viewModelScope.launch {
            val now = System.currentTimeMillis()
            if (slip.isFromPool) {
                savedOptionRepository.setLastChosenAt(slip.id, now)
            }

            val sessionId = UUID.randomUUID().toString()
            val participants = activeParticipants().mapIndexed { index, profile ->
                SessionParticipant(
                    sessionId = sessionId,
                    personId = profile.id,
                    selectionOrder = index,
                    completed = true
                )
            }

            val session = if (slip.isFromPool) {
                DecisionSession(
                    id = sessionId,
                    decisionMode = DecisionMode.POOL_FIRST,
                    status = SessionStatus.COMPLETED,
                    startedAt = now,
                    completedAt = now,
                    selectedOptionId = slip.id,
                    rerollCount = state.rerollCount,
                    finalWeight = 100.0,
                    createdAt = now,
                    updatedAt = now
                )
            } else {
                DecisionSession(
                    id = sessionId,
                    decisionMode = DecisionMode.CATEGORY_FIRST,
                    status = SessionStatus.COMPLETED,
                    startedAt = now,
                    completedAt = now,
                    selectedCategoryId = slip.id,
                    rerollCount = state.rerollCount,
                    finalWeight = 100.0,
                    createdAt = now,
                    updatedAt = now
                )
            }

            sessionRepository.completePoolDecision(session, participants)

            _uiState.update {
                it.copy(
                    isConfirmed = true,
                    searchQuery = query,
                    particleBurstId = it.particleBurstId + 1,
                    mascotCommentary = "「食签落定唔准反悔啦！快啲去下面拣个平台睇吓附近边间免排队～」"
                )
            }
        }
    }

    // ── 平台搜店与复制承接 ──

    fun onLaunchPlatform(platform: SearchPlatform) {
        val query = _uiState.value.searchQuery
        if (query.isBlank()) return
        val result = platformSearchLauncher.launch(platform, query)
        _uiState.update { it.copy(feedbackMessage = result.message) }
    }

    fun onCopyDishQuery() {
        val query = _uiState.value.searchQuery
        if (query.isBlank()) return
        val result = searchLauncher.copyQuery(query)
        _uiState.update {
            it.copy(feedbackMessage = if (result.success) "已复制：$query" else result.message)
        }
    }

    fun openMoreSearchSheet() {
        _uiState.update { it.copy(showMoreSearchSheet = true) }
    }

    fun hideMoreSearchSheet() {
        _uiState.update { it.copy(showMoreSearchSheet = false) }
    }

    // ── 自定义加菜与管理（无需改库，直接写入 food_category 并自动参与备份/历史）──

    fun openAddDishDialog() {
        _uiState.update { it.copy(showAddDishDialog = true, addDishError = null) }
    }

    fun dismissAddDishDialog() {
        _uiState.update { it.copy(showAddDishDialog = false, addDishError = null) }
    }

    fun clearAddDishError() {
        if (_uiState.value.addDishError != null) {
            _uiState.update { it.copy(addDishError = null) }
        }
    }

    fun addCustomDish(rawName: String, group: FanCuisineGroup) {
        val name = rawName.trim()
        if (name.isEmpty()) {
            _uiState.update { it.copy(addDishError = "先输入你想加嘅菜名呀～") }
            return
        }
        if (name.length > 18) {
            _uiState.update { it.copy(addDishError = "菜名最多 18 个字～") }
            return
        }
        val targetGroup = if (group == FanCuisineGroup.ALL) FanCuisineGroup.CANTON else group
        val existsInBuiltIn = FanDrawCatalog.allDishes.any { it.name.equals(name, ignoreCase = true) }
        val existsInCustom = buildCustomDishes().any { it.name.equals(name, ignoreCase = true) }
        if (existsInBuiltIn || existsInCustom) {
            _uiState.update { it.copy(addDishError = "呢款菜色已经喺菜谱入面啦～") }
            return
        }

        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val id = "${FanCuisineGroup.CUSTOM_ID_PREFIX}${targetGroup.name.lowercase()}_${UUID.randomUUID().toString().take(8)}"
            foodCategoryRepository.upsert(
                FoodCategory(
                    id = id,
                    name = name,
                    parentId = targetGroup.defaultRootCategoryId,
                    sortOrder = 10_000 + (now % 100_000).toInt(),
                    enabled = true,
                    isSystemPreset = false,
                    createdAt = now,
                    updatedAt = now
                )
            )
            _uiState.update {
                it.copy(
                    showAddDishDialog = false,
                    addDishError = null,
                    feedbackMessage = "已加入「$name」到【${targetGroup.label}】灵签池"
                )
            }
        }
    }

    /** 软停用自定义菜色，既从抽签池移除又保留历史记录名称引用 */
    fun removeCustomDish(categoryId: String) {
        val name = categoriesById[categoryId]?.name
        viewModelScope.launch {
            foodCategoryRepository.setEnabled(categoryId, false)
            _uiState.update {
                it.copy(feedbackMessage = name?.let { n -> "已移除「$n」" } ?: "已移除自定义菜色")
            }
        }
    }

    fun consumeFeedbackMessage() {
        _uiState.update { it.copy(feedbackMessage = null) }
    }

    companion object {
        const val MAX_FAN_CARDS = 7
    }
}
