package com.mclinyunhai.mub

import org.json.JSONObject

/** 错误类别。 */
enum class MubErrorKind {
    /** 服务端返回业务错误（success=false 或 code != 0）。 */
    API,
    /** 请求未送达或超时。 */
    NETWORK,
    /** HTTP 状态异常且响应不是标准套壳 JSON。 */
    HTTP,
    /** 构造参数或调用参数不合法，未发出请求。 */
    CONFIG,
}

/** 字段校验失败项（40002）。 */
data class MubFieldError(val field: String, val message: String)

/** MUB SDK 统一异常。 */
class MubException(
    val kind: MubErrorKind,
    val code: Int,
    message: String,
    val httpStatus: Int = 0,
    val requestId: String? = null,
    /** 错误响应中的 data（字段校验失败时包含 errors）。 */
    val payload: JSONObject? = null,
    val errors: List<MubFieldError> = emptyList(),
    /** 是否建议重试：42901、50000 至 50301 与网络错误为 true。 */
    val retryable: Boolean = false,
    cause: Throwable? = null,
) : Exception(message, cause) {

    val isValidationError: Boolean get() = kind == MubErrorKind.API && code == 40002

    val isAuthError: Boolean
        get() = kind == MubErrorKind.API && (code == 40104 || code == 40105 || code == 40106)

    companion object {
        /** 按业务错误码判断是否可重试。 */
        fun isRetryableCode(code: Int): Boolean = code == 42901 || (code >= 50000 && code < 50400)
    }
}
