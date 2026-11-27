package com.bleconfigurator.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo

/**
 * Altura da janela em dp. Faz o papel do `LocalConfiguration.screenHeightDp` que o pague
 * usa para escolher os tamanhos do cabeçalho — aquele só existe no Android.
 */
@Composable
internal fun screenHeightDp(): Int {
    val heightPx = LocalWindowInfo.current.containerSize.height
    return with(LocalDensity.current) { heightPx.toDp().value.toInt() }
}
