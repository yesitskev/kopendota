package io.github.yesitskev.kopendota.model

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.decodeFromJsonElement

/** Decodes payloads the models hold as raw JSON. */
internal val MODEL_JSON: Json = Json { ignoreUnknownKeys = true }

/**
 * Decodes a payload held as raw JSON.
 *
 * @return The decoded payload, or `null` when it is absent or a JSON `null`.
 */
internal inline fun <reified T : Any> JsonElement?.decodeOrNull(): T? =
    if (this == null || this is JsonNull) null else MODEL_JSON.decodeFromJsonElement<T>(this)
