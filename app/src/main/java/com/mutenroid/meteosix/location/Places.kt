package com.mutenroid.meteosix.location

import java.text.Collator
import java.text.Normalizer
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

private val ARTICLES = listOf("A", "O", "As", "Os", "El", "La", "Los", "Las")

private fun stripAccents(text: String): String =
    Normalizer.normalize(text, Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")

fun normalizeSearchText(text: String): String =
    stripAccents(text).lowercase(Locale.ROOT).trim()

/**
 * Comprueba si la consulta encaja con el nombre o el concello de una
 * ubicación. Se usa para poder ofrecer A Coruña aunque la API no responda.
 */
fun matchesLocationName(location: SavedLocation, query: String): Boolean {
    val text = normalizeSearchText(query)
    if (text.length < 3) return false
    val haystack = normalizeSearchText("${location.name} ${location.municipality}")
    return haystack.contains(text)
}

/**
 * Variantes para la búsqueda de MeteoSix. La API busca por nombre de la
 * entidad de población, así que «Coruña» puede no coincidir con
 * «A Coruña». Se prueban el texto tal cual, con el artículo que falta y sin
 * acentos, en ese orden y sin duplicados.
 */
fun placeQueryVariants(query: String): List<String> {
    val text = query.trim()
    if (text.isBlank()) return emptyList()

    val variants = linkedSetOf(text)
    val article = ARTICLES.firstOrNull {
        text.startsWith("$it ", ignoreCase = true)
    }
    if (article != null) {
        variants += text.substring(article.length).trim()
    } else {
        ARTICLES.take(4).forEach { variants += "$it $text" }
    }

    val withoutAccents = stripAccents(text)
    if (withoutAccents != text) {
        variants += withoutAccents
    }

    return variants.toList()
}
