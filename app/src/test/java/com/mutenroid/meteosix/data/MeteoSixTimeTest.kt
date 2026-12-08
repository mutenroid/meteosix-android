package com.mutenroid.meteosix.data

import com.mutenroid.meteosix.domain.MADRID
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.ZonedDateTime

class MeteoSixTimeTest {
    @Test
    fun `endTime en el cambio de hora de octubre`() {
        val now = ZonedDateTime.of(2026, 10, 25, 12, 30, 0, 0, MADRID)

        assertEquals(
            "2026-10-25T23:59:59",
            MeteoSixParser.buildForecastEndTime(1, now),
        )
        assertEquals(
            "2026-10-26T23:59:59",
            MeteoSixParser.buildForecastEndTime(2, now),
        )
    }

    @Test
    fun `dos instantes con desfases distintos no se confunden`() {
        val winter = MeteoSixParser.instantToEpoch("2026-03-29T02:30:00+01")!!
        val summer = MeteoSixParser.instantToEpoch("2026-03-29T02:30:00+02")!!

        assertEquals(3_600L, winter - summer)
    }

    @Test
    fun `agrupa por fecha local de Madrid en el cambio de hora`() {
        val response = MeteoSixResponse(
            features = listOf(
                Feature(
                    properties = Properties(
                        days = listOf(
                            Day(
                                variables = listOf(
                                    Variable(
                                        name = "temperature",
                                        values = listOf(
                                            Value(
                                                timeInstant = "2026-03-29T01:30:00+01",
                                                value = JsonPrimitive(10),
                                            ),
                                            Value(
                                                timeInstant = "2026-03-29T03:30:00+02",
                                                value = JsonPrimitive(20),
                                            ),
                                        ),
                                    ),
                                ),
                            ),
                        ),
                    ),
                ),
            ),
        )

        val forecast = MeteoSixParser.parseForecast(
            response = response,
            days = 1,
            now = Instant.parse("2026-03-29T00:00:00Z"),
        )

        assertEquals(1, forecast.days.size)
        assertEquals(10.0, forecast.days[0].temperatureMin!!, 0.0)
        assertEquals(20.0, forecast.days[0].temperatureMax!!, 0.0)
    }
}
