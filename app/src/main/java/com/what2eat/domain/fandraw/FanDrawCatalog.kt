package com.what2eat.domain.fandraw

/**
 * 扇形灵签牌阵 —— 8 大精选菜系分组与 140 款内置美味目录。
 *
 * 每一款菜色均与 [com.what2eat.data.DefaultCategoryInitializer] 中的系统预置 `categoryId` 一一对应，
 * 从而天然联动用户的分类长期偏好/硬排除、今日已吃防重、历史记录与首页「最近帮衬」。
 */
enum class FanCuisineGroup(
    val label: String,
    val defaultRootCategoryId: String
) {
    ALL("全部", "category_chinese_dining"),
    CANTON("粤港茶记", "category_chinese_dining"),
    REGIONAL("川湘地方菜", "category_chinese_dining"),
    HOTPOT("火锅鸡煲", "category_hotpot"),
    NOODLE("粉面快餐", "category_noodles"),
    SNACK("饺子小吃", "category_dessert_drinks"),
    ASIAN("日韩东南亚", "category_asian_cuisine"),
    WESTERN("西式轻食", "category_western_cuisine"),
    NIGHT("烧烤糖水", "category_bbq");

    companion object {
        val selectableGroups: List<FanCuisineGroup> = entries.filter { it != ALL }

        fun fromCustomCategoryId(categoryId: String, parentId: String?): FanCuisineGroup {
            if (categoryId.startsWith(CUSTOM_ID_PREFIX)) {
                val rest = categoryId.removePrefix(CUSTOM_ID_PREFIX)
                val groupKey = rest.substringBefore('_').uppercase()
                entries.firstOrNull { it != ALL && it.name == groupKey }?.let { return it }
            }
            return when (parentId) {
                "category_hotpot" -> HOTPOT
                "category_bbq" -> NIGHT
                "category_noodles", "category_rice_fast_food" -> NOODLE
                "category_asian_cuisine" -> ASIAN
                "category_western_cuisine", "category_light_meal" -> WESTERN
                "category_dessert_drinks" -> SNACK
                else -> CANTON
            }
        }

        const val CUSTOM_ID_PREFIX = "custom_fandraw_"
    }
}

data class FanCatalogDish(
    val categoryId: String,
    val name: String,
    val group: FanCuisineGroup,
    val highlightTag: String,
    val isCustom: Boolean = false
)

data class FanFortuneVerse(
    val slipNumber: String,
    val yi: String,
    val ji: String,
    val poem: String
)

object FanDrawCatalog {

