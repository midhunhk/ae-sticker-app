/*
 * Copyright (c) WhatsApp Inc. and its affiliates.
 * All rights reserved.
 *
 * This source code is licensed under the BSD-style license found in the
 * LICENSE file in the root directory of this source tree.
 */

package com.ae.apps.stickerapp

import android.content.ContentResolver
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri

/** Asks WhatsApp whether it already added a sticker pack. Blocking: call it off the main thread. */
object WhitelistCheck {
    private const val AUTHORITY_QUERY_PARAM = "authority"
    private const val IDENTIFIER_QUERY_PARAM = "identifier"
    private const val CONSUMER_WHATSAPP_PACKAGE_NAME = "com.whatsapp"
    private const val SMB_WHATSAPP_PACKAGE_NAME = "com.whatsapp.w4b"
    private const val CONTENT_PROVIDER = ".provider.sticker_whitelist_check"
    private const val QUERY_PATH = "is_whitelisted"
    private const val QUERY_RESULT_COLUMN_NAME = "result"

    fun isWhitelisted(context: Context, identifier: String): Boolean =
        try {
            val packageManager = context.packageManager
            if (!isPackageInstalled(CONSUMER_WHATSAPP_PACKAGE_NAME, packageManager) &&
                !isPackageInstalled(SMB_WHATSAPP_PACKAGE_NAME, packageManager)
            ) {
                false
            } else {
                isWhitelistedFromProvider(context, identifier, CONSUMER_WHATSAPP_PACKAGE_NAME) &&
                    isWhitelistedFromProvider(context, identifier, SMB_WHATSAPP_PACKAGE_NAME)
            }
        } catch (_: Exception) {
            false
        }

    private fun isWhitelistedFromProvider(context: Context, identifier: String, whatsappPackageName: String): Boolean {
        val packageManager = context.packageManager
        // If this WhatsApp app is not installed, its whitelist does not count
        if (!isPackageInstalled(whatsappPackageName, packageManager)) return true

        val providerAuthority = whatsappPackageName + CONTENT_PROVIDER
        // No provider: the WhatsApp app may be an old version
        packageManager.resolveContentProvider(providerAuthority, PackageManager.GET_META_DATA) ?: return false

        val queryUri = Uri.Builder()
            .scheme(ContentResolver.SCHEME_CONTENT)
            .authority(providerAuthority)
            .appendPath(QUERY_PATH)
            .appendQueryParameter(AUTHORITY_QUERY_PARAM, BuildConfig.CONTENT_PROVIDER_AUTHORITY)
            .appendQueryParameter(IDENTIFIER_QUERY_PARAM, identifier)
            .build()
        context.contentResolver.query(queryUri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                return cursor.getInt(cursor.getColumnIndexOrThrow(QUERY_RESULT_COLUMN_NAME)) == 1
            }
        }
        return false
    }

    private fun isPackageInstalled(packageName: String, packageManager: PackageManager): Boolean =
        try {
            packageManager.getApplicationInfo(packageName, 0).enabled
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
}
