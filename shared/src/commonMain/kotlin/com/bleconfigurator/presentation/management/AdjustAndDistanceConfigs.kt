package com.bleconfigurator.presentation.management

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bleconfigurator.presentation.theme.BrandGold

@Composable
fun AdjustAndDistanceConfigs(
    adjustValue: Int,
    cupDistance: Int,
    onAdjustChange: (Int) -> Unit,
    onCupDistanceChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    SectionCard(title = "3. AJUSTE E DISTÂNCIA", modifier = modifier) {
        ConfigRow(
            icon = Icons.Default.Tune,
            iconTint = Color(0xFF4DD0E1),
            title = "Adjust",
            subtitle = "Ajuste (decimal)"
        ) {
            NumberStepper(
                value = adjustValue,
                onDecrement = { if (adjustValue > 0) onAdjustChange(adjustValue - 1) },
                onIncrement = { onAdjustChange(adjustValue + 1) },
                displayValue = (adjustValue.toDouble() / 1000.0).toString()
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        ConfigRow(
            icon = Icons.Default.Straighten,
            iconTint = Color(0xFFCE93D8),
            title = "Cup Distance",
            subtitle = "Distância / parâmetro do copo"
        ) {
            NumberStepper(
                value = cupDistance,
                onDecrement = { if (cupDistance > 0) onCupDistanceChange(cupDistance - 1) },
                onIncrement = { onCupDistanceChange(cupDistance + 1) }
            )
        }
    }
}
