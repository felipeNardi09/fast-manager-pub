package com.bleconfigurator.presentation.management

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * O "Buscar configuração" preenche a tela inteira a partir de uma linha de texto vinda
 * da placa. Se o parser aceitar o que não devia, o técnico calibra a torneira com
 * números que não são os do dispositivo — e a única evidência disso é o chorume no
 * chat. Daí os testes. Portados do GetConfigResponseTest do pague_e_retire_pos.
 */
class GetConfigResponseTest {

    private val resposta = "GET_CONFIG:300,600,300,2724,1042,100,FF0000,5,1&"

    private fun parse(raw: String): GetConfigSnapshot =
        assertNotNull(parseGetConfigResponse(raw), "resposta rejeitada: $raw")

    @Test
    fun respostaCompletaViraPayload() {
        val payload = parse(resposta)

        assertEquals(300, payload.volumeShown)
        assertEquals(600, payload.stepsForward)
        assertEquals(300, payload.stepsBackward)
        assertEquals(2724, payload.tick)
        assertEquals(1042, payload.adjust)
        assertEquals(100, payload.cupDist)
        assertEquals("FF0000", payload.ledColor)
        assertEquals(5, payload.clientTimeout)
        assertEquals(1, payload.useHallPositioning)
    }

    @Test
    fun quebraDeLinhaEMinusculasNoLedNaoAtrapalham() {
        val payload = parse("GET_CONFIG:300,600,300,2724,1042,100,ff00aa,5,0&\r\n")

        assertEquals("FF00AA", payload.ledColor)
        assertEquals(0, payload.useHallPositioning)
    }

    @Test
    fun mensagemDeOutroTipoEIgnorada() {
        assertNull(parseGetConfigResponse("SERVING:250,12&"))
        assertNull(parseGetConfigResponse("CONFIG:300,600,300,2724,1042,100,FF0000,5,1&"))
        assertNull(parseGetConfigResponse(""))
    }

    @Test
    fun respostaTruncadaOuIlegivelEIgnorada() {
        // Campos faltando.
        assertNull(parseGetConfigResponse("GET_CONFIG:300,600,300&"))
        // Número corrompido no meio.
        assertNull(parseGetConfigResponse("GET_CONFIG:300,600,3x0,2724,1042,100,FF0000,5,1&"))
        // Cor com tamanho errado.
        assertNull(parseGetConfigResponse("GET_CONFIG:300,600,300,2724,1042,100,FF00,5,1&"))
        // Cor com caractere fora do hexadecimal.
        assertNull(parseGetConfigResponse("GET_CONFIG:300,600,300,2724,1042,100,GG0000,5,1&"))
    }

    @Test
    fun tickConhecidoSelecionaOSensor() {
        val estado = ManagementState().withConfigSnapshot(parse(resposta))

        assertEquals(SensorModel.FT_330, estado.selectedSensor)
        assertEquals(300, estado.volumeDisplayed)
        assertEquals(100, estado.cupDistance)
        assertEquals("FF0000", estado.ledColor)
        assertEquals(5, estado.clientTimeout)
        assertEquals(true, estado.useHallPositioning)
    }

    @Test
    fun tickDesconhecidoPreservaOSensorEscolhido() {
        val anterior = ManagementState(selectedSensor = SensorModel.TITAN)
        val comTickEstranho = "GET_CONFIG:300,600,300,9999,1042,100,FF0000,5,1&"

        val estado = anterior.withConfigSnapshot(parse(comTickEstranho))

        assertEquals(SensorModel.TITAN, estado.selectedSensor)
    }

    @Test
    fun oAdjustLidoVoltaIdenticoNoProximoEnvio() {
        // `adjust = tap / proveta * 1000` não tem inverso único. O que importa é o
        // round-trip: reenviar a config depois de buscá-la tem de reproduzir os mesmos
        // nove campos, senão o "buscar" alteraria silenciosamente a calibração da placa.
        val estado = ManagementState().withConfigSnapshot(parse(resposta))

        val noveCampos = estado.toConfigPayload().toUartString()
            .removePrefix("CONFIG:")
            .split(",")
            .take(9)
            .joinToString(",")

        assertEquals("300,600,300,2724,1042,100,FF0000,5,1", noveCampos)
    }

    @Test
    fun buscarConfigNaoMexeNosCamposQueARespostaNaoCarrega() {
        // O GET_CONFIG devolve só os nove obrigatórios. Os seis opcionais são escolha do
        // técnico nesta tela: sobrescrevê-los com um default apagaria, por exemplo, o
        // grupo BLE que ele acabou de configurar.
        val anterior = ManagementState(
            integrationMode = IntegrationMode.ZIGPOS,
            comMode = ComMode.BLE_HUB,
            bleGroup = BleGroup.C,
            liquidMl = 350,
            rfidHexMode = true,
            foamMs = 1500
        )

        val estado = anterior.withConfigSnapshot(parse(resposta))

        assertEquals(IntegrationMode.ZIGPOS, estado.integrationMode)
        assertEquals(ComMode.BLE_HUB, estado.comMode)
        assertEquals(BleGroup.C, estado.bleGroup)
        assertEquals(350, estado.liquidMl)
        assertEquals(true, estado.rfidHexMode)
        assertEquals(1500, estado.foamMs)
    }

    @Test
    fun oConfigEnviadoTemOsQuinzeCamposNaOrdemDoProtocolo() {
        val estado = ManagementState(
            volumeDisplayed = 400,
            stepsForward = 600,
            stepsBackward = 300,
            selectedSensor = SensorModel.FT_330,
            valorTap = 1000,
            valorProveta = 1000,
            cupDistance = 30,
            ledColor = "FF0000",
            clientTimeout = 5000,
            useHallPositioning = false,
            integrationMode = IntegrationMode.NONE,
            comMode = ComMode.BLE_AND_UART,
            bleGroup = BleGroup.A,
            liquidMl = 400,
            rfidHexMode = false,
            foamMs = 2000
        )

        assertEquals(
            "CONFIG:400,600,300,2724,1000,30,FF0000,5000,0,0,2,A,400,0,2000&",
            estado.toConfigPayload().toUartString()
        )
    }

    @Test
    fun mensagemCabeNoBufferDe80BytesDaPlacaMesmoNoPiorCaso() {
        // O RX da placa tem 80 bytes (RX_BUFFER_SIZE) e o CONFIG de 15 campos chega a 79.
        // Sem o corte em u16, `adjust` — que é derivado de tap/proveta — estoura sozinho a
        // mensagem inteira, e a placa descarta tudo em silêncio.
        val extremo = ManagementState(
            volumeDisplayed = 99_999,
            stepsForward = 99_999,
            stepsBackward = 99_999,
            valorTap = 99_999,
            valorProveta = 1,
            cupDistance = 99_999,
            clientTimeout = 99_999,
            liquidMl = 99_999,
            foamMs = 99_999,
            bleGroup = BleGroup.O
        )

        val uart = extremo.toConfigPayload().toUartString()

        assertTrue(uart.length <= 79, "mensagem com ${uart.length} bytes: $uart")
    }
}
