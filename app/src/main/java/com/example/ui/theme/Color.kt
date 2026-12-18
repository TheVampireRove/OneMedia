package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

enum class OneUiPalette(val displayName: String, val previewHex: Long) {
    GALAXY_COBALT("Galaxy Cobalt", 0xFF1B5EF7),
    TITANIUM_MINT("Titanium Mint", 0xFF008B6B),
    SUNSET_CORAL("Sunset Coral", 0xFFE14B3C),
    ULTRAVIOLET_IRIS("Ultraviolet Iris", 0xFF5B4CE6),
    AMBER_GOLD("Amber Gold", 0xFFC47100)
}

enum class AppearanceMode(val displayName: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
    AMOLED("True AMOLED")
}

// One UI 9.0 Neutral Canvas & Card Surfaces
val OneUiLightBg = Color(0xFFF2F4F8)
val OneUiLightSurface = Color(0xFFFFFFFF)
val OneUiLightSurfaceContainer = Color(0xFFE9EDF5)
val OneUiLightSurfaceContainerHigh = Color(0xFFDFE5F0)
val OneUiLightOnSurface = Color(0xFF111318)
val OneUiLightOnSurfaceVariant = Color(0xFF565E6E)
val OneUiLightOutline = Color(0xFFCFD6E4)
val OneUiLightOutlineVariant = Color(0xFFE2E7F0)

val OneUiDarkBg = Color(0xFF0E1015)
val OneUiDarkSurface = Color(0xFF171A22)
val OneUiDarkSurfaceContainer = Color(0xFF1E222D)
val OneUiDarkSurfaceContainerHigh = Color(0xFF272C3A)
val OneUiDarkOnSurface = Color(0xFFF3F5FA)
val OneUiDarkOnSurfaceVariant = Color(0xFFA0A8B8)
val OneUiDarkOutline = Color(0xFF394052)
val OneUiDarkOutlineVariant = Color(0xFF262B38)

val OneUiAmoledBg = Color(0xFF000000)
val OneUiAmoledSurface = Color(0xFF111318)
val OneUiAmoledSurfaceContainer = Color(0xFF181B22)
val OneUiAmoledSurfaceContainerHigh = Color(0xFF212530)

