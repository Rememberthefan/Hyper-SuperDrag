// SPDX-License-Identifier: GPL-3.0-only
package com.github.leaf.hyperportal.system

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.drawable.AnimatedImageDrawable
import android.view.MotionEvent
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import com.github.leaf.hyperportal.util.PortalLog
import com.hyperhalo.xposed.AnimatedMediaExtractor
import dev.dragshare.catcher.Bridge
import io.github.libxposed.api.XposedInterface
import java.util.concurrent.atomic.AtomicBoolean

/** One gesture state machine for both engines. Only LSPosed-selected processes run this code. */
internal object SourceAppHook {
    private const val TAG = "DragFusion"
    private val installed = AtomicBoolean()
    private val reserved = setOf(
        "android", "system", "com.android.systemui", "com.xiaomi.aicr",
        "com.miui.contentcatcher", "com.miui.contentextension", "dev.dragshare.fusion",
        "io.github.sednami.hyperhalo", "com.hyperhalo", "com.github.leaf.hyperportal",
    )

    @JvmStatic
    fun install(api: XposedInterface, pkg: String, loader: ClassLoader?) {
        if (pkg in reserved || !installed.compareAndSet(false, true)) return
        try {
            // DecorView sees Activity overrides as well as Dialog windows. Hook just
            // one dispatch level, never consume or re-inject the host's touch event.
            val dispatch = runCatching {
                Class.forName("com.android.internal.policy.DecorView", false, Activity::class.java.classLoader)
                    .getDeclaredMethod("dispatchTouchEvent", MotionEvent::class.java)
            }.getOrElse { Activity::class.java.getDeclaredMethod("dispatchTouchEvent", MotionEvent::class.java) }
            Bridge.installAnimationProbe(HaloProbe(api, pkg))
            api.hook(dispatch).setId("fusion-window-touch").intercept { chain ->
                try {
                    val event = chain.getArg(0) as? MotionEvent
                    val receiver = chain.thisObject
                    val root = (receiver as? View) ?: (receiver as? Activity)?.window?.peekDecorView()
                    if (event != null && root != null) {
                        if (event.actionMasked == MotionEvent.ACTION_DOWN) Bridge.warmUp(root.context)
                        val activity = (receiver as? Activity) ?: findActivity(root.context)
                        Bridge.ping(event, root, activity)
                    }
                } catch (error: Throwable) {
                    PortalLog.w(TAG, "Touch observer unavailable", error)
                }
                chain.proceed()
            }
            runCatching {
                api.hook(Activity::class.java.getDeclaredMethod("onDestroy"))
                    .setId("fusion-release-window").intercept { chain ->
                        (chain.thisObject as? Activity)?.let { Bridge.releaseSourceActivity(it) }
                        chain.proceed()
                    }
            }
            // Attachment is optional. Generic text, files and static images work
            // even if a particular version of an image library cannot be inspected.
            runCatching { AnimatedMediaExtractor.installRuntimeHooks(api, pkg, loader) }
                .onFailure { PortalLog.w(TAG, "Optional image decoder unavailable", it) }
            PortalLog.i(TAG, "Source ready: $pkg")
        } catch (error: Throwable) {
            installed.set(false)
            PortalLog.w(TAG, "Window observer unavailable in $pkg", error)
        }
    }

    private fun findActivity(context: Context): Activity? {
        var cursor = context
        repeat(12) {
            val ctx = cursor
            if (ctx is Activity) return ctx
            if (ctx !is ContextWrapper) return null
            cursor = ctx.baseContext ?: return null
        }
        return null
    }

    private class HaloProbe(val api: XposedInterface, val pkg: String) : Bridge.AnimationProbe {
        override fun supports(view: View): Boolean {
            if (view is TextView) return false
            return AnimatedMediaExtractor.isLikelyAnimatedView(view) || isSticker(view)
        }

        override fun isSticker(view: View): Boolean {
            if (view is TextView || view is android.view.ViewGroup || view.width < 60 || view.height < 60) return false
            val name = view.javaClass.simpleName
            if (listOf("Avatar", "HeadIcon", "Loading", "Progress", "Placeholder").any { name.contains(it, true) }) return false
            val drawable = (view as? ImageView)?.drawable
            if (drawable is AnimatedImageDrawable || drawable?.javaClass?.name?.contains("Gif", true) == true) return true
            if (name.contains("Emoji", true) || name.contains("Sticker", true) ||
                name.contains("Gif", true) || name.contains("MMAnimateView")) return true
            return (pkg == "com.ss.android.ugc.aweme" || pkg == "com.ss.android.ugc.aweme.lite") &&
                view is ImageView && drawable != null && minOf(view.width, view.height) >= 40 * view.resources.displayMetrics.density &&
                (name.contains("RemoteImageView") || name.contains("SmartImageView") || name.contains("Drawee"))
        }

        override fun extract(view: View): ByteArray? {
            AnimatedMediaExtractor.ensureFileInputStreamHookInstalled(api, pkg)
            val result = AnimatedMediaExtractor.extractFromViewWithDiagnostics(view) {
                Thread.currentThread().isInterrupted
            }
            val media = result.media ?: return null
            PortalLog.i(TAG, "Animation recovered: ${media.ext} (${media.bytes.size} bytes)")
            return media.bytes
        }
    }
}
