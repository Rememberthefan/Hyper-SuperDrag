// SPDX-License-Identifier: GPL-3.0-only
package com.github.leaf.hyperportal.share

import android.content.Context
import android.net.Uri
import android.os.Binder
import android.os.ParcelFileDescriptor
import androidx.core.content.FileProvider
import java.io.FileNotFoundException

/** One local status line. No original URI, text, image data or recipient names are recorded. */
internal object ShareReceipt {
    private fun prefs(ctx: Context) = ctx.getSharedPreferences("douyin_last_share", Context.MODE_PRIVATE)
    @Synchronized fun begin(ctx: Context, name: String, details: String, uid: Int) {
        prefs(ctx).edit().clear().putString("name", name).putString("info", details)
            .putInt("uid", uid).putString("state", "已准备，等待抖音读取").apply()
    }
    @Synchronized fun opened(ctx: Context, name: String?, uid: Int) {
        val p = prefs(ctx)
        if (name != null && name == p.getString("name", null) && uid == p.getInt("uid", -1)) {
            p.edit().putString("state", "抖音已打开文件").apply()
        }
    }
    @Synchronized fun failed(ctx: Context, message: String) {
        prefs(ctx).edit().clear().putString("state", message).apply()
    }
    fun read(ctx: Context): String = with(prefs(ctx)) {
        listOfNotNull(getString("state", null), getString("info", null)).joinToString(" · ")
    }
}

class OutgoingFileProvider : FileProvider() {
    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        if (mode != "r") throw FileNotFoundException("Read-only image")
        val fd = super.openFile(uri, mode) ?: throw FileNotFoundException("Missing image")
        val uid = Binder.getCallingUid()
        if (uid != android.os.Process.myUid()) {
            runCatching { ShareReceipt.opened(requireNotNull(context), uri.lastPathSegment, uid) }
        }
        return fd
    }
}
