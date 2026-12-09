package com.baduklens.core.analysis

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.intOrNull

// Small helpers for reading the engine's JSON. Each returns `null` when the field is missing or has
// another type, so the callers never have to deal with exceptions.

internal fun JsonObject.textOrNull(name: String): String? =
    (this[name] as? JsonPrimitive)?.takeIf { it.isString }?.content

internal fun JsonObject.doubleOrNull(name: String): Double? = (this[name] as? JsonPrimitive)?.doubleOrNull

internal fun JsonObject.intOrNull(name: String): Int? = (this[name] as? JsonPrimitive)?.intOrNull

internal fun JsonObject.booleanOrNull(name: String): Boolean? = (this[name] as? JsonPrimitive)?.booleanOrNull

internal fun JsonObject.objectOrNull(name: String): JsonObject? = this[name] as? JsonObject

internal fun JsonObject.arrayOrNull(name: String): JsonArray? = this[name] as? JsonArray

/** The numbers of an array as floats; `null` if anything in it is not a number. */
internal fun JsonArray.floatsOrNull(): List<Float>? {
    val result = ArrayList<Float>(size)
    for (element in this) result.add((element as? JsonPrimitive)?.floatOrNull ?: return null)
    return result
}
