// SPDX-License-Identifier: GPL-3.0-only
package com.github.leaf.hyperportal.util;

import java.util.Locale;

/** An asynchronous drag URI cannot change once the finger starts moving.
 * Compute the public filename from the committed bytes, including for dock exports. */
public final class DragMediaName {
    private DragMediaName() {}

    public static String forType(String name, String mime) {
        if (name == null || name.isEmpty() || mime == null) return name;
        String suffix;
        switch (mime) {
            case "image/bmp": suffix = ".bmp"; break;
            case "image/gif": suffix = ".gif"; break;
            case "image/webp": suffix = ".webp"; break;
            case "image/jpeg": suffix = ".jpg"; break;
            case "image/png": suffix = ".png"; break;
            case "image/heif": suffix = ".heif"; break;
            case "image/heic": suffix = ".heic"; break;
            case "image/avif": suffix = ".avif"; break;
            default: return name;
        }
        String lower = name.toLowerCase(Locale.US);
        if (lower.endsWith(suffix) || (suffix.equals(".jpg") && lower.endsWith(".jpeg"))) return name;
        int dot = name.lastIndexOf('.');
        return (dot > 0 ? name.substring(0, dot) : name) + suffix;
    }
}
