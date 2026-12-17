// SPDX-License-Identifier: GPL-3.0-only
package com.github.leaf.hyperportal.target

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import com.hyperhalo.core.IntentRouter
import com.hyperhalo.core.PayloadType
import com.hyperhalo.core.PortalPayload
import com.hyperhalo.core.RouteMatch
import com.hyperhalo.core.UrlExtractor
import org.json.JSONObject

/** Run discovery, matching and dispatch on the SystemUI worker, never its input thread. */
object HaloTextTargets {
    const val ROUTE = "halo_text"
    const val PROCESS = "process_text"
    private const val PREFIX = "halo:"
    private const val MATCHED = "halo_match"
    private const val SELF = "dev.dragshare.fusion"

    /** Stable entries for the settings screen and the 30-second package cache. No payload is cached. */
    @JvmStatic
    fun discover(context: Context, existing: List<ShareTargetEntry>): List<ShareTargetEntry> {
        val pm = context.packageManager
        val entries = linkedMapOf<String, ShareTargetEntry>()
        val probe = Intent(Intent.ACTION_PROCESS_TEXT).setType("text/plain")
        val processors = runCatching { pm.queryIntentActivities(probe, PackageManager.MATCH_DEFAULT_ONLY) }
            .getOrDefault(emptyList())
        for (info in processors) runCatching {
            val activity = info.activityInfo ?: return@runCatching
            val pkg = activity.packageName
            if (!activity.exported || !activity.enabled || pkg == SELF || pkg == "android" ||
                pkg == context.packageName || !activity.permission.isNullOrBlank()) return@runCatching
            val key = "process:$pkg/" + activity.name
            entries[key] = ShareTargetEntry(
                key, info.loadLabel(pm).toString(), activity.applicationInfo.loadLabel(pm).toString(),
                pkg, activity.name, activity.applicationInfo.loadIcon(pm), null, ShareTargetEntry.KIND_SHARE,
                "text", 65, true, false, PROCESS, null, setOf("text")
            )
        }
        val browser = UrlExtractor.resolveDefaultBrowserPackage(context)
        for (rule in IntentRouter.textCatalog) runCatching {
            val pkg = rule.packageName.ifEmpty { browser ?: return@runCatching }
            // Share targets already retain their exact exported activity and label in Portal.
            if (rule.schemeTemplate == "action://share" && rule.id != "baidunetdisk" &&
                existing.any { it.packageName == pkg && it.supportsText && it.action == ShareTargetEntry.ACTION_SEND }) {
                return@runCatching
            }
            if (rule.schemeTemplate == "action://process_text" && entries.values.any {
                    it.packageName == pkg && it.action == PROCESS
                }) return@runCatching
            val app = pm.getApplicationInfo(pkg, 0)
            if (!app.enabled) return@runCatching
            val key = PREFIX + rule.id
            val label = when {
                rule.id == "regex_bilibili_bv" -> rule.name
                rule.id == "browser" -> "浏览器"
                rule.id in setOf("baidunetdisk", "alipan", "pan123", "cloud189", "xunlei") -> rule.name + "直达"
                rule.schemeTemplate.startsWith("action://") && rule.id != "jd" -> rule.name
                else -> rule.name + "搜索"
            }
            entries[key] = ShareTargetEntry(
                key, label, app.loadLabel(pm).toString(), pkg, "", app.loadIcon(pm), null,
                ShareTargetEntry.KIND_SHARE, "browser", 50, true, false, ROUTE, null, setOf("text")
            )
        }
        return entries.values.toList()
    }

    private fun matches(text: String, entries: List<ShareTargetEntry>): List<RouteMatch> {
        val packages = entries.mapTo(hashSetOf()) { it.packageName }
        return IntentRouter.matchLocal(PortalPayload(PayloadType.TEXT, text), packages, true)
    }

