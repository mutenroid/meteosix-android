package com.mutenroid.meteosix.data

import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class MeteoSixClientTest {
    private lateinit var server: MockWebServer
    private lateinit var client: MeteoSixClient

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        client = MeteoSixClient(
            baseUrl = server.url("/apiv5").toString().removeSuffix("/"),
        )
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `propaga el error 005`() {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"exception":{"code":"005","message":"Falta la clave"}}"""),
        )

        val error = assertThrows(MeteoSixException::class.java) {
            runBlocking { client.fetchForecast("key", 43.0, -8.0) }
        }
        assertEquals("005", error.code)
    }

    @Test
    fun `propaga el error 006`() {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"exception":{"code":"006","message":"Clave inválida"}}"""),
        )

        val error = assertThrows(MeteoSixException::class.java) {
            runBlocking { client.fetchSolarInfo("key", 43.0, -8.0) }
        }
        assertEquals("006", error.code)
    }

    @Test
    fun `detecta una respuesta que no es JSON`() {
        server.enqueue(MockResponse().setResponseCode(200).setBody("no es json"))

        val error = assertThrows(MeteoSixException::class.java) {
            runBlocking { client.fetchForecast("key", 43.0, -8.0) }
        }
        assertEquals("invalid-response", error.code)
    }

    @Test
    fun `detecta un error HTTP`() {
        server.enqueue(MockResponse().setResponseCode(500).setBody("{}"))

        val error = assertThrows(MeteoSixException::class.java) {
            runBlocking { client.fetchForecast("key", 43.0, -8.0) }
        }
        assertEquals("http", error.code)
    }

    @Test
    fun `construye la peticion de prevision`() {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(fixture()),
        )

        val response = runBlocking {
            client.fetchForecast("  secreto \n", 43.0, -8.0, days = 5)
        }
        assertEquals(1, response.features?.size)

        val request = server.takeRequest()
        val url = checkNotNull(request.requestUrl)
        assertEquals("/apiv5/getNumericForecastInfo", url.encodedPath)
        assertEquals("secreto", url.queryParameter("API_KEY"))
        assertEquals("-8.0,43.0", url.queryParameter("coords"))
        assertEquals("Europe/Madrid", url.queryParameter("tz"))
        assertTrue(url.queryParameter("variables")!!.contains("sky_state"))
        assertNotNull(url.queryParameter("endTime"))
    }

    @Test
    fun `findPlaces devuelve lista vacia con features null`() {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"features":null}"""),
        )

        val places = runBlocking { client.findPlaces("coruna", "secreto") }
        assertTrue(places.isEmpty())
    }

    @Test
    fun `findPlaces mapea los resultados`() {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {"features":[{"properties":{
                      "id":"15030","name":"A Coruña",
                      "municipality":"A Coruña","province":"A Coruña",
                      "type":"locality"
                    }}]}
                    """.trimIndent(),
                ),
        )

        val places = runBlocking { client.findPlaces("A Coruña", "secreto") }
        assertEquals(1, places.size)
        assertEquals("A Coruña", places.first().name)
        assertEquals("15030", places.first().id)
    }

    private fun fixture(): String =
        checkNotNull(javaClass.getResource("/forecast.json")).readText()
}
