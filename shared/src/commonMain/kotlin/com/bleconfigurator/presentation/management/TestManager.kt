package com.bleconfigurator.presentation.management

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BubbleChart
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val GreenStart = Color(0xFF2E7D32)
private val RedStop = Color(0xFFC62828)

@Composable
fun TestManager(
    state: TestManagerState,
    onLiquidChange: (Int) -> Unit,
    onFoamChange: (Int) -> Unit,
    onFoamDecayMinutesChange: (Int) -> Unit,
    onFoamMsAfterDecayChange: (Int) -> Unit,
    onIntervalChange: (Int) -> Unit,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    SectionCard(title = "7. TESTE MANAGER", modifier = modifier) {
        ConfigRow(
            icon = Icons.Default.WaterDrop,
            iconTint = Color(0xFF4FC3F7),
            title = "Liquid",
            subtitle = "Volume de líquido (mL)"
        ) {
            NumberInput(
                value = state.liquid,
                onValueChange = onLiquidChange,
                minValue = 1
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        ConfigRow(
            icon = Icons.Default.BubbleChart,
            iconTint = Color(0xFFFFCA28),
            title = "Foam",
            subtitle = "Volume de espuma (mL)"
        ) {
            NumberInput(
                value = state.foam,
                onValueChange = onFoamChange,
                minValue = 0
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        ConfigRow(
            icon = Icons.Default.HourglassBottom,
            iconTint = Color(0xFFCE93D8),
            title = "Foam Decay (min)",
            subtitle = "Tempo de decaimento da espuma"
        ) {
            NumberInput(
                value = state.foamDecayMinutes,
                onValueChange = onFoamDecayMinutesChange,
                minValue = 0
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        ConfigRow(
            icon = Icons.Default.Timer,
            iconTint = Color(0xFF4DD0E1),
            title = "Foam ms after decay",
            subtitle = "Espuma residual após decaimento (ms)"
        ) {
            NumberInput(
                value = state.foamMsAfterDecay,
                onValueChange = onFoamMsAfterDecayChange,
                minValue = 0
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        ConfigRow(
            icon = Icons.Default.Timer,
            iconTint = Color(0xFF66BB6A),
            title = "Intervalo (s)",
            subtitle = "Envia a cada X segundos enquanto ativo"
        ) {
            NumberInput(
                value = state.intervalSeconds,
                onValueChange = onIntervalChange,
                minValue = 1
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        ToggleButton(isRunning = state.isRunning, onClick = onToggle)
    }
}

@Composable
private fun ToggleButton(isRunning: Boolean, onClick: () -> Unit) {
    val containerColor = if (isRunning) RedStop else GreenStart
    val label = if (isRunning) "PARAR TESTE" else "INICIAR TESTE"
    val icon: ImageVector = if (isRunning) Icons.Default.Stop else Icons.Default.PlayArrow

    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(52.dp),
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.buttonColors(containerColor = containerColor)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            lineHeight = 15.sp
        )
    }
}