fun oneUiColorScheme(
    palette: OneUiPalette,
    darkTheme: Boolean,
    amoled: Boolean
): ColorScheme {
    val bg = if (!darkTheme) OneUiLightBg else if (amoled) OneUiAmoledBg else OneUiDarkBg
    val surface = if (!darkTheme) OneUiLightSurface else if (amoled) OneUiAmoledSurface else OneUiDarkSurface
    val container = if (!darkTheme) OneUiLightSurfaceContainer else if (amoled) OneUiAmoledSurfaceContainer else OneUiDarkSurfaceContainer
    val containerHigh = if (!darkTheme) OneUiLightSurfaceContainerHigh else if (amoled) OneUiAmoledSurfaceContainerHigh else OneUiDarkSurfaceContainerHigh

    return when (palette) {
        OneUiPalette.GALAXY_COBALT -> if (darkTheme) {
            darkColorScheme(
                primary = Color(0xFF79A7FF),
                onPrimary = Color(0xFF002A70),
                primaryContainer = Color(0xFF1341B2),
                onPrimaryContainer = Color(0xFFDBE6FF),
                secondary = Color(0xFF9EC5FF),
                onSecondary = Color(0xFF0A305F),
                secondaryContainer = Color(0xFF213C67),
                onSecondaryContainer = Color(0xFFD9E8FF),
                tertiary = Color(0xFF72DFC4),
                onTertiary = Color(0xFF00382C),
                tertiaryContainer = Color(0xFF0E4F40),
                onTertiaryContainer = Color(0xFFBDF7E6),
                background = bg,
                onBackground = OneUiDarkOnSurface,
                surface = surface,
                onSurface = OneUiDarkOnSurface,
                surfaceVariant = container,
                onSurfaceVariant = OneUiDarkOnSurfaceVariant,
                surfaceContainerLowest = bg,
                surfaceContainerLow = surface,
                surfaceContainer = container,
                surfaceContainerHigh = containerHigh,
                surfaceContainerHighest = Color(0xFF303647),
                outline = OneUiDarkOutline,
                outlineVariant = OneUiDarkOutlineVariant,
                error = Color(0xFFFF8980),
                onError = Color(0xFF5F0A0A)
            )
        } else {
            lightColorScheme(
                primary = Color(0xFF1B5EF7),
                onPrimary = Color(0xFFFFFFFF),
                primaryContainer = Color(0xFFDCE7FF),
                onPrimaryContainer = Color(0xFF001C55),
                secondary = Color(0xFF3E5E9C),
                onSecondary = Color(0xFFFFFFFF),
                secondaryContainer = Color(0xFFDCE7FF),
                onSecondaryContainer = Color(0xFF102A5A),
                tertiary = Color(0xFF007A62),
                onTertiary = Color(0xFFFFFFFF),
                tertiaryContainer = Color(0xFFC5F4E6),
                onTertiaryContainer = Color(0xFF00271E),
                background = bg,
                onBackground = OneUiLightOnSurface,
                surface = surface,
                onSurface = OneUiLightOnSurface,
                surfaceVariant = container,
                onSurfaceVariant = OneUiLightOnSurfaceVariant,
                surfaceContainerLowest = surface,
                surfaceContainerLow = Color(0xFFF8F9FC),
                surfaceContainer = container,
                surfaceContainerHigh = containerHigh,
                surfaceContainerHighest = Color(0xFFD4DCEB),
                outline = OneUiLightOutline,
                outlineVariant = OneUiLightOutlineVariant,
                error = Color(0xFFD63230),
                onError = Color(0xFFFFFFFF)
            )
        }

        OneUiPalette.TITANIUM_MINT -> if (darkTheme) {
            darkColorScheme(
                primary = Color(0xFF5CE0BD),
                onPrimary = Color(0xFF00382B),
                primaryContainer = Color(0xFF005743),
                onPrimaryContainer = Color(0xFFB5FBE6),
                secondary = Color(0xFF9DD5C6),
                onSecondary = Color(0xFF0A372D),
                secondaryContainer = Color(0xFF214B42),
                onSecondaryContainer = Color(0xFFC9F2E7),
                tertiary = Color(0xFF8CC4FF),
                onTertiary = Color(0xFF00315B),
                background = bg,
                onBackground = OneUiDarkOnSurface,
                surface = surface,
                onSurface = OneUiDarkOnSurface,
                surfaceVariant = container,
                onSurfaceVariant = OneUiDarkOnSurfaceVariant,
                surfaceContainerLowest = bg,
                surfaceContainerLow = surface,
                surfaceContainer = container,
                surfaceContainerHigh = containerHigh,
                outline = OneUiDarkOutline,
                outlineVariant = OneUiDarkOutlineVariant
            )
        } else {
            lightColorScheme(
                primary = Color(0xFF008264),
                onPrimary = Color(0xFFFFFFFF),
                primaryContainer = Color(0xFFC0F7E6),
                onPrimaryContainer = Color(0xFF00281E),
                secondary = Color(0xFF39665B),
                onSecondary = Color(0xFFFFFFFF),
                secondaryContainer = Color(0xFFD2EFE7),
                onSecondaryContainer = Color(0xFF0B2B23),
                tertiary = Color(0xFF2563A8),
                onTertiary = Color(0xFFFFFFFF),
                background = bg,
                onBackground = OneUiLightOnSurface,
                surface = surface,
                onSurface = OneUiLightOnSurface,
                surfaceVariant = container,
                onSurfaceVariant = OneUiLightOnSurfaceVariant,
                surfaceContainerLowest = surface,
                surfaceContainerLow = Color(0xFFF8F9FC),
                surfaceContainer = container,
                surfaceContainerHigh = containerHigh,
                outline = OneUiLightOutline,
                outlineVariant = OneUiLightOutlineVariant
            )
        }

        OneUiPalette.SUNSET_CORAL -> if (darkTheme) {
            darkColorScheme(
                primary = Color(0xFFFF9A8B),
                onPrimary = Color(0xFF5C1108),
                primaryContainer = Color(0xFF8D261A),
                onPrimaryContainer = Color(0xFFFFDAD4),
                secondary = Color(0xFFFFBE98),
                onSecondary = Color(0xFF522509),
                secondaryContainer = Color(0xFF6E381A),
                onSecondaryContainer = Color(0xFFFFE0CE),
                tertiary = Color(0xFFAEC6FF),
                onTertiary = Color(0xFF0D2E6B),
                background = bg,
                onBackground = OneUiDarkOnSurface,
                surface = surface,
                onSurface = OneUiDarkOnSurface,
                surfaceVariant = container,
                onSurfaceVariant = OneUiDarkOnSurfaceVariant,
                surfaceContainerLowest = bg,
                surfaceContainerLow = surface,
                surfaceContainer = container,
                surfaceContainerHigh = containerHigh,
                outline = OneUiDarkOutline,
                outlineVariant = OneUiDarkOutlineVariant
            )
        } else {
            lightColorScheme(
                primary = Color(0xFFD94436),
                onPrimary = Color(0xFFFFFFFF),
                primaryContainer = Color(0xFFFFDBD6),
                onPrimaryContainer = Color(0xFF470904),
                secondary = Color(0xFF8E4E3B),
                onSecondary = Color(0xFFFFFFFF),
                secondaryContainer = Color(0xFFFFDFD5),
                onSecondaryContainer = Color(0xFF391408),
                tertiary = Color(0xFF2B5EA7),
                onTertiary = Color(0xFFFFFFFF),
                background = bg,
                onBackground = OneUiLightOnSurface,
                surface = surface,
                onSurface = OneUiLightOnSurface,
                surfaceVariant = container,
                onSurfaceVariant = OneUiLightOnSurfaceVariant,
                surfaceContainerLowest = surface,
                surfaceContainerLow = Color(0xFFF8F9FC),
                surfaceContainer = container,
                surfaceContainerHigh = containerHigh,
                outline = OneUiLightOutline,
                outlineVariant = OneUiLightOutlineVariant
            )
        }

        OneUiPalette.ULTRAVIOLET_IRIS -> if (darkTheme) {
            darkColorScheme(
                primary = Color(0xFFB5AEFF),
                onPrimary = Color(0xFF1F1173),
                primaryContainer = Color(0xFF3B2DA6),
                onPrimaryContainer = Color(0xFFE3DFFF),
                secondary = Color(0xFFC5BFFF),
                onSecondary = Color(0xFF2B2560),
                secondaryContainer = Color(0xFF403A7C),
                onSecondaryContainer = Color(0xFFE6E2FF),
                tertiary = Color(0xFFFFA8D2),
                onTertiary = Color(0xFF5B113C),
                background = bg,
                onBackground = OneUiDarkOnSurface,
                surface = surface,
                onSurface = OneUiDarkOnSurface,
                surfaceVariant = container,
                onSurfaceVariant = OneUiDarkOnSurfaceVariant,
                surfaceContainerLowest = bg,
                surfaceContainerLow = surface,
                surfaceContainer = container,
                surfaceContainerHigh = containerHigh,
                outline = OneUiDarkOutline,
                outlineVariant = OneUiDarkOutlineVariant
            )
        } else {
            lightColorScheme(
                primary = Color(0xFF5647DC),
                onPrimary = Color(0xFFFFFFFF),
                primaryContainer = Color(0xFFE3DFFF),
                onPrimaryContainer = Color(0xFF14075C),
                secondary = Color(0xFF5D578F),
                onSecondary = Color(0xFFFFFFFF),
                secondaryContainer = Color(0xFFE6E2FF),
                onSecondaryContainer = Color(0xFF1C1746),
                tertiary = Color(0xFF9C3A6D),
                onTertiary = Color(0xFFFFFFFF),
                background = bg,
                onBackground = OneUiLightOnSurface,
                surface = surface,
                onSurface = OneUiLightOnSurface,
                surfaceVariant = container,
                onSurfaceVariant = OneUiLightOnSurfaceVariant,
                surfaceContainerLowest = surface,
                surfaceContainerLow = Color(0xFFF8F9FC),
                surfaceContainer = container,
                surfaceContainerHigh = containerHigh,
                outline = OneUiLightOutline,
                outlineVariant = OneUiLightOutlineVariant
            )
        }

        OneUiPalette.AMBER_GOLD -> if (darkTheme) {
            darkColorScheme(
                primary = Color(0xFFFFC166),
                onPrimary = Color(0xFF4A2800),
                primaryContainer = Color(0xFF6B3E00),
                onPrimaryContainer = Color(0xFFFFE0B5),
                secondary = Color(0xFFE8C496),
                onSecondary = Color(0xFF422C0F),
                secondaryContainer = Color(0xFF5A4020),
                onSecondaryContainer = Color(0xFFFFE3C0),
                tertiary = Color(0xFF98D49E),
                onTertiary = Color(0xFF0A3918),
                background = bg,
                onBackground = OneUiDarkOnSurface,
                surface = surface,
                onSurface = OneUiDarkOnSurface,
                surfaceVariant = container,
                onSurfaceVariant = OneUiDarkOnSurfaceVariant,
                surfaceContainerLowest = bg,
                surfaceContainerLow = surface,
                surfaceContainer = container,
                surfaceContainerHigh = containerHigh,
                outline = OneUiDarkOutline,
                outlineVariant = OneUiDarkOutlineVariant
            )
        } else {
            lightColorScheme(
                primary = Color(0xFFB76800),
                onPrimary = Color(0xFFFFFFFF),
                primaryContainer = Color(0xFFFFE0B5),
                onPrimaryContainer = Color(0xFF391D00),
                secondary = Color(0xFF7B5B34),
                onSecondary = Color(0xFFFFFFFF),
                secondaryContainer = Color(0xFFFDE3C2),
                onSecondaryContainer = Color(0xFF2D1B04),
                tertiary = Color(0xFF2E6B3C),
                onTertiary = Color(0xFFFFFFFF),
                background = bg,
                onBackground = OneUiLightOnSurface,
                surface = surface,
                onSurface = OneUiLightOnSurface,
                surfaceVariant = container,
                onSurfaceVariant = OneUiLightOnSurfaceVariant,
                surfaceContainerLowest = surface,
                surfaceContainerLow = Color(0xFFF8F9FC),
                surfaceContainer = container,
                surfaceContainerHigh = containerHigh,
                outline = OneUiLightOutline,
                outlineVariant = OneUiLightOutlineVariant
            )
        }
    }
}

