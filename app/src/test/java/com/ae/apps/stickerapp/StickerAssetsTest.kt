package com.ae.apps.stickerapp

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.io.File

/**
 * Runs the WhatsApp checks on the real assets, so a pack that WhatsApp would reject fails the
 * build instead of failing on a user's "Add to WhatsApp" tap. Unit tests run in the module folder.
 */
class StickerAssetsTest {

    private val assetsDir = File("src/main/assets")
    private val packs = File(assetsDir, StickerContentProvider.CONTENT_FILE_NAME)
        .inputStream()
        .use(ContentFileParser::parseStickerPacks)

    @Test
    fun `every pack in contents json meets WhatsApp's requirements`() {
        StickerPackValidator.verifyStickerPacks(packs) { identifier, fileName ->
            File(assetsDir, "$identifier/$fileName").readBytes()
        }
    }

    @Test
    fun `every pack has its own asset folder`() {
        val folders = assetsDir.listFiles { file -> file.isDirectory }.orEmpty().map { it.name }.sorted()
        assertEquals(packs.map { it.identifier }.sorted(), folders)
    }
}
