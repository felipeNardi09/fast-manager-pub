package com.bleconfigurator.presentation.management

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bleconfigurator.platform.KeepScreenOn
import com.bleconfigurator.presentation.components.BackButton
import com.bleconfigurator.presentation.components.MyTappLogoHeader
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

    // Mesmo layout do Teste Fast do pague: fundo preto, cabeçalho com o logo myTapp
    // centralizado e borda inferior dourada, e o chat fixo no rodapé.
    ManagementTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(color = ManagementColors.background)
                .statusBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ManagementHeader(onBack = onBack)

            if (deviceTabs.isEmpty()) {
                EmptyDevicesMessage(modifier = Modifier.weight(1f))
            } else {
                DeviceNavBar(
                    devices = deviceTabs,
                    selectedDeviceId = selectedDeviceId,
                    onSelectDevice = viewModel::selectDevice,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp)
                )
                ConnectionQualityIndicator(
                    rssi = selectedRssi,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    VolumeAndMovementConfigs(
                        volumeDisplayed = state.volumeDisplayed,
                        stepsForward = state.stepsForward,
                        stepsBackward = state.stepsBackward,
                        onVolumeDisplayedChange = viewModel::updateVolumeDisplayed,
                        onStepsForwardChange = viewModel::updateStepsForward,
                        onStepsBackwardChange = viewModel::updateStepsBackward
                    )
                    SensorConfigs(
                        selectedSensor = state.selectedSensor,
                        onSensorSelected = viewModel::updateSelectedSensor
                    )
                    AdjustAndDistanceConfigs(
                        valorTap = state.valorTap,
                        valorProveta = state.valorProveta,
                        cupDistance = state.cupDistance,
                        onValorTapChange = viewModel::updateValorTap,
                        onValorProvetaChange = viewModel::updateValorProveta,
                        onCupDistanceChange = viewModel::updateCupDistance
                    )
                    LedConfigs(
                        ledColor = state.ledColor,
                        onLedColorChange = viewModel::updateLedColor
                    )
                    OtherConfigs(
                        clientTimeout = state.clientTimeout,
                        useHallPositioning = state.useHallPositioning,
                        rfidHexMode = state.rfidHexMode,
                        onClientTimeoutChange = viewModel::updateClientTimeout,
                        onUseHallPositioningChange = viewModel::updateUseHallPositioning,
                        onRfidHexModeChange = viewModel::updateRfidHexMode
                    )
                    IntegrationAndComConfigs(
                        integrationMode = state.integrationMode,
                        comMode = state.comMode,
                        bleGroup = state.bleGroup,
                        onIntegrationModeChange = viewModel::updateIntegrationMode,
                        onComModeChange = viewModel::updateComMode,
                        onBleGroupChange = viewModel::updateBleGroup
                    )
                    FlashServingDefaults(
                        liquidMl = state.liquidMl,
                        foamMs = state.foamMs,
                        onLiquidMlChange = viewModel::updateLiquidMl,
                        onFoamMsChange = viewModel::updateFoamMs
                    )
                    ManagerControls(
                        onStart = viewModel::sendManagerStart,
                        onStop = viewModel::sendManagerStop
                    )
                    ZeroCalibrationOutput(
                        uartString = zeroCalibrationPreview,
                        onZeroCalibration = viewModel::sendZeroCalibration
                    )
                    ConfigOutput(
                        uartString = uartPreview,
                        onSendConfig = viewModel::sendConfig
                    )
                    TestManager(
                        state = testManagerState,
                        onLiquidChange = viewModel::updateTestManagerLiquid,
                        onFoamChange = viewModel::updateTestManagerFoam,
                        onFoamDecayMinutesChange = viewModel::updateTestManagerFoamDecayMinutes,
                        onFoamMsAfterDecayChange = viewModel::updateTestManagerFoamMsAfterDecay,
                        onIntervalChange = viewModel::updateTestManagerInterval,
                        onToggle = viewModel::toggleTestManager
                    )
                    BuscarConfiguracaoButton(onClick = viewModel::sendGetConfig)
                }

                // Chat fixo no rodapé — fora do scroll, sempre visível para o técnico ver o
                // envio e a resposta do dispositivo sem precisar rolar até o fim. A borda
                // superior dourada separa esta área fixa do conteúdo rolável acima.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(color = ManagementColors.background)
                        .drawBehind {
                            val strokeWidth = 2.dp.toPx()
                            drawLine(
                                color = ManagementColors.accent,
                                start = Offset(0f, strokeWidth / 2),
                                end = Offset(size.width, strokeWidth / 2),
                                strokeWidth = strokeWidth
                            )
                        }
                ) {
                    ChatComponent(
                        state = chatState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(top = 12.dp, bottom = 16.dp)
                            .navigationBarsPadding()
                    )
                }
            }
        }
    }
}

@Composable
private fun ManagementHeader(onBack: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                val strokeWidth = 2.dp.toPx()
                val y = size.height - strokeWidth / 2
                drawLine(
                    color = ManagementColors.accent,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = strokeWidth
                )
            }
    ) {
        BackButton(
            onClick = onBack,
            modifier = Modifier.align(Alignment.CenterStart)
        )
        MyTappLogoHeader(modifier = Modifier.align(Alignment.Center))
    }
}

@Composable
private fun EmptyDevicesMessage(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Nenhum dispositivo conectado. Conecte um dispositivo para configurar.",
            fontSize = 14.sp,
            color = ManagementColors.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
