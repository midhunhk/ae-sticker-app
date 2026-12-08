/*
 * Copyright (c) WhatsApp Inc. and its affiliates.
 * All rights reserved.
 *
 * This source code is licensed under the BSD-style license found in the
 * LICENSE file in the root directory of this source tree.
 */

package com.ae.apps.stickerapp

import java.net.MalformedURLException
import java.net.URL

/**
 * Checks sticker packs against WhatsApp's requirements. Pure Kotlin: the app runs it on debug
 * builds and StickerAssetsTest runs it against src/main/assets on every build.
 */
object StickerPackValidator {
    const val EMOJI_MAX_LIMIT = 3
    private const val KIBIBYTE = 1024L
    private const val STICKER_FILE_SIZE_LIMIT_KB = 100
    private const val IMAGE_HEIGHT = 512
    private const val IMAGE_WIDTH = 512
    private const val STICKER_SIZE_MIN = 3
    private const val STICKER_SIZE_MAX = 30
    private const val CHAR_COUNT_MAX = 128
    private const val TRAY_IMAGE_FILE_SIZE_MAX_KB = 50
    private const val TRAY_IMAGE_DIMENSION_MIN = 24
    private const val TRAY_IMAGE_DIMENSION_MAX = 512
    private const val PLAY_STORE_DOMAIN = "play.google.com"
    private const val APPLE_STORE_DOMAIN = "itunes.apple.com"
    private val ALLOWED_CHARACTERS = Regex("[\\w-.,'\\s]+")
    private val EMAIL = Regex("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")

    /** Reads the bytes of an image file of a pack: (pack identifier, file name) -> bytes */
    fun interface AssetReader {
        fun read(identifier: String, fileName: String): ByteArray
    }

    /** Validates every pack and that identifiers are unique */
    fun verifyStickerPacks(packs: List<StickerPack>, assets: AssetReader) {
        check(packs.isNotEmpty()) { "There should be at least one sticker pack in the app" }
        packs.groupBy { it.identifier }.filterValues { it.size > 1 }.keys.firstOrNull()?.let {
            error("sticker pack identifiers should be unique, there are more than one pack with identifier: $it")
        }
        packs.forEach { verifyStickerPackValidity(it, assets) }
    }

    /** @throws IllegalStateException describing the first problem found */
    fun verifyStickerPackValidity(pack: StickerPack, assets: AssetReader) {
        val id = pack.identifier
        check(id.isNotEmpty()) { "sticker pack identifier is empty" }
        check(id.length <= CHAR_COUNT_MAX) { "sticker pack identifier cannot exceed $CHAR_COUNT_MAX characters" }
        checkStringValidity(id)
        check(pack.publisher.isNotEmpty()) { "sticker pack publisher is empty, sticker pack identifier: $id" }
        check(pack.publisher.length <= CHAR_COUNT_MAX) {
            "sticker pack publisher cannot exceed $CHAR_COUNT_MAX characters, sticker pack identifier: $id"
        }
        check(pack.name.isNotEmpty()) { "sticker pack name is empty, sticker pack identifier: $id" }
        check(pack.name.length <= CHAR_COUNT_MAX) {
            "sticker pack name cannot exceed $CHAR_COUNT_MAX characters, sticker pack identifier: $id"
        }
        check(pack.trayImageFile.isNotEmpty()) { "sticker pack tray id is empty, sticker pack identifier: $id" }

        checkUrl(pack.androidPlayStoreLink, "android play store link", PLAY_STORE_DOMAIN)
        checkUrl(pack.iosAppStoreLink, "ios app store link", APPLE_STORE_DOMAIN)
        checkUrl(pack.licenseAgreementWebsite, "license agreement link")
        checkUrl(pack.privacyPolicyWebsite, "privacy policy link")
        checkUrl(pack.publisherWebsite, "publisher website link")
        pack.publisherEmail?.takeIf { it.isNotEmpty() }?.let {
            check(EMAIL.matches(it)) { "publisher email does not seem valid, email is: $it" }
        }

        val tray = assets.readOrFail(id, pack.trayImageFile)
        check(tray.size <= TRAY_IMAGE_FILE_SIZE_MAX_KB * KIBIBYTE) {
            "tray image should be less than $TRAY_IMAGE_FILE_SIZE_MAX_KB KB, tray image file: ${pack.trayImageFile}"
        }
        val trayInfo = imageInfo(tray, "tray image ${pack.trayImageFile}")
        check(trayInfo.height in TRAY_IMAGE_DIMENSION_MIN..TRAY_IMAGE_DIMENSION_MAX) {
            "tray image height should be between $TRAY_IMAGE_DIMENSION_MIN and $TRAY_IMAGE_DIMENSION_MAX pixels, " +
                "current tray image height is ${trayInfo.height}, tray image file: ${pack.trayImageFile}"
        }
        check(trayInfo.width in TRAY_IMAGE_DIMENSION_MIN..TRAY_IMAGE_DIMENSION_MAX) {
            "tray image width should be between $TRAY_IMAGE_DIMENSION_MIN and $TRAY_IMAGE_DIMENSION_MAX pixels, " +
                "current tray image width is ${trayInfo.width}, tray image file: ${pack.trayImageFile}"
        }

        check(pack.stickers.size in STICKER_SIZE_MIN..STICKER_SIZE_MAX) {
            "sticker pack sticker count should be between $STICKER_SIZE_MIN to $STICKER_SIZE_MAX inclusive, " +
                "it currently has ${pack.stickers.size}, sticker pack identifier: $id"
        }
        pack.stickers.forEach { validateSticker(id, it, assets) }
    }

