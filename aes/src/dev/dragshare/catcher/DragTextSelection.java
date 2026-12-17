// SPDX-License-Identifier: GPL-3.0-only
package dev.dragshare.catcher;

/** Pure text operations shared by the pre-hold anchor and the live TextView. */
public final class DragTextSelection {
    private DragTextSelection() {}

    public static String select(CharSequence text, int start, int end) {
        if (text == null) return "";
        int lo = Math.min(start, end);
        int hi = Math.max(start, end);
        if (lo >= 0 && lo < hi && hi <= text.length()) {
            String selected = text.subSequence(lo, hi).toString().trim();
            if (!selected.isEmpty()) return selected;
        }
        return text.toString();
    }

    public static boolean hasEmoji(String value) {
        for (int i = 0; i < value.length();) {
            int cp = value.codePointAt(i);
            if ((cp >= 0x1F000 && cp <= 0x1FAFF) || (cp >= 0x2600 && cp <= 0x27BF)) return true;
            i += Character.charCount(cp);
        }
        return false;
    }
}
