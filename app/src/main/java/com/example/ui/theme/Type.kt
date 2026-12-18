package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AppFontOption

private fun uniformFontFamily(resId: Int): FontFamily = FontFamily(
    Font(resId, FontWeight.Normal),
    Font(resId, FontWeight.Medium),
    Font(resId, FontWeight.SemiBold),
    Font(resId, FontWeight.Bold)
)

val OneUiDisplayFont = uniformFontFamily(R.font.plus_jakarta_sans)
val OneUiBodyFont = uniformFontFamily(R.font.inter)
val SoraFontFamily = uniformFontFamily(R.font.sora)
val ManropeFontFamily = uniformFontFamily(R.font.manrope)
val DmSansFontFamily = uniformFontFamily(R.font.dm_sans)
val UrbanistFontFamily = uniformFontFamily(R.font.urbanist)
val PoppinsFontFamily = uniformFontFamily(R.font.poppins)
val OutfitFontFamily = uniformFontFamily(R.font.outfit)
val SpaceGroteskFontFamily = uniformFontFamily(R.font.space_grotesk)
val SyneFontFamily = uniformFontFamily(R.font.syne)
val BricolageFontFamily = uniformFontFamily(R.font.bricolage_grotesque)
val FredokaFontFamily = uniformFontFamily(R.font.fredoka)
val QuicksandFontFamily = uniformFontFamily(R.font.quicksand)
val ComfortaaFontFamily = uniformFontFamily(R.font.comfortaa)
val FrauncesFontFamily = uniformFontFamily(R.font.fraunces)
val PlayfairFontFamily = uniformFontFamily(R.font.playfair_display)
val JetBrainsMonoFontFamily = uniformFontFamily(R.font.jetbrains_mono)
val RobotoMonoFontFamily = uniformFontFamily(R.font.roboto_mono)

fun displayFontFamily(option: AppFontOption): FontFamily = when (option) {
    AppFontOption.SYSTEM -> FontFamily.Default
    AppFontOption.ONEMEDIA -> OneUiDisplayFont
    AppFontOption.SORA -> SoraFontFamily
    AppFontOption.MANROPE -> ManropeFontFamily
    AppFontOption.DM_SANS -> DmSansFontFamily
    AppFontOption.URBANIST -> UrbanistFontFamily
    AppFontOption.POPPINS -> PoppinsFontFamily
    AppFontOption.OUTFIT -> OutfitFontFamily
    AppFontOption.SPACE_GROTESK -> SpaceGroteskFontFamily
    AppFontOption.SYNE -> SyneFontFamily
    AppFontOption.BRICOLAGE -> BricolageFontFamily
    AppFontOption.FREDOKA -> FredokaFontFamily
    AppFontOption.QUICKSAND -> QuicksandFontFamily
    AppFontOption.COMFORTAA -> ComfortaaFontFamily
    AppFontOption.FRAUNCES -> FrauncesFontFamily
    AppFontOption.PLAYFAIR -> PlayfairFontFamily
    AppFontOption.JETBRAINS_MONO -> JetBrainsMonoFontFamily
    AppFontOption.ROBOTO_MONO -> RobotoMonoFontFamily
}

fun bodyFontFamily(option: AppFontOption): FontFamily = when (option) {
    AppFontOption.SYSTEM -> FontFamily.Default
    AppFontOption.ONEMEDIA -> OneUiBodyFont
    AppFontOption.SORA -> SoraFontFamily
    AppFontOption.MANROPE -> ManropeFontFamily
    AppFontOption.DM_SANS -> DmSansFontFamily
    AppFontOption.URBANIST -> UrbanistFontFamily
    AppFontOption.POPPINS -> PoppinsFontFamily
    AppFontOption.OUTFIT -> OutfitFontFamily
    AppFontOption.SPACE_GROTESK -> SpaceGroteskFontFamily
    AppFontOption.SYNE -> ManropeFontFamily
    AppFontOption.BRICOLAGE -> BricolageFontFamily
    AppFontOption.FREDOKA -> FredokaFontFamily
    AppFontOption.QUICKSAND -> QuicksandFontFamily
    AppFontOption.COMFORTAA -> ComfortaaFontFamily
    AppFontOption.FRAUNCES -> FrauncesFontFamily
    AppFontOption.PLAYFAIR -> PlayfairFontFamily
    AppFontOption.JETBRAINS_MONO -> JetBrainsMonoFontFamily
    AppFontOption.ROBOTO_MONO -> RobotoMonoFontFamily
}

fun oneMediaTypography(option: AppFontOption): Typography {
    val display = displayFontFamily(option)
    val body = bodyFontFamily(option)
    return Typography(
        displayLarge = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.Bold,
            fontSize = 42.sp,
            lineHeight = 48.sp,
            letterSpacing = (-1.0).sp
        ),
        displayMedium = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.SemiBold,
            fontSize = 34.sp,
            lineHeight = 40.sp,
            letterSpacing = (-0.6).sp
        ),
        displaySmall = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.SemiBold,
            fontSize = 28.sp,
            lineHeight = 34.sp,
            letterSpacing = (-0.3).sp
        ),
        headlineLarge = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            lineHeight = 30.sp,
            letterSpacing = (-0.25).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.SemiBold,
            fontSize = 20.sp,
            lineHeight = 26.sp,
            letterSpacing = (-0.15).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.SemiBold,
            fontSize = 18.sp,
            lineHeight = 24.sp
        ),
        titleLarge = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.SemiBold,
            fontSize = 18.sp,
            lineHeight = 24.sp,
            letterSpacing = (-0.1).sp
        ),
        titleMedium = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            lineHeight = 20.sp
        ),
        titleSmall = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            letterSpacing = 0.1.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            lineHeight = 22.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            lineHeight = 18.sp
        ),
        bodySmall = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = 16.sp
        ),
        labelLarge = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            letterSpacing = 0.1.sp
        ),
        labelMedium = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 15.sp,
            letterSpacing = 0.2.sp
        ),
        labelSmall = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.SemiBold,
            fontSize = 10.sp,
            lineHeight = 13.sp,
            letterSpacing = 0.3.sp
        )
    )
}

val OneMediaTypography = oneMediaTypography(AppFontOption.ONEMEDIA)
