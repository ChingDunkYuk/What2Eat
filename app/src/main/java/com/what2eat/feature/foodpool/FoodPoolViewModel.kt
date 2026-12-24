package com.what2eat.feature.foodpool

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.what2eat.domain.foodpool.FoodPoolFilter
import com.what2eat.domain.model.CollectionType
import com.what2eat.domain.model.ImportStatus
import com.what2eat.domain.model.SavedOption
import com.what2eat.domain.repository.SavedOptionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/** 池页筛选 Tab */
enum class PoolTab(val label: String) {
    ALL("全部"),
    FREQUENT("常吃"),
    VISITED("吃过"),
    WANT_TO_TRY("待尝试"),
    TAKEOUT("外卖"),
    HOME_COOK("在家做"),
    AVOIDED("踩雷"),
    NEEDS_REVIEW("待整理")
}

/** 池页排序方式 */
enum class PoolSort(val label: String) {
    RECENTLY_ADDED("最近添加"),
    RECENTLY_CHOSEN("最近吃过"),
    NAME("名称")
}

data class PoolTagChip(
    val name: String,
    val colorArgb: Int?
)

data class FoodPoolUiState(
    val isLoading: Boolean = true,
    val items: List<SavedOption> = emptyList(),
    val selectedTab: PoolTab = PoolTab.ALL,
    val sort: PoolSort = PoolSort.RECENTLY_ADDED,
    val query: String = "",
    /** v1.7.0：池页标签快捷筛选 */
    val availableTags: List<PoolTagChip> = emptyList(),
    val selectedTag: String? = null,
    /** V5：每张店铺卡展示的所属列表徽章与彩色标签 */
    val primaryBadgeByOption: Map<String, String> = emptyMap(),
    val tagsByOption: Map<String, List<PoolTagChip>> = emptyMap(),
    /** 全池可用总数 */
    val totalCount: Int = 0,
    /** 全池「待整理」数量（分享收件后待确认的选项），用于 Tab 角标提醒 */
    val reviewCount: Int = 0,
    /** v1.3.0：待整理多选整理模式（仅 NEEDS_REVIEW Tab 可进入） */
    val selectionMode: Boolean = false,
    val selectedIds: Set<String> = emptySet()
)

