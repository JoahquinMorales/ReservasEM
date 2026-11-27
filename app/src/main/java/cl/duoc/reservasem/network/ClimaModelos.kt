package cl.duoc.reservasem.network

import com.google.gson.annotations.SerializedName

/**
 * Modelos de datos para el consumo de la API Externa Open-Meteo.
 * Permite evaluar el estado meteorológico y operacional de las canchas abiertas de la Escuela Militar.
 */
data class ClimaRespuesta(
    @SerializedName("latitude") val latitud: Double,
    @SerializedName("longitude") val longitud: Double,
    @SerializedName("current") val actual: ClimaActualDto?
)

data class ClimaActualDto(
    @SerializedName("time") val hora: String?,
    @SerializedName("temperature_2m") val temperatura: Double?,
    @SerializedName("relative_humidity_2m") val humedad: Int?,
    @SerializedName("apparent_temperature") val sensacionTermica: Double?,
    @SerializedName("precipitation") val precipitacion: Double?,
    @SerializedName("weather_code") val codigoClima: Int?,
    @SerializedName("wind_speed_10m") val velocidadViento: Double?
)

/**
 * Modelo simplificado para la UI institucional.
 */
data class CondicionClimaTactico(
    val temperaturaTexto: String = "--°C",
    val estadoDescripcion: String = "Consultando meteorología...",
    val condicionOperacional: String = "OPERATIVO",
    val vientoTexto: String = "-- km/h",
    val esAptoParaAireLibre: Boolean = true,
    val iconoClima: String = "🌤️"
)
