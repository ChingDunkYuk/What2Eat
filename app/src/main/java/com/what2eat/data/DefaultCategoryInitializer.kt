package com.what2eat.data

import com.what2eat.domain.model.FoodCategory
import com.what2eat.domain.repository.FoodCategoryRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 默认餐饮分类初始化器。
 *
 * 首次启动时写入系统默认分类，使用固定 String ID。
 * v1.8.0 升级增强：支持版本升级增量同步——已初始化的老用户启动时自动补齐新增预置菜色，
 * 并同步系统预置展示名，同时完整保留用户已有的启用/禁用状态与自定义分类。
 */
@Singleton
class DefaultCategoryInitializer @Inject constructor(
    private val repository: FoodCategoryRepository
) {
    /**
     * 初始化或增量补齐系统默认分类。
     * 幂等安全调用，不会覆盖用户对已有分类的 enabled 开关。
     */
    suspend fun initializeIfNeeded() {
        val now = System.currentTimeMillis()
        val defaultCategories = buildDefaultCategories(now)
        if (!repository.isInitialized()) {
            repository.insertAll(defaultCategories)
            return
        }

        val existingById = repository.observeAll().first().associateBy { it.id }
        val delta = defaultCategories.mapNotNull { preset ->
            val existing = existingById[preset.id]
            when {
                existing == null -> preset
                existing.isSystemPreset && existing.name != preset.name ->
                    existing.copy(name = preset.name, updatedAt = now)
                else -> null
            }
        }
        if (delta.isNotEmpty()) {
            repository.insertAll(delta)
        }
    }

    internal fun buildDefaultCategories(now: Long): List<FoodCategory> {
        val categories = mutableListOf<FoodCategory>()
        var sort = 0

        // ── 一级分类 ID 常量 ──
        val idChineseDining = "category_chinese_dining"
        val idHotpot = "category_hotpot"
        val idBbq = "category_bbq"
        val idNoodles = "category_noodles"
        val idRiceFastFood = "category_rice_fast_food"
        val idAsianCuisine = "category_asian_cuisine"
        val idWesternCuisine = "category_western_cuisine"
        val idLightMeal = "category_light_meal"
        val idDessertDrinks = "category_dessert_drinks"
        val idHomeCooking = "category_home_cooking"

        // ── 一级分类 ──
        val rootCategories = listOf(
            idChineseDining to "中式正餐",
            idHotpot to "火锅",
            idBbq to "烧烤与烤肉",
            idNoodles to "粉面",
            idRiceFastFood to "米饭与快餐",
            idAsianCuisine to "亚洲料理",
            idWesternCuisine to "西式料理",
            idLightMeal to "轻食",
            idDessertDrinks to "甜品与饮品",
            idHomeCooking to "在家解决"
        )

        for ((id, name) in rootCategories) {
            categories.add(
                FoodCategory(
                    id = id,
                    name = name,
                    parentId = null,
                    sortOrder = sort++,
                    enabled = true,
                    isSystemPreset = true,
                    createdAt = now,
                    updatedAt = now
                )
            )
        }

        // ── 二级分类（兼容全部原有 ID + 扩充 72 款灵签精选菜色）──

        // 中式正餐
        val chineseDiningChildren = listOf(
            "category_cantonese" to "粤菜",
            "category_dim_sum" to "广式早茶",
            "category_hk_style" to "茶餐厅",
            "category_roast_meat" to "烧腊双拼",
            "category_chaoshan" to "潮汕菜",
            "category_shunde" to "顺德菜",
            "category_hakka" to "客家菜",
            "category_rice_roll_soup" to "肠粉炖汤",
            "category_seafood_congee" to "砂锅海鲜粥",
            "category_pork_offal_congee" to "猪杂粥",
            "category_canton_soup" to "老火靓汤",
            "category_sichuan" to "川菜",
            "category_hunan" to "湘菜",
            "category_northeast" to "东北菜",
            "category_stir_fry" to "小炒"
        )
        categories.addAll(childrenOf(idChineseDining, chineseDiningChildren, sort, now).also { sort += it.size })

        // 火锅
        val hotpotChildren = listOf(
            "category_hotpot_chaoshan_beef" to "潮汕牛肉火锅",
            "category_hotpot_sichuan" to "川渝牛油火锅",
            "category_hotpot_coconut_chicken" to "椰子鸡",
            "category_hotpot_pork_stomach" to "猪肚鸡",
            "category_hotpot_sauna_chicken" to "顺德桑拿鸡",
            "category_hotpot_canton" to "广式打边炉",
            "category_hotpot_chicken_pot" to "重庆鸡煲",
            "category_hotpot_beef_offal" to "炭炉牛杂煲",
            "category_hotpot_frog_fish" to "美蛙鱼头锅",
            "category_hotpot_sauerkraut_fish" to "酸菜鱼",
            "category_hotpot_grilled_fish" to "烤鱼",
            "category_hotpot_skewer" to "串串香"
        )
        categories.addAll(childrenOf(idHotpot, hotpotChildren, sort, now).also { sort += it.size })

        // 烧烤与烤肉
        val bbqChildren = listOf(
            "category_bbq_grill" to "炭火烧烤",
            "category_bbq_grilled_meat" to "烤肉",
            "category_bbq_yakitori" to "日式烧鸟",
            "category_bbq_korean" to "韩式烤肉",
            "category_bbq_marinated_seafood" to "潮汕生腌",
            "category_bbq_crayfish" to "小龙虾"
        )
        categories.addAll(childrenOf(idBbq, bbqChildren, sort, now).also { sort += it.size })

        // 粉面
        val noodleChildren = listOf(
            "category_noodle_wonton" to "云吞面",
            "category_noodle_brisket" to "牛腩面",
            "category_noodle_beef" to "兰州牛肉面",
            "category_noodle_japanese_ramen" to "日式拉面",
            "category_noodle_luosi" to "螺蛳粉",
            "category_noodle_guilin" to "桂林米粉",
            "category_noodle_malatang" to "川味麻辣烫",
            "category_noodle_chongqing" to "重庆小面",
            "category_noodle_reganmian" to "武汉热干面",
            "category_noodle_zhajiang" to "北京炸酱面",
            "category_noodle_sour_spicy" to "酸辣粉"
        )
        categories.addAll(childrenOf(idNoodles, noodleChildren, sort, now).also { sort += it.size })

        // 米饭与快餐
        val riceFastFoodChildren = listOf(
            "category_rice_claypot" to "腊味煲仔饭",
            "category_rice_pork_trotter" to "隆江猪脚饭",
            "category_rice_poached_chicken" to "白切鸡饭",
            "category_rice_braised_chicken" to "黄焖鸡米饭",
            "category_rice_braised_pork" to "卤肉饭",
            "category_rice_fried" to "蛋炒饭",
            "category_fast_food_mala_pot" to "麻辣香锅",
            "category_fast_food_hamburger" to "手工汉堡",
            "category_fast_food_fried_chicken" to "韩式炸鸡",
            "category_fast_food_shaxian" to "沙县小吃",
            "category_fast_food_convenience_store" to "便利店"
        )
        categories.addAll(childrenOf(idRiceFastFood, riceFastFoodChildren, sort, now).also { sort += it.size })

        // 亚洲料理
        val asianChildren = listOf(
            "category_japanese" to "日料",
            "category_japanese_sushi" to "寿司刺身",
            "category_japanese_sukiyaki" to "寿喜烧",
            "category_japanese_curry" to "日式咖喱饭",
            "category_japanese_unagi" to "鳗鱼饭",
            "category_korean" to "韩式料理",
            "category_korean_army_stew" to "韩式部队锅",
            "category_thai" to "泰式冬阴功",
            "category_vietnamese" to "越南河粉",
            "category_asian_bak_kut_teh" to "肉骨茶"
        )
        categories.addAll(childrenOf(idAsianCuisine, asianChildren, sort, now).also { sort += it.size })

        // 西式料理
        val westernChildren = listOf(
            "category_western_pizza" to "意式披萨",
            "category_western_steak" to "煎牛排",
            "category_western_pasta" to "奶油意面",
            "category_western_taco" to "墨西哥Taco",
            "category_western_brunch" to "早午餐",
            "category_western_baked_rice" to "焗饭意粉"
        )
        categories.addAll(childrenOf(idWesternCuisine, westernChildren, sort, now).also { sort += it.size })

        // 轻食
        val lightMealChildren = listOf(
            "category_light_meal_salad" to "轻食沙拉",
            "category_light_meal_poke" to "Poke波奇饭",
            "category_light_meal_bagel" to "贝果三明治"
        )
        categories.addAll(childrenOf(idLightMeal, lightMealChildren, sort, now).also { sort += it.size })

        // 甜品与饮品
        val dessertDrinkChildren = listOf(
            "category_dessert_tongsui" to "广式糖水",
            "category_dessert_double_skin_milk" to "顺德双皮奶",
            "category_dessert_taro_ball" to "芋圆仙草",
            "category_drink_lemon_tea" to "手打柠檬茶",
            "category_dessert_cake" to "蛋糕甜品",
            "category_snack_takoyaki" to "章鱼小丸子",
            "category_snack_grilled_cold_noodle" to "东北烤冷面"
        )
        categories.addAll(childrenOf(idDessertDrinks, dessertDrinkChildren, sort, now).also { sort += it.size })

        // 在家解决
        val homeCookingChildren = listOf(
            "category_home_cooked_noodles" to "煮面",
            "category_home_stir_fry" to "简单炒菜",
            "category_home_hotpot" to "自己煮火锅",
            "category_home_frozen" to "速冻食品",
            "category_home_clear_fridge" to "清冰箱"
        )
        categories.addAll(childrenOf(idHomeCooking, homeCookingChildren, sort, now).also { sort += it.size })

        return categories
    }

    private fun childrenOf(
        parentId: String,
        children: List<Pair<String, String>>,
        startSort: Int,
        now: Long
    ): List<FoodCategory> {
        return children.mapIndexed { index, (id, name) ->
            FoodCategory(
                id = id,
                name = name,
                parentId = parentId,
                sortOrder = startSort + index,
                enabled = true,
                isSystemPreset = true,
                createdAt = now,
                updatedAt = now
            )
        }
    }
}
