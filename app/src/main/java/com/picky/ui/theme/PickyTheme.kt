package com.picky.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Immutable
class Editorial(
    val paper: Color = Color(0xFFF8F7F4),
    val ink: Color = Color(0xFF202020),
    val muted: Color = Color(0xFF6B6965),
    val rule: Color = Color(0xFFE5E3DF),
    val accent: Color = Color(0xFFC94430),
    val remove: Color = Color(0xFFEF5350),
    val save: Color = Color(0xFF36B878),
    val star: Color = Color(0xFFF2B942),
    // Enabled glyphs on the tinted action disks, independent of edge feedback.
    val removeIcon: Color = Color(0xFFD33E39),
    val starIcon: Color = Color(0xFFA36C08),
    val saveIcon: Color = Color(0xFF188353),
    val selection: Color = Color(0xFFF9DAD9),
    val margin: androidx.compose.ui.unit.Dp = 22.dp,
    val gap: androidx.compose.ui.unit.Dp = 12.dp,
    val touchMin: androidx.compose.ui.unit.Dp = 48.dp,
    val actionSize: androidx.compose.ui.unit.Dp = 66.dp,
    val secondarySize: androidx.compose.ui.unit.Dp = 54.dp,
    val monthInset: androidx.compose.ui.unit.Dp = 7.dp,
    val monthRadius: androidx.compose.ui.unit.Dp = 12.dp,
    val elevation: androidx.compose.ui.unit.Dp = 0.dp,
    val corners: RoundedCornerShape = RoundedCornerShape(6.dp),
    val dust: Dust = Dust(),
    val icons: PickyIcons = PickyIcons(),
    val type: Typography = Typography(
        displayMedium = TextStyle(fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic,
            fontWeight = FontWeight.Bold, fontSize = 42.sp, letterSpacing = (-1.5).sp),
        headlineLarge = TextStyle(fontFamily = FontFamily.Serif, fontSize = 34.sp),
        titleLarge = TextStyle(fontSize = 21.sp, fontWeight = FontWeight.Medium),
        labelLarge = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Medium)
    )
)

@Immutable
class Dust(
    val intensity: Float = 1f,
    val minRadius: Float = 1.1f,
    val maxRadius: Float = 3.2f,
    val opacity: Float = .88f,
    val glowDepth: androidx.compose.ui.unit.Dp = 34.dp,
    val glowOpacity: Float = .18f
)

@Immutable
class PickyIcons(
    val undo: ImageVector = UndoIcon,
    val back: ImageVector = Icons.AutoMirrored.Outlined.ArrowBack,
    val trash: ImageVector = Icons.Outlined.Delete,
    val favorite: ImageVector = Icons.Outlined.Star,
    val keep: ImageVector = Icons.Outlined.Check
)

val LocalStyle = staticCompositionLocalOf { Editorial() }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PickyTheme(dark: Boolean, particles: Int, content: @Composable () -> Unit) {
    val style = remember(dark, particles) {
        val dust = Dust(intensity = particles.coerceIn(0, 150) / 100f)
        if (!dark) Editorial(dust = dust) else Editorial(dust = dust,
            paper = Color(0xFF111213), ink = Color(0xFFF5F3EE), muted = Color(0xFFBCBAB7),
            rule = Color(0xFF363738), selection = Color(0xFF603832), accent = Color(0xFFFF9586),
            removeIcon = Color(0xFFFF847E), starIcon = Color(0xFFFFCC63), saveIcon = Color(0xFF65D59B)
        )
    }
    val ripple = remember {
        RippleConfiguration(rippleAlpha = RippleAlpha(
            draggedAlpha = .16f, focusedAlpha = .12f, hoveredAlpha = .08f, pressedAlpha = .18f
        ))
    }
    CompositionLocalProvider(LocalStyle provides style, LocalRippleConfiguration provides ripple) {
        with(style) {
            MaterialTheme(
                colorScheme = (if (dark) darkColorScheme() else lightColorScheme()).copy(
                    background = paper, surface = paper, onSurface = ink, onBackground = ink,
                    primary = accent, onPrimary = if (dark) paper else Color.White, outlineVariant = rule,
                    onSurfaceVariant = muted, surfaceContainerHigh = paper
                ),
                typography = type,
                shapes = Shapes(small = corners, medium = corners),
                content = content
            )
        }
    }
}

private val UndoIcon = ImageVector.Builder("Undo", 24.dp, 24.dp, 24f, 24f).apply {
    path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.9f,
        strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
        moveTo(9f, 4f)
        lineTo(3f, 10f)
        lineTo(9f, 16f)
        moveTo(3f, 10f)
        horizontalLineTo(14f)
        curveTo(19f, 10f, 21f, 13f, 21f, 19f)
    }
}.build()
