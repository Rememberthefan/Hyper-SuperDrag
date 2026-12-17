package com.github.leaf.hyperportal.bigbang

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TextSegmenterTest {
    @Test
    fun nativeRangesUseTheBigBangWordAndPunctuationFormat() {
        assertArrayEquals(
            intArrayOf(0, 1, 3, 4, -1, 2, 2),
            TextSegmenter.buildSegments("你好，世界", intArrayOf(0, 2, 3, 5)),
        )
    }

    @Test
    fun whitespaceIsKeptBetweenWordsButNotMadeSelectable() {
        assertArrayEquals(
            intArrayOf(0, 4, 6, 7, -1),
            TextSegmenter.buildSegments("hello 世界", intArrayOf(0, 5, 6, 8)),
        )
    }

    @Test
    fun urlAndSurroundingWordsStaySelectableWithOrWithoutNativeTokenizer() {
        val url = "https://example.com/a?q=7"
        val text = "你好" + url + "世界"
        for (native in listOf(intArrayOf(0, 6, 6, 11, 11, text.length), null)) {
            val spans = TextSegmenter.segmentWithFallback(text, native)!!
            val words = spans.takeWhile { it != -1 }.chunked(2).map { text.substring(it[0], it[1] + 1) }
            org.junit.Assert.assertTrue(url in words)
            org.junit.Assert.assertEquals(text, words.joinToString(""))
        }
        assertArrayEquals(intArrayOf(0, 1, -1), TextSegmenter.segmentWithFallback("😀", null))
    }

    @Test
    fun emptyInputDoesNotProduceAnInvalidBigBangSegment() {
        assertNull(TextSegmenter.buildSegments("", intArrayOf(0, 1)))
    }
}