    /**
     * 140 款内置灵签精选菜色（8 大分组：20 + 16 + 20 + 20 + 12 + 20 + 16 + 16 = 140）
     */
    val allDishes: List<FanCatalogDish> = listOf(
        // ── 1. 粤港茶记（20 款）──
        FanCatalogDish("category_dim_sum", "广式早茶", FanCuisineGroup.CANTON, "一盅两件"),
        FanCatalogDish("category_hk_style", "茶餐厅", FanCuisineGroup.CANTON, "冻柠茶绝配"),
        FanCatalogDish("category_roast_meat", "烧腊双拼", FanCuisineGroup.CANTON, "蜜汁斩料"),
        FanCatalogDish("category_chaoshan", "潮汕菜", FanCuisineGroup.CANTON, "地道鲜味"),
        FanCatalogDish("category_shunde", "顺德菜", FanCuisineGroup.CANTON, "食在顺德"),
        FanCatalogDish("category_hakka", "客家菜", FanCuisineGroup.CANTON, "咸香下饭"),
        FanCatalogDish("category_rice_claypot", "腊味煲仔饭", FanCuisineGroup.CANTON, "金黄锅巴"),
        FanCatalogDish("category_rice_roll_soup", "肠粉炖汤", FanCuisineGroup.CANTON, "滑溜暖胃"),
        FanCatalogDish("category_seafood_congee", "砂锅海鲜粥", FanCuisineGroup.CANTON, "鲜甜绵密"),
        FanCatalogDish("category_pork_offal_congee", "猪杂粥", FanCuisineGroup.CANTON, "滚烫生滚"),
        FanCatalogDish("category_rice_poached_chicken", "白切鸡饭", FanCuisineGroup.CANTON, "姜葱灵魂"),
        FanCatalogDish("category_noodle_wonton", "云吞面", FanCuisineGroup.CANTON, "弹牙竹升面"),
        FanCatalogDish("category_noodle_brisket", "牛腩面", FanCuisineGroup.CANTON, "柱侯浓香"),
        FanCatalogDish("category_canton_soup", "老火靓汤", FanCuisineGroup.CANTON, "滋润养胃"),
        FanCatalogDish("category_canton_zhezhe", "啫啫煲", FanCuisineGroup.CANTON, "滋滋镬气"),
        FanCatalogDish("category_canton_beef_hofun", "干炒牛河", FanCuisineGroup.CANTON, "茶记必点"),
        FanCatalogDish("category_canton_shrimp_egg_rice", "滑蛋虾仁饭", FanCuisineGroup.CANTON, "嫩滑爆汁"),
        FanCatalogDish("category_canton_boat_congee", "艇仔粥", FanCuisineGroup.CANTON, "老广情怀"),
        FanCatalogDish("category_canton_salt_baked_chicken", "盐焗鸡", FanCuisineGroup.CANTON, "咸香入骨"),
        FanCatalogDish("category_canton_soy_chicken_rice", "豉油鸡饭", FanCuisineGroup.CANTON, "皮爽肉嫩"),

        // ── 2. 川湘地方菜（16 款）──
        FanCatalogDish("category_sichuan", "川菜", FanCuisineGroup.REGIONAL, "麻辣鲜香"),
        FanCatalogDish("category_hunan", "湘菜", FanCuisineGroup.REGIONAL, "猛火下饭"),
        FanCatalogDish("category_northeast", "东北菜", FanCuisineGroup.REGIONAL, "实在大份"),
        FanCatalogDish("category_stir_fry", "小炒", FanCuisineGroup.REGIONAL, "大排档烟火"),
        FanCatalogDish("category_sichuan_boiled_pork", "水煮肉片", FanCuisineGroup.REGIONAL, "红油滚烫"),
        FanCatalogDish("category_sichuan_maoxuewang", "毛血旺", FanCuisineGroup.REGIONAL, "料足过瘾"),
        FanCatalogDish("category_hunan_chili_pork", "辣椒炒肉", FanCuisineGroup.REGIONAL, "米饭杀手"),
        FanCatalogDish("category_hunan_fish_head", "剁椒鱼头", FanCuisineGroup.REGIONAL, "鲜辣拌面"),
        FanCatalogDish("category_northeast_guobaorou", "锅包肉", FanCuisineGroup.REGIONAL, "酸甜酥脆"),
        FanCatalogDish("category_jiangxi_stir_fry", "江西小炒", FanCuisineGroup.REGIONAL, "鲜辣带劲"),
        FanCatalogDish("category_yunnan_cuisine", "云南菜", FanCuisineGroup.REGIONAL, "山野鲜菌"),
        FanCatalogDish("category_guizhou_sour_fish", "贵州酸汤鱼", FanCuisineGroup.REGIONAL, "红酸开胃"),
        FanCatalogDish("category_xinjiang_dapanji", "新疆大盘鸡", FanCuisineGroup.REGIONAL, "皮带面绝配"),
        FanCatalogDish("category_jiangzhe_cuisine", "江浙本帮菜", FanCuisineGroup.REGIONAL, "浓油赤酱"),
        FanCatalogDish("category_northwest_cuisine", "西北菜", FanCuisineGroup.REGIONAL, "炭香豪爽"),
        FanCatalogDish("category_beijing_roast_duck", "北京烤鸭", FanCuisineGroup.REGIONAL, "酥皮卷饼"),

        // ── 3. 火锅鸡煲（20 款）──
        FanCatalogDish("category_hotpot_chaoshan_beef", "潮汕牛肉火锅", FanCuisineGroup.HOTPOT, "暖胃首选"),
        FanCatalogDish("category_hotpot_sichuan", "川渝牛油火锅", FanCuisineGroup.HOTPOT, "红汤沸腾"),
        FanCatalogDish("category_hotpot_coconut_chicken", "椰子鸡", FanCuisineGroup.HOTPOT, "清甜汤底"),
        FanCatalogDish("category_hotpot_pork_stomach", "猪肚鸡", FanCuisineGroup.HOTPOT, "胡椒暖身"),
        FanCatalogDish("category_hotpot_sauna_chicken", "顺德桑拿鸡", FanCuisineGroup.HOTPOT, "原汁鲜嫩"),
        FanCatalogDish("category_hotpot_canton", "广式打边炉", FanCuisineGroup.HOTPOT, "围炉慢叹"),
        FanCatalogDish("category_hotpot_chicken_pot", "重庆鸡煲", FanCuisineGroup.HOTPOT, "浓汁惹味"),
        FanCatalogDish("category_hotpot_beef_offal", "炭炉牛杂煲", FanCuisineGroup.HOTPOT, "街头烟火"),
        FanCatalogDish("category_hotpot_frog_fish", "美蛙鱼头锅", FanCuisineGroup.HOTPOT, "鲜辣过瘾"),
        FanCatalogDish("category_hotpot_sauerkraut_fish", "酸菜鱼", FanCuisineGroup.HOTPOT, "开胃下饭"),
        FanCatalogDish("category_hotpot_grilled_fish", "烤鱼", FanCuisineGroup.HOTPOT, "外焦里嫩"),
        FanCatalogDish("category_hotpot_skewer", "串串香", FanCuisineGroup.HOTPOT, "丰俭由人"),
        FanCatalogDish("category_hotpot_congee_base", "粥底火锅", FanCuisineGroup.HOTPOT, "顺德鲜滑"),
        FanCatalogDish("category_hotpot_fish_maw_chicken", "花胶鸡", FanCuisineGroup.HOTPOT, "金汤滋补"),
        FanCatalogDish("category_hotpot_guizhou_beef", "贵州酸汤牛肉锅", FanCuisineGroup.HOTPOT, "酸辣涮肉"),
        FanCatalogDish("category_hotpot_copper_lamb", "铜锅涮肉", FanCuisineGroup.HOTPOT, "麻酱炭火"),
        FanCatalogDish("category_hotpot_lamb_spine", "羊蝎子火锅", FanCuisineGroup.HOTPOT, "酱香啃骨"),
        FanCatalogDish("category_hotpot_simmer_pot", "三汁焖锅", FanCuisineGroup.HOTPOT, "浓酱鲜焖"),
        FanCatalogDish("category_hotpot_tomato_beef", "番茄牛腩锅", FanCuisineGroup.HOTPOT, "酸甜浓郁"),
        FanCatalogDish("category_hotpot_tomyum", "冬阴功火锅", FanCuisineGroup.HOTPOT, "泰式酸辣"),

        // ── 4. 粉面快餐（20 款）──
        FanCatalogDish("category_rice_pork_trotter", "隆江猪脚饭", FanCuisineGroup.NOODLE, "男人的浪漫"),
        FanCatalogDish("category_noodle_luosi", "螺蛳粉", FanCuisineGroup.NOODLE, "酸笋灵魂"),
        FanCatalogDish("category_noodle_guilin", "桂林米粉", FanCuisineGroup.NOODLE, "卤香爽滑"),
        FanCatalogDish("category_noodle_malatang", "川味麻辣烫", FanCuisineGroup.NOODLE, "自选快乐"),
        FanCatalogDish("category_fast_food_mala_pot", "麻辣香锅", FanCuisineGroup.NOODLE, "干香够味"),
        FanCatalogDish("category_noodle_beef", "兰州牛肉面", FanCuisineGroup.NOODLE, "一清二白"),
        FanCatalogDish("category_noodle_chongqing", "重庆小面", FanCuisineGroup.NOODLE, "麻辣鲜香"),
        FanCatalogDish("category_noodle_reganmian", "武汉热干面", FanCuisineGroup.NOODLE, "浓香麻酱"),
        FanCatalogDish("category_noodle_zhajiang", "北京炸酱面", FanCuisineGroup.NOODLE, "酱香浓郁"),
        FanCatalogDish("category_rice_braised_chicken", "黄焖鸡米饭", FanCuisineGroup.NOODLE, "汤汁拌饭"),
        FanCatalogDish("category_noodle_sour_spicy", "酸辣粉", FanCuisineGroup.NOODLE, "酸爽开胃"),
        FanCatalogDish("category_fast_food_shaxian", "沙县小吃", FanCuisineGroup.NOODLE, "稳阵实惠"),
        FanCatalogDish("category_rice_fried", "蛋炒饭", FanCuisineGroup.NOODLE, "镬气十足"),
        FanCatalogDish("category_rice_braised_pork", "卤肉饭", FanCuisineGroup.NOODLE, "胶质满满"),
        FanCatalogDish("category_noodle_crossing_bridge", "过桥米线", FanCuisineGroup.NOODLE, "滚汤鲜滑"),
        FanCatalogDish("category_noodle_intestine", "肥肠粉", FanCuisineGroup.NOODLE, "红油配锅盔"),
        FanCatalogDish("category_noodle_oil_splashed", "油泼面", FanCuisineGroup.NOODLE, "蒜香宽面"),
        FanCatalogDish("category_noodle_knife_cut", "刀削面", FanCuisineGroup.NOODLE, "筋道挂汁"),
        FanCatalogDish("category_noodle_stir_hofun", "炒河粉", FanCuisineGroup.NOODLE, "街头快炒"),
        FanCatalogDish("category_noodle_malaban", "麻辣拌", FanCuisineGroup.NOODLE, "干拌过瘾"),

        // ── 5. 饺子小吃（12 款）──
        FanCatalogDish("category_snack_dumpling", "水饺煎饺", FanCuisineGroup.SNACK, "薄皮大馅"),
        FanCatalogDish("category_snack_shengjian", "生煎包", FanCuisineGroup.SNACK, "爆汁脆底"),
        FanCatalogDish("category_snack_xiaolongbao", "小笼包", FanCuisineGroup.SNACK, "鲜汤一口"),
        FanCatalogDish("category_snack_wonton", "鲜肉馄饨", FanCuisineGroup.SNACK, "清汤暖心"),
        FanCatalogDish("category_snack_roujiamo_liangpi", "肉夹馍凉皮", FanCuisineGroup.SNACK, "三秦经典"),
        FanCatalogDish("category_snack_jianbing", "杂粮煎饼", FanCuisineGroup.SNACK, "薄脆加蛋"),
        FanCatalogDish("category_snack_boboji", "钵钵鸡", FanCuisineGroup.SNACK, "藤椒红油"),
        FanCatalogDish("category_snack_stinky_tofu", "臭豆腐", FanCuisineGroup.SNACK, "外酥里嫩"),
        FanCatalogDish("category_snack_shaopi", "烤苕皮", FanCuisineGroup.SNACK, "糯叽叽加料"),
        FanCatalogDish("category_snack_oden", "关东煮", FanCuisineGroup.SNACK, "暖手热汤"),
        FanCatalogDish("category_snack_night_soymilk", "潮汕夜豆浆", FanCuisineGroup.SNACK, "宵夜绝配"),
        FanCatalogDish("category_snack_egg_waffle", "鸡蛋仔", FanCuisineGroup.SNACK, "港式酥香"),

        // ── 6. 日韩东南亚（20 款）──
        FanCatalogDish("category_bbq_yakitori", "日式烧鸟", FanCuisineGroup.ASIAN, "微醺拍拖"),
        FanCatalogDish("category_japanese_sushi", "寿司刺身", FanCuisineGroup.ASIAN, "清爽鲜美"),
        FanCatalogDish("category_noodle_japanese_ramen", "日式拉面", FanCuisineGroup.ASIAN, "浓汤豚骨"),
        FanCatalogDish("category_japanese_sukiyaki", "寿喜烧", FanCuisineGroup.ASIAN, "甜酱裹蛋"),
        FanCatalogDish("category_japanese_curry", "日式咖喱饭", FanCuisineGroup.ASIAN, "温柔治愈"),
        FanCatalogDish("category_japanese_unagi", "鳗鱼饭", FanCuisineGroup.ASIAN, "蒲烧焦香"),
        FanCatalogDish("category_bbq_korean", "韩式烤肉", FanCuisineGroup.ASIAN, "滋滋飙油"),
        FanCatalogDish("category_fast_food_fried_chicken", "韩式炸鸡", FanCuisineGroup.ASIAN, "酥脆甜辣"),
        FanCatalogDish("category_korean_army_stew", "韩式部队锅", FanCuisineGroup.ASIAN, "芝士拉丝"),
        FanCatalogDish("category_thai", "泰式冬阴功", FanCuisineGroup.ASIAN, "酸辣椰香"),
        FanCatalogDish("category_vietnamese", "越南河粉", FanCuisineGroup.ASIAN, "青柠清爽"),
        FanCatalogDish("category_asian_bak_kut_teh", "肉骨茶", FanCuisineGroup.ASIAN, "南洋药膳香"),
        FanCatalogDish("category_japanese_tonkatsu", "日式炸猪排", FanCuisineGroup.ASIAN, "酥脆厚切"),
        FanCatalogDish("category_japanese_tempura", "天妇罗", FanCuisineGroup.ASIAN, "轻盈金黄"),
        FanCatalogDish("category_japanese_okonomiyaki", "大阪烧", FanCuisineGroup.ASIAN, "铁板鲜香"),
        FanCatalogDish("category_korean_bibimbap", "石锅拌饭", FanCuisineGroup.ASIAN, "焦香锅巴"),
        FanCatalogDish("category_korean_kimchi_stew", "韩式泡菜汤", FanCuisineGroup.ASIAN, "酸辣暖胃"),
        FanCatalogDish("category_asian_hainan_chicken", "海南鸡饭", FanCuisineGroup.ASIAN, "油饭三酱"),
        FanCatalogDish("category_asian_laksa", "新加坡叻沙", FanCuisineGroup.ASIAN, "椰浆咖喱香"),
        FanCatalogDish("category_thai_pad_kra_pao", "泰式打抛饭", FanCuisineGroup.ASIAN, "九层塔灵魂"),

        // ── 7. 西式轻食（16 款）──
        FanCatalogDish("category_fast_food_hamburger", "手工汉堡", FanCuisineGroup.WESTERN, "厚切爆汁"),
        FanCatalogDish("category_western_pizza", "意式披萨", FanCuisineGroup.WESTERN, "薄底芝香"),
        FanCatalogDish("category_western_steak", "煎牛排", FanCuisineGroup.WESTERN, "仪式感拉满"),
        FanCatalogDish("category_western_pasta", "奶油意面", FanCuisineGroup.WESTERN, "浓郁挂汁"),
        FanCatalogDish("category_western_taco", "墨西哥Taco", FanCuisineGroup.WESTERN, "莎莎清爽"),
        FanCatalogDish("category_light_meal_salad", "轻食沙拉", FanCuisineGroup.WESTERN, "无负担之选"),
        FanCatalogDish("category_light_meal_poke", "Poke波奇饭", FanCuisineGroup.WESTERN, "缤纷元气"),
        FanCatalogDish("category_light_meal_bagel", "贝果三明治", FanCuisineGroup.WESTERN, "韧香松软"),
        FanCatalogDish("category_western_brunch", "早午餐", FanCuisineGroup.WESTERN, "慵懒约会"),
        FanCatalogDish("category_western_baked_rice", "焗饭意粉", FanCuisineGroup.WESTERN, "焦香拉丝"),
        FanCatalogDish("category_western_fish_chips", "炸鱼薯条", FanCuisineGroup.WESTERN, "外脆里嫩"),
        FanCatalogDish("category_western_lasagna", "意式千层面", FanCuisineGroup.WESTERN, "肉酱芝士"),
        FanCatalogDish("category_western_roast_chicken", "美式烤鸡", FanCuisineGroup.WESTERN, "鲜嫩多汁"),
        FanCatalogDish("category_light_meal_panini", "帕尼尼", FanCuisineGroup.WESTERN, "热压香脆"),
        FanCatalogDish("category_light_meal_yogurt_bowl", "希腊酸奶碗", FanCuisineGroup.WESTERN, "低卡清新"),
        FanCatalogDish("category_light_meal_croissant", "可颂三明治", FanCuisineGroup.WESTERN, "黄油酥皮"),

        // ── 8. 烧烤糖水（16 款）──
        FanCatalogDish("category_bbq_grill", "炭火烧烤", FanCuisineGroup.NIGHT, "夜宵灵魂"),
        FanCatalogDish("category_bbq_marinated_seafood", "潮汕生腌", FanCuisineGroup.NIGHT, "鲜甜冰淇淋"),
        FanCatalogDish("category_bbq_crayfish", "小龙虾", FanCuisineGroup.NIGHT, "蒜蓉十三香"),
        FanCatalogDish("category_dessert_tongsui", "广式糖水", FanCuisineGroup.NIGHT, "清润回甘"),
        FanCatalogDish("category_dessert_double_skin_milk", "顺德双皮奶", FanCuisineGroup.NIGHT, "奶香嫩滑"),
        FanCatalogDish("category_dessert_taro_ball", "芋圆仙草", FanCuisineGroup.NIGHT, "Q弹清凉"),
        FanCatalogDish("category_snack_grilled_cold_noodle", "东北烤冷面", FanCuisineGroup.NIGHT, "酸甜解馋"),
        FanCatalogDish("category_snack_takoyaki", "章鱼小丸子", FanCuisineGroup.NIGHT, "木鱼花舞"),
        FanCatalogDish("category_drink_lemon_tea", "手打柠檬茶", FanCuisineGroup.NIGHT, "清爽解腻"),
        FanCatalogDish("category_dessert_cake", "蛋糕甜品", FanCuisineGroup.NIGHT, "甜蜜收尾"),
        FanCatalogDish("category_bbq_teppanyaki", "日式铁板烧", FanCuisineGroup.NIGHT, "现炒焦香"),
        FanCatalogDish("category_bbq_fried_skewers", "炸串", FanCuisineGroup.NIGHT, "刷酱解压"),
        FanCatalogDish("category_dessert_mango_pomelo", "杨枝甘露", FanCuisineGroup.NIGHT, "芒果西柚香"),
        FanCatalogDish("category_dessert_ginger_milk", "姜撞奶", FanCuisineGroup.NIGHT, "暖胃嫩滑"),
        FanCatalogDish("category_dessert_ice_jelly", "红糖冰粉", FanCuisineGroup.NIGHT, "冰凉解辣"),
        FanCatalogDish("category_dessert_souffle", "舒芙蕾", FanCuisineGroup.NIGHT, "云朵松饼")
    )

