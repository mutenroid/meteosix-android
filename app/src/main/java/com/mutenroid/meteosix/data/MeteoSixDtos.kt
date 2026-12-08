package com.mutenroid.meteosix.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive

@Serializable
data class MeteoSixResponse(
    val features: List<Feature>? = null,
    val exception: ApiException? = null,
)

@Serializable
data class ApiException(
    val code: String? = null,
    val message: String? = null,
)

@Serializable
data class Feature(
    val properties: Properties? = null,
    val geometry: Geometry? = null,
)

@Serializable
data class Geometry(
    val coordinates: List<Double>? = null,
)

@Serializable
data class Properties(
    val id: JsonElement? = null,
    val name: String? = null,
    val municipality: String? = null,
    val province: String? = null,
    val type: String? = null,
    val days: List<Day>? = null,
)

@Serializable
data class Day(
    val variables: List<Variable>? = null,
)

@Serializable
data class Variable(
    val name: String? = null,
    val values: List<Value>? = null,
    val sunrise: String? = null,
    val sunset: String? = null,
)

@Serializable
data class Value(
    val timeInstant: String? = null,
    val value: JsonElement? = null,
    val moduleValue: JsonElement? = null,
    val directionValue: JsonElement? = null,
)

internal fun JsonElement?.asDoubleOrNull(): Double? {
    val primitive = this as? JsonPrimitive ?: return null
    if (primitive is JsonNull) return null
    return primitive.content.toDoubleOrNull()
}

internal fun JsonElement?.asStringOrNull(): String? {
    val primitive = this as? JsonPrimitive ?: return null
    if (primitive is JsonNull) return null
    return primitive.content
}
