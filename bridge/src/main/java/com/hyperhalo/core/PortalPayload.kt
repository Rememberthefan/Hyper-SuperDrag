// SPDX-License-Identifier: GPL-3.0-only
// Adapted from SednaMi/HyperHalo v0.4.1. Target visibility and order live in Portal settings.
package com.hyperhalo.core

enum class PayloadType {
    TEXT,
    IMAGE,
    SCREENSHOT,
    GIF,
    LIVE_PHOTO,
    LINK
}

enum class PortalSide {
    LEFT,
    RIGHT
}

data class PortalPayload(
    val type: PayloadType,
    val text: String = "",
    val imagePath: String? = null,
    val sourcePackage: String = "",
    val preferredSide: PortalSide = PortalSide.RIGHT,
    val touchX: Float = -1f,
    val touchY: Float = -1f,
    val contentLeft: Int = -1,
    val contentTop: Int = -1,
    val contentRight: Int = -1,
    val contentBottom: Int = -1,
    val requireCharge: Boolean = false,
    val anchorCharOffset: Int = -1,
    val anchorParagraphRatio: Float = -1f,
    val timestamp: Long = System.currentTimeMillis()
)

enum class TargetKind {
    APP,
    REGEX,
    PROCESS_TEXT
}

enum class IntentCategory(val displayName: String) {
    NAVIGATION("出行导航"),
    TRAVEL("酒店旅游"),
    MEDIA("影音阅读"),
    SHOPPING("购物比价"),
    FOOD("外卖美食"),
    SEARCH("泛搜索"),
    SOCIAL("社交办公"),
    AI("万能 AI")
}

data class RouteRule(
    val id: String,
    val name: String,
    val packageName: String,
    val category: IntentCategory,
    val schemeTemplate: String,
    val supportsText: Boolean = true,
    val supportsImage: Boolean = false,
    val enabled: Boolean = true,
    val kind: TargetKind = TargetKind.APP,
    val matchRegex: String? = null,
    val extractGroup: Int = 0,
    val openInFreeform: Boolean? = null,
    val hideWhenUnmatched: Boolean = false,
    val activityName: String? = null
)

data class RouteMatch(
    val rule: RouteRule,
    val queryText: String,
    val confidence: Float,
    val reason: String,
    val extractedGroups: List<String> = emptyList(),
    val manualSelection: Boolean = false,
    val pinPriority: Int = 0
)

data class UrlCleanRule(
    val id: String,
    val name: String,
    val pattern: String,
    val replacement: String = "",
    val enabled: Boolean = true
)
