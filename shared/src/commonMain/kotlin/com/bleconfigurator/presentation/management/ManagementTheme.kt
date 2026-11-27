package com.bleconfigurator.presentation.management

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.bleconfigurator.presentation.theme.AppTypography
import com.bleconfigurator.presentation.theme.BrandBlack
import com.bleconfigurator.presentation.theme.BrandGold
import com.bleconfigurator.presentation.theme.BrandWhite

/**
 * Paleta fixa da tela de configuração — a identidade myTapp, igual à tela "Teste Fast" do
 * pague_e_retire_pos, e **não** o tema claro/escuro do sistema.
 *
 * É tela de técnico. As cores aqui são ferramenta de leitura — sliders R/G/B, verde de
 * iniciar, vermelho de parar, tints distintos por seção — e precisam significar sempre a
 * mesma coisa, em qualquer aparelho e em qualquer tema.
 */
internal object ManagementColors {
    val background = BrandBlack                 // 0xFF090909
    val accent = BrandGold                      // 0xFFDDB92C (títulos de seção, bordas)
    val primary = BrandGold
    val cardBackground = Color(0xFF1C1C1C)      // superfície do SectionCard
    val innerBackground = Color(0xFF121212)     // caixas de saída monoespaçada
    val onSurface = BrandWhite                  // 0xFFFAFAFA
    val onSurfaceVariant = Color(0xFFB0B0B0)
    val outline = Color(0xFF404040)
    val greenStart = Color(0xFF2E7D32)
    val redStop = Color(0xFFC62828)
}

/**
 * O ColorScheme que o pague publica para a identidade padrão (`brandColorScheme` com
 * `DefaultBrandPalette`). O que a tela não pinta explicitamente — menus dos seletores,
 * trilha do switch desligado, seleção de texto — vem daqui, então é ele que deixa esses
 * elementos iguais aos de lá: menus claros com texto escuro sobre a tela escura.
 */
private val ManagementColorScheme = darkColorScheme(
    primary = BrandGold,
    onPrimary = BrandBlack,
    secondary = BrandGold,
    onSecondary = BrandBlack,
    background = BrandBlack,
    onBackground = BrandWhite,
    surface = BrandWhite,
    onSurface = BrandBlack,
    surfaceVariant = BrandWhite,
    onSurfaceVariant = Color(0xFF111828),
    surfaceContainerLowest = BrandWhite,
    surfaceContainerLow = BrandWhite,
    surfaceContainer = BrandWhite,
    surfaceContainerHigh = BrandWhite,
    surfaceContainerHighest = BrandWhite,
    error = Color(0xFFD32F2F),
    onError = BrandWhite,
    inverseSurface = BrandBlack,
    inverseOnSurface = BrandWhite,
    outline = Color(0xFF404040)
)

@Composable
internal fun ManagementTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ManagementColorScheme,
        typography = AppTypography,
        content = content
    )
}
