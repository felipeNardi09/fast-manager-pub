package com.bleconfigurator.presentation.management

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Nfc
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun OtherConfigs(
    clientTimeout: Int,
    useHallPositioning: Boolean,
    rfidHexMode: Boolean,
    onClientTimeoutChange: (Int) -> Unit,
    onUseHallPositioningChange: (Boolean) -> Unit,
    onRfidHexModeChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    SectionCard(title = "5. OUTROS", modifier = modifier) {
        ConfigRow(
            icon = Icons.Default.Timer,
            iconTint = Color(0xFF4DD0E1),
            title = "Client Timeout (s)",
            subtitle = "Timeout do cliente"
        ) {
            NumberInput(value = clientTimeout, onValueChange = onClientTimeoutChange)
        }
        Spacer(modifier = Modifier.height(12.dp))
        ConfigRow(
            icon = Icons.Default.GpsFixed,
            iconTint = Color(0xFF66BB6A),
            title = "Use Hall Positioning",
            subtitle = "Usar posicionamento por sensor Hall"
        ) {
            ConfigSwitch(checked = useHallPositioning, onCheckedChange = onUseHallPositioningChange)
        }
        Spacer(modifier = Modifier.height(12.dp))
        ConfigRow(
            icon = Icons.Default.Nfc,
            iconTint = Color(0xFFFFB74D),
            title = "RFID em hexadecimal",
            subtitle = "Campo 14 · ID do cartão em hexa em vez de decimal"
        ) {
            ConfigSwitch(checked = rfidHexMode, onCheckedChange = onRfidHexModeChange)
        }
    }
}

@Composable
private fun ConfigSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        colors = SwitchDefaults.colors(
            checkedTrackColor = Color(0xFF2979FF),
            checkedThumbColor = Color.White
        )
    )
}
