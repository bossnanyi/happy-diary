package com.java.myapplication.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.java.myapplication.data.settings.ThemeMode

/**
 * v4.0 主题：薄荷绿品牌色 + 完整浅色/深色方案 + 可选 Material You 动态色。
 * 组件一律使用 MaterialTheme.colorScheme 角色色，不再硬编码白色/灰色
 * （旧版全硬编码导致无深色模式、对比度不足）。
 */
val Mint = Color(0xFF2F9E93)
val MintBright = Color(0xFF5DBEB5)

private val LightColors = lightColorScheme(
    primary = Color(0xFF177E74),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC9F2EC),
    onPrimaryContainer = Color(0xFF00332E),
    secondary = Color(0xFF8A5A2B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE3C2),
    onSecondaryContainer = Color(0xFF3A2503),
    tertiary = Color(0xFF5B5BD6),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE3E3FF),
    onTertiaryContainer = Color(0xFF17174D),
    background = Color(0xFFF7FAF9),
    onBackground = Color(0xFF171D1C),
    surface = Color(0xFFF7FAF9),
    onSurface = Color(0xFF171D1C),
    surfaceVariant = Color(0xFFDCE8E5),
    onSurfaceVariant = Color(0xFF3F4A48),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF1F6F5),
    surfaceContainer = Color(0xFFEBF2F0),
    surfaceContainerHigh = Color(0xFFE4ECEA),
    surfaceContainerHighest = Color(0xFFDEE7E5),
    outline = Color(0xFF6F7B79),
    outlineVariant = Color(0xFFC2CFCC),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF7AD8CC),
    onPrimary = Color(0xFF003730),
    primaryContainer = Color(0xFF00524A),
    onPrimaryContainer = Color(0xFFC9F2EC),
    secondary = Color(0xFFFFC98A),
    onSecondary = Color(0xFF4A2C00),
    secondaryContainer = Color(0xFF6B4210),
    onSecondaryContainer = Color(0xFFFFE3C2),
    tertiary = Color(0xFFC2C2FF),
    onTertiary = Color(0xFF2A2A7A),
    tertiaryContainer = Color(0xFF3F3FA3),
    onTertiaryContainer = Color(0xFFE3E3FF),
    background = Color(0xFF0F1514),
    onBackground = Color(0xFFE2E9E7),
    surface = Color(0xFF0F1514),
    onSurface = Color(0xFFE2E9E7),
    surfaceVariant = Color(0xFF3F4A48),
    onSurfaceVariant = Color(0xFFC2CFCC),
    surfaceContainerLowest = Color(0xFF0A0F0E),
    surfaceContainerLow = Color(0xFF171D1C),
    surfaceContainer = Color(0xFF1B2321),
    surfaceContainerHigh = Color(0xFF262E2C),
    surfaceContainerHighest = Color(0xFF303937),
    outline = Color(0xFF8A9693),
    outlineVariant = Color(0xFF3F4A48),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

/** 班次配色（浅/深各一套，保证文字对比度）。 */
object ShiftColors {
    val dayContainerLight = Color(0xFFFFF0C9)
    val dayContentLight = Color(0xFF7A4D00)
    val nightContainerLight = Color(0xFFDCE3FF)
    val nightContentLight = Color(0xFF26348A)
    val dayContainerDark = Color(0xFF5A4200)
    val dayContentDark = Color(0xFFFFE3A3)
    val nightContainerDark = Color(0xFF2E3A8A)
    val nightContentDark = Color(0xFFDCE3FF)
}

private val HappyShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

private val HappyTypography = Typography(
    headlineLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 38.sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 32.sp),
    headlineSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 28.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 19.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 24.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 16.sp)
)

@Composable
fun HappyTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val context = LocalContext.current
    val colors = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> DarkColors
        else -> LightColors
    }
    MaterialTheme(
        colorScheme = colors,
        typography = HappyTypography,
        shapes = HappyShapes,
        content = content
    )
}
