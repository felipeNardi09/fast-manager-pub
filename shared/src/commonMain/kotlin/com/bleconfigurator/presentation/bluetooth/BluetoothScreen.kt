package com.bleconfigurator.presentation.bluetooth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bleconfigurator.data.ble.BleConnectionState
import com.bleconfigurator.platform.rememberBluetoothPermissionsLauncher
import com.bleconfigurator.presentation.components.AppHeader
import com.bleconfigurator.presentation.components.PrimaryButton
import com.bleconfigurator.presentation.components.SecondaryButton
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun BluetoothScreen(
    onBack: () -> Unit,
    viewModel: BluetoothViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val simulateDisconnect by viewModel.simulateDisconnect.collectAsStateWithLifecycle()

    val requestPermissions = rememberBluetoothPermissionsLauncher { granted ->
        if (granted) viewModel.onStartScan() else viewModel.onPermissionDenied()
    }

    Scaffold(
        topBar = { AppHeader(title = "Bluetooth", onBack = onBack) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            StatusCard(label = state.statusLabel)
            Spacer(Modifier.height(12.dp))

            state.errorMessage?.let {
                ErrorBanner(message = it)
                Spacer(Modifier.height(12.dp))
            }

            PrimaryButton(
                text = state.scanButtonLabel,
                onClick = {
                    if (state.isScanning) viewModel.onStopScan()
                    else requestPermissions()
                },
                modifier = Modifier.fillMaxWidth()
            )

            if (state.connectedCount > 0) {
                Spacer(Modifier.height(8.dp))
                SecondaryButton(
                    text = "DESCONECTAR TODOS",
                    onClick = viewModel::onDisconnectAll,
                    modifier = Modifier.fillMaxWidth()
                )
            }

//            Spacer(Modifier.height(12.dp))
//            SimulateDisconnectToggle(
//                enabled = simulateDisconnect,
//                onToggle = viewModel::onToggleSimulateDisconnect
//            )

            Spacer(Modifier.height(16.dp))

            Text(
                text = "Dispositivos",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(8.dp))

            DeviceNameFilter(
                value = state.nameFilter,
                onValueChange = viewModel::onNameFilterChange,
                resultLabel = filterResultLabel(state)
            )
            Spacer(Modifier.height(8.dp))

            if (state.devices.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = when {
                            state.nameFilter.isNotEmpty() ->
                                "Nenhum dispositivo encontrado para \"${state.nameFilter}\"."
                            state.isScanning -> "Procurando..."
                            else -> "Nenhum dispositivo. Toque em \"Iniciar busca\"."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(items = state.devices, key = { it.id }) { device ->
                        val connState = state.connections[device.id]
                        val isConnected = connState is BleConnectionState.Connected
                        val isConnecting = connState is BleConnectionState.Connecting
                        BleDeviceRow(
                            device = device,
                            isConnected = isConnected,
                            isConnecting = isConnecting,
                            enabled = true,
                            onClick = { viewModel.onDeviceClick(device) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DeviceNameFilter(
    value: String,
    onValueChange: (String) -> Unit,
    resultLabel: String?
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text("Filtrar por nome") },
        leadingIcon = {
            Icon(imageVector = Icons.Default.Search, contentDescription = null)
        },
        trailingIcon = {
            if (value.isNotEmpty()) {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(
                        imageVector = Icons.Default.Clear,
                        contentDescription = "Limpar filtro"
                    )
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    )
    if (resultLabel != null) {
        Spacer(Modifier.size(4.dp))
        Text(
            text = resultLabel,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
        )
    }
}

private fun filterResultLabel(state: BluetoothUiState): String? {
    if (state.nameFilter.isEmpty()) return null
    return "${state.devices.size} de ${state.totalDeviceCount} dispositivo(s)"
}

@Composable
private fun SimulateDisconnectToggle(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Simular desconexão em 5s (teste)",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Força a queda da conexão após 5 segundos para validar a notificação.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        }
        Switch(checked = enabled, onCheckedChange = onToggle)
    }
}
