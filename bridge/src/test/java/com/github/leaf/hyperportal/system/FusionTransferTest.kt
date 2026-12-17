// SPDX-License-Identifier: GPL-3.0-only
package com.github.leaf.hyperportal.system

import com.github.leaf.hyperportal.util.DragMediaName
import com.hyperhalo.xposed.AnimatedMediaExtractor
import com.hyperhalo.xposed.Gif89Encoder
import dev.dragshare.catcher.DragTextSelection
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import javax.imageio.ImageIO

class FusionTransferTest {
    @get:Rule val temp = TemporaryFolder()

    @Test fun generatedGifSurvivesStagingAndIndependentMultiFrameDecode() {
        val frames = listOf(0xffff0000.toInt(), 0xff00ff00.toInt(), 0xff0000ff.toInt()).map {
            Gif89Encoder.Frame(IntArray(40 * 32) { _ -> it }, 40, 32, 100)
        }
        val bytes = Gif89Encoder.encode(frames)
        assertEquals("gif", AnimatedMediaExtractor.detectContainerFormat(bytes))
        val mime = PendingStagingRegistry.detectImageMimeFromHeader(bytes, bytes.size)
        assertEquals("image/gif", mime)

        // Drag started before recovery finished. The stable URI has no extension.
        val registry = PendingStagingRegistry()
        val name = "drag_123_7"
        val part = temp.newFile(name + PendingStagingRegistry.STAGING_PART_SUFFIX)
        val staged = File(temp.root, name)
        assertTrue(registry.registerPending(name, 12345))
        assertTrue(registry.markWritingStarted(name, 12345))
        part.writeBytes(bytes)
        assertTrue(registry.commitFile(name, 12345, part, staged, mime))
        assertTrue(registry.awaitReady(name, 100))
        val publicName = DragMediaName.forType(name, registry.getResolvedMime(name))
        assertEquals("drag_123_7.gif", publicName)
        val exported = staged.copyTo(File(temp.root, publicName))
        assertArrayEquals(bytes, exported.readBytes())

        val reader = ImageIO.getImageReadersByFormatName("gif").next()
        try {
            ImageIO.createImageInputStream(exported).use {
                reader.input = it
                assertEquals(3, reader.getNumImages(true))
                val colors = (0..2).map { n -> reader.read(n).getRGB(15, 15) }
                assertEquals(3, colors.distinct().size)
            }
        } finally {
            reader.dispose()
        }
    }

    @Test fun namesFollowRealPayloadIncludingStaticFallbacks() {
        assertEquals("表情.gif", DragMediaName.forType("表情.jpeg", "image/gif"))
        assertEquals("贴纸.webp", DragMediaName.forType("贴纸.gif", "image/webp"))
        assertEquals("drag_3.png", DragMediaName.forType("drag_3.gif", "image/png"))
        assertEquals("照片.JPEG", DragMediaName.forType("照片.JPEG", "image/jpeg"))
        assertEquals("文件.zip", DragMediaName.forType("文件.zip", "application/zip"))
    }

    @Test fun textSelectionRetainsEmojiParagraphsAndReversedRanges() {
        val text = "中文 😀\n\nhttps://example.org/a?q=9\n末段"
        assertEquals(text, DragTextSelection.select(text, -1, -1))
        assertEquals(text, DragTextSelection.select(text, 12, 12))
        assertEquals(text, DragTextSelection.select(text, 2, 999))
        assertEquals("中文", DragTextSelection.select(text, 2, 0))
        assertEquals("😀", DragTextSelection.select(text, 3, 5))
        assertTrue(DragTextSelection.hasEmoji("😀👍"))
        assertFalse(DragTextSelection.hasEmoji("X.ax12"))
    }
}
