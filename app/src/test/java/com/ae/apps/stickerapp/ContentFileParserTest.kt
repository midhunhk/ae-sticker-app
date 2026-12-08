package com.ae.apps.stickerapp

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class ContentFileParserTest {

    private fun contents(pack: String = PACK, extraTopLevel: String = "") = """
        {
          "android_play_store_link": "https://play.google.com/store/apps/details?id=com.ae.apps.stickerapp",
          "ios_app_store_link": "",
          $extraTopLevel
          "sticker_packs": [ $pack ]
        }
    """.trimIndent()

    @Test
    fun `parses a pack and its stickers`() {
        val packs = ContentFileParser.parseStickerPacks(contents())

        val pack = packs.single()
        assertEquals("1", pack.identifier)
        assertEquals("Mythical", pack.name)
        assertEquals("ae designs", pack.publisher)
        assertEquals("tray.png", pack.trayImageFile)
        assertEquals("someone@example.com", pack.publisherEmail)
        assertEquals("2", pack.imageDataVersion)
        assertTrue(pack.avoidCache)
        assertEquals(listOf("a.webp", "b.webp", "c.webp"), pack.stickers.map { it.imageFileName })
        assertEquals(listOf("😄", "🦄"), pack.stickers.first().emojis)
    }

    @Test
    fun `copies the store links to every pack`() {
        val pack = ContentFileParser.parseStickerPacks(contents()).single()
        assertEquals("https://play.google.com/store/apps/details?id=com.ae.apps.stickerapp", pack.androidPlayStoreLink)
        assertEquals("", pack.iosAppStoreLink)
    }

    @Test
    fun `drops empty emojis and defaults optional fields`() {
        val pack = ContentFileParser.parseStickerPacks(
            contents(
                """{ "identifier": "1", "name": "n", "publisher": "p", "tray_image_file": "t.png",
                     "image_data_version": "1",
                     "stickers": [ { "image_file": "a.webp", "emojis": ["", "😄"] } ] }""",
            ),
        ).single()
        assertEquals(listOf("😄"), pack.stickers.single().emojis)
        assertFalse(pack.avoidCache)
        assertEquals(null, pack.publisherEmail)
    }

    @Test
    fun `ignores unknown pack fields`() {
        val packs = ContentFileParser.parseStickerPacks(contents(PACK.replace("\"name\"", "\"extra\": 1, \"name\"")))
        assertEquals(1, packs.size)
    }

    @Test
    fun `rejects unknown top level and sticker fields`() {
        assertThrows<IllegalStateException> {
            ContentFileParser.parseStickerPacks(contents(extraTopLevel = "\"extra\": \"x\","))
        }
        assertThrows<IllegalStateException> {
            ContentFileParser.parseStickerPacks(contents(PACK.replace("\"image_file\": \"a.webp\"", "\"image_file\": \"a.webp\", \"x\": 1")))
        }
    }

    @Test
    fun `rejects missing required fields`() {
        listOf("identifier", "name", "publisher", "tray_image_file", "image_data_version").forEach { field ->
            val pack = PACK.replace(Regex("\"$field\": \"[^\"]*\","), "")
            assertThrows<IllegalStateException>(field) { ContentFileParser.parseStickerPacks(contents(pack)) }
        }
    }

    @Test
    fun `rejects an empty pack list and empty sticker list`() {
        assertThrows<IllegalStateException> { ContentFileParser.parseStickerPacks(contents(pack = "")) }
        assertThrows<IllegalStateException> {
            ContentFileParser.parseStickerPacks(contents(PACK.replace(Regex(""""stickers": \[.*]""", RegexOption.DOT_MATCHES_ALL), "\"stickers\": []")))
        }
    }

    @Test
    fun `rejects directory traversal and non webp stickers`() {
        assertThrows<IllegalStateException> {
            ContentFileParser.parseStickerPacks(contents(PACK.replace("\"identifier\": \"1\"", "\"identifier\": \"../1\"")))
        }
        assertThrows<IllegalStateException> {
            ContentFileParser.parseStickerPacks(contents(PACK.replace("a.webp", "../a.webp")))
        }
        assertThrows<IllegalStateException> {
            ContentFileParser.parseStickerPacks(contents(PACK.replace("a.webp", "a.png")))
        }
    }

    @Test
    fun `rejects values of the wrong type`() {
        assertThrows<IllegalStateException> {
            ContentFileParser.parseStickerPacks(contents(PACK.replace("\"name\": \"Mythical\"", "\"name\": 5")))
        }
        assertThrows<IllegalStateException> { ContentFileParser.parseStickerPacks("[]") }
    }

    private companion object {
        val PACK = """
            {
              "identifier": "1",
              "name": "Mythical",
              "publisher": "ae designs",
              "tray_image_file": "tray.png",
              "image_data_version": "2",
              "avoid_cache": true,
              "publisher_email": "someone@example.com",
              "publisher_website": "https://example.com",
              "privacy_policy_website": "https://example.com/privacy",
              "license_agreement_website": "",
              "stickers": [
                { "image_file": "a.webp", "emojis": ["😄", "🦄"] },
                { "image_file": "b.webp", "emojis": ["😄"] },
                { "image_file": "c.webp", "emojis": [] }
              ]
            }
        """.trimIndent()
    }
}
