/*
 * Copyright (c) WhatsApp Inc. and its affiliates.
 * All rights reserved.
 *
 * This source code is licensed under the BSD-style license found in the
 * LICENSE file in the root directory of this source tree.
 */

package com.ae.apps.stickerapp

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import java.io.InputStream

/**
 * Reads assets/contents.json. Pure Kotlin, so it runs in JVM unit tests too.
 * Every problem is reported as an [IllegalStateException] naming the field.
 */
object ContentFileParser {

    fun parseStickerPacks(input: InputStream): List<StickerPack> =
        parseStickerPacks(input.bufferedReader().use { it.readText() })

    fun parseStickerPacks(json: String): List<StickerPack> {
        val root = Json.parseToJsonElement(json) as? JsonObject
            ?: error("contents.json should contain a json object")
        var androidPlayStoreLink: String? = null
        var iosAppStoreLink: String? = null
        val packs = mutableListOf<StickerPack>()
        for ((key, value) in root) {
            when (key) {
                "android_play_store_link" -> androidPlayStoreLink = value.string(key)
                "ios_app_store_link" -> iosAppStoreLink = value.string(key)
                "sticker_packs" -> value.array(key).mapTo(packs) { readStickerPack(it) }
                else -> error("unknown field in json: $key")
            }
        }
        check(packs.isNotEmpty()) { "sticker pack list cannot be empty" }
        return packs.map {
            it.copy(androidPlayStoreLink = androidPlayStoreLink, iosAppStoreLink = iosAppStoreLink)
        }
    }

    private fun readStickerPack(element: JsonElement): StickerPack {
        val pack = element as? JsonObject ?: error("sticker pack should be a json object")
        fun optional(key: String) = pack[key]?.string(key)

        val identifier = optional("identifier")
        val name = optional("name")
        val publisher = optional("publisher")
        val trayImageFile = optional("tray_image_file")
        val imageDataVersion = optional("image_data_version")
        val stickers = pack["stickers"]?.array("stickers")?.map { readSticker(it) }

        check(!identifier.isNullOrEmpty()) { "identifier cannot be empty" }
        check(!name.isNullOrEmpty()) { "name cannot be empty" }
        check(!publisher.isNullOrEmpty()) { "publisher cannot be empty" }
        check(!trayImageFile.isNullOrEmpty()) { "tray_image_file cannot be empty" }
        check(!stickers.isNullOrEmpty()) { "sticker list is empty" }
        check(!identifier.contains("..") && !identifier.contains("/")) {
            "identifier should not contain .. or / to prevent directory traversal"
        }
        check(!imageDataVersion.isNullOrEmpty()) { "image_data_version should not be empty" }

        return StickerPack(
            identifier = identifier,
            name = name,
            publisher = publisher,
            trayImageFile = trayImageFile,
            publisherEmail = optional("publisher_email"),
            publisherWebsite = optional("publisher_website"),
            privacyPolicyWebsite = optional("privacy_policy_website"),
            licenseAgreementWebsite = optional("license_agreement_website"),
            imageDataVersion = imageDataVersion,
            avoidCache = pack["avoid_cache"]?.let { it.primitive("avoid_cache").boolean } ?: false,
            stickers = stickers,
        )
    }

    private fun readSticker(element: JsonElement): Sticker {
        val sticker = element as? JsonObject ?: error("sticker should be a json object")
        var imageFile: String? = null
        var emojis = emptyList<String>()
        for ((key, value) in sticker) {
            when (key) {
                "image_file" -> imageFile = value.string(key)
                "emojis" -> emojis = value.array(key).map { it.string(key) }.filter { it.isNotEmpty() }
                else -> error("unknown field in json: $key")
            }
        }
        check(!imageFile.isNullOrEmpty()) { "sticker image_file cannot be empty" }
        check(imageFile.endsWith(".webp")) {
            "image file for stickers should be webp files, image file is: $imageFile"
        }
        check(!imageFile.contains("..") && !imageFile.contains("/")) {
            "the file name should not contain .. or / to prevent directory traversal, image file is: $imageFile"
        }
        return Sticker(imageFile, emojis)
    }

    private fun JsonElement.primitive(key: String): JsonPrimitive =
        this as? JsonPrimitive ?: error("$key should be a value, not an object or array")

    private fun JsonElement.string(key: String): String {
        val primitive = primitive(key)
        check(primitive.isString) { "$key should be a string" }
        return primitive.content
    }

    private fun JsonElement.array(key: String): JsonArray =
        this as? JsonArray ?: error("$key should be an array")
}
