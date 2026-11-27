package com.bleconfigurator.presentation.management

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

@Composable
fun SensorConfigs(
    selectedSensor: SensorModel,
    onSensorSelected: (SensorModel) -> Unit,
    modifier: Modifier = Modifier
) {
    SectionCard(title = "2. SENSOR (TICK)", modifier = modifier) {
        ConfigRow(
            icon = Icons.Default.GraphicEq,
            iconTint = Color(0xFF7B6CF0),
            title = "Tick (sensor)",
            subtitle = "Selecione o modelo do sensor"
        ) {
            EnumDropdown(
                selectedLabel = selectedSensor.displayName,
                options = SensorModel.entries,
                labelOf = { it.displayName },
                onSelected = onSensorSelected
            )
        }
    }
}
