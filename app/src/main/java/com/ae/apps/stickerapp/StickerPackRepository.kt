package com.ae.apps.stickerapp

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * The single source of sticker packs for the app's screens. Packs are read from assets once and
 * kept in memory; screens pass a pack identifier to each other instead of the pack itself.
 * Get the shared instance from [StickerApp.repository].
 */
class StickerPackRepository(context: Context) {
    private val appContext = context.applicationContext
    private val mutex = Mutex()
    private var cache: List<StickerPack>? = null

    /** @throws IllegalStateException when contents.json or an asset has a problem */
    suspend fun packs(): List<StickerPack> = mutex.withLock {
        cache ?: load().also { cache = it }
    }

    suspend fun pack(identifier: String): StickerPack? = packs().firstOrNull { it.identifier == identifier }

    /** Whether WhatsApp (and WhatsApp Business, when installed) already has this pack */
    suspend fun isAddedToWhatsApp(identifier: String): Boolean = withContext(Dispatchers.IO) {
        WhitelistCheck.isWhitelisted(appContext, identifier)
    }

    private suspend fun load(): List<StickerPack> = withContext(Dispatchers.IO) {
        val assets = appContext.assets
        val packs = assets.open(StickerContentProvider.CONTENT_FILE_NAME)
            .use(ContentFileParser::parseStickerPacks)
            .map { pack ->
                pack.copy(
                    stickers = pack.stickers.map { sticker ->
                        sticker.copy(size = readAsset(pack.identifier, sticker.imageFileName).size.toLong())
                    },
                )
            }
        // Release builds rely on StickerAssetsTest, which runs the same checks on every build
        if (BuildConfig.DEBUG) {
            StickerPackValidator.verifyStickerPacks(packs, ::readAsset)
        }
        packs
    }

    private fun readAsset(identifier: String, fileName: String): ByteArray =
        appContext.assets.open("$identifier/$fileName").use { it.readBytes() }

    companion object {
        /** content:// URI of an image of a pack, served by [StickerContentProvider] */
        fun stickerAssetUri(identifier: String, fileName: String): Uri =
            Uri.Builder()
                .scheme(ContentResolver.SCHEME_CONTENT)
                .authority(BuildConfig.CONTENT_PROVIDER_AUTHORITY)
                .appendPath(StickerContentProvider.STICKERS_ASSET)
                .appendPath(identifier)
                .appendPath(fileName)
                .build()
    }
}
