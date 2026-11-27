package com.bleconfigurator.presentation.management

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * O estado por dispositivo é persistido como JSON. Um técnico que já usou a tela tem
 * gravado o formato antigo, de nove campos — e gravado sem `encodeDefaults`, quando o
 * padrão do Hall ainda era `true`. Se a leitura errasse aqui, a tela mostraria outra
 * configuração no aparelho de quem mais usa a ferramenta.
 */
class ManagementStateCodecTest {

    @Test
    fun jsonDoFormatoAntigoGanhaOsDefaultsDosCamposNovos() {
        val jsonAntigo = """
            {"AA:BB":{"volumeDisplayed":350,"stepsForward":610,"stepsBackward":310,
             "selectedSensor":"TITAN","valorTap":205,"valorProveta":200,
             "cupDistance":90,"ledColor":"00FF00","clientTimeout":7,
             "useHallPositioning":true}}
        """.trimIndent()

        val estado = ManagementStateCodec.decode(jsonAntigo).getValue("AA:BB")

        // O que estava salvo continua valendo.
        assertEquals(350, estado.volumeDisplayed)
        assertEquals(SensorModel.TITAN, estado.selectedSensor)
        assertEquals("00FF00", estado.ledColor)

        // E o que não estava vem com o default.
        assertEquals(IntegrationMode.NONE, estado.integrationMode)
        assertEquals(ComMode.BLE_AND_UART, estado.comMode)
        assertEquals(BleGroup.OFF, estado.bleGroup)
        assertEquals(400, estado.liquidMl)
        assertEquals(false, estado.rfidHexMode)
        assertEquals(2000, estado.foamMs)

        assertEquals(
            "CONFIG:350,610,310,1420,1025,90,00FF00,7,1,0,2,0,400,0,2000&",
            estado.toConfigPayload().toUartString()
        )
    }

    @Test
    fun hallAusenteNoFormatoAntigoQuerDizerLigado() {
        // Sem `encodeDefaults`, o Hall ligado (o padrão antigo) não era gravado.
        val jsonAntigoComHallLigado = """{"AA:BB":{"volumeDisplayed":350}}"""

        val estado = ManagementStateCodec.decode(jsonAntigoComHallLigado).getValue("AA:BB")

        assertEquals(true, estado.useHallPositioning)
    }

    @Test
    fun hallDesligadoGravadoNoFormatoAntigoContinuaDesligado() {
        val jsonAntigo = """{"AA:BB":{"useHallPositioning":false}}"""

        val estado = ManagementStateCodec.decode(jsonAntigo).getValue("AA:BB")

        assertEquals(false, estado.useHallPositioning)
    }

    @Test
    fun idaEVoltaPreservaOEstadoComONovoPadraoDoHall() {
        // Agora o padrão é `false`. Com `encodeDefaults` a chave é sempre gravada, então o
        // Hall desligado não pode voltar como ligado pela regra do formato antigo.
        val estados = mapOf(
            "AA:BB" to ManagementState(),
            "CC:DD" to ManagementState(
                useHallPositioning = true,
                integrationMode = IntegrationMode.ZIGPOS,
                bleGroup = BleGroup.F,
                rfidHexMode = true
            )
        )

        val lidos = ManagementStateCodec.decode(ManagementStateCodec.encode(estados))

        assertEquals(estados, lidos)
        assertEquals(false, lidos.getValue("AA:BB").useHallPositioning)
    }

    @Test
    fun enumDesconhecidoCaiNoDefaultSemDescartarOsOutrosDispositivos() {
        val json = """
            {"AA:BB":{"comMode":"MODO_DO_FUTURO","useHallPositioning":false},
             "CC:DD":{"bleGroup":"C","useHallPositioning":false}}
        """.trimIndent()

        val lidos = ManagementStateCodec.decode(json)

        assertEquals(ComMode.BLE_AND_UART, lidos.getValue("AA:BB").comMode)
        assertEquals(BleGroup.C, lidos.getValue("CC:DD").bleGroup)
    }
}
