// SPDX-License-Identifier: GPL-3.0-only
package com.github.leaf.hyperportal.share

import android.os.ParcelFileDescriptor
import com.hyperhalo.xposed.Gif89Encoder
import java.io.File

internal class WebpFrames {
    private val frames = ArrayList<Gif89Encoder.Frame>()
    private external fun decode(fd: Int): Boolean
    @Suppress("unused") // called from animated_frames.cpp
    private fun accept(argb: IntArray, width: Int, height: Int, delayMs: Int) {
        frames += Gif89Encoder.Frame(argb, width, height, delayMs)
    }

    fun toGif(source: File): ByteArray? = runCatching {
        System.loadLibrary("dragshare_frames")
        val complete = ParcelFileDescriptor.open(source, ParcelFileDescriptor.MODE_READ_ONLY).use { decode(it.fd) }
        if (!complete || frames.size < 2) return null
        Gif89Encoder.encode(frames).takeIf { it.size > 32 }
    }.getOrNull()
}
