package uz.hamyon.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import uz.hamyon.app.data.ThemeMode

@Immutable
data class HamyonColors(
    val bg: Color,
    val card: Color,
    val fg: Color,
    val muted: Color,
    val line: Color,
    val accent: Color,
    val onAccent: Color,
    val accentBg: Color,
    val income: Color,
    val expense: Color,
    val chip: Color,
    val warn: Color,
    val warnBg: Color,
    val bad: Color,
    val badBg: Color,
)

val LightColors = HamyonColors(
    bg = Color(0xFFF4F5F7), card = Color(0xFFFFFFFF), fg = Color(0xFF111827), muted = Color(0xFF5B6472),
    line = Color(0xFFE4E7EC), accent = Color(0xFF0E7C66), onAccent = Color(0xFFFFFFFF), accentBg = Color(0xFFE2F1EC),
    income = Color(0xFF15803D), expense = Color(0xFFC2410C), chip = Color(0xFFEDEFF2),
    warn = Color(0xFFB45309), warnBg = Color(0xFFFEF3C7), bad = Color(0xFFDC2626), badBg = Color(0xFFFEE2E2),
)

val DarkColors = HamyonColors(
    bg = Color(0xFF0D1015), card = Color(0xFF171B22), fg = Color(0xFFF2F4F7), muted = Color(0xFFA3ABB8),
    line = Color(0xFF272D37), accent = Color(0xFF3CCBA8), onAccent = Color(0xFF05231C), accentBg = Color(0xFF12352E),
    income = Color(0xFF4ADE80), expense = Color(0xFFFB923C), chip = Color(0xFF232933),
    warn = Color(0xFFFBBF24), warnBg = Color(0xFF3A2C0A), bad = Color(0xFFF87171), badBg = Color(0xFF3D1618),
)

val LocalHamyonColors = staticCompositionLocalOf { LightColors }

object Hamyon {
    val colors: HamyonColors
        @Composable get() = LocalHamyonColors.current
}

private val AppTypography = Typography().let { t ->
    t.copy(
        headlineMedium = t.headlineMedium.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp),
        headlineSmall = t.headlineSmall.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.4).sp),
        titleLarge = t.titleLarge.copy(fontWeight = FontWeight.Bold),
        titleMedium = t.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    )
}

val AmountStyle = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 32.sp, letterSpacing = (-0.8).sp)

@Composable
fun isDark(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

@Composable
fun HamyonTheme(dark: Boolean, content: @Composable () -> Unit) {
    val c = if (dark) DarkColors else LightColors
    val scheme = if (dark) {
        darkColorScheme(
            primary = c.accent, onPrimary = c.onAccent, primaryContainer = c.accentBg, onPrimaryContainer = c.fg,
            secondary = c.accent, onSecondary = c.onAccent, secondaryContainer = c.accentBg, onSecondaryContainer = c.fg,
            background = c.bg, onBackground = c.fg, surface = c.card, onSurface = c.fg,
            surfaceVariant = c.chip, onSurfaceVariant = c.muted, surfaceContainer = c.card,
            surfaceContainerHigh = c.card, surfaceContainerHighest = c.chip, surfaceContainerLow = c.card,
            outline = c.line, outlineVariant = c.line, error = c.bad,
        )
    } else {
        lightColorScheme(
            primary = c.accent, onPrimary = c.onAccent, primaryContainer = c.accentBg, onPrimaryContainer = c.fg,
            secondary = c.accent, onSecondary = c.onAccent, secondaryContainer = c.accentBg, onSecondaryContainer = c.fg,
            background = c.bg, onBackground = c.fg, surface = c.card, onSurface = c.fg,
            surfaceVariant = c.chip, onSurfaceVariant = c.muted, surfaceContainer = c.card,
            surfaceContainerHigh = c.card, surfaceContainerHighest = c.chip, surfaceContainerLow = c.card,
            outline = c.line, outlineVariant = c.line, error = c.bad,
        )
    }
    CompositionLocalProvider(LocalHamyonColors provides c) {
        MaterialTheme(colorScheme = scheme, typography = AppTypography, content = content)
    }
}
