package com.bleconfigurator.presentation.management

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.SettingsEthernet
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Campos 10 a 12 do CONFIG. Definem com quem a placa fala, e não como ela serve:
 * trocar aqui pode deixar a torneira inalcançável pelo caminho em uso — daí os
 * subtítulos dizerem o efeito, e não só o nome do campo.
 */
@Composable
fun IntegrationAndComConfigs(
    integrationMode: IntegrationMode,
    comMode: ComMode,
    bleGroup: BleGroup,
    onIntegrationModeChange: (IntegrationMode) -> Unit,
    onComModeChange: (ComMode) -> Unit,
    onBleGroupChange: (BleGroup) -> Unit,
    modifier: Modifier = Modifier
) {
    SectionCard(title = "INTEGRAÇÃO E COMUNICAÇÃO", modifier = modifier) {
        ConfigRow(
            icon = Icons.Default.Hub,
            iconTint = Color(0xFF7B6CF0),
            title = "Modo Evento",
            subtitle = "Campo 10 · ${integrationMode.description}"
        ) {
            EnumDropdown(
                selectedLabel = integrationMode.label,
                options = IntegrationMode.entries,
                labelOf = { it.label },
                onSelected = onIntegrationModeChange
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        ConfigRow(
            icon = Icons.Default.SettingsEthernet,
            iconTint = Color(0xFF4DD0E1),
            title = "Canal de comunicação",
            subtitle = "Campo 11 · ${comMode.description}"
        ) {
            EnumDropdown(
                selectedLabel = comMode.label,
                options = ComMode.entries,
                labelOf = { it.label },
                onSelected = onComModeChange
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        ConfigRow(
            icon = Icons.Default.Groups,
            iconTint = Color(0xFF66BB6A),
            title = "Grupo BLE",
            subtitle = "Campo 12 · hub alvo do BLE central (A a O)"
        ) {
            EnumDropdown(
                selectedLabel = bleGroup.label,
                options = BleGroup.entries,
                labelOf = { it.label },
                onSelected = onBleGroupChange
            )
        }
    }
}
