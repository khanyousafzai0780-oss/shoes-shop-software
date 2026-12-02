package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.i18n.AppLanguage
import com.example.i18n.AppStrings
import com.example.i18n.LocalAppStrings
import com.example.i18n.LocalUseUrduDigits

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = OnEmeraldContainer,
    secondary = SaffronSecondary,
    onSecondary = Color.White,
    secondaryContainer = SaffronContainer,
    onSecondaryContainer = OnSaffronContainer,
    tertiary = CedarTertiary,
    onTertiary = Color.White,
    tertiaryContainer = CedarContainer,
    background = CreamBackground,
    onBackground = Color(0xFF151E19),
    surface = WarmSurface,
    onSurface = Color(0xFF151E19),
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = Color(0xFF47544D),
    outline = OutlineSand,
    error = StatusMaintenance,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF52C68D),
    onPrimary = Color(0xFF042919),
    primaryContainer = Color(0xFF0B442C),
    onPrimaryContainer = Color(0xFFD6EFE1),
    secondary = SaffronBright,
    onSecondary = Color(0xFF281900),
    secondaryContainer = Color(0xFF5A3F0A),
    onSecondaryContainer = SaffronContainer,
    background = DarkBackground,
    onBackground = Color(0xFFE9EFEA),
    surface = DarkSurface,
    onSurface = Color(0xFFE9EFEA),
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFB5C4BA),
    outline = DarkOutline,
    error = Color(0xFFFCA5A5),
    onError = Color(0xFF450A0A)
)

private val MehmaanShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MehmaanTheme(
    language: AppLanguage = AppLanguage.ENGLISH,
    strings: AppStrings,
    useUrduDigits: Boolean = false,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val layoutDirection = if (language == AppLanguage.URDU) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalAppStrings provides strings,
        LocalUseUrduDigits provides useUrduDigits
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = mehmaanTypography(language),
            shapes = MehmaanShapes,
            content = content
        )
    }
}
