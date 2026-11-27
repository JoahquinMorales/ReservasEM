package cl.duoc.reservasem.network

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Servicio Retrofit para la API Externa de Meteorología (Open-Meteo).
 * Consulta en tiempo real las condiciones meteorológicas sobre el campus deportivo de la Escuela Militar (Santiago, Chile).
 */
interface ClimaApiServicio {

    @GET("v1/forecast")
    suspend fun consultarClimaActual(
        @Query("latitude") latitud: Double = -33.419,
        @Query("longitude") longitud: Double = -70.589,
        @Query("current") parametros: String = "temperature_2m,relative_humidity_2m,apparent_temperature,precipitation,weather_code,wind_speed_10m",
        @Query("timezone") zonaHoraria: String = "America/Santiago"
    ): Response<ClimaRespuesta>
}
