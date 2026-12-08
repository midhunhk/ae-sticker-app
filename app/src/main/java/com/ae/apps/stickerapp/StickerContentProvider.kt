/*
 * Copyright (c) WhatsApp Inc. and its affiliates.
 * All rights reserved.
 *
 * This source code is licensed under the BSD-style license found in the
 * LICENSE file in the root directory of this source tree.
 */

package com.ae.apps.stickerapp

import android.content.ContentProvider
import android.content.ContentValues
import android.content.UriMatcher
import android.content.res.AssetFileDescriptor
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.util.Log
import java.io.IOException

/**
 * Serves the sticker packs to WhatsApp. The authority, paths and column names below are
 * WhatsApp's interface: changing any of them breaks packs that users already added.
 */
class StickerContentProvider : ContentProvider() {

    private val matcher = UriMatcher(UriMatcher.NO_MATCH)
    private var stickerPacks: List<StickerPack>? = null

    override fun onCreate(): Boolean {
        val context = requireNotNull(context)
        val authority = BuildConfig.CONTENT_PROVIDER_AUTHORITY
        check(authority.startsWith(context.packageName)) {
            "your authority ($authority) for the content provider should start with your package name: ${context.packageName}"
        }

        // the call to get the metadata for the sticker packs
        matcher.addURI(authority, METADATA, METADATA_CODE)
        // the call to get the metadata for single sticker pack, * represents the identifier
        matcher.addURI(authority, "$METADATA/*", METADATA_CODE_FOR_SINGLE_PACK)
        // gets the list of stickers for a sticker pack, * represents the identifier
        matcher.addURI(authority, "$STICKERS/*", STICKERS_CODE)

        for (pack in getStickerPackList()) {
            matcher.addURI(authority, "$STICKERS_ASSET/${pack.identifier}/${pack.trayImageFile}", STICKER_PACK_TRAY_ICON_CODE)
            for (sticker in pack.stickers) {
                matcher.addURI(authority, "$STICKERS_ASSET/${pack.identifier}/${sticker.imageFileName}", STICKERS_ASSET_CODE)
            }
        }
        return true
    }

    override fun query(
        uri: Uri,
        projection: Array<String>?,
        selection: String?,
        selectionArgs: Array<String>?,
        sortOrder: String?,
    ): Cursor = when (matcher.match(uri)) {
        METADATA_CODE -> getStickerPackInfo(uri, getStickerPackList())
        METADATA_CODE_FOR_SINGLE_PACK ->
            getStickerPackInfo(uri, getStickerPackList().filter { it.identifier == uri.lastPathSegment })
        STICKERS_CODE -> getStickersForAStickerPack(uri)
        else -> throw IllegalArgumentException("Unknown URI: $uri")
    }

    override fun openAssetFile(uri: Uri, mode: String): AssetFileDescriptor? =
        when (matcher.match(uri)) {
            STICKERS_ASSET_CODE, STICKER_PACK_TRAY_ICON_CODE -> getImageAsset(uri)
            else -> null
        }

    override fun getType(uri: Uri): String = when (matcher.match(uri)) {
        METADATA_CODE -> "vnd.android.cursor.dir/vnd.${BuildConfig.CONTENT_PROVIDER_AUTHORITY}.$METADATA"
        METADATA_CODE_FOR_SINGLE_PACK -> "vnd.android.cursor.item/vnd.${BuildConfig.CONTENT_PROVIDER_AUTHORITY}.$METADATA"
        STICKERS_CODE -> "vnd.android.cursor.dir/vnd.${BuildConfig.CONTENT_PROVIDER_AUTHORITY}.$STICKERS"
        STICKERS_ASSET_CODE -> "image/webp"
        STICKER_PACK_TRAY_ICON_CODE -> "image/png"
        else -> throw IllegalArgumentException("Unknown URI: $uri")
    }

    @Synchronized
    private fun getStickerPackList(): List<StickerPack> =
        stickerPacks ?: try {
            requireNotNull(context).assets.open(CONTENT_FILE_NAME)
                .use(ContentFileParser::parseStickerPacks)
                .also { stickerPacks = it }
        } catch (e: IOException) {
            throw RuntimeException("$CONTENT_FILE_NAME file has some issues: ${e.message}", e)
        } catch (e: IllegalStateException) {
            throw RuntimeException("$CONTENT_FILE_NAME file has some issues: ${e.message}", e)
        }

