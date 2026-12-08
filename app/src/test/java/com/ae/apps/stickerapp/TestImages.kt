package com.ae.apps.stickerapp

/** Minimal image headers for tests, padded with zeros to [size] bytes */
object TestImages {

    fun png(width: Int, height: Int, size: Int = 64): ByteArray {
        val header = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A) +
            int32BigEndian(13) + "IHDR".toByteArray() + int32BigEndian(width) + int32BigEndian(height)
        return header.padTo(size)
    }

    /** Extended format (VP8X), the one sticker tools usually write */
    fun webpVp8x(width: Int, height: Int, animated: Boolean = false, size: Int = 64): ByteArray {
        val flags = if (animated) 0x02 else 0x00
        val header = riff("VP8X") + byteArrayOf(flags.toByte(), 0, 0, 0) +
            int24LittleEndian(width - 1) + int24LittleEndian(height - 1)
        return header.padTo(size)
    }

    /** Lossless format (VP8L) */
    fun webpVp8l(width: Int, height: Int, size: Int = 64): ByteArray {
        val bits = (width - 1) or ((height - 1) shl 14)
        val header = riff("VP8L") + byteArrayOf(0x2f) +
            byteArrayOf(bits.toByte(), (bits shr 8).toByte(), (bits shr 16).toByte(), (bits shr 24).toByte())
        return header.padTo(size)
    }

    /** Lossy format (VP8) */
    fun webpVp8(width: Int, height: Int, size: Int = 64): ByteArray {
        val header = riff("VP8 ") + byteArrayOf(0, 0, 0, 0x9d.toByte(), 0x01, 0x2a) +
            byteArrayOf(width.toByte(), (width shr 8).toByte(), height.toByte(), (height shr 8).toByte())
        return header.padTo(size)
    }

    private fun riff(chunk: String) =
        "RIFF".toByteArray() + int32LittleEndian(0) + "WEBP".toByteArray() + chunk.toByteArray() + int32LittleEndian(0)

    private fun ByteArray.padTo(size: Int) = if (this.size >= size) this else this + ByteArray(size - this.size)

    private fun int24LittleEndian(value: Int) = byteArrayOf(value.toByte(), (value shr 8).toByte(), (value shr 16).toByte())

    private fun int32LittleEndian(value: Int) =
        byteArrayOf(value.toByte(), (value shr 8).toByte(), (value shr 16).toByte(), (value shr 24).toByte())

    private fun int32BigEndian(value: Int) =
        byteArrayOf((value shr 24).toByte(), (value shr 16).toByte(), (value shr 8).toByte(), value.toByte())
}
