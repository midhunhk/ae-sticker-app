package com.ae.apps.stickerapp

import android.content.ContentResolver
import android.database.Cursor
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Queries StickerContentProvider the way WhatsApp does. Its paths, columns and MIME types are
 * WhatsApp's interface, so a change here would break packs that users already added.
 * Runs inside the app's process, which may read its own provider without WhatsApp's permission.
 */
@RunWith(AndroidJUnit4::class)
class StickerContentProviderTest {

    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val resolver: ContentResolver = context.contentResolver
    private val packs = context.assets.open("contents.json").use(ContentFileParser::parseStickerPacks)
    private val base = "content://${BuildConfig.CONTENT_PROVIDER_AUTHORITY}"

    private fun query(path: String): Cursor =
        checkNotNull(resolver.query(Uri.parse("$base/$path"), null, null, null, null))

    private fun Cursor.string(column: String): String? = getString(getColumnIndexOrThrow(column))

    @Test
    fun metadataListsEveryPackWithWhatsAppsColumns() {
        query("metadata").use { cursor ->
            assertEquals(packs.size, cursor.count)
            assertEquals(
                listOf(
                    "sticker_pack_identifier", "sticker_pack_name", "sticker_pack_publisher", "sticker_pack_icon",
                    "android_play_store_link", "ios_app_download_link", "sticker_pack_publisher_email",
                    "sticker_pack_publisher_website", "sticker_pack_privacy_policy_website",
                    "sticker_pack_license_agreement_website", "image_data_version", "whatsapp_will_not_cache_stickers",
                ),
                cursor.columnNames.toList(),
            )
            cursor.moveToFirst()
            val first = packs.first()
            assertEquals(first.identifier, cursor.string("sticker_pack_identifier"))
            assertEquals(first.name, cursor.string("sticker_pack_name"))
            assertEquals(first.trayImageFile, cursor.string("sticker_pack_icon"))
            assertEquals(first.imageDataVersion, cursor.string("image_data_version"))
        }
    }

    @Test
    fun metadataForOnePackReturnsOnlyThatPack() {
        val pack = packs.last()
        query("metadata/${pack.identifier}").use { cursor ->
            assertEquals(1, cursor.count)
            cursor.moveToFirst()
            assertEquals(pack.identifier, cursor.string("sticker_pack_identifier"))
        }
        query("metadata/no-such-pack").use { assertEquals(0, it.count) }
    }

    @Test
    fun stickersListsFileNamesAndEmojis() {
        packs.forEach { pack ->
            query("stickers/${pack.identifier}").use { cursor ->
                assertEquals(pack.stickers.size, cursor.count)
                cursor.moveToFirst()
                assertEquals(pack.stickers.first().imageFileName, cursor.string("sticker_file_name"))
                assertEquals(pack.stickers.first().emojis.joinToString(","), cursor.string("sticker_emoji"))
            }
        }
    }

    @Test
    fun servesEveryListedImage() {
        packs.forEach { pack ->
            (pack.stickers.map { it.imageFileName } + pack.trayImageFile).forEach { file ->
                val uri = StickerPackRepository.stickerAssetUri(pack.identifier, file)
                val descriptor = resolver.openAssetFileDescriptor(uri, "r")
                assertNotNull("no file for $uri", descriptor)
                descriptor!!.use { assertTrue("empty file $uri", it.length > 0) }
            }
        }
    }

    @Test
    fun refusesFilesThatAreNotListed() {
        // The provider returns no file, which ContentResolver passes on as null
        val uri = StickerPackRepository.stickerAssetUri(packs.first().identifier, "contents.json")
        assertNull(resolver.openAssetFileDescriptor(uri, "r"))
    }

    @Test
    fun reportsWhatsAppsMimeTypes() {
        val authority = BuildConfig.CONTENT_PROVIDER_AUTHORITY
        val pack = packs.first()
        assertEquals("vnd.android.cursor.dir/vnd.$authority.metadata", resolver.getType(Uri.parse("$base/metadata")))
        assertEquals("vnd.android.cursor.item/vnd.$authority.metadata", resolver.getType(Uri.parse("$base/metadata/${pack.identifier}")))
        assertEquals("vnd.android.cursor.dir/vnd.$authority.stickers", resolver.getType(Uri.parse("$base/stickers/${pack.identifier}")))
        assertEquals(
            "image/webp",
            resolver.getType(StickerPackRepository.stickerAssetUri(pack.identifier, pack.stickers.first().imageFileName)),
        )
        assertEquals("image/png", resolver.getType(StickerPackRepository.stickerAssetUri(pack.identifier, pack.trayImageFile)))
    }
}
