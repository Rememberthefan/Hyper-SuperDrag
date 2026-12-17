// SPDX-License-Identifier: GPL-3.0-only
package com.github.leaf.hyperportal.share

import android.content.ClipData
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import androidx.activity.ComponentActivity
import com.github.leaf.hyperportal.PortalShareContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** The system permission on this component limits callers to the SystemUI side of the module. */
class MediaRelayActivity : ComponentActivity() {
    private var started = false

    override fun onResume() {
        super.onResume()
        if (started) return
        started = true
        val pkg = intent.getStringExtra(PortalShareContract.EXTRA_TARGET_PACKAGE).orEmpty()
        val requested = intent.getStringExtra(PortalShareContract.EXTRA_TARGET_ACTIVITY)
        val source = intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        if (source == null || source.scheme != "content" || source.authority != "com.android.systemui.fileprovider" ||
            source.pathSegments.size != 2 || source.pathSegments[0] !in setOf("dragfusion_incoming", "dragfusion_transfer_dock") ||
            pkg !in setOf("com.ss.android.ugc.aweme", "com.ss.android.ugc.aweme.lite")) {
            finish()
            return
        }
        lifecycleScope.launch {
            var failure = "图片读取失败，请重新拖动"
            try {
                val prepared = withContext(Dispatchers.IO) { prepare(source, pkg, requested) }
                if (isFinishing || isDestroyed) return@launch
                failure = "抖音分享入口不可用"
                val uri = prepared.uri
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = prepared.mime
                    setPackage(pkg)
                    component = prepared.component
                    putExtra(Intent.EXTRA_STREAM, uri)
                    clipData = ClipData("image", arrayOf(prepared.mime), ClipData.Item(uri))
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                grantUriPermission(pkg, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                ShareReceipt.begin(this@MediaRelayActivity, uri.lastPathSegment.orEmpty(), prepared.info, prepared.uid)
                startActivity(share)
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                ShareReceipt.failed(this@MediaRelayActivity, failure)
                Toast.makeText(this@MediaRelayActivity, failure, Toast.LENGTH_SHORT).show()
            } finally {
                // Never finishAndRemoveTask: the recipient may be in this same task.
                finish()
            }
        }
    }

    private data class Prepared(val uri: Uri, val mime: String, val component: ComponentName,
                                val uid: Int, val info: String)

    private fun prepare(source: Uri, pkg: String, requested: String?): Prepared {
        val dir = File(cacheDir, "outgoing")
        val original = requireNotNull(contentResolver.openFileDescriptor(source, "r")).let { fd ->
            ParcelFileDescriptor.AutoCloseInputStream(fd).use { ShareFiles.snapshot(dir, it, fd.statSize) }
        }
        val gif = if (original.mime == "image/webp") WebpFrames().toGif(original.file) else null
        val media = if (gif != null) {
            ShareFiles.snapshot(dir, gif.inputStream(), gif.size.toLong()).also { original.file.delete() }
        } else original
        val uri = FileProvider.getUriForFile(this, "dev.dragshare.fusion.outgoing", media.file)
        check(contentResolver.getType(uri) == media.mime)
        // Verify the same provider/URI and a sampled decode before any handoff.
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        contentResolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it, null, options) }
        check(options.outWidth > 0 && options.outHeight > 0)
        val width = options.outWidth
        val height = options.outHeight
        options.inJustDecodeBounds = false
        while (maxOf(width, height) / options.inSampleSize.coerceAtLeast(1) > 384) {
            options.inSampleSize = options.inSampleSize.coerceAtLeast(1) * 2
        }
        contentResolver.openInputStream(uri)!!.use {
            requireNotNull(BitmapFactory.decodeStream(it, null, options)).recycle()
        }
        val probe = Intent(Intent.ACTION_SEND).setPackage(pkg).setType(media.mime)
        val activities = packageManager.queryIntentActivities(probe, PackageManager.MATCH_DEFAULT_ONLY)
            .mapNotNull { it.activityInfo }.filter { it.packageName == pkg && it.exported && it.enabled }
        val chosen = activities.firstOrNull { it.name == requested }
            ?: activities.firstOrNull { it.name.endsWith(".share.ui.SystemShareNewActivity") }
            ?: activities.first()
        val details = media.mime.substringAfter('/').uppercase() + " · " + width + "×" + height +
            " · " + (media.file.length() + 1023) / 1024 + " KB"
        return Prepared(uri, media.mime, ComponentName(pkg, chosen.name), chosen.applicationInfo.uid, details)
    }
}
