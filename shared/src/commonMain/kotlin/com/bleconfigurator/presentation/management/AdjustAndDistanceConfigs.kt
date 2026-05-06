package com.bleconfigurator.presentation.management

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun AdjustAndDistanceConfigs(
    valorTap: Int,
    valorProveta: Int,
    cupDistance: Int,
    onValorTapChange: (Int) -> Unit,
    onValorProvetaChange: (Int) -> Unit,
    onCupDistanceChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val calibrationPct = if (valorProveta > 0) {
        valorTap.toDouble() / valorProveta.toDouble() * 100.0
    } else {
        0.0
    }

    SectionCard(title = "3. CALIBRAÇÃO E DISTÂNCIA", modifier = modifier) {
        ConfigRow(
            icon = Icons.Default.WaterDrop,
            iconTint = Color(0xFF4DD0E1),
            title = "Valor do tap (mL)",
            subtitle = "Volume medido na torneira"
        ) {
            NumberInput(
                value = valorTap,
                onValueChange = onValorTapChange,
                minValue = 1
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        ConfigRow(
            icon = Icons.Default.Science,
            iconTint = Color(0xFFCE93D8),
            title = "Valor da proveta (mL)",
            subtitle = "Volume de referência na proveta"
        ) {
            NumberInput(
                value = valorProveta,
                onValueChange = onValorProvetaChange,
                minValue = 1
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Column {
            Text(
                text = "CALIBRAÇÃO",
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = run {
                    val cents = (calibrationPct * 100).toInt()
                    "${cents / 100}.${(cents % 100).toString().padStart(2, '0')}%"
                },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "adjust = ${if (valorProveta > 0) (valorTap.toDouble() / valorProveta.toDouble() * 1000).toInt() else 1000}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        ConfigRow(
            icon = Icons.Default.Straighten,
            iconTint = Color(0xFFFFB74D),
            title = "Cup Distance",
            subtitle = "Distância / parâmetro do copo"
        ) {
            NumberInput(
                value = cupDistance,
                onValueChange = onCupDistanceChange
            )
        }
    }
}
