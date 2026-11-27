package com.bleconfigurator.presentation.management

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.Waves
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Campos 13 e 15 do CONFIG. Têm o mesmo nome dos dois primeiros campos do INIT_SERVING,
 * mas não são a mesma coisa: o INIT_SERVING só altera o valor de runtime, e estes são
 * gravados na flash — é o que a placa usa depois de um reset, antes da primeira servida.
 */
@Composable
fun FlashServingDefaults(
    liquidMl: Int,
    foamMs: Int,
    onLiquidMlChange: (Int) -> Unit,
    onFoamMsChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    SectionCard(title = "PADRÕES EM FLASH", modifier = modifier) {
        ConfigRow(
            icon = Icons.Default.LocalDrink,
            iconTint = Color(0xFFFFD54F),
            title = "Líquido (ml)",
            subtitle = "Campo 13 · volume usado após um reset, antes da 1ª servida"
        ) {
            NumberInput(value = liquidMl, onValueChange = onLiquidMlChange, maxValue = 65535)
        }
        Spacer(modifier = Modifier.height(12.dp))
        ConfigRow(
            icon = Icons.Default.Waves,
            iconTint = Color(0xFF4FC3F7),
            title = "Espuma (ms)",
            subtitle = "Campo 15 · tempo de espuma gravado em flash"
        ) {
            NumberInput(value = foamMs, onValueChange = onFoamMsChange, maxValue = 65535)
        }
    }
}
