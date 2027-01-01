package com.mclinyunhai.mub

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.io.InterruptedIOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

internal data class MultipartPayload(
    val bytes: ByteArray,
    val filename: String,
    val contentType: String,
)

/**
 * MUB 通用调用客户端。
 *
 * 两种凭证模式，二选一：
 * - 正式模式：appId + appKey；
 * - 沙箱模式：sandboxKey（sbx_ 开头），自动以 /sandbox 为前缀，只发 X-Sandbox-Key。
 *
 * 所有方法均为挂起函数，内部在 Dispatchers.IO 上执行；返回响应套壳里的 data（JSONObject，可能为 null），
 * 业务失败抛出 MubException。
 */
class MubClient(options: MubOptions) {

    companion object {
        const val VERSION: String = "1.0.0"
        const val DEFAULT_BASE_URL: String = "https://api.mclinyunhai.com/mub/v1"

        private val RESERVED_HEADERS = setOf(
            "accept", "content-type", "authorization", "x-app-id", "x-app-key", "x-sandbox-key",
        )
    }

    val baseUrl: String
    private val appId: String
    private val appKey: String
    private val sandboxKey: String
    val isSandbox: Boolean
    val timeoutMs: Long
    private val extraHeaders: Map<String, String>
    private val tokenStore: TokenStore?
    private val http: OkHttpClient
    private val tokenLock = Any()

    @Volatile
    private var currentToken: String? = null

    init {
        val base = options.baseUrl.trim().ifEmpty { DEFAULT_BASE_URL }.trimEnd('/')
        val parsed = base.toHttpUrlOrNull()
        if (parsed == null || (parsed.scheme != "http" && parsed.scheme != "https")) {
            throw MubException(MubErrorKind.CONFIG, 0, "baseUrl 需为 http 或 https 绝对地址")
        }
        val sbx = options.sandboxKey?.trim().orEmpty()
        val id = options.appId?.trim().orEmpty()
        val key = options.appKey?.trim().orEmpty()
        if (sbx.isNotEmpty() && (id.isNotEmpty() || key.isNotEmpty())) {
            throw MubException(MubErrorKind.CONFIG, 0, "沙箱密钥与 AppID / AppKey 不能同时配置，请二选一")
        }
        if (sbx.isEmpty() && (id.isEmpty() || key.isEmpty())) {
            throw MubException(MubErrorKind.CONFIG, 0, "缺少凭证：请提供 appId 与 appKey，或提供 sandboxKey")
        }

        baseUrl = base
        appId = id
        appKey = key
        sandboxKey = sbx
        isSandbox = sbx.isNotEmpty()
        timeoutMs = if (options.timeoutMs > 0) options.timeoutMs else 15_000L
        extraHeaders = options.headers
        tokenStore = options.tokenStore
        http = OkHttpClient.Builder()
            .connectTimeout(timeoutMs, TimeUnit.MILLISECONDS)
            .readTimeout(timeoutMs, TimeUnit.MILLISECONDS)
            .writeTimeout(timeoutMs, TimeUnit.MILLISECONDS)
            .callTimeout(timeoutMs, TimeUnit.MILLISECONDS)
            .build()

        val initial = options.token?.takeIf { it.isNotEmpty() }
            ?: tokenStore?.get()?.takeIf { it.isNotEmpty() }
        currentToken = initial
    }

    /** 使用 AppID 与 AppKey 构造正式客户端。 */
    constructor(appId: String, appKey: String) : this(MubOptions(appId = appId, appKey = appKey))

    /** 终端用户认证资源。 */
    val auth: AuthResource = AuthResource(this)

    /** 文件上传资源。 */
    val upload: UploadResource = UploadResource(this)

    /** 授权码与授权状态资源。 */
    val license: LicenseResource = LicenseResource(this)

    /** 沙箱专用动作。 */
    val sandbox: SandboxResource = SandboxResource(this)

    /** 当前持有的终端用户 token。 */
    val token: String?
        get() = synchronized(tokenLock) { currentToken }

    /** 手动更新当前 token；传 null 清除。 */
    fun setToken(token: String?) {
        val value = token?.takeIf { it.isNotEmpty() }
        synchronized(tokenLock) { currentToken = value }
        tokenStore?.save(value)
    }

    internal fun clearToken() = setToken(null)

    /** 取某张表的通用记录客户端。table 为 users 或自定义表 table_key。 */
    fun data(table: String): DataResource {
        val name = table.trim()
        if (name.isEmpty()) {
            throw MubException(MubErrorKind.CONFIG, 0, "data(table) 需要有效的表标识")
        }
        return DataResource(this, name)
    }

    /**
     * 通用请求入口：任何未单独封装的接口都可以直接调用，返回响应中的 data。
     *
     * @param method GET / POST / PATCH / DELETE
     * @param path 相对接口地址，如 "/auth/me"（沙箱模式自动加 /sandbox 前缀）
     * @param query 查询参数；JSONObject / JSONArray / Map 会自动序列化为 JSON 字符串
     * @param body JSON 请求体
     */
    suspend fun request(
        method: String,
        path: String,
        query: Map<String, Any?>? = null,
        body: JSONObject? = null,
    ): JSONObject? = send(method, path, query, body)

