package com.mutenroid.meteosix.location

import kotlinx.serialization.Serializable

const val MAIN_LOCATION = -1

@Serializable
data class SavedLocation(
    val name: String,
    val municipality: String,
    val latitude: Double,
    val longitude: Double,
)

/**
 * Lógica pura de la lista de ciudades. La persistencia en DataStore se añade en
 * la Fase 3.
 */
class SavedLocations(
    initial: List<SavedLocation> = emptyList(),
    activeIndex: Int = MAIN_LOCATION,
) {
    private val items = initial.toMutableList()

    var activeIndex: Int = activeIndex
        private set

    fun all(): List<SavedLocation> = items.toList()

    fun select(index: Int) {
        if (index == MAIN_LOCATION || index in items.indices) {
            activeIndex = index
        }
    }

    fun add(location: SavedLocation): Boolean {
        if (items.any { it.latitude == location.latitude && it.longitude == location.longitude }) {
            return false
        }
        items.add(location)
        return true
    }

    fun remove(index: Int) {
        if (index !in items.indices) return

        items.removeAt(index)
        if (activeIndex == index) {
            activeIndex = MAIN_LOCATION
        } else if (activeIndex > index) {
            activeIndex -= 1
        }
    }

    fun active(): SavedLocation? = items.getOrNull(activeIndex)
}
