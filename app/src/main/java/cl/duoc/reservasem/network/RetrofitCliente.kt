package cl.duoc.reservasem.network

import cl.duoc.reservasem.BuildConfig
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Cliente centralizado Retrofit para consumo de APIs Externas (Open-Meteo)
 * y Microservicio Spring Boot portable (desacoplado vía BuildConfig.BASE_URL).
 */
object RetrofitCliente {

    private const val CLIMA_BASE_URL = "https://api.open-meteo.com/"

    /**
     * URL base del microservicio Spring Boot inyectada por buildType (debug / release).
     */
    val springBootBaseUrl: String
        get() = BuildConfig.BASE_URL

    private val okHttpClient: OkHttpClient by lazy {
        val timeoutSeconds = BuildConfig.NETWORK_TIMEOUT_SECONDS
        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BODY
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }
        OkHttpClient.Builder()
            .connectTimeout(timeoutSeconds, TimeUnit.SECONDS)
            .readTimeout(timeoutSeconds, TimeUnit.SECONDS)
            .writeTimeout(timeoutSeconds, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .build()
    }

    val climaService: ClimaApiServicio by lazy {
        Retrofit.Builder()
            .baseUrl(CLIMA_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ClimaApiServicio::class.java)
    }

    val springBootService: SpringBootApiServicio by lazy {
        Retrofit.Builder()
            .baseUrl(BuildConfig.BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(SpringBootApiServicio::class.java)
    }

    /**
     * Mapea el código de tiempo WMO de Open-Meteo a una descripción táctica y emoji.
     */
    fun interpretarCodigoClima(codigo: Int?): Pair<String, String> {
        return when (codigo) {
            0 -> Pair("Despejado", "☀️")
            1, 2 -> Pair("Parcialmente nublado", "🌤️")
            3 -> Pair("Nublado", "☁️")
            45, 48 -> Pair("Niebla", "🌫️")
            51, 53, 55 -> Pair("Llovizna leve", "🌦️")
            61, 63, 65 -> Pair("Lluvia moderada/fuerte", "🌧️")
            71, 73, 75 -> Pair("Nevada", "❄️")
            80, 81, 82 -> Pair("Chubascos", "🌧️")
            95, 96, 99 -> Pair("Tormenta eléctrica", "⛈️")
            else -> Pair("Condición estándar", "⛅")
        }
    }
}
