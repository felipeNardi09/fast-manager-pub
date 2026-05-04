package com.bleconfigurator.presentation.management

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun VolumeAndMovementConfigs(
    volumeDisplayed: Int,
    stepsForward: Int,
    stepsBackward: Int,
    onVolumeDisplayedChange: (Int) -> Unit,
    onStepsForwardChange: (Int) -> Unit,
    onStepsBackwardChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    SectionCard(title = "1. VOLUME E MOVIMENTO", modifier = modifier) {
        ConfigRow(
            icon = Icons.Default.WaterDrop,
            iconTint = Color(0xFF4FC3F7),
            title = "Volume exibido (mL)",
            subtitle = "Volume exibido / referência em mL"
        ) {
            NumberStepper(
                value = volumeDisplayed,
                onDecrement = { if (volumeDisplayed > 0) onVolumeDisplayedChange(volumeDisplayed - 1) },
                onIncrement = { onVolumeDisplayedChange(volumeDisplayed + 1) }
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        ConfigRow(
            icon = Icons.AutoMirrored.Filled.ArrowForward,
            iconTint = Color(0xFF66BB6A),
            title = "Steps Forward",
            subtitle = "Passos do motor para frente"
        ) {
            NumberStepper(
                value = stepsForward,
                onDecrement = { if (stepsForward > 0) onStepsForwardChange(stepsForward - 1) },
                onIncrement = { onStepsForwardChange(stepsForward + 1) }
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        ConfigRow(
            icon = Icons.AutoMirrored.Filled.ArrowBack,
            iconTint = Color(0xFFFF7043),
            title = "Steps Backward",
            subtitle = "Passos do motor para trás / retorno"
        ) {
            NumberStepper(
                value = stepsBackward,
                onDecrement = { if (stepsBackward > 0) onStepsBackwardChange(stepsBackward - 1) },
                onIncrement = { onStepsBackwardChange(stepsBackward + 1) }
            )
        }
    }
}
