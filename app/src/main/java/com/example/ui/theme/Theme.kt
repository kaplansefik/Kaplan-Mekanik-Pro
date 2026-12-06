package com.example.ui.theme

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

object KaplanThemePrefs {
    const val PREFS_NAME = "kaplan_settings"
    const val KEY_THEME = "tema"
    const val THEME_DARK_INDUSTRIAL = "Koyu (Endüstriyel)"
    const val THEME_CARBON_TITANIUM = "Karbon Titanyum"

    fun resolveVariant(rawValue: String?): KaplanThemeVariant {
        val normalized = rawValue?.trim()?.lowercase().orEmpty()
        return if (normalized.contains("titanyum") || normalized.contains("titanium")) {
            KaplanThemeVariant.CARBON_TITANIUM
        } else {
            KaplanThemeVariant.CARBON_OBSIDIAN
        }
    }

    fun readPersistedThemeLabel(context: Context): String {
        val raw = runCatching {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_THEME, null)
        }.getOrNull()
        return when (resolveVariant(raw)) {
            KaplanThemeVariant.CARBON_TITANIUM -> THEME_CARBON_TITANIUM
            KaplanThemeVariant.CARBON_OBSIDIAN -> THEME_DARK_INDUSTRIAL
        }
    }

    fun persistThemeLabel(context: Context, label: String) {
        val canonical = when (resolveVariant(label)) {
            KaplanThemeVariant.CARBON_TITANIUM -> THEME_CARBON_TITANIUM
            KaplanThemeVariant.CARBON_OBSIDIAN -> THEME_DARK_INDUSTRIAL
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME, canonical)
            .apply()
    }
}

enum class KaplanThemeVariant {
    CARBON_OBSIDIAN,
    CARBON_TITANIUM
}

@Immutable
data class KaplanThemePalette(
    val variant: KaplanThemeVariant,
    val carbonBgTop: Color,
    val carbonBgMid: Color,
    val carbonBgBottom: Color,
    val cardTop: Color,
    val cardMid: Color,
    val cardBottom: Color,
    val cardContainer: Color,
    val borderMetallic: Color,
    val accentPrimary: Color,
    val accentSecondary: Color,
    val titleColor: Color,
    val subtitleColor: Color
)

val CarbonObsidianPalette = KaplanThemePalette(
    variant = KaplanThemeVariant.CARBON_OBSIDIAN,
    carbonBgTop = Color(0xFF050608),
    carbonBgMid = Color(0xFF0A0B0E),
    carbonBgBottom = Color(0xFF060709),
    cardTop = Color(0xFF17191F),
    cardMid = Color(0xFF101216),
    cardBottom = Color(0xFF090A0D),
    cardContainer = KaplanAnthraciteCard,
    borderMetallic = KaplanSteelBorder,
    accentPrimary = KaplanOrangePrimary,
    accentSecondary = KaplanMetallicSilver,
    titleColor = Color.White,
    subtitleColor = KaplanDashboardSubtitle
)

val CarbonTitaniumPalette = KaplanThemePalette(
    variant = KaplanThemeVariant.CARBON_TITANIUM,
    carbonBgTop = Color(0xFF090A0D),
    carbonBgMid = Color(0xFF111318),
    carbonBgBottom = Color(0xFF08090C),
    cardTop = Color(0xFF21242D),
    cardMid = Color(0xFF16181E),
    cardBottom = Color(0xFF0D0E12),
    cardContainer = Color(0xFF15171D),
    borderMetallic = Color(0xFF4B5260),
    accentPrimary = KaplanOrangePrimary,
    accentSecondary = Color(0xFFE0E4EC),
    titleColor = Color.White,
    subtitleColor = Color(0xFFC0C6D2)
)

val LocalKaplanThemePalette = staticCompositionLocalOf { CarbonObsidianPalette }

private val DarkColorScheme = darkColorScheme(
    primary = KaplanOrangePrimary,
    onPrimary = KaplanObsidianBg,
    primaryContainer = Color(0xFF2B1803),
    onPrimaryContainer = KaplanOrangeGlow,
    secondary = KaplanMetallicGray,
    onSecondary = KaplanObsidianBg,
    secondaryContainer = KaplanSteelSurfaceElevated,
    onSecondaryContainer = KaplanMetallicSilver,
    tertiary = KaplanOrangeGlow,
    onTertiary = KaplanObsidianBg,
    background = KaplanObsidianBg,
    onBackground = Color.White,
    surface = KaplanAnthraciteCard,
    onSurface = Color.White,
    surfaceVariant = KaplanSteelSurface,
    onSurfaceVariant = KaplanMetallicGray,
    surfaceDim = KaplanObsidianBg,
    surfaceBright = KaplanSteelSurfaceElevated,
    surfaceContainerLowest = KaplanObsidianBg,
    surfaceContainerLow = Color(0xFF0C0D10),
    surfaceContainer = KaplanAnthraciteCard,
    surfaceContainerHigh = KaplanSteelSurface,
    surfaceContainerHighest = KaplanSteelSurfaceElevated,
    outline = KaplanSteelBorder,
    outlineVariant = KaplanDashboardCardBorder,
    error = KaplanErrorRed,
    onError = Color.White
)

