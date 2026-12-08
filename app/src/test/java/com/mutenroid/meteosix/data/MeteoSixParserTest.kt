package com.mutenroid.meteosix.data

import com.mutenroid.meteosix.domain.ForecastFormat
import com.mutenroid.meteosix.domain.MADRID
import com.mutenroid.meteosix.domain.SkyCatalog
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZonedDateTime
import java.util.Locale

class MeteoSixParserTest {
    private fun fixture(): MeteoSixResponse {
        val text = checkNotNull(javaClass.getResource("/forecast.json")).readText()
        return Json { ignoreUnknownKeys = true }
            .decodeFromString(MeteoSixResponse.serializer(), text)
    }

    private fun solarResponse(): MeteoSixResponse = MeteoSixResponse(
        features = listOf(
            Feature(
                properties = Properties(
                    days = listOf(
                        Day(
                            variables = listOf(
                                Variable(
                                    name = "solar",
                                    sunrise = "2026-11-09T08:00:00+01",
                                    sunset = "2026-11-09T18:00:00+01",
                                ),
                            ),
                        ),
                    ),
                ),
            ),
        ),
    )

    @Test
    fun `lee el fixture como la extension`() {
        val forecast = MeteoSixParser.parseForecast(
            fixture(),
            days = 5,
            now = Instant.parse("2026-11-08T10:30:00Z"),
        )

        assertEquals("A Coruña", forecast.place.municipality)
        assertEquals(6, forecast.points.size)
        assertEquals("SUNNY", forecast.current.sky)
        assertEquals(17.0, forecast.current.temperature!!, 0.0)
        assertEquals(12.5, forecast.current.windSpeed!!, 0.0)
        assertEquals(225.0, forecast.current.windDirection!!, 0.0)
        assertEquals(72.0, forecast.current.humidity!!, 0.0)
        assertEquals(1015.0, forecast.current.pressure!!, 0.0)
        assertEquals(forecast.current.epochSeconds, forecast.hours.first().epochSeconds)
        assertEquals(2, forecast.days.size)
    }

    @Test
    fun `resume los dias igual que la extension`() {
        val forecast = MeteoSixParser.parseForecast(
            fixture(),
            days = 5,
            now = Instant.parse("2026-11-08T10:30:00Z"),
        )

        val firstDay = forecast.days[0]
        assertEquals(15.0, firstDay.temperatureMin!!, 0.0)
        assertEquals(18.0, firstDay.temperatureMax!!, 0.0)
        assertEquals(0.0, firstDay.precipitation, 0.0)
        assertEquals("SUNNY", firstDay.sky)

        val secondDay = forecast.days[1]
        assertEquals(12.0, secondDay.temperatureMin!!, 0.0)
        assertEquals(16.0, secondDay.temperatureMax!!, 0.0)
        assertEquals(
            "2.2",
            String.format(Locale.ROOT, "%.1f", secondDay.precipitation),
        )
    }

    @Test
    fun `normaliza instantes y calcula el endTime`() {
        assertEquals(
            MeteoSixParser.instantToEpoch("2026-11-08T09:00:00Z"),
            MeteoSixParser.instantToEpoch("2026-11-08T10:00:00+01"),
        )

        val fixedNow = ZonedDateTime.of(2026, 11, 9, 12, 30, 0, 0, MADRID)
        assertEquals(
            "2026-11-15T23:59:59",
            MeteoSixParser.buildForecastEndTime(7, fixedNow),
        )
        assertEquals(
            "2026-11-09T23:59:59",
            MeteoSixParser.buildForecastEndTime(1, fixedNow),
        )
        assertEquals(
            "2026-11-15T23:59:59",
            MeteoSixParser.buildForecastEndTime(30, fixedNow),
        )

        val today15 = ZonedDateTime.of(2026, 11, 9, 15, 0, 0, 0, MADRID).toEpochSecond()
        val tomorrow15 = ZonedDateTime.of(2026, 11, 10, 15, 0, 0, 0, MADRID).toEpochSecond()
        assertFalse(ForecastFormat.isTomorrow(today15, fixedNow))
        assertTrue(ForecastFormat.isTomorrow(tomorrow15, fixedNow))
    }

    @Test
    fun `parsea el sol y decide la noche`() {
        val solar = MeteoSixParser.parseSolarInfo(solarResponse())
        val solarDay = solar["2026-11-09"]
        assertNotNull(solarDay)

        assertEquals(
            MeteoSixParser.instantToEpoch("2026-11-09T08:00:00+01"),
            solarDay!!.sunrise,
        )
        assertEquals(
            MeteoSixParser.instantToEpoch("2026-11-09T18:00:00+01"),
            solarDay.sunset,
        )

        val noon = MeteoSixParser.instantToEpoch("2026-11-09T12:00:00+01")!!
        val night = MeteoSixParser.instantToEpoch("2026-11-09T23:00:00+01")!!
        assertFalse(ForecastFormat.isNight(noon, solar))
        assertTrue(ForecastFormat.isNight(night, solar))
    }

    @Test
    fun `mapea iconos y etiquetas`() {
        assertEquals(
            "weather-clear-night-symbolic",
            SkyCatalog.iconName("SUNNY", isNight = true),
        )
        assertEquals(
            "weather-few-clouds-night-symbolic",
            SkyCatalog.iconName("PARTLY_CLOUDY", isNight = true),
        )
        assertEquals(
            "weather-clear-symbolic",
            SkyCatalog.iconName("SUNNY", isNight = false),
        )
        assertTrue(MockData.solar().isNotEmpty())
        assertEquals("weather-clear-symbolic", SkyCatalog.iconName("SUNNY"))
        assertEquals("Lluvia", SkyCatalog.label("RAIN"))
    }

    @Test
    fun `formatea temperatura, viento y lluvia`() {
        assertEquals("17°", ForecastFormat.temperature(17.4))
        assertEquals("13 km/h SO", ForecastFormat.wind(12.5, 225.0))
        assertEquals("0.8 l/m²", ForecastFormat.precipitation(0.8))
    }

    @Test
    fun `una respuesta vacia lanza MeteoSixError`() {
        val error = assertThrows(MeteoSixException::class.java) {
            MeteoSixParser.parseForecast(MeteoSixResponse(features = emptyList()))
        }
        assertEquals("empty", error.code)
    }

    @Test
    fun `los datos simulados generan tres dias`() {
        val mock = MeteoSixParser.parseForecast(MockData.forecast(), days = 3)

        assertEquals(3, mock.days.size)
        assertEquals(24, mock.hours.size)
        assertTrue(mock.hours.isNotEmpty())
        assertTrue(mock.current.temperature!!.isFinite())
    }
}