/**
 * WCAG 2.1 contrast ratio between two opaque colors (1.0 .. 21.0).
 */
fun contrastRatio(fg: Color, bg: Color): Float {
    val l1 = fg.luminance()
    val l2 = bg.luminance()
    val lighter = maxOf(l1, l2)
    val darker = minOf(l1, l2)
    return (lighter + 0.05f) / (darker + 0.05f)
}

/**
 * Picks crisp dark or white foreground guaranteed to have strong readability on [background].
 */
fun readableContentColorOn(background: Color): Color {
    val onWhite = contrastRatio(Color.White, background)
    val onDark = contrastRatio(Color(0xFF111318), background)
    return if (onWhite >= onDark) Color.White else Color(0xFF111318)
}

/**
 * Adjusts [color]'s HSL lightness only if needed so it meets [minContrast] against [background].
 * Preserves hue and vibrance while preventing unreadable black, dark red, or dim orange text.
 */
fun ensureReadableAccent(
    color: Color,
    background: Color,
    minContrast: Float = 4.5f
): Color {
    if (contrastRatio(color, background) >= minContrast) return color
    val bgIsDark = background.luminance() < 0.5f
    val hsl = FloatArray(3)
    androidx.core.graphics.ColorUtils.RGBToHSL(
        (color.red * 255f).toInt().coerceIn(0, 255),
        (color.green * 255f).toInt().coerceIn(0, 255),
        (color.blue * 255f).toInt().coerceIn(0, 255),
        hsl
    )
    var low = if (bgIsDark) hsl[2] else 0.08f
    var high = if (bgIsDark) 0.94f else hsl[2]
    var best = color
    repeat(14) {
        val mid = (low + high) * 0.5f
        val candidate = Color(
            androidx.core.graphics.ColorUtils.HSLToColor(floatArrayOf(hsl[0], hsl[1].coerceAtMost(0.92f), mid))
        )
        if (contrastRatio(candidate, background) >= minContrast) {
            best = candidate
            if (bgIsDark) high = mid else low = mid
        } else {
            if (bgIsDark) low = mid else high = mid
        }
    }
    return best
}

