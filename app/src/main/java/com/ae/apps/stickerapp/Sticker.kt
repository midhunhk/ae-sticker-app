/*
 * Copyright (c) WhatsApp Inc. and its affiliates.
 * All rights reserved.
 *
 * This source code is licensed under the BSD-style license found in the
 * LICENSE file in the root directory of this source tree.
 */

package com.ae.apps.stickerapp

/** One sticker image of a [StickerPack]. [size] is the file size in bytes, 0 until it is read. */
data class Sticker(
    val imageFileName: String,
    val emojis: List<String>,
    val size: Long = 0,
)
