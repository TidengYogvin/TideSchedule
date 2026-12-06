package com.tideng.schedule.desktop.data

import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

/** 小 JSON 文件读写；先写临时文件再替换，避免退出时留下半截缓存。 */
object JsonFiles {

    fun readObject(path: Path): JSONObject? {
        if (!Files.exists(path)) return null
        return runCatching {
            JSONObject(Files.readString(path, StandardCharsets.UTF_8))
        }.getOrNull()
    }

    fun writeObject(path: Path, obj: JSONObject) {
        writeText(path, obj.toString(2))
    }

    fun writeText(path: Path, text: String) {
        val parent = path.parent ?: return
        Files.createDirectories(parent)
        val tmp = Files.createTempFile(parent, "${path.fileName}.", ".tmp")
        try {
            Files.writeString(tmp, text, StandardCharsets.UTF_8)
            try {
                Files.move(
                    tmp,
                    path,
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE
                )
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING)
            }
        } finally {
            Files.deleteIfExists(tmp)
        }
    }

    fun delete(path: Path) {
        runCatching { Files.deleteIfExists(path) }
    }
}