/**
 * Guards any ColorScheme (including Android Monet dynamic schemes) so primary, onPrimary,
 * onPrimaryContainer, onSurface, and onSurfaceVariant never conflict with their backgrounds.
 */
fun ColorScheme.withGuaranteedReadability(darkTheme: Boolean): ColorScheme {
    val safePrimary = ensureReadableAccent(
        color = primary,
        background = surface,
        minContrast = if (darkTheme) 4.6f else 4.5f
    )
    val safeOnPrimary = if (contrastRatio(onPrimary, safePrimary) >= 4.5f) {
        onPrimary
    } else {
        readableContentColorOn(safePrimary)
    }
    val safeOnPrimaryContainer = if (contrastRatio(onPrimaryContainer, primaryContainer) >= 4.5f) {
        onPrimaryContainer
    } else {
        readableContentColorOn(primaryContainer)
    }
    val safeOnSecondaryContainer = if (contrastRatio(onSecondaryContainer, secondaryContainer) >= 4.5f) {
        onSecondaryContainer
    } else {
        readableContentColorOn(secondaryContainer)
    }
    val safeOnSurface = if (contrastRatio(onSurface, surface) >= 7.0f) {
        onSurface
    } else {
        if (darkTheme) OneUiDarkOnSurface else OneUiLightOnSurface
    }
    val safeOnBackground = if (contrastRatio(onBackground, background) >= 7.0f) {
        onBackground
    } else {
        if (darkTheme) OneUiDarkOnSurface else OneUiLightOnSurface
    }
    val safeOnSurfaceVariant = ensureReadableAccent(
        color = onSurfaceVariant,
        background = surface,
        minContrast = 4.6f
    )
    val safeError = ensureReadableAccent(
        color = error,
        background = surface,
        minContrast = 4.5f
    )
    val safeOnError = if (contrastRatio(onError, safeError) >= 4.5f) {
        onError
    } else {
        readableContentColorOn(safeError)
    }

    return copy(
        primary = safePrimary,
        onPrimary = safeOnPrimary,
        onPrimaryContainer = safeOnPrimaryContainer,
        onSecondaryContainer = safeOnSecondaryContainer,
        onBackground = safeOnBackground,
        onSurface = safeOnSurface,
        onSurfaceVariant = safeOnSurfaceVariant,
        error = safeError,
        onError = safeOnError
    )
}