private val TitaniumDarkColorScheme = darkColorScheme(
    primary = KaplanOrangePrimary,
    onPrimary = Color(0xFF08090C),
    primaryContainer = Color(0xFF331D05),
    onPrimaryContainer = KaplanOrangeGlow,
    secondary = KaplanMetallicSilver,
    onSecondary = Color(0xFF08090C),
    secondaryContainer = Color(0xFF282B34),
    onSecondaryContainer = KaplanMetallicLight,
    tertiary = KaplanOrangeGlow,
    onTertiary = Color(0xFF08090C),
    background = Color(0xFF090A0D),
    onBackground = Color.White,
    surface = Color(0xFF15171D),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF20232B),
    onSurfaceVariant = Color(0xFFB4BAC6),
    surfaceDim = Color(0xFF08090C),
    surfaceBright = Color(0xFF262932),
    surfaceContainerLowest = Color(0xFF08090C),
    surfaceContainerLow = Color(0xFF0E1014),
    surfaceContainer = Color(0xFF15171D),
    surfaceContainerHigh = Color(0xFF1C1F26),
    surfaceContainerHighest = Color(0xFF242832),
    outline = Color(0xFF4B5260),
    outlineVariant = Color(0xFF333742),
    error = KaplanErrorRed,
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = KaplanLightPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFEF3C7),
    onPrimaryContainer = Color(0xFF78350F),
    secondary = KaplanLightSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE5E7EB),
    onSecondaryContainer = Color(0xFF1F2937),
    tertiary = KaplanOrangeGlow,
    onTertiary = Color.White,
    background = KaplanLightBackground,
    onBackground = KaplanLightText,
    surface = KaplanLightSurface,
    onSurface = KaplanLightText,
    surfaceVariant = KaplanLightSurfaceVariant,
    onSurfaceVariant = KaplanLightTextSecondary,
    outline = Color(0xFFD1D5DB),
    outlineVariant = Color(0xFFE5E7EB),
    error = KaplanErrorRed,
    onError = Color.White
)

/**
 * Merkezi KAPLAN MEKANİK PRO Tema Standardı.
 * Tüm ana, alt ve gelecekteki modüller bu tema katmanını (MaterialTheme.colorScheme +
 * LocalKaplanThemePalette.current) ve ortak KaplanIndustrialDesign / EngineeringModuleScaffold
 * bileşenlerini kullanır. Dinamik sistem renkleri kapalıdır.
 */
@Composable
fun KaplanMekanikTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    themeVariantOverride: KaplanThemeVariant? = null,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember(context) {
        runCatching {
            context.getSharedPreferences(KaplanThemePrefs.PREFS_NAME, Context.MODE_PRIVATE)
        }.getOrNull()
    }
    var persistedThemeRaw by remember(prefs) {
        mutableStateOf(prefs?.getString(KaplanThemePrefs.KEY_THEME, KaplanThemePrefs.THEME_DARK_INDUSTRIAL))
    }

    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { shared, key ->
            if (key == KaplanThemePrefs.KEY_THEME) {
                persistedThemeRaw = shared.getString(KaplanThemePrefs.KEY_THEME, KaplanThemePrefs.THEME_DARK_INDUSTRIAL)
            }
        }
        prefs?.registerOnSharedPreferenceChangeListener(listener)
        onDispose {
            prefs?.unregisterOnSharedPreferenceChangeListener(listener)
        }
    }

    val activeVariant = themeVariantOverride ?: KaplanThemePrefs.resolveVariant(persistedThemeRaw)
    val palette = if (activeVariant == KaplanThemeVariant.CARBON_TITANIUM) {
        CarbonTitaniumPalette
    } else {
        CarbonObsidianPalette
    }

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme && activeVariant == KaplanThemeVariant.CARBON_TITANIUM -> TitaniumDarkColorScheme
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    CompositionLocalProvider(LocalKaplanThemePalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