    internal suspend fun send(
        method: String,
        path: String,
        query: Map<String, Any?>? = null,
        body: JSONObject? = null,
        multipart: MultipartPayload? = null,
        root: Boolean = false,
        timeoutOverrideMs: Long? = null,
    ): JSONObject? = withContext(Dispatchers.IO) {
        val upper = method.trim().uppercase()
        val url = buildUrl(path, query, root)
        val usedToken = token

        val builder = Request.Builder().url(url).header("Accept", "application/json")
        for ((name, value) in extraHeaders) {
            if (name.lowercase() !in RESERVED_HEADERS) {
                builder.header(name, value)
            }
        }
        if (isSandbox) {
            builder.header("X-Sandbox-Key", sandboxKey)
        } else {
            builder.header("X-App-Id", appId)
            builder.header("X-App-Key", appKey)
        }
        if (usedToken != null) {
            builder.header("Authorization", "Bearer $usedToken")
        }

        val requestBody: RequestBody? = when {
            multipart != null -> MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart(
                    "file",
                    multipart.filename,
                    multipart.bytes.toRequestBody(multipart.contentType.toMediaType()),
                )
                .build()

            body != null -> body.toString().toByteArray(Charsets.UTF_8).toRequestBody(JSON_MEDIA_TYPE)
            upper == "POST" || upper == "PUT" || upper == "PATCH" -> ByteArray(0).toRequestBody(null)
            else -> null
        }
        builder.method(upper, requestBody)

        val effectiveTimeout = timeoutOverrideMs ?: timeoutMs
        val call = httpFor(effectiveTimeout).newCall(builder.build())

        val status: Int
        val text: String
        try {
            call.execute().use { response ->
                status = response.code
                text = response.body?.string() ?: ""
            }
        } catch (e: InterruptedIOException) {
            throw MubException(
                MubErrorKind.NETWORK,
                0,
                "请求超时（${effectiveTimeout} ms）",
                retryable = true,
                cause = e,
            )
        } catch (e: IOException) {
            throw MubException(
                MubErrorKind.NETWORK,
                0,
                "网络请求失败：${e.message ?: e.javaClass.simpleName}",
                retryable = true,
                cause = e,
            )
        }

        handleResponse(status, text, usedToken)
    }

    private fun httpFor(targetTimeoutMs: Long): OkHttpClient {
        if (targetTimeoutMs == timeoutMs) {
            return http
        }
        return http.newBuilder()
            .connectTimeout(targetTimeoutMs, TimeUnit.MILLISECONDS)
            .readTimeout(targetTimeoutMs, TimeUnit.MILLISECONDS)
            .writeTimeout(targetTimeoutMs, TimeUnit.MILLISECONDS)
            .callTimeout(targetTimeoutMs, TimeUnit.MILLISECONDS)
            .build()
    }

    private fun handleResponse(status: Int, text: String, usedToken: String?): JSONObject? {
        val json: JSONObject? = if (text.isBlank()) {
            null
        } else {
            try {
                JSONObject(text)
            } catch (_: Exception) {
                null
            }
        }

        if (json != null && json.has("success") && json.opt("success") is Boolean) {
            val success = json.optBoolean("success")
            val code = if (json.has("code")) json.optInt("code", 0) else 0
            if (success && code == 0) {
                return if (json.isNull("data")) null else json.optJSONObject("data")
            }

            val message = json.optString("message", "请求失败")
            val requestId = if (json.isNull("request_id")) {
                null
            } else {
                json.optString("request_id", "").takeIf { it.isNotEmpty() }
            }
            val payload = if (json.isNull("data")) null else json.optJSONObject("data")
            val errors = parseErrors(payload)
            val retryable = MubException.isRetryableCode(code)

            if ((code == 40104 || code == 40105) && usedToken != null && token == usedToken) {
                clearToken()
            }

            throw MubException(
                kind = MubErrorKind.API,
                code = code,
                message = message,
                httpStatus = status,
                requestId = requestId,
                payload = payload,
                errors = errors,
                retryable = retryable,
            )
        }

        if (status in 200..299 && text.isBlank()) {
            return null
        }

        throw MubException(
            MubErrorKind.HTTP,
            0,
            "HTTP $status：响应不是 MUB 标准 JSON 结构",
            httpStatus = status,
            retryable = status == 429 || status >= 500,
        )
    }

    private fun parseErrors(payload: JSONObject?): List<MubFieldError> {
        val array = payload?.optJSONArray("errors") ?: return emptyList()
        val list = ArrayList<MubFieldError>()
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            list.add(
                MubFieldError(
                    field = item.optString("field", ""),
                    message = item.optString("message", ""),
                ),
            )
        }
        return list
    }

    private fun buildUrl(path: String, query: Map<String, Any?>?, root: Boolean): String {
        val clean = path.trim()
        val builder = StringBuilder(baseUrl)
        if (isSandbox && !root) {
            builder.append("/sandbox")
        }
        if (clean.isNotEmpty() && clean != "/") {
            if (!clean.startsWith('/')) {
                builder.append('/')
            }
            builder.append(clean)
        }
        val qs = encodeQuery(query)
        if (qs.isNotEmpty()) {
            builder.append('?').append(qs)
        }
        return builder.toString()
    }

    private fun encodeQuery(query: Map<String, Any?>?): String {
        if (query.isNullOrEmpty()) return ""
        val parts = ArrayList<String>()
        for ((key, value) in query) {
            if (value == null) continue
            val raw = when (value) {
                is String -> value
                is Boolean -> if (value) "true" else "false"
                is JSONObject -> value.toString()
                is JSONArray -> value.toString()
                is Map<*, *> -> JSONObject(value).toString()
                else -> value.toString()
            }
            parts.add(encodeQueryComponent(key) + "=" + encodeQueryComponent(raw))
        }
        return parts.joinToString("&")
    }
}

internal fun encodeQueryComponent(value: String): String = URLEncoder.encode(value, "UTF-8")

internal fun encodeSegment(value: String): String = URLEncoder.encode(value, "UTF-8").replace("+", "%20")