/**
 * Generates a full Material 3 / One UI 9.0 ColorScheme from ANY of the 16,777,216 24-bit RGB colors,
 * with subtle hue-tinted surfaces and guaranteed WCAG text readability in Light, Dark, and AMOLED modes.
 */
fun customAccentColorScheme(
    seedArgb: Int,
    darkTheme: Boolean,
    amoled: Boolean
): ColorScheme {
    val hsl = FloatArray(3)
    androidx.core.graphics.ColorUtils.colorToHSL(seedArgb or 0xFF000000.toInt(), hsl)
    val hue = hsl[0]
    val sat = hsl[1].coerceIn(0f, 1f)
    val tertiaryHue = (hue + 52f) % 360f
    val secondarySat = (sat * 0.48f).coerceIn(0.06f, 0.55f)
    val surfaceSat = (sat * 0.24f).coerceIn(0f, 0.28f)

    fun hslColor(h: Float, s: Float, l: Float): Color = Color(
        androidx.core.graphics.ColorUtils.HSLToColor(
            floatArrayOf(
                ((h % 360f) + 360f) % 360f,
                s.coerceIn(0f, 1f),
                l.coerceIn(0f, 1f)
            )
        )
    )

    val rawScheme = if (darkTheme) {
        val bg = if (amoled) OneUiAmoledBg else hslColor(hue, surfaceSat, 0.065f)
        val surface = if (amoled) OneUiAmoledSurface else hslColor(hue, surfaceSat, 0.10f)
        val container = if (amoled) OneUiAmoledSurfaceContainer else hslColor(hue, surfaceSat, 0.135f)
        val containerHigh = if (amoled) OneUiAmoledSurfaceContainerHigh else hslColor(hue, surfaceSat, 0.175f)
        val containerHighest = if (amoled) Color(0xFF2A2F3D) else hslColor(hue, surfaceSat, 0.22f)

        val primary = ensureReadableAccent(
            color = hslColor(hue, sat.coerceAtLeast(if (sat < 0.05f) 0f else 0.45f), 0.72f),
            background = surface,
            minContrast = 5.0f
        )
        val primaryContainer = hslColor(hue, (sat * 0.78f).coerceAtMost(0.75f), 0.24f)
        val secondary = hslColor(hue, secondarySat, 0.78f)
        val secondaryContainer = hslColor(hue, secondarySat, 0.23f)
        val tertiary = hslColor(tertiaryHue, (sat * 0.65f).coerceIn(0.15f, 0.72f), 0.74f)
        val tertiaryContainer = hslColor(tertiaryHue, (sat * 0.55f).coerceIn(0.12f, 0.62f), 0.22f)

        darkColorScheme(
            primary = primary,
            onPrimary = readableContentColorOn(primary),
            primaryContainer = primaryContainer,
            onPrimaryContainer = readableContentColorOn(primaryContainer),
            secondary = secondary,
            onSecondary = readableContentColorOn(secondary),
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = readableContentColorOn(secondaryContainer),
            tertiary = tertiary,
            onTertiary = readableContentColorOn(tertiary),
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = readableContentColorOn(tertiaryContainer),
            background = bg,
            onBackground = OneUiDarkOnSurface,
            surface = surface,
            onSurface = OneUiDarkOnSurface,
            surfaceVariant = container,
            onSurfaceVariant = hslColor(hue, (surfaceSat * 0.7f), 0.73f),
            surfaceContainerLowest = bg,
            surfaceContainerLow = surface,
            surfaceContainer = container,
            surfaceContainerHigh = containerHigh,
            surfaceContainerHighest = containerHighest,
            outline = hslColor(hue, surfaceSat, 0.34f),
            outlineVariant = hslColor(hue, surfaceSat, 0.22f),
            error = Color(0xFFFF8A80),
            onError = Color(0xFF5C0B0A)
        )
    } else {
        val bg = hslColor(hue, (surfaceSat * 0.7f), 0.955f)
        val surface = hslColor(hue, (surfaceSat * 0.4f), 0.99f)
        val container = hslColor(hue, (surfaceSat * 0.75f), 0.925f)
        val containerHigh = hslColor(hue, (surfaceSat * 0.8f), 0.89f)
        val containerHighest = hslColor(hue, (surfaceSat * 0.85f), 0.85f)

        val primary = ensureReadableAccent(
            color = hslColor(hue, sat.coerceAtLeast(if (sat < 0.05f) 0f else 0.52f), 0.42f),
            background = surface,
            minContrast = 4.8f
        )
        val primaryContainer = hslColor(hue, (sat * 0.82f).coerceAtMost(0.85f), 0.88f)
        val secondary = ensureReadableAccent(
            color = hslColor(hue, secondarySat, 0.38f),
            background = surface,
            minContrast = 4.5f
        )
        val secondaryContainer = hslColor(hue, secondarySat, 0.89f)
        val tertiary = ensureReadableAccent(
            color = hslColor(tertiaryHue, (sat * 0.65f).coerceIn(0.15f, 0.75f), 0.40f),
            background = surface,
            minContrast = 4.5f
        )
        val tertiaryContainer = hslColor(tertiaryHue, (sat * 0.65f).coerceIn(0.15f, 0.75f), 0.89f)

        lightColorScheme(
            primary = primary,
            onPrimary = readableContentColorOn(primary),
            primaryContainer = primaryContainer,
            onPrimaryContainer = readableContentColorOn(primaryContainer),
            secondary = secondary,
            onSecondary = readableContentColorOn(secondary),
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = readableContentColorOn(secondaryContainer),
            tertiary = tertiary,
            onTertiary = readableContentColorOn(tertiary),
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = readableContentColorOn(tertiaryContainer),
            background = bg,
            onBackground = OneUiLightOnSurface,
            surface = surface,
            onSurface = OneUiLightOnSurface,
            surfaceVariant = container,
            onSurfaceVariant = hslColor(hue, (surfaceSat * 0.75f), 0.36f),
            surfaceContainerLowest = surface,
            surfaceContainerLow = hslColor(hue, (surfaceSat * 0.55f), 0.97f),
            surfaceContainer = container,
            surfaceContainerHigh = containerHigh,
            surfaceContainerHighest = containerHighest,
            outline = hslColor(hue, surfaceSat, 0.74f),
            outlineVariant = hslColor(hue, surfaceSat, 0.84f),
            error = Color(0xFFC62828),
            onError = Color.White
        )
    }

    return rawScheme.withGuaranteedReadability(darkTheme = darkTheme)
}

