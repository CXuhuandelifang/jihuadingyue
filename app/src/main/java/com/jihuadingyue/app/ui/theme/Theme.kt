package com.jihuadingyue.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.jihuadingyue.app.data.preferences.AppThemeMode

val LocalIsDarkTheme = compositionLocalOf { false }

// 方案 C · 近景焦点舞台与叠层卡夹 —— 日间雾白舞台 & 夜间深邃午夜舞台 双态语义色板
val StageMistCanvas: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalIsDarkTheme.current) Color(0xFF090E17) else Color(0xFFEFF2F5)

val StagePureWhite: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalIsDarkTheme.current) Color(0xFF151F30) else Color(0xFFFFFFFF)

val StageInkPrimary: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalIsDarkTheme.current) Color(0xFFF1F5F9) else Color(0xFF0F172A)

val StageInkSecondary: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalIsDarkTheme.current) Color(0xFFCBD5E1) else Color(0xFF475569)

val StageInkMuted: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalIsDarkTheme.current) Color(0xFF94A3B8) else Color(0xFF64748B)

val StageHairline: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalIsDarkTheme.current) Color(0xFF26354D) else Color(0xFFE2E8F0)

val StageAxisLine: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalIsDarkTheme.current) Color(0xFF334155) else Color(0xFFCBD5E1)

val StageSubtleFill: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalIsDarkTheme.current) Color(0xFF1E2B40) else Color(0xFFF1F5F9)

val StageInputWell: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalIsDarkTheme.current) Color(0xFF0E1624) else Color(0xFFF6F8FB)

val StageDividerSoft: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalIsDarkTheme.current) Color(0xFF1E2A3D) else Color(0xFFF3F6F9)

val StageNavBarBg: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalIsDarkTheme.current) Color(0xFF0D1422) else Color(0xFFF5F7FA)

val StageNavIndicator: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalIsDarkTheme.current) Color(0xFF1E2E46) else Color(0xFFE6ECF2)

// 选中态胶囊 / 主按钮强调底色与前景色（日间深海蓝白字，夜间银霜白深字，保持高对比家族质感）
val StageAccentBg: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalIsDarkTheme.current) Color(0xFFE2E8F0) else Color(0xFF0F2342)

val StageAccentFg: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalIsDarkTheme.current) Color(0xFF0F172A) else Color(0xFFFFFFFF)

// 叠层物理卡夹专色（实体卡面本身保持深海蓝/墨青/岩灰，夜间叠层口袋略提亮宝蓝层次以拉开舞台景深）
val PocketNavyDeep = Color(0xFF0F2342)
val PocketSlateDeep = Color(0xFF1E293B)
val PocketSageDeep = Color(0xFF133A36)

val PocketLayeredBg: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalIsDarkTheme.current) Color(0xFF1B355C) else PocketNavyDeep

// 高辨识度语义强调色
val CoralAccent = Color(0xFFE5484D)

val CoralSoftBg: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalIsDarkTheme.current) Color(0xFF3A1620) else Color(0xFFFFF1F2)

val TrialAmberBg: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalIsDarkTheme.current) Color(0xFF38260D) else Color(0xFFFFFBEB)

val TrialAmberFg: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalIsDarkTheme.current) Color(0xFFFBBF24) else Color(0xFFB45309)

val HealthySoftBg: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalIsDarkTheme.current) Color(0xFF0D3326) else Color(0xFFECFDF5)

val UltramarinePrimary = Color(0xFF1E3A8A)
val TealPrimary = Color(0xFF0F172A)
val TealSecondary = Color(0xFF2563EB)
val IndigoAccent = Color(0xFF3451B2)

val AlertRed = CoralAccent
val WarningAmber = Color(0xFFD97706)
val HealthyGreen: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalIsDarkTheme.current) Color(0xFF34D399) else Color(0xFF059669)

private val SpotlightLightColorScheme = lightColorScheme(
    primary = Color(0xFF0F172A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE2E8F0),
    onPrimaryContainer = Color(0xFF0F172A),
    secondary = Color(0xFF3451B2),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0E7FF),
    onSecondaryContainer = Color(0xFF1E1B4B),
    tertiary = CoralAccent,
    background = Color(0xFFEFF2F5),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFF64748B),
    outline = Color(0xFFE2E8F0),
    error = CoralAccent
)

private val SpotlightDarkColorScheme = darkColorScheme(
    primary = Color(0xFFE2E8F0),
    onPrimary = Color(0xFF0F172A),
    primaryContainer = Color(0xFF1E2E46),
    onPrimaryContainer = Color(0xFFF1F5F9),
    secondary = Color(0xFF93C5FD),
    onSecondary = Color(0xFF0F172A),
    secondaryContainer = Color(0xFF1E3A5F),
    onSecondaryContainer = Color(0xFFE0F2FE),
    tertiary = CoralAccent,
    background = Color(0xFF090E17),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF151F30),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1E2B40),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF26354D),
    error = CoralAccent
)

@Composable
fun resolveIsDarkTheme(mode: AppThemeMode): Boolean {
    return when (mode) {
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
}

@Composable
fun JiHuaDingYueTheme(
    themeMode: AppThemeMode = AppThemeMode.LIGHT,
    fontScaleMultiplier: Float = 1.0f,
    content: @Composable () -> Unit
) {
    val isDark = resolveIsDarkTheme(themeMode)
    val baseDensity = LocalDensity.current
    val scaledDensity = remember(baseDensity, fontScaleMultiplier) {
        Density(
            density = baseDensity.density,
            fontScale = (baseDensity.fontScale * fontScaleMultiplier).coerceIn(0.80f, 1.45f)
        )
    }

    CompositionLocalProvider(
        LocalIsDarkTheme provides isDark,
        LocalDensity provides scaledDensity
    ) {
        MaterialTheme(
            colorScheme = if (isDark) SpotlightDarkColorScheme else SpotlightLightColorScheme,
            content = content
        )
    }
}