    val allDishIds: Set<String> = allDishes.map { it.categoryId }.toSet()

    fun dishesForGroup(group: FanCuisineGroup): List<FanCatalogDish> =
        if (group == FanCuisineGroup.ALL) allDishes else allDishes.filter { it.group == group }

    /** 7 支扇形灵签卡背编号 */
    val cardNumerals: List<String> = listOf("壹", "贰", "叁", "肆", "伍", "陆", "柒")

    /** 粤语上上食签签文库 */
    val fortuneVerses: List<FanFortuneVerse> = listOf(
        FanFortuneVerse(
            slipNumber = "第拾捌签",
            yi = "趁热大快朵颐",
            ji = "再问句随便啦",
            poem = "鲜香扑鼻热气腾，同心爱嘅人撑台脚最合时。"
        ),
        FanFortuneVerse(
            slipNumber = "第零柒签",
            yi = "即刻出发攞位",
            ji = "空肚纠结太耐",
            poem = "心水好味就在前，第一口落肚最治愈。"
        ),
        FanFortuneVerse(
            slipNumber = "第廿叁签",
            yi = "加份小食开心吓",
            ji = "临门一脚改主意",
            poem = "今日食运亨通，呢味稳阵又够正。"
        ),
        FanFortuneVerse(
            slipNumber = "第叁拾陆签",
            yi = "散步过去慢慢叹",
            ji = "饿住肚仔睇手机",
            poem = "平靓正兼备，食完心情靓足成晚。"
        ),
        FanFortuneVerse(
            slipNumber = "第拾贰签",
            yi = "叫杯冻饮配住食",
            ji = "睇住卡路里唔敢食",
            poem = "食得是福莫辜负，拍拖开餐最紧要尽兴。"
        ),
        FanFortuneVerse(
            slipNumber = "第零玖签",
            yi = "两个人分住试多几样",
            ji = "行到门口又话换间",
            poem = "缘分一抽即中，今晚就食呢餐唔使烦。"
        ),
        FanFortuneVerse(
            slipNumber = "第廿捌签",
            yi = "相机食先留个纪念",
            ji = "赶头赶命狼吞虎咽",
            poem = "烟火气里最温柔，慢嚼细叹好滋味。"
        ),
        FanFortuneVerse(
            slipNumber = "第伍拾贰签",
            yi = "听灵签指路直奔铺头",
            ji = "纠结评论区差评",
            poem = "胃口早已暗许，一啖落去烦恼全消。"
        )
    )
}
