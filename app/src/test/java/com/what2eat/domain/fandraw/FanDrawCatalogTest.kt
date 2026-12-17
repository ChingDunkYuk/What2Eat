package com.what2eat.domain.fandraw

import com.what2eat.data.DefaultCategoryInitializer
import com.what2eat.domain.engine.CategoryRules
import com.what2eat.domain.model.FoodCategory
import com.what2eat.domain.repository.FoodCategoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 扇形灵签牌阵目录与内置分类增量同步单元测试。
 */
class FanDrawCatalogTest {

    private class FakeFoodCategoryRepository(
        initial: List<FoodCategory> = emptyList()
    ) : FoodCategoryRepository {
        private val flow = MutableStateFlow(initial)

        override fun observeAll(): Flow<List<FoodCategory>> = flow
        override fun observeEnabled(): Flow<List<FoodCategory>> =
            flow.map { list -> list.filter { it.enabled } }
        override fun observeByParent(parentId: String): Flow<List<FoodCategory>> =
            flow.map { list -> list.filter { it.parentId == parentId } }
        override suspend fun getById(id: String): FoodCategory? =
            flow.value.firstOrNull { it.id == id }
        override suspend fun upsert(category: FoodCategory) {
            insertAll(listOf(category))
        }
        override suspend fun setEnabled(id: String, enabled: Boolean) {
            flow.value = flow.value.map { if (it.id == id) it.copy(enabled = enabled) else it }
        }
        override suspend fun isInitialized(): Boolean = flow.value.isNotEmpty()
        override suspend fun insertAll(categories: List<FoodCategory>) {
            val map = flow.value.associateBy { it.id }.toMutableMap()
            for (c in categories) {
                map[c.id] = c
            }
            flow.value = map.values.toList()
        }

        fun snapshot(): List<FoodCategory> = flow.value
    }

    @Test
    fun `catalog contains 140 unique dishes across 8 groups`() {
        assertEquals(140, FanDrawCatalog.allDishes.size)
        assertEquals(140, FanDrawCatalog.allDishes.map { it.categoryId }.toSet().size)
        assertEquals(140, FanDrawCatalog.allDishes.map { it.name }.toSet().size)

        assertEquals(20, FanDrawCatalog.dishesForGroup(FanCuisineGroup.CANTON).size)
        assertEquals(16, FanDrawCatalog.dishesForGroup(FanCuisineGroup.REGIONAL).size)
        assertEquals(20, FanDrawCatalog.dishesForGroup(FanCuisineGroup.HOTPOT).size)
        assertEquals(20, FanDrawCatalog.dishesForGroup(FanCuisineGroup.NOODLE).size)
        assertEquals(12, FanDrawCatalog.dishesForGroup(FanCuisineGroup.SNACK).size)
        assertEquals(20, FanDrawCatalog.dishesForGroup(FanCuisineGroup.ASIAN).size)
        assertEquals(16, FanDrawCatalog.dishesForGroup(FanCuisineGroup.WESTERN).size)
        assertEquals(16, FanDrawCatalog.dishesForGroup(FanCuisineGroup.NIGHT).size)
    }

    @Test
    fun `custom category id resolves back to expected cuisine group`() {
        assertEquals(
            FanCuisineGroup.HOTPOT,
            FanCuisineGroup.fromCustomCategoryId("custom_fandraw_hotpot_12ab34cd", "category_hotpot")
        )
        assertEquals(
            FanCuisineGroup.SNACK,
            FanCuisineGroup.fromCustomCategoryId("custom_fandraw_snack_99887766", "category_dessert_drinks")
        )
        assertEquals(
            FanCuisineGroup.WESTERN,
            FanCuisineGroup.fromCustomCategoryId("legacy_custom_id", "category_light_meal")
        )
    }

    @Test
    fun `every catalog dish maps 1-to-1 to a preset FoodCategory and CategoryRules`() = runTest {
        val repo = FakeFoodCategoryRepository()
        val initializer = DefaultCategoryInitializer(repo)
        initializer.initializeIfNeeded()

        val presetsById = repo.snapshot().associateBy { it.id }
        // 所有内置预置 ID 唯一
        assertEquals(repo.snapshot().size, presetsById.size)

        for (dish in FanDrawCatalog.allDishes) {
            val category = presetsById[dish.categoryId]
            assertNotNull("缺少内置分类映射: ${dish.categoryId}", category)
            assertEquals(dish.name, category!!.name)
            assertNotNull("灵签菜色必须是二级分类: ${dish.categoryId}", category.parentId)

            // 规则引擎同样能正常解析元数据
            val ruleInfo = CategoryRules.infoFor(dish.categoryId)
            assertTrue(ruleInfo.supportedMealModes.isNotEmpty())
        }
    }

    @Test
    fun `upgrade incremental sync adds new presets without overwriting user disabled state`() = runTest {
        val legacyDisabledLuosi = FoodCategory(
            id = "category_noodle_luosi",
            name = "螺蛳粉",
            parentId = "category_noodles",
            sortOrder = 10,
            enabled = false,
            isSystemPreset = true
        )
        val customUserCategory = FoodCategory(
            id = "custom_private_kitchen",
            name = "阿晴私房菜",
            parentId = "category_chinese_dining",
            sortOrder = 999,
            enabled = true,
            isSystemPreset = false
        )
        val repo = FakeFoodCategoryRepository(listOf(legacyDisabledLuosi, customUserCategory))
        val initializer = DefaultCategoryInitializer(repo)

        initializer.initializeIfNeeded()

        val afterById = repo.snapshot().associateBy { it.id }
        // 新增预置（如广式早茶、顺德双皮奶）被自动补齐
        assertNotNull(afterById["category_dim_sum"])
        assertNotNull(afterById["category_dessert_double_skin_milk"])
        // 用户此前禁用的分类依然保持 enabled = false
        assertFalse(afterById["category_noodle_luosi"]!!.enabled)
        // 用户自定义分类完好保留
        assertEquals("阿晴私房菜", afterById["custom_private_kitchen"]?.name)
    }
}
