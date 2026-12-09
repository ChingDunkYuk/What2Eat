package com.what2eat.core.designsystem.theme

import androidx.compose.ui.graphics.Color

/**
 * What2Eat 品牌色板 —— 「奶油橘 + 米白」温馨风。
 *
 * 设计基调：
 * - 主色：奶油橘（食欲感、温度感）
 * - 背景：米白暖调（非冷白）
 * - 辅助：暖棕 + 燕麦米色容器
 * - tertiary：鼠尾草绿（香草点缀，与 error 红区分度高）
 * - 深色模式：暖炭棕背景 + 亮橘主色，保持温馨感
 *
 * 注意：所有槽位（含 surfaceContainer 梯度 / outlineVariant / inverse 系）
 * 必须显式定义并传入 ColorScheme，否则会回落 Material3 紫色默认值造成"紫色泄漏"。
 */

// ── Light Theme（V5：暖奶油米杏 #FEF5EA + 纯白卡片 + 统一暖柿橘 #E8632B）──
val md_primary_light = Color(0xFFE8632B)
val on_primary_light = Color(0xFFFFFFFF)
val primary_container_light = Color(0xFFFDECE3)
val on_primary_container_light = Color(0xFFBD4919)

val secondary_light = Color(0xFF877668)
val on_secondary_light = Color(0xFFFFFFFF)
val secondary_container_light = Color(0xFFF7EBDD)
val on_secondary_container_light = Color(0xFF261E18)

val tertiary_light = Color(0xFFD98A2B)
val on_tertiary_light = Color(0xFFFFFFFF)
val tertiary_container_light = Color(0xFFFDF0DF)
val on_tertiary_container_light = Color(0xFF5C3506)

val background_light = Color(0xFFFEF5EA)
val on_background_light = Color(0xFF261E18)
val surface_light = Color(0xFFFEF5EA)
val on_surface_light = Color(0xFF261E18)
val surface_variant_light = Color(0xFFF7EBDD)
val on_surface_variant_light = Color(0xFF877668)

val error_light = Color(0xFFB3261E)
val on_error_light = Color(0xFFFFFFFF)
val error_container_light = Color(0xFFF9DEDC)
val on_error_container_light = Color(0xFF410E0B)

val outline_light = Color(0xFF877668)
val outline_variant_light = Color(0xFFF2E4D4)
val scrim_light = Color(0xFF000000)

val surface_tint_light = Color(0xFFE8632B)
val inverse_surface_light = Color(0xFF332922)
val inverse_on_surface_light = Color(0xFFFAF1E8)
val inverse_primary_light = Color(0xFFFFB695)

val surface_dim_light = Color(0xFFEDE0D1)
val surface_bright_light = Color(0xFFFFFFFF)
val surface_container_lowest_light = Color(0xFFFFFFFF)
val surface_container_low_light = Color(0xFFFFFAF4)
val surface_container_light = Color(0xFFF7EBDD)
val surface_container_high_light = Color(0xFFF2E4D4)
val surface_container_highest_light = Color(0xFFEBDAC7)

// ── Dark Theme（V5：深暖可可 #16120E + 卡片 #211B16 + 暖柿橘 #FF7B47）──
val md_primary_dark = Color(0xFFFF7B47)
val on_primary_dark = Color(0xFF3D1400)
val primary_container_dark = Color(0xFF4D220E)
val on_primary_container_dark = Color(0xFFFFA07A)

val secondary_dark = Color(0xFFD9C6B6)
val on_secondary_dark = Color(0xFF3B2E24)
val secondary_container_dark = Color(0xFF2B231C)
val on_secondary_container_dark = Color(0xFFF7F1EB)

val tertiary_dark = Color(0xFFF2B976)
val on_tertiary_dark = Color(0xFF422700)
val tertiary_container_dark = Color(0xFF3A2814)
val on_tertiary_container_dark = Color(0xFFFFDDB8)

val background_dark = Color(0xFF16120E)
val on_background_dark = Color(0xFFF7F1EB)
val surface_dark = Color(0xFF16120E)
val on_surface_dark = Color(0xFFF7F1EB)
val surface_variant_dark = Color(0xFF2B231C)
val on_surface_variant_dark = Color(0xFFA89A8E)

val error_dark = Color(0xFFF2B8B5)
val on_error_dark = Color(0xFF601410)
val error_container_dark = Color(0xFF8C1D18)
val on_error_container_dark = Color(0xFFF9DEDC)

val outline_dark = Color(0xFF9C8D80)
val outline_variant_dark = Color(0xFF332A23)
val scrim_dark = Color(0xFF000000)

val surface_tint_dark = Color(0xFFFF7B47)
val inverse_surface_dark = Color(0xFFF0E4D9)
val inverse_on_surface_dark = Color(0xFF2B221B)
val inverse_primary_dark = Color(0xFFE8632B)

val surface_dim_dark = Color(0xFF110D0A)
val surface_bright_dark = Color(0xFF3D332B)
val surface_container_lowest_dark = Color(0xFF211B16)
val surface_container_low_dark = Color(0xFF1D1713)
val surface_container_dark = Color(0xFF261F19)
val surface_container_high_dark = Color(0xFF302720)
val surface_container_highest_dark = Color(0xFF3B3129)