    private fun validateSticker(id: String, sticker: Sticker, assets: AssetReader) {
        val fileName = sticker.imageFileName
        check(sticker.emojis.size <= EMOJI_MAX_LIMIT) {
            "emoji count exceed limit, sticker pack identifier: $id, filename: $fileName"
        }
        check(fileName.isNotEmpty()) { "no file path for sticker, sticker pack identifier: $id" }

        val bytes = assets.readOrFail(id, fileName)
        check(bytes.size <= STICKER_FILE_SIZE_LIMIT_KB * KIBIBYTE) {
            "sticker should be less than $STICKER_FILE_SIZE_LIMIT_KB KB, sticker pack identifier: $id, filename: $fileName"
        }
        val info = imageInfo(bytes, "sticker pack identifier: $id, filename: $fileName")
        check(info.height == IMAGE_HEIGHT) { "sticker height should be $IMAGE_HEIGHT, sticker pack identifier: $id, filename: $fileName" }
        check(info.width == IMAGE_WIDTH) { "sticker width should be $IMAGE_WIDTH, sticker pack identifier: $id, filename: $fileName" }
        check(!info.animated) {
            "sticker should be a static image, no animated sticker support at the moment, sticker pack identifier: $id, filename: $fileName"
        }
    }

    private fun AssetReader.readOrFail(id: String, fileName: String): ByteArray =
        try {
            read(id, fileName)
        } catch (e: Exception) {
            throw IllegalStateException("cannot open file: sticker pack identifier: $id, filename: $fileName", e)
        }

    private fun imageInfo(bytes: ByteArray, description: String): ImageInfo =
        try {
            ImageInfo.read(bytes)
        } catch (e: IllegalArgumentException) {
            throw IllegalStateException("Error parsing image, $description", e)
        }

    private fun checkStringValidity(string: String) {
        check(ALLOWED_CHARACTERS.matches(string)) {
            "$string contains invalid characters, allowed characters are a to z, A to Z, _ , ' - . and space character"
        }
        check(!string.contains("..")) { "$string cannot contain .." }
    }

    private fun checkUrl(url: String?, description: String, domain: String? = null) {
        if (url.isNullOrEmpty()) return
        val parsed = try {
            URL(url)
        } catch (e: MalformedURLException) {
            throw IllegalStateException("url: $url is malformed", e)
        }
        check(parsed.protocol == "http" || parsed.protocol == "https") {
            "Make sure to include http or https in url links, $description is not a valid url: $url"
        }
        if (domain != null) {
            check(parsed.host == domain) { "$description should use domain: $domain" }
        }
    }
}
