// SPDX-License-Identifier: GPL-3.0-only
package com.github.leaf.hyperportal.target

import com.hyperhalo.core.IntentRouter
import org.junit.Assert.*
import org.junit.Test

class HaloTextTargetsTest {
    private fun entry(id: String, pkg: String, action: String = HaloTextTargets.ROUTE) =
        ShareTargetEntry("halo:$id", id, id, pkg, "", null, null, ShareTargetEntry.KIND_SHARE,
            "browser", 50, true, false, action, null, setOf("text"))

    private val portal = entry("legacy", "org.example.host", ShareTargetEntry.ACTION_SEND)
    private val douyin = entry("douyin", "com.ss.android.ugc.aweme")
    private val bv = entry("regex_bilibili_bv", "tv.danmaku.bili")
    private val express = entry("cainiao", "com.cainiao.wireless")
    private val cloud = entry("baidunetdisk", "com.baidu.netdisk")
    private val processor = entry("select", "org.example.processor", HaloTextTargets.PROCESS)
    private val all = listOf(portal, douyin, bv, express, cloud, processor)

    @Test fun textRoutesNeverReplaceOrRelabelTheOriginalPortalTargets() {
        val normal = HaloTextTargets.forPayload(all, "这是一段普通文字😀", true)
        assertTrue(normal.containsAll(listOf(portal, douyin, processor)))
        assertFalse(normal.any { it.key == bv.key || it.key == express.key })
        assertEquals(listOf(portal), HaloTextTargets.forPayload(all, "图片旁边的说明", false))
        assertEquals(listOf(portal), HaloTextTargets.forPayload(all, null, false))
    }

    @Test fun contextualMatchesArePerDragAndNeverChangeCachedIconsOrKeys() {
        for ((sample, expected) in listOf(
            "顺丰运单号 SF1234567890123" to express,
            "https://pan.baidu.com/s/1fake 提取码 abc1" to cloud,
            "推荐这个视频 BV1xx411c7mD" to bv
        )) {
            val result = HaloTextTargets.forPayload(all, sample, true)
            assertEquals("halo_match", result.first { it.key == expected.key }.category)
            assertEquals("browser", expected.category)
            assertSame(portal, result.first { it.key == portal.key })
        }
        assertFalse(HaloTextTargets.forPayload(all, "普通段落", true).any { it.category == "halo_match" })
    }

    @Test fun catalogCoversAllBuiltInAndConditionalTextRoutes() {
        val keys = IntentRouter.textCatalog.map { it.id }
        assertEquals(keys.distinct(), keys)
        assertTrue(keys.containsAll(IntentRouter.builtInRules.filter { it.supportsText &&
            it.id !in setOf("bigbang", "copy") }.map { it.id }))
        assertTrue(keys.containsAll(listOf("sf_express", "cainiao", "kuaidi100", "pan123",
            "cloud189", "xunlei", "alipan", "netease", "douyin", "browser")))
    }
}
