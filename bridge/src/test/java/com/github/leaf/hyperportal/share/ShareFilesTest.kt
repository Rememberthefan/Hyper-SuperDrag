// SPDX-License-Identifier: GPL-3.0-only
package com.github.leaf.hyperportal.share

import com.hyperhalo.xposed.Gif89Encoder
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import javax.imageio.ImageIO

class ShareFilesTest {
    @get:Rule val temp = TemporaryFolder()

    @Test fun preservesRealGifWhenInputIsExtensionlessOrShortReads() {
        val frames = listOf(0xffff0000.toInt(), 0xff00ff00.toInt(), 0xff0000ff.toInt())
        val gif = Gif89Encoder.encode(frames.map { color ->
            Gif89Encoder.Frame(IntArray(450) { color }, 25, 18, 90)
        })
        val shortReads = object : ByteArrayInputStream(gif) {
            override fun read(b: ByteArray, off: Int, len: Int) = super.read(b, off, minOf(len, 2))
        }
        val out = ShareFiles.snapshot(temp.root, shortReads, gif.size.toLong())
        assertEquals("image/gif", out.mime)
        assertEquals("gif", out.file.extension)
        assertArrayEquals(gif, out.file.readBytes())
        val reader = ImageIO.getImageReadersByFormatName("gif").next()
        try {
            ImageIO.createImageInputStream(out.file).use {
                reader.input = it
                assertEquals(3, reader.getNumImages(true))
                assertEquals(3, (0..2).map { i -> reader.read(i).getRGB(5, 5) }.distinct().size)
            }
        } finally { reader.dispose() }
    }

    @Test fun rejectsMissingOrShortBodiesAndNeverPublishesAPartialFile() {
        for (bad in listOf(byteArrayOf(), "not_an_image".toByteArray(), "GIF89a".toByteArray())) {
            assertTrue(runCatching { ShareFiles.snapshot(temp.root, bad.inputStream(), 130) }.isFailure)
        }
        assertTrue(runCatching { ShareFiles.snapshot(temp.root, "xyz".byteInputStream()) }.isFailure)
        assertTrue(temp.root.listFiles()!!.isEmpty())
    }

    @Test fun twoConsecutiveSharesGetDifferentRealFilenames() {
        for (format in listOf("png", "jpg")) {
            val buf = ByteArrayOutputStream()
            assertTrue(ImageIO.write(BufferedImage(56, 42, BufferedImage.TYPE_INT_RGB), format, buf))
            val src = buf.toByteArray()
            val a = ShareFiles.snapshot(temp.root, src.inputStream())
            val b = ShareFiles.snapshot(temp.root, src.inputStream())
            assertNotEquals(a.file, b.file)
            assertEquals(format, a.file.extension)
            assertEquals(56, ImageIO.read(a.file).width)
            assertArrayEquals(src, b.file.readBytes())
        }
    }
}
