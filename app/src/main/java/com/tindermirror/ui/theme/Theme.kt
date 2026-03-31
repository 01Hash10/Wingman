package com.tindermirror.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Tinder brand colors
val TinderPink = Color(0xFFFD297B)
val TinderRed = Color(0xFFFF5864)
val TinderOrange = Color(0xFFFF655B)
val TinderGold = Color(0xFFFFD700)
val TinderGreen = Color(0xFF21D07A)
val TinderDarkBg = Color(0xFF111111)
val TinderDarkSurface = Color(0xFF1A1A1A)
val TinderDarkCard = Color(0xFF242424)
val TinderLightBg = Color(0xFFFAFAFA)
val TinderLightCard = Color(0xFFFFFFFF)
val TinderGray = Color(0xFF8E8E93)
val TinderLightGray = Color(0xFFE5E5EA)

private val LightColorScheme = lightColorScheme(
    primary = TinderRed,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE0E0),
    onPrimaryContainer = Color(0xFF410002),
    secondary = TinderPink,
    onSecondary = Color.White,
    tertiary = TinderGold,
    background = TinderLightBg,
    onBackground = Color(0xFF1C1B1F),
    surface = TinderLightCard,
    onSurface = Color(0xFF1C1B1F),
    surfaceVariant = Color(0xFFF3F3F3),
    onSurfaceVariant = Color(0xFF49454F),
    outline = TinderLightGray,
    error = Color(0xFFBA1A1A),
)

private val DarkColorScheme = darkColorScheme(
    primary = TinderRed,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF93000A),
    onPrimaryContainer = Color(0xFFFFDAD6),
    secondary = TinderPink,
    onSecondary = Color.White,
    tertiary = TinderGold,
    background = TinderDarkBg,
    onBackground = Color(0xFFE6E1E5),
    surface = TinderDarkSurface,
    onSurface = Color(0xFFE6E1E5),
    surfaceVariant = TinderDarkCard,
    onSurfaceVariant = Color(0xFFCAC4D0),
    outline = Color(0xFF3A3A3C),
    error = Color(0xFFFFB4AB),
)

@Composable
fun TinderMirrorTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography(
            headlineLarge = TextStyle(
                fontWeight = FontWeight.Black,
                fontSize = 32.sp,
                letterSpacing = (-0.5).sp
            ),
            headlineMedium = TextStyle(
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                letterSpacing = (-0.25).sp
            ),
            titleLarge = TextStyle(
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp
            ),
            titleMedium = TextStyle(
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp
            ),
            bodyLarge = TextStyle(
                fontWeight = FontWeight.Normal,
                fontSize = 16.sp,
                lineHeight = 24.sp
            ),
            bodyMedium = TextStyle(
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp,
                lineHeight = 20.sp
            ),
            labelLarge = TextStyle(
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                letterSpacing = 0.1.sp
            ),
            labelSmall = TextStyle(
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                letterSpacing = 0.5.sp
            ),
        ),
        content = content
    )
}
