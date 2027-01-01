package com.mclinyunhai.mub

import org.json.JSONObject
import java.io.File
import java.io.IOException

/** 文件上传接口（/upload 下的接口）。 */
class UploadResource internal constructor(private val client: MubClient) {

    /** 上传头像字节数据（POST /upload/avatar），返回 { url, size }。 */
    suspend fun avatar(
        bytes: ByteArray,
        filename: String = "avatar",
        contentType: String? = null,
    ): JSONObject? {
        val name = filename.trim().ifEmpty { "avatar" }
        val type = contentType?.trim()?.takeIf { it.isNotEmpty() } ?: "application/octet-stream"
        val timeout = maxOf(client.timeoutMs, 30_000L)
        return client.send(
            "POST",
            "/upload/avatar",
            multipart = MultipartPayload(bytes, name, type),
            timeoutOverrideMs = timeout,
        )
    }

    /** 读取本地文件上传头像（POST /upload/avatar），按扩展名推断类型。 */
    suspend fun avatar(file: File, contentType: String? = null): JSONObject? {
        val bytes = try {
            file.readBytes()
        } catch (e: IOException) {
            throw MubException(
                MubErrorKind.CONFIG,
                0,
                "读取文件失败：${e.message ?: e.javaClass.simpleName}",
                cause = e,
            )
        }
        val name = file.name.ifBlank { "avatar" }
        val type = contentType?.trim()?.takeIf { it.isNotEmpty() } ?: guessContentType(name)
        return avatar(bytes, name, type)
    }

    private fun guessContentType(filename: String): String {
        return when (filename.substringAfterLast('.', "").lowercase()) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            else -> "application/octet-stream"
        }
    }
}
