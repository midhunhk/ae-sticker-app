/*
 * Copyright (c) WhatsApp Inc. and its affiliates.
 * All rights reserved.
 *
 * This source code is licensed under the BSD-style license found in the
 * LICENSE file in the root directory of this source tree.
 */

package com.ae.apps.stickerapp

/** A sticker pack as described in assets/contents.json. Immutable: copy it to change a field. */
data class StickerPack(
    val identifier: String,
    val name: String,
    val publisher: String,
    val trayImageFile: String,
    val publisherEmail: String? = null,
    val publisherWebsite: String? = null,
    val privacyPolicyWebsite: String? = null,
    val licenseAgreementWebsite: String? = null,
    val imageDataVersion: String,
    val avoidCache: Boolean = false,
    val androidPlayStoreLink: String? = null,
    val iosAppStoreLink: String? = null,
    val stickers: List<Sticker>,
) {
    /** Sum of the sticker file sizes in bytes */
    val totalSize: Long get() = stickers.sumOf { it.size }
}
