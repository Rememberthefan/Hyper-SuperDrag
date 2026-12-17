// SPDX-License-Identifier: GPL-3.0-only
package com.github.leaf.hyperportal.share

import com.github.leaf.hyperportal.system.PendingStagingRegistry
import com.github.leaf.hyperportal.util.DragMediaName
import java.io.File
import java.io.InputStream
import java.util.UUID

/** The input URI may have no suffix or a stale suffix. Publish only a complete, typed snapshot. */
internal object ShareFiles {
    const val MAX_BYTES = 128L * 1024 * 1024
    private const val TTL_MS = 12L * 60 * 60 * 1000
    data class Export(val file: File, val mime: String)

    fun snapshot(dir: File, input: InputStream, expected: Long = -1): Export {
        require(expected <= MAX_BYTES)
        check(dir.isDirectory || dir.mkdirs())
        val now = System.currentTimeMillis()
        dir.listFiles()?.filter { it.isFile && now - it.lastModified() > TTL_MS }?.forEach { it.delete() }
        val part = File.createTempFile("copy_", ".part", dir)
        try {
            var bytes = 0L
            val buffer = ByteArray(64 * 1024)
            part.outputStream().buffered().use { output ->
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    check(count > 0 && bytes + count <= MAX_BYTES)
                    output.write(buffer, 0, count)
                    bytes += count
                }
            }
            check(bytes > 0 && (expected < 0 || bytes == expected))
            val header = ByteArray(64)
            val size = part.inputStream().use { it.read(header) }
            val mime = requireNotNull(PendingStagingRegistry.detectImageMimeFromHeader(header, size))
            val finalFile = destination(dir, mime)
            check(part.renameTo(finalFile))
            return Export(finalFile, mime)
        } finally {
            part.delete()
        }
    }

    fun destination(dir: File, mime: String): File {
        val stem = "IMG_" + UUID.randomUUID().toString().replace("-", "")
        val name = DragMediaName.forType(stem, mime)
        require(name != stem)
        return File(dir, name)
    }
}