    /** Keep every Portal entry. Only a matching, installed Halo route may be promoted. */
    @JvmStatic
    fun forPayload(entries: List<ShareTargetEntry>, text: String?, isText: Boolean): List<ShareTargetEntry> {
        if (!isText || text.isNullOrBlank()) return entries.filterNot { it.action == ROUTE || it.action == PROCESS }
        val byKey = runCatching { matches(text, entries).associateBy { PREFIX + it.rule.id } }.getOrDefault(emptyMap())
        return entries.mapNotNull { entry ->
            if (entry.action != ROUTE) return@mapNotNull entry
            val match = byKey[entry.key] ?: return@mapNotNull null
            if (match.pinPriority <= 0) return@mapNotNull entry
            ShareTargetEntry(
                entry.key, entry.label, entry.appName, entry.packageName, entry.activityName, entry.icon, entry.badgeIcon,
                entry.kind, MATCHED, match.pinPriority, true, false, ROUTE, null, entry.contentKinds
            )
        }
    }

    private fun sendText(pkg: String, text: String) = Intent(Intent.ACTION_SEND)
        .setType("text/plain").setPackage(pkg).putExtra(Intent.EXTRA_TEXT, text)

    private fun processText(pkg: String, text: String) = Intent(Intent.ACTION_PROCESS_TEXT)
        .setType("text/plain").setPackage(pkg).putExtra(Intent.EXTRA_PROCESS_TEXT, text)
        .putExtra(Intent.EXTRA_PROCESS_TEXT_READONLY, true)

    private fun launch(context: Context, intent: Intent): Boolean = runCatching {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.isSuccess

    /** Recompute from the immutable drop payload, so a later drag can never supply the query. */
    @JvmStatic
    fun open(context: Context, entry: ShareTargetEntry, text: String?, entries: List<ShareTargetEntry>): Boolean {
        if (text.isNullOrBlank()) return false
        val pkg = entry.packageName
        if (entry.action == PROCESS) {
            return launch(context, processText(pkg, text).setComponent(entry.component()))
        }
        val match = matches(text, entries).firstOrNull { PREFIX + it.rule.id == entry.key } ?: return false
        val rule = match.rule
        if (rule.packageName.isNotBlank() && rule.packageName != pkg) return false
        val query = match.queryText
        if (rule.id == "baidunetdisk" && match.pinPriority > 0) {
            val url = UrlExtractor.extractFirstUrl(text) ?: return false
            val direct = UrlExtractor.appendBaiduPanPwdIfNeeded(url, UrlExtractor.extractShareCode(text))
            return launch(context, Intent(Intent.ACTION_VIEW, Uri.parse(direct)).setPackage(pkg))
        }
        when (rule.schemeTemplate) {
            "action://process_text" -> return launch(context, processText(pkg, text)) || launch(context, sendText(pkg, text))
            "action://share" -> return launch(context, sendText(pkg, if (rule.id == "sf_express") query else text))
            "action://jd_search" -> {
                val clean = IntentRouter.cleanShoppingQuery(query)
                val bridge = ComponentName(pkg, "com.jingdong.app.mall.search.SearchBridgeActivity")
                if (launch(context, sendText(pkg, clean).setComponent(bridge))) return true
                val params = JSONObject().put("category", "jump").put("des", "productList")
                    .put("keyWord", clean).put("from", "search")
                val uri = Uri.parse("openapp.jdmobile://virtual").buildUpon()
                    .appendQueryParameter("params", params.toString()).build()
                return launch(context, Intent(Intent.ACTION_VIEW, uri).setPackage(pkg))
            }
        }
        val uri = Uri.parse(IntentRouter.buildTargetUri(
            rule, if (rule.id == "taobao") IntentRouter.cleanShoppingQuery(query) else query,
            match.extractedGroups
        ))
        val view = Intent(Intent.ACTION_VIEW, uri).setPackage(pkg)
        val preferred = when (rule.id) {
            "netease" -> "com.netease.cloudmusic.activity.RedirectActivity"
            "taobao" -> "com.taobao.browser.BrowserActivity"
            else -> null
        }
        if (preferred != null && launch(context, Intent(view).setClassName(pkg, preferred))) return true
        return launch(context, view)
    }
}
