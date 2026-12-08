package com.ae.apps.stickerapp

import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import org.junit.jupiter.api.assertThrows

class StickerPackValidatorTest {

    private val files = mutableMapOf(
        "tray.png" to TestImages.png(96, 96),
        "a.webp" to TestImages.webpVp8x(512, 512),
        "b.webp" to TestImages.webpVp8l(512, 512),
        "c.webp" to TestImages.webpVp8(512, 512),
    )
    private val assets = StickerPackValidator.AssetReader { _, fileName ->
        files[fileName] ?: throw java.io.FileNotFoundException(fileName)
    }

    private val validPack = StickerPack(
        identifier = "pack_1",
        name = "Pumpkins",
        publisher = "ae designs",
        trayImageFile = "tray.png",
        publisherEmail = "someone@example.com",
        publisherWebsite = "https://example.com",
        privacyPolicyWebsite = "https://example.com/privacy",
        imageDataVersion = "1",
        androidPlayStoreLink = "https://play.google.com/store/apps/details?id=com.ae.apps.stickerapp",
        stickers = listOf("a.webp", "b.webp", "c.webp").map { Sticker(it, listOf("😄")) },
    )

    private fun assertInvalid(pack: StickerPack, messagePart: String) {
        val error = assertThrows<IllegalStateException> { StickerPackValidator.verifyStickerPackValidity(pack, assets) }
        assertTrue(error.message.orEmpty().contains(messagePart), "expected '$messagePart' in: ${error.message}")
    }

    @Test
    fun `accepts a valid pack`() {
        assertDoesNotThrow { StickerPackValidator.verifyStickerPacks(listOf(validPack), assets) }
    }

    @Test
    fun `rejects duplicate identifiers and an empty list`() {
        assertThrows<IllegalStateException> { StickerPackValidator.verifyStickerPacks(listOf(validPack, validPack), assets) }
        assertThrows<IllegalStateException> { StickerPackValidator.verifyStickerPacks(emptyList(), assets) }
    }

    @Test
    fun `rejects bad metadata`() {
        assertInvalid(validPack.copy(identifier = "pack/1"), "invalid characters")
        assertInvalid(validPack.copy(name = "x".repeat(129)), "cannot exceed")
        assertInvalid(validPack.copy(publisherEmail = "not an email"), "email")
        assertInvalid(validPack.copy(publisherWebsite = "ftp://example.com"), "http or https")
        assertInvalid(validPack.copy(androidPlayStoreLink = "https://example.com/app"), "play.google.com")
    }

    @Test
    fun `rejects too few or too many stickers`() {
        assertInvalid(validPack.copy(stickers = validPack.stickers.take(2)), "between 3 to 30")
        val many = (1..31).map { Sticker("a.webp", emptyList()) }
        assertInvalid(validPack.copy(stickers = many), "between 3 to 30")
    }

    @Test
    fun `rejects stickers over 100 KB`() {
        files["a.webp"] = TestImages.webpVp8x(512, 512, size = 100 * 1024 + 1)
        assertInvalid(validPack, "less than 100 KB")
    }

    @Test
    fun `accepts a sticker of exactly 100 KB`() {
        files["a.webp"] = TestImages.webpVp8x(512, 512, size = 100 * 1024)
        assertDoesNotThrow { StickerPackValidator.verifyStickerPackValidity(validPack, assets) }
    }

    @Test
    fun `rejects wrong sticker size, animation and too many emojis`() {
        files["a.webp"] = TestImages.webpVp8x(512, 500)
        assertInvalid(validPack, "height should be 512")
        files["a.webp"] = TestImages.webpVp8x(512, 512, animated = true)
        assertInvalid(validPack, "static image")
        files["a.webp"] = TestImages.webpVp8x(512, 512)
        val emojis = validPack.stickers.mapIndexed { i, s -> if (i == 0) s.copy(emojis = listOf("1", "2", "3", "4")) else s }
        assertInvalid(validPack.copy(stickers = emojis), "emoji count")
    }

    @Test
    fun `rejects a bad tray image`() {
        files["tray.png"] = TestImages.png(96, 96, size = 50 * 1024 + 1)
        assertInvalid(validPack, "tray image should be less than 50 KB")
        files["tray.png"] = TestImages.png(600, 96)
        assertInvalid(validPack, "tray image width")
    }

    @Test
    fun `rejects missing and unreadable files`() {
        assertInvalid(validPack.copy(trayImageFile = "missing.png"), "cannot open file")
        files["a.webp"] = ByteArray(64)
        assertInvalid(validPack, "Error parsing image")
    }
}
