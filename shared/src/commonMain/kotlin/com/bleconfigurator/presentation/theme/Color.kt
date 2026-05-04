package com.bleconfigurator.presentation.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

val BrandWhite = Color(0xFFFAFAFA)
val BrandBlack = Color(0xFF090909)
val BrandGold = Color(0xFFDDB92C)

private val GoldDark = Color(0xFF8C7218)
private val GoldLight = Color(0xFFF5DC7E)
private val GoldContainerLight = Color(0xFFFFF1B8)
private val GoldContainerDark = Color(0xFF3D3208)
private val SurfaceVariantLight = Color(0xFFEDEDED)
private val SurfaceVariantDark = Color(0xFF1F1F1F)
private val OutlineLight = Color(0xFF767676)
private val OutlineDark = Color(0xFF8E8E8E)

val LightColors = lightColorScheme(
    primary = BrandGold,
    onPrimary = BrandBlack,
    primaryContainer = GoldContainerLight,
    onPrimaryContainer = BrandBlack,
    secondary = GoldDark,
    onSecondary = BrandWhite,
    secondaryContainer = GoldContainerLight,
    onSecondaryContainer = BrandBlack,
    tertiary = BrandBlack,
    onTertiary = BrandWhite,
    tertiaryContainer = SurfaceVariantLight,
    onTertiaryContainer = BrandBlack,
    background = BrandWhite,
    onBackground = BrandBlack,
    surface = BrandWhite,
    onSurface = BrandBlack,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = BrandBlack,
    outline = OutlineLight
)

val DarkColors = darkColorScheme(
    primary = BrandGold,
    onPrimary = BrandBlack,
    primaryContainer = GoldContainerDark,
    onPrimaryContainer = GoldLight,
    secondary = GoldLight,
    onSecondary = BrandBlack,
    secondaryContainer = GoldContainerDark,
    onSecondaryContainer = GoldLight,
    tertiary = BrandWhite,
    onTertiary = BrandBlack,
    tertiaryContainer = SurfaceVariantDark,
    onTertiaryContainer = BrandWhite,
    background = BrandBlack,
    onBackground = BrandWhite,
    surface = BrandBlack,
    onSurface = BrandWhite,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = BrandWhite,
    outline = OutlineDark
)
