package com.bleconfigurator.presentation.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bleconfigurator.resources.Res
import com.bleconfigurator.resources.new_mytapp_logo
import org.jetbrains.compose.resources.painterResource

private data class LogoHeaderTokens(
    val width: Dp,
    val padStart: Dp,
    val padTop: Dp,
    val padEnd: Dp,
    val padBottom: Dp,
    val logoWidth: Dp,
    val logoHeight: Dp
)

/** Mesmos degraus do `MyTappLogoHeader` do pague, escolhidos pela altura da tela. */
@Composable
private fun rememberLogoHeaderTokens(): LogoHeaderTokens {
    val h = screenHeightDp()
    return remember(h) {
        when {
            h >= 640 -> LogoHeaderTokens(
                width = 180.dp,
                padStart = 16.dp,
                padTop = 18.dp,
                padEnd = 16.dp,
                padBottom = 16.dp,
                logoWidth = 120.dp,
                logoHeight = 48.dp
            )
            h >= 560 -> LogoHeaderTokens(
                width = 165.dp,
                padStart = 14.dp,
                padTop = 16.dp,
                padEnd = 14.dp,
                padBottom = 6.dp,
                logoWidth = 112.dp,
                logoHeight = 44.dp
            )
            else -> LogoHeaderTokens(
                width = 155.dp,
                padStart = 12.dp,
                padTop = 14.dp,
                padEnd = 12.dp,
                padBottom = 12.dp,
                logoWidth = 104.dp,
                logoHeight = 42.dp
            )
        }
    }
}

/**
 * Logo myTapp centralizado, na variante `newLogo` do pague: o asset já é claro, então vai
 * direto sobre o fundo escuro, sem a "pílula" branca que o logo preto precisa.
 */
@Composable
fun MyTappLogoHeader(modifier: Modifier = Modifier) {
    val t = rememberLogoHeaderTokens()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(modifier),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(t.width)
                .padding(start = t.padStart, top = t.padTop, end = t.padEnd, bottom = t.padBottom),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(Res.drawable.new_mytapp_logo),
                contentDescription = "MyTapp Logo",
                modifier = Modifier.size(width = t.logoWidth, height = t.logoHeight),
                contentScale = ContentScale.Fit
            )
        }
    }
}