@HiltViewModel
class FoodPoolViewModel @Inject constructor(
    private val repository: SavedOptionRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(FoodPoolUiState())
    val uiState: StateFlow<FoodPoolUiState> = _uiState.asStateFlow()

    private val selectedTab = MutableStateFlow(PoolTab.ALL)
    private val sortMode = MutableStateFlow(PoolSort.RECENTLY_ADDED)
    private val queryFlow = MutableStateFlow("")
    private val selectedTagFlow = MutableStateFlow<String?>(null)
    private val selectionFlow = MutableStateFlow(SelectionState())

    init {
        observePool()
    }

    private data class SelectionState(
        val active: Boolean = false,
        val ids: Set<String> = emptySet()
    )

    private data class PoolDataSnapshot(
        val options: List<SavedOption>,
        val collectionsByOption: Map<String, Set<com.what2eat.domain.model.CollectionType>>,
        val tagsByOption: Map<String, List<String>>,
        val tagColors: Map<String, Int>
    )

    private data class PoolFilterSnapshot(
        val tab: PoolTab,
        val sort: PoolSort,
        val query: String,
        val selectedTag: String?
    )

    private fun observePool() {
        viewModelScope.launch {
            val dataFlow = combine(
                repository.observeAll().distinctUntilChanged(),
                repository.observeAllCollections().distinctUntilChanged(),
                repository.observeAllTags().distinctUntilChanged(),
                repository.observeTagColors().distinctUntilChanged()
            ) { options, collections, tagsByOption, tagColors ->
                val collectionsByOption = collections.groupBy { it.savedOptionId }
                    .mapValues { (_, list) -> list.map { it.collectionType }.toSet() }
                PoolDataSnapshot(options, collectionsByOption, tagsByOption, tagColors)
            }
            val filterFlow = combine(
                selectedTab,
                sortMode,
                queryFlow,
                selectedTagFlow
            ) { tab, sort, query, tag ->
                PoolFilterSnapshot(tab, sort, query, tag)
            }

            combine(dataFlow, filterFlow, selectionFlow) { data, filter, selection ->
                val (options, collectionsByOption, tagsMap, tagColors) = data
                val (tab, sort, query, selectedTag) = filter

                // 统计全池标签出现频次，按使用数降序、名称升序排列
                val tagCounts = mutableMapOf<String, Int>()
                tagsMap.values.flatten().forEach { tag ->
                    tagCounts[tag] = (tagCounts[tag] ?: 0) + 1
                }
                val availableTags = tagCounts.entries
                    .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
                    .map { PoolTagChip(name = it.key, colorArgb = tagColors[it.key]) }

                val effectiveTag = selectedTag?.takeIf { t -> availableTags.any { it.name == t } }

                val filtered = options
                    .filter { opt ->
                        FoodPoolFilter.matchesTab(
                            opt,
                            collectionsByOption[opt.id] ?: emptySet(),
                            tab.name
                        )
                    }
                    .filter { opt ->
                        FoodPoolFilter.matchesTag(
                            tagsMap[opt.id]?.toSet() ?: emptySet(),
                            effectiveTag
                        )
                    }
                    .filter { opt ->
                        FoodPoolFilter.matchesSearch(
                            opt,
                            tagsMap[opt.id]?.toSet() ?: emptySet(),
                            query
                        )
                    }
                    .let { list ->
                        when (sort) {
                            PoolSort.RECENTLY_ADDED ->
                                FoodPoolFilter.sort(list, FoodPoolFilter.SortMode.RECENTLY_ADDED)
                            PoolSort.RECENTLY_CHOSEN ->
                                FoodPoolFilter.sort(list, FoodPoolFilter.SortMode.RECENTLY_CHOSEN)
                            PoolSort.NAME ->
                                FoodPoolFilter.sort(list, FoodPoolFilter.SortMode.NAME)
                        }
                    }

                val primaryBadgeByOption = collectionsByOption.mapValues { (_, set) ->
                    set.firstOrNull()?.label ?: ""
                }.filterValues { it.isNotEmpty() }

                val chipTagsByOption = tagsMap.mapValues { (_, names) ->
                    names.map { n -> PoolTagChip(name = n, colorArgb = tagColors[n]) }
                }

                // 自动裁剪已失效的选中 ID，避免数据并发变更导致计数虚高
                val visibleIds = filtered.map { it.id }.toSet()
                val effectiveSelectedIds = if (selection.active) {
                    selection.ids.intersect(visibleIds)
                } else emptySet()

                FoodPoolUiState(
                    isLoading = false,
                    items = filtered,
                    selectedTab = tab,
                    sort = sort,
                    query = query,
                    availableTags = availableTags,
                    selectedTag = effectiveTag,
                    primaryBadgeByOption = primaryBadgeByOption,
                    tagsByOption = chipTagsByOption,
                    totalCount = options.count { it.importStatus != ImportStatus.NEEDS_REVIEW },
                    reviewCount = options.count { it.importStatus == ImportStatus.NEEDS_REVIEW },
                    selectionMode = selection.active,
                    selectedIds = effectiveSelectedIds
                )
            }.collect { state ->
                _uiState.value = state
            }
        }
    }

    fun selectTab(tab: PoolTab) {
        selectedTab.value = tab
        clearSelection()
    }

    // ── v1.3.0：待整理多选整理 ──

    /** 进入选择态（支持长按或点「批量」按钮进入） */
    fun enterSelection(id: String? = null) {
        val initial = if (id != null) setOf(id) else emptySet()
        selectionFlow.value = SelectionState(active = true, ids = initial)
    }

    fun toggleSelection(id: String) {
        val cur = selectionFlow.value
        if (!cur.active) return
        val next = if (id in cur.ids) cur.ids - id else cur.ids + id
        selectionFlow.value = SelectionState(active = true, ids = next)
    }

    /** 全选当前可见列表（items 已是当前 Tab/搜索过滤结果） */
    fun selectAllVisible() {
        val cur = selectionFlow.value
        if (!cur.active) return
        selectionFlow.value = SelectionState(
            active = true,
            ids = _uiState.value.items.map { it.id }.toSet()
        )
    }

    fun clearSelection() {
        selectionFlow.value = SelectionState(active = false, ids = emptySet())
    }

    /** 单条快速整理入库：一步完成改名/补商圈 + 归入目标列表 + 标记整理完成 */
    fun reviewAndComplete(
        optionId: String,
        newName: String,
        newArea: String,
        targetCollection: CollectionType,
        onDone: (savedName: String) -> Unit
    ) {
        val trimmedName = newName.trim()
        if (trimmedName.isEmpty()) return
        val trimmedArea = newArea.trim().takeIf { it.isNotEmpty() }
        viewModelScope.launch {
            runCatching {
                val existing = repository.getById(optionId) ?: return@launch
                val now = System.currentTimeMillis()
                repository.upsert(
                    existing.copy(
                        name = trimmedName,
                        areaText = trimmedArea,
                        importStatus = ImportStatus.COMPLETE,
                        updatedAt = now
                    )
                )
                val existingColls = repository.observeCollections(optionId).first().map { it.collectionType }.toSet()
                val nextColls = (existingColls - CollectionType.AVOIDED) + targetCollection
                repository.setCollections(optionId, nextColls)
            }
            onDone(trimmedName)
        }
    }

    /** 单条删除待整理项（若被历史引用则安全跳过） */
    fun deleteSingle(optionId: String, onDone: (deleted: Boolean) -> Unit) {
        viewModelScope.launch {
            val referenced = runCatching { repository.isReferencedByHistory(optionId) }.getOrDefault(false)
            if (referenced) {
                onDone(false)
            } else {
                runCatching { repository.deleteByIds(listOf(optionId)) }
                onDone(true)
            }
        }
    }

    /** 批量确认入库并归入目标列表，同时清空选择态 */
    fun batchCompleteSelected(
        targetCollection: CollectionType = CollectionType.WANT_TO_TRY,
        onDone: (count: Int) -> Unit = {}
    ) {
        val ids = _uiState.value.selectedIds.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            runCatching {
                for (id in ids) {
                    val existing = repository.observeCollections(id).first().map { it.collectionType }.toSet()
                    if (targetCollection !in existing) {
                        repository.setCollections(id, (existing - CollectionType.AVOIDED) + targetCollection)
                    }
                }
                repository.markCompleted(ids)
            }
            clearSelection()
            onDone(ids.size)
        }
    }

    /**
     * 批量删除：先过滤被历史引用项（与单删语义一致——被引用项物理删除不允许，
     * 跳过并汇总），其余物理删除（FK CASCADE 清关联）。
     */
    fun batchDeleteSelected(onDone: (deleted: Int, skipped: Int) -> Unit) {
        val ids = _uiState.value.selectedIds.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            val deletable = ids.filter { id ->
                runCatching { !repository.isReferencedByHistory(id) }.getOrDefault(false)
            }
            val skipped = ids.size - deletable.size
            runCatching { repository.deleteByIds(deletable) }
            clearSelection()
            onDone(deletable.size, skipped)
        }
    }

    fun setSort(sort: PoolSort) {
        sortMode.value = sort
    }

    fun onQueryChange(q: String) {
        queryFlow.value = q
    }

    fun clearQuery() {
        queryFlow.value = ""
    }

    /** v1.7.0：切换标签筛选（再次点击同一标签取消筛选） */
    fun selectTag(tag: String?) {
        selectedTagFlow.value = if (selectedTagFlow.value == tag) null else tag
    }
}