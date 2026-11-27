package com.bleconfigurator.presentation.management

enum class SensorModel(val label: String, val tickValue: Int) {
    FT_330("FT-330", 2724),
    FT_110("FT-110", 4700),
    FHKU_4_0("FHKU 4.0", 381),
    FHKU_5_6("FHKU 5.6", 236),
    TITAN("TITAN", 1420),
    SEA_900_K_VARIABLE("SEA 900 (k variável)", 900),
    SEA_900_K_FIXED("SEA 900 (k fixo)", 901),
    SEA_1200("SEA 1200", 1200);

    val displayName: String get() = "$label ($tickValue)"

    companion object {
        /** Sensor cujo tick bate com o valor lido do dispositivo, ou null se for desconhecido. */
        fun fromTick(tick: Int): SensorModel? = entries.firstOrNull { it.tickValue == tick }
    }
}
