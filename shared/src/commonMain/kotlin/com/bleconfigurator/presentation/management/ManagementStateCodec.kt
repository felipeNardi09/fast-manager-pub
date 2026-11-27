package com.bleconfigurator.presentation.management

import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject

/**
 * JSON do estado por dispositivo guardado no [com.bleconfigurator.data.storage.ConfigStore].
 *
 * Quem já usou a tela tem gravado o formato antigo, de nove campos. Os seis novos têm
 * default no [ManagementState], então o JSON antigo carrega sem eles; `coerceInputValues`
 * faz um valor de enum desconhecido cair no default em vez de descartar o mapa inteiro.
 */
internal object ManagementStateCodec {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        coerceInputValues = true
    }

    private val mapSerializer = MapSerializer(String.serializer(), ManagementState.serializer())

    fun encode(states: Map<String, ManagementState>): String =
        json.encodeToString(mapSerializer, states)

    fun decode(raw: String): Map<String, ManagementState> =
        json.parseToJsonElement(raw).jsonObject.mapValues { (_, element) ->
            json.decodeFromJsonElement(ManagementState.serializer(), element.withLegacyHallDefault())
        }

    /**
     * O padrão de `useHallPositioning` era `true` e passou a `false`, como no pague. Até a
     * troca o JSON era gravado sem `encodeDefaults`, então a chave só aparecia quando o Hall
     * estava desligado: chave ausente em dado antigo quer dizer Hall ligado. Sem isto, quem
     * salvou com o Hall ligado o veria desligado — e o próximo "Enviar config" desligaria o
     * Hall na placa. Com `encodeDefaults` a chave passa a ser gravada sempre, e a ausência
     * só acontece em dado do formato antigo.
     */
    private fun JsonElement.withLegacyHallDefault(): JsonElement {
        val fields = jsonObject
        if (HALL_KEY in fields) return fields
        return JsonObject(fields + (HALL_KEY to JsonPrimitive(true)))
    }

    private const val HALL_KEY = "useHallPositioning"
}
