package com.mutenroid.meteosix.data

import com.mutenroid.meteosix.domain.MADRID
import com.mutenroid.meteosix.domain.Place
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class MeteoSixClient(
    private val baseUrl: String = BASE_URL,
    private val client: OkHttpClient = defaultClient(),
    private val userAgent: String = DEFAULT_USER_AGENT,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    suspend fun fetchForecast(
        apiKey: String,
        latitude: Double,
        longitude: Double,
        days: Int = 5,
    ): MeteoSixResponse {
        val key = normalizedApiKey(apiKey)

        val endTime = MeteoSixParser.buildForecastEndTime(days)
        val url = buildUrl(
            "getNumericForecastInfo",
            listOf(
                "coords" to "$longitude,$latitude",
                "variables" to FORECAST_VARIABLES.joinToString(","),
                "lang" to "es",
                "tz" to MADRID.id,
                "format" to "application/json",
                "endTime" to endTime,
                "API_KEY" to key,
            ),
        )
        return getJson(url)
    }

    suspend fun fetchSolarInfo(
        apiKey: String,
        latitude: Double,
        longitude: Double,
        days: Int = 5,
    ): MeteoSixResponse {
        val key = normalizedApiKey(apiKey)

        val endTime = MeteoSixParser.buildForecastEndTime(days)
        val url = buildUrl(
            "getSolarInfo",
            listOf(
                "coords" to "$longitude,$latitude",
                "lang" to "es",
                "tz" to MADRID.id,
                "format" to "application/json",
                "endTime" to endTime,
                "API_KEY" to key,
            ),
        )
        return getJson(url)
    }

    suspend fun findPlaces(query: String, apiKey: String): List<Place> {
        val key = normalizedApiKey(apiKey)

        val url = buildUrl(
            "findPlaces",
            listOf(
                "location" to query.trim(),
                "types" to "locality",
                "lang" to "es",
                "format" to "application/json",
                "API_KEY" to key,
            ),
        )
        val response = getJson(url)

        return response.features.orEmpty().mapNotNull { feature ->
            feature.properties?.let { properties ->
                Place(
                    id = properties.id?.asStringOrNull(),
                    name = properties.name,
                    municipality = properties.municipality,
                    province = properties.province,
                    latitude = feature.geometry?.coordinates?.getOrNull(1),
                    longitude = feature.geometry?.coordinates?.getOrNull(0),
                )
            }
        }
    }

    private suspend fun getJson(url: HttpUrl): MeteoSixResponse = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .build()

        client.newCall(request).execute().use { response ->
            val body = response.body.string()
            if (body.isBlank()) {
                throw MeteoSixException(
                    "invalid-response",
                    "La respuesta de MeteoSix está vacía.",
                )
            }

            val root = try {
                json.parseToJsonElement(body).jsonObject
            } catch (_: Exception) {
                throw MeteoSixException(
                    "invalid-response",
                    "La respuesta de MeteoSix no es un JSON válido.",
                )
            }

            root["exception"]?.let { element ->
                val exception = element as? JsonObject
                if (exception != null) {
                    val code = (exception["code"] as? JsonPrimitive)?.content ?: "unknown"
                    val message = (exception["message"] as? JsonPrimitive)?.content
                        ?: "Error de MeteoSix."
                    throw MeteoSixException(code, message)
                }
            }

            if (!response.isSuccessful) {
                throw MeteoSixException(
                    "http",
                    "La API respondió con estado ${response.code}.",
                )
            }

            try {
                json.decodeFromJsonElement(MeteoSixResponse.serializer(), root)
            } catch (_: SerializationException) {
                throw MeteoSixException(
                    "invalid-response",
                    "La respuesta de MeteoSix no tiene el formato esperado.",
                )
            }
        }
    }

    private fun buildUrl(operation: String, parameters: List<Pair<String, String>>): HttpUrl {
        val builder = baseUrl.toHttpUrl().newBuilder().addPathSegment(operation)
        for ((key, value) in parameters) {
            builder.addQueryParameter(key, value)
        }
        return builder.build()
    }

    private fun normalizedApiKey(apiKey: String): String {
        val trimmed = apiKey.trim()
        if (trimmed.isBlank()) {
            throw MeteoSixException("005", "Falta la clave de la API de MeteoSix.")
        }
        return trimmed
    }

    companion object {
        const val BASE_URL = "https://servizos.meteogalicia.gal/apiv5"
        const val DEFAULT_USER_AGENT = "MeteoSix-Android/0.1.0"

        private val FORECAST_VARIABLES = listOf(
            "sky_state",
            "temperature",
            "wind",
            "precipitation_amount",
            "relative_humidity",
            "air_pressure_at_sea_level",
            "cloud_area_fraction",
        )

        private fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .callTimeout(25, TimeUnit.SECONDS)
            .build()
    }
}
