package com.ktun.ailabapp.util

import com.google.gson.JsonElement
import com.google.gson.JsonObject

/** Verilen anahtarlardan ilk dolu olanın metin halini döner (sözleşmede alan adı kesin olmayan DTO'lar için). */
fun JsonObject.str(vararg keys: String): String? {
    for (key in keys) {
        val value = get(key) ?: continue
        if (value.isJsonNull) continue
        if (value.isJsonPrimitive) {
            val text = value.asString
            if (text.isNotBlank()) return text
        } else if (value.isJsonArray) {
            val text = value.asJsonArray.joinToString(", ") { it.asDisplayText() }
            if (text.isNotBlank()) return text
        }
    }
    return null
}

fun JsonObject.int(vararg keys: String): Int? = str(*keys)?.toDoubleOrNull()?.toInt()

fun JsonObject.bool(vararg keys: String): Boolean? {
    for (key in keys) {
        val value = get(key) ?: continue
        if (value.isJsonPrimitive && value.asJsonPrimitive.isBoolean) return value.asBoolean
    }
    return null
}

fun JsonElement.asDisplayText(): String = when {
    isJsonNull -> ""
    isJsonPrimitive -> asString
    isJsonArray -> asJsonArray.joinToString(", ") { it.asDisplayText() }
    else -> toString()
}

/** Nesnenin kendi alanlarını (iç içe olmayanları) okunur etiket-değer çiftleri olarak döner. */
fun JsonObject.displayFields(): List<Pair<String, String>> =
    entrySet().mapNotNull { (key, value) ->
        if (value.isJsonNull || value.isJsonObject) null
        else value.asDisplayText().takeIf { it.isNotBlank() }?.let { key to it }
    }
