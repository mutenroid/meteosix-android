package com.mutenroid.meteosix.location

import java.text.Collator
import java.util.Locale

private val lowercaseWords = setOf("de", "do", "da", "dos", "das", "del", "e", "y")
private val spanishCollator = Collator.getInstance(Locale.forLanguageTag("es-ES")).apply {
    strength = Collator.PRIMARY
}

/**
 * MeteoSix devuelve concellos como "CORUÑA (A)"; los convertimos en "A Coruña".
 */
fun normalizeMunicipality(municipality: String?): String {
    val text = municipality?.trim().orEmpty()
    val match = Regex("^(.+?)\\s*\\(([^)]+)\\)$").matchEntire(text)
    val ordered = if (match != null) {
        "${match.groupValues[2]} ${match.groupValues[1]}"
    } else {
        text
    }

    return ordered
        .lowercase(Locale.ROOT)
        .split(Regex("\\s+"))
        .filter { it.isNotEmpty() }
        .mapIndexed { index, word ->
            if (index > 0 && word in lowercaseWords) {
                word
            } else {
                word.replaceFirstChar { it.titlecase(Locale.ROOT) }
            }
        }
        .joinToString(" ")
}

fun formatPlace(name: String?, municipality: String?): String {
    val placeName = name.orEmpty()
    val concello = normalizeMunicipality(municipality)
    val same = placeName.isNotEmpty() &&
        concello.isNotEmpty() &&
        spanishCollator.compare(concello, placeName) == 0

    return if (concello.isNotEmpty() && !same) {
        "$placeName · $concello"
    } else {
        placeName
    }
}

fun locationKey(latitude: Double, longitude: Double): String =
    String.format(Locale.ROOT, "%.5f,%.5f", latitude, longitude)
