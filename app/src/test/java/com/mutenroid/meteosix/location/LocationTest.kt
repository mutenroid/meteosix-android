package com.mutenroid.meteosix.location

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LocationTest {
    private val a = SavedLocation("Lugo", "LUGO", 43.0, -7.5)
    private val b = SavedLocation("Vigo", "VIGO", 42.2, -8.7)
    private val c = SavedLocation("Ourense", "OURENSE", 42.3, -7.8)

    @Test
    fun `ciudades guardadas se comportan como la extension`() {
        val locations = SavedLocations()

        assertNull(locations.active())
        assertTrue(locations.add(a))
        assertFalse(locations.add(a))

        locations.add(b)
        locations.add(c)
        locations.select(2)
        assertEquals("Ourense", locations.active()?.name)

        locations.remove(0)
        assertEquals(1, locations.activeIndex)
        assertEquals("Ourense", locations.active()?.name)

        locations.remove(1)
        assertEquals(MAIN_LOCATION, locations.activeIndex)
        assertEquals(listOf("Vigo"), locations.all().map { it.name })
    }

    @Test
    fun `normaliza y formatea concellos`() {
        assertEquals("Lugo", formatPlace("Lugo", "LUGO"))
        assertEquals("A Coruña", formatPlace("A Coruña", "CORUÑA (A)"))
        assertEquals("Vigo · Arteixo", formatPlace("Vigo", "ARTEIXO"))
        assertEquals("43.00000,-7.50000", locationKey(43.0, -7.5))
        assertEquals("A Estrada", normalizeMunicipality("ESTRADA (A)"))
        assertEquals("O Porriño", normalizeMunicipality("PORRIÑO (O)"))
        assertEquals("Vilagarcía de Arousa", normalizeMunicipality("VILAGARCÍA DE AROUSA"))
        assertEquals("Santiago de Compostela", normalizeMunicipality("SANTIAGO DE COMPOSTELA"))
        assertEquals("", normalizeMunicipality(""))

        val variants = placeQueryVariants("Coruña")
        assertEquals("Coruña", variants.first())
        assertTrue(variants.contains("A Coruña"))
        assertTrue(variants.contains("Coruna"))
        assertEquals(variants.size, variants.distinct().size)
        assertTrue(placeQueryVariants("A Coruña").contains("Coruña"))
        assertTrue(placeQueryVariants("  ").isEmpty())

        assertEquals("coruna", normalizeSearchText("Coruña"))
        assertTrue(matchesLocationName(DEFAULT_LOCATION, "coruña"))
        assertTrue(matchesLocationName(DEFAULT_LOCATION, "A Coruña"))
        assertTrue(matchesLocationName(DEFAULT_LOCATION, "coruna"))
        assertFalse(matchesLocationName(DEFAULT_LOCATION, "Vigo"))
        assertFalse(matchesLocationName(DEFAULT_LOCATION, "co"))
    }
}
