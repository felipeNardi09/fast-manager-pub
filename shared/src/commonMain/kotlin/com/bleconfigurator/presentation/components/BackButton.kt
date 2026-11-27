package com.bleconfigurator.presentation.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bleconfigurator.presentation.theme.BrandBlack
import com.bleconfigurator.presentation.theme.BrandWhite

private data class BackButtonTokens(
    val topPad: Dp,
    val width: Dp,
    val offsetX: Dp,
    val offsetY: Dp,
    val textSizeSp: Int,
    val contentPadH: Dp,
    val contentPadV: Dp
)

/** Mesmos degraus do `BackButton` do pague, escolhidos pela altura da tela. */
@Composable
private fun rememberBackButtonTokens(): BackButtonTokens {
    val h = screenHeightDp()
    return remember(h) {
        when {
            h >= 640 -> BackButtonTokens(
                topPad = 22.dp,
                width = 120.dp,
                offsetX = (-20).dp,
                offsetY = 4.dp,
                textSizeSp = 16,
                contentPadH = 12.dp,
                contentPadV = 8.dp
            )
            h >= 560 -> BackButtonTokens(
                topPad = 0.dp,
                width = 108.dp,
                offsetX = 0.dp,
                offsetY = 10.dp,
                textSizeSp = 15,
                contentPadH = 10.dp,
                contentPadV = 8.dp
            )
            else -> BackButtonTokens(
                topPad = 20.dp,
                width = 100.dp,
                offsetX = (-12).dp,
                offsetY = 10.dp,
                textSizeSp = 14,
                contentPadH = 8.dp,
                contentPadV = 6.dp
            )
        }
    }
}

@Composable
fun BackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val t = rememberBackButtonTokens()

    Button(
        modifier = modifier
            .padding(top = t.topPad)
            .width(t.width)
            .offset(x = t.offsetX, y = t.offsetY),
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = t.contentPadH, vertical = t.contentPadV),
        colors = ButtonDefaults.buttonColors(
            containerColor = BrandBlack,
            contentColor = BrandWhite
        )
    ) {
        Text(
            text = "Voltar",
            color = BrandWhite,
            fontSize = t.textSizeSp.sp,
            style = MaterialTheme.typography.labelLarge
        )
    }
}