    private fun getStickerPackInfo(uri: Uri, packs: List<StickerPack>): Cursor {
        val cursor = MatrixCursor(
            arrayOf(
                STICKER_PACK_IDENTIFIER_IN_QUERY,
                STICKER_PACK_NAME_IN_QUERY,
                STICKER_PACK_PUBLISHER_IN_QUERY,
                STICKER_PACK_ICON_IN_QUERY,
                ANDROID_APP_DOWNLOAD_LINK_IN_QUERY,
                IOS_APP_DOWNLOAD_LINK_IN_QUERY,
                PUBLISHER_EMAIL,
                PUBLISHER_WEBSITE,
                PRIVACY_POLICY_WEBSITE,
                LICENSE_AGREEMENT_WEBSITE,
                IMAGE_DATA_VERSION,
                AVOID_CACHE,
            ),
        )
        for (pack in packs) {
            cursor.newRow()
                .add(pack.identifier)
                .add(pack.name)
                .add(pack.publisher)
                .add(pack.trayImageFile)
                .add(pack.androidPlayStoreLink)
                .add(pack.iosAppStoreLink)
                .add(pack.publisherEmail)
                .add(pack.publisherWebsite)
                .add(pack.privacyPolicyWebsite)
                .add(pack.licenseAgreementWebsite)
                .add(pack.imageDataVersion)
                .add(if (pack.avoidCache) 1 else 0)
        }
        cursor.setNotificationUri(requireNotNull(context).contentResolver, uri)
        return cursor
    }

    private fun getStickersForAStickerPack(uri: Uri): Cursor {
        val identifier = uri.lastPathSegment
        val cursor = MatrixCursor(arrayOf(STICKER_FILE_NAME_IN_QUERY, STICKER_FILE_EMOJI_IN_QUERY))
        getStickerPackList().filter { it.identifier == identifier }.forEach { pack ->
            pack.stickers.forEach { cursor.addRow(arrayOf(it.imageFileName, it.emojis.joinToString(","))) }
        }
        cursor.setNotificationUri(requireNotNull(context).contentResolver, uri)
        return cursor
    }

    private fun getImageAsset(uri: Uri): AssetFileDescriptor? {
        val segments = uri.pathSegments
        require(segments.size == 3) { "path segments should be 3, uri is: $uri" }
        val fileName = segments[2]
        val identifier = segments[1]
        require(identifier.isNotEmpty()) { "identifier is empty, uri: $uri" }
        require(fileName.isNotEmpty()) { "file name is empty, uri: $uri" }

        // only serve files that are listed in contents.json
        val pack = getStickerPackList().firstOrNull { it.identifier == identifier } ?: return null
        val listed = fileName == pack.trayImageFile || pack.stickers.any { it.imageFileName == fileName }
        if (!listed) return null
        return try {
            requireNotNull(context).assets.openFd("$identifier/$fileName")
        } catch (e: IOException) {
            Log.e(TAG, "IOException when getting asset file, uri: $uri", e)
            null
        }
    }

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?): Int =
        throw UnsupportedOperationException("Not supported")

    override fun insert(uri: Uri, values: ContentValues?): Uri? =
        throw UnsupportedOperationException("Not supported")

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<String>?): Int =
        throw UnsupportedOperationException("Not supported")

    companion object {
        private const val TAG = "StickerContentProvider"

        // Do not change these: WhatsApp reads these columns
        const val STICKER_PACK_IDENTIFIER_IN_QUERY = "sticker_pack_identifier"
        const val STICKER_PACK_NAME_IN_QUERY = "sticker_pack_name"
        const val STICKER_PACK_PUBLISHER_IN_QUERY = "sticker_pack_publisher"
        const val STICKER_PACK_ICON_IN_QUERY = "sticker_pack_icon"
        const val ANDROID_APP_DOWNLOAD_LINK_IN_QUERY = "android_play_store_link"
        const val IOS_APP_DOWNLOAD_LINK_IN_QUERY = "ios_app_download_link"
        const val PUBLISHER_EMAIL = "sticker_pack_publisher_email"
        const val PUBLISHER_WEBSITE = "sticker_pack_publisher_website"
        const val PRIVACY_POLICY_WEBSITE = "sticker_pack_privacy_policy_website"
        const val LICENSE_AGREEMENT_WEBSITE = "sticker_pack_license_agreement_website"
        const val IMAGE_DATA_VERSION = "image_data_version"
        const val AVOID_CACHE = "whatsapp_will_not_cache_stickers"
        const val STICKER_FILE_NAME_IN_QUERY = "sticker_file_name"
        const val STICKER_FILE_EMOJI_IN_QUERY = "sticker_emoji"

        const val CONTENT_FILE_NAME = "contents.json"

        // Do not change these: WhatsApp requests these paths
        const val METADATA = "metadata"
        const val STICKERS = "stickers"
        const val STICKERS_ASSET = "stickers_asset"
        private const val METADATA_CODE = 1
        private const val METADATA_CODE_FOR_SINGLE_PACK = 2
        private const val STICKERS_CODE = 3
        private const val STICKERS_ASSET_CODE = 4
        private const val STICKER_PACK_TRAY_ICON_CODE = 5
    }
}
