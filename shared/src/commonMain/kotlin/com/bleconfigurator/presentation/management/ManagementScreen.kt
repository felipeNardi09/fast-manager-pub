package com.bleconfigurator.presentation.management

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bleconfigurator.platform.KeepScreenOn
import com.bleconfigurator.presentation.components.AppHeader
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ManagementScreen(
    onBack: () -> Unit,
    viewModel: ManagementViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val uartPreview by viewModel.uartPreview.collectAsStateWithLifecycle()
    val zeroCalibrationPreview by viewModel.zeroCalibrationPreview.collectAsStateWithLifecycle()
    val chatState by viewModel.chatState.collectAsStateWithLifecycle()
    val testManagerState by viewModel.testManagerState.collectAsStateWithLifecycle()
    val deviceTabs by viewModel.deviceTabs.collectAsStateWithLifecycle()
    val selectedDeviceId by viewModel.selectedDeviceId.collectAsStateWithLifecycle()
    val anyTestRunning by viewModel.anyTestRunning.collectAsStateWithLifecycle()
    val selectedRssi by viewModel.selectedDeviceRssi.collectAsStateWithLifecycle()

    KeepScreenOn(enabled = anyTestRunning)

    Scaffold(
        topBar = { AppHeader(title = "Configuração da torneira", onBack = onBack) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (deviceTabs.isNotEmpty()) {
                DeviceNavBar(
                    devices = deviceTabs,
                    selectedDeviceId = selectedDeviceId,
                    onSelectDevice = viewModel::selectDevice,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
                ConnectionQualityIndicator(
                    rssi = selectedRssi,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            if (deviceTabs.isEmpty()) {
                EmptyDevicesMessage()
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    VolumeAndMovementConfigs(
                        volumeDisplayed = state.volumeDisplayed,
                        stepsForward = state.stepsForward,
                        stepsBackward = state.stepsBackward,
                        onVolumeDisplayedChange = viewModel::updateVolumeDisplayed,
                        onStepsForwardChange = viewModel::updateStepsForward,
                        onStepsBackwardChange = viewModel::updateStepsBackward
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    SensorConfigs(
                        selectedSensor = state.selectedSensor,
                        onSensorSelected = viewModel::updateSelectedSensor
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    AdjustAndDistanceConfigs(
                        valorTap = state.valorTap,
                        valorProveta = state.valorProveta,
                        cupDistance = state.cupDistance,
                        onValorTapChange = viewModel::updateValorTap,
                        onValorProvetaChange = viewModel::updateValorProveta,
                        onCupDistanceChange = viewModel::updateCupDistance
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    LedConfigs(
                        ledColor = state.ledColor,
                        onLedColorChange = viewModel::updateLedColor
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OtherConfigs(
                        clientTimeout = state.clientTimeout,
                        useHallPositioning = state.useHallPositioning,
                        onClientTimeoutChange = viewModel::updateClientTimeout,
                        onUseHallPositioningChange = viewModel::updateUseHallPositioning
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    ManagerControls(
                        onStart = viewModel::sendManagerStart,
                        onStop = viewModel::sendManagerStop
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    ZeroCalibrationOutput(
                        uartString = zeroCalibrationPreview,
                        onZeroCalibration = viewModel::sendZeroCalibration
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    ConfigOutput(
                        uartString = uartPreview,
                        onCopy = { /* TODO: copy to clipboard */ },
                        onLoadCurrent = { /* TODO: load config from device */ },
                        onSendConfig = viewModel::sendConfig
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    TestManager(
                        state = testManagerState,
                        onLiquidChange = viewModel::updateTestManagerLiquid,
                        onFoamChange = viewModel::updateTestManagerFoam,
                        onFoamDecayMinutesChange = viewModel::updateTestManagerFoamDecayMinutes,
                        onFoamMsAfterDecayChange = viewModel::updateTestManagerFoamMsAfterDecay,
                        onIntervalChange = viewModel::updateTestManagerInterval,
                        onToggle = viewModel::toggleTestManager
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    BuscarConfiguracaoButton(onClick = viewModel::sendGetConfig)
                    Spacer(modifier = Modifier.height(12.dp))
                    ChatComponent(state = chatState)
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun EmptyDevicesMessage() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Nenhum dispositivo conectado. Conecte um dispositivo para configurar.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
        )
    }
}
