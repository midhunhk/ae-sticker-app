package com.ae.apps.stickerapp

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class ImageInfoTest {

    @Test
    fun `reads PNG size`() {
        assertEquals(ImageInfo(96, 96, animated = false), ImageInfo.read(TestImages.png(96, 96)))
    }

    @Test
    fun `reads extended WebP size and animation flag`() {
        assertEquals(ImageInfo(512, 512, animated = false), ImageInfo.read(TestImages.webpVp8x(512, 512)))
        assertEquals(ImageInfo(512, 300, animated = true), ImageInfo.read(TestImages.webpVp8x(512, 300, animated = true)))
    }

    @Test
    fun `reads lossless and lossy WebP size`() {
        assertEquals(ImageInfo(512, 511, animated = false), ImageInfo.read(TestImages.webpVp8l(512, 511)))
        assertEquals(ImageInfo(510, 512, animated = false), ImageInfo.read(TestImages.webpVp8(510, 512)))
    }

    @Test
    fun `rejects other data`() {
        assertThrows<IllegalArgumentException> { ImageInfo.read(ByteArray(64)) }
        assertThrows<IllegalArgumentException> { ImageInfo.read("GIF89a".toByteArray()) }
        assertThrows<IllegalArgumentException> { ImageInfo.read(TestImages.webpVp8x(512, 512).copyOf(20)) }
    }
}
