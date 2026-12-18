package uz.tilqulf.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import uz.tilqulf.app.data.AppSettings
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Brend ranglari — ilova ikonkasidagi gradient va uchqundan olingan. */
object Brand {
    val Blue = Color(0xFF3D5AFE)
    val Indigo = Color(0xFF3949AB)
    val Violet = Color(0xFF5E35B1)
    val Amber = Color(0xFFFFB300)
    val Coral = Color(0xFFFF7043)

    /** Bosh sahifa “qahramon” kartasi va asosiy tugmalar foni. */
    val gradient: Brush get() = Brush.linearGradient(listOf(Blue, Indigo, Violet))
    val warmGradient: Brush get() = Brush.linearGradient(listOf(Amber, Coral))
}

private val LightColors = lightColorScheme(
    primary = Color(0xFF3949AB),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE1E4FF),
    onPrimaryContainer = Color(0xFF0E1A66),
    secondary = Color(0xFF5E35B1),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE4FF),
    onSecondaryContainer = Color(0xFF2A0F66),
    tertiary = Color(0xFFE65100),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE8CC),
    onTertiaryContainer = Color(0xFF4A1C00),
    background = Color(0xFFF6F7FC),
    onBackground = Color(0xFF181A26),
    surface = Color(0xFFF6F7FC),
    onSurface = Color(0xFF181A26),
    surfaceVariant = Color(0xFFE6E8F2),
    onSurfaceVariant = Color(0xFF4A4E62),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFF0F1F8),
    surfaceContainerHighest = Color(0xFFE9EBF4),
    outline = Color(0xFF7A7F96),
    outlineVariant = Color(0xFFD3D6E4),
    error = Color(0xFFC62828),
    errorContainer = Color(0xFFFFE1DE),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFB8C0FF),
    onPrimary = Color(0xFF14207A),
    primaryContainer = Color(0xFF2C3A9A),
    onPrimaryContainer = Color(0xFFE1E4FF),
    secondary = Color(0xFFD2BCFF),
    onSecondary = Color(0xFF3A1680),
    secondaryContainer = Color(0xFF4B2A99),
    onSecondaryContainer = Color(0xFFEDE4FF),
    tertiary = Color(0xFFFFB873),
    onTertiary = Color(0xFF4A2300),
    tertiaryContainer = Color(0xFF6B3500),
    onTertiaryContainer = Color(0xFFFFE8CC),
    background = Color(0xFF0F1220),
    onBackground = Color(0xFFE4E6F2),
    surface = Color(0xFF0F1220),
    onSurface = Color(0xFFE4E6F2),
    surfaceVariant = Color(0xFF2A2E42),
    onSurfaceVariant = Color(0xFFC3C6D8),
    surfaceContainerLowest = Color(0xFF0B0D18),
    surfaceContainerLow = Color(0xFF161A2B),
    surfaceContainer = Color(0xFF1A1E30),
    surfaceContainerHigh = Color(0xFF22273B),
    surfaceContainerHighest = Color(0xFF2B3046),
    outline = Color(0xFF8C90A6),
    outlineVariant = Color(0xFF3A3F55),
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF8C1D18),
)

val GoodColor = Color(0xFF2E7D32)
val BadColor = Color(0xFFC62828)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

private val AppTypography = Typography().let { t ->
    t.copy(
        headlineLarge = t.headlineLarge.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.5).sp),
        headlineMedium = t.headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.25).sp),
        headlineSmall = t.headlineSmall.copy(fontWeight = FontWeight.Bold),
        titleLarge = t.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = t.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = t.labelLarge.copy(fontWeight = FontWeight.SemiBold),
    )
}

/** Tanlangan mavzu (sozlamadan oʻqiladi; oʻzgarsa butun ilova darhol qayta chiziladi). */
object ThemeState {
    var mode by mutableIntStateOf(-1)
}

@Composable
fun TilQulfTheme(content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    if (ThemeState.mode < 0) ThemeState.mode = AppSettings(ctx).themeMode
    val dark = when (ThemeState.mode) {
        1 -> false
        2 -> true
        else -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        shapes = AppShapes,
        typography = AppTypography,
        content = content,
    )
}
