package com.visionwild.igtracker.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * 主題感知的語意顏色。只有 surface/text 系列會隨深淺色切換；
 * accent、IG 漸層、status 顏色在兩個主題共用（夠鮮明、兩邊都讀得到）。
 *
 * 畫面用法：`val c = LocalAppColors.current` 然後 `c.surface` / `c.textPrimary` …
 */
@Immutable
data class AppColors(
    val surface: Color,         // App 背景（原 SurfaceDark）
    val surfaceCard: Color,     // 卡片背景（原 SurfaceCard）
    val surfaceElevated: Color, // 浮起元素背景（原 SurfaceElevated）
    val textPrimary: Color,
    val textSecondary: Color,
    val textDisabled: Color,
    val isDark: Boolean
)

val DarkAppColors = AppColors(
    surface = Color(0xFF1A1A2E),
    surfaceCard = Color(0xFF16213E),
    surfaceElevated = Color(0xFF0F3460),
    textPrimary = Color(0xFFEEEEEE),
    textSecondary = Color(0xFFBDBDBD),
    textDisabled = Color(0xFF757575),
    isDark = true
)

val LightAppColors = AppColors(
    surface = Color(0xFFF4F4F8),
    surfaceCard = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFE6E8F0),
    textPrimary = Color(0xFF1A1A2E),
    textSecondary = Color(0xFF5C5C6E),
    textDisabled = Color(0xFFA8A8B3),
    isDark = false
)

val LocalAppColors = staticCompositionLocalOf { DarkAppColors }
