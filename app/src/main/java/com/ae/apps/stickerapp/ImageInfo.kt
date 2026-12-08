package com.ae.apps.stickerapp

/**
 * Size and animation flag of a WebP or PNG image, read from its header only. Pure Kotlin, so the
 * sticker assets can be checked in JVM unit tests without decoding them.
 */
data class ImageInfo(val width: Int, val height: Int, val animated: Boolean) {

    companion object {
        private val PNG_SIGNATURE = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)

        /** @throws IllegalArgumentException when the bytes are not a WebP or PNG image */
        fun read(bytes: ByteArray): ImageInfo = when {
            bytes.startsWith(PNG_SIGNATURE) -> readPng(bytes)
            bytes.fourCc(0) == "RIFF" && bytes.fourCc(8) == "WEBP" -> readWebp(bytes)
            else -> throw IllegalArgumentException("not a WebP or PNG image")
        }

        private fun readPng(bytes: ByteArray): ImageInfo {
            require(bytes.size >= 24 && bytes.fourCc(12) == "IHDR") { "PNG has no IHDR chunk" }
            return ImageInfo(bytes.int32BigEndian(16), bytes.int32BigEndian(20), animated = false)
        }

        // https://developers.google.com/speed/webp/docs/riff_container
        private fun readWebp(bytes: ByteArray): ImageInfo {
            require(bytes.size >= 30) { "WebP header is too short" }
            return when (bytes.fourCc(12)) {
                "VP8X" -> ImageInfo(
                    width = 1 + bytes.int24LittleEndian(24),
                    height = 1 + bytes.int24LittleEndian(27),
                    animated = bytes[20].toInt() and 0x02 != 0,
                )
                "VP8 " -> {
                    // Frame tag (3 bytes) and start code 9d 01 2a come before the dimensions
                    require(bytes.u8(23) == 0x9d && bytes.u8(24) == 0x01 && bytes.u8(25) == 0x2a) {
                        "WebP VP8 start code is missing"
                    }
                    ImageInfo(
                        width = (bytes.u8(26) or (bytes.u8(27) shl 8)) and 0x3fff,
                        height = (bytes.u8(28) or (bytes.u8(29) shl 8)) and 0x3fff,
                        animated = false,
                    )
                }
                "VP8L" -> {
                    require(bytes.u8(20) == 0x2f) { "WebP VP8L signature is missing" }
                    val bits = bytes.u8(21) or (bytes.u8(22) shl 8) or (bytes.u8(23) shl 16) or (bytes.u8(24) shl 24)
                    ImageInfo(
                        width = (bits and 0x3fff) + 1,
                        height = ((bits shr 14) and 0x3fff) + 1,
                        animated = false,
                    )
                }
                else -> throw IllegalArgumentException("unknown WebP chunk ${bytes.fourCc(12)}")
            }
        }

        private fun ByteArray.startsWith(prefix: ByteArray) =
            size >= prefix.size && prefix.indices.all { this[it] == prefix[it] }

        private fun ByteArray.fourCc(offset: Int) =
            if (size < offset + 4) "" else String(this, offset, 4, Charsets.US_ASCII)

        private fun ByteArray.u8(offset: Int) = this[offset].toInt() and 0xff

        private fun ByteArray.int24LittleEndian(offset: Int) =
            u8(offset) or (u8(offset + 1) shl 8) or (u8(offset + 2) shl 16)

        private fun ByteArray.int32BigEndian(offset: Int) =
            (u8(offset) shl 24) or (u8(offset + 1) shl 16) or (u8(offset + 2) shl 8) or u8(offset + 3)
    }
}
