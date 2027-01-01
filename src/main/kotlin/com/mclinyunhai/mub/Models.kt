package com.mclinyunhai.mub

/** MubClient 构造选项。 */
data class MubOptions(
    /** 接口基础地址，默认 https://api.mclinyunhai.com/mub/v1。 */
    val baseUrl: String = MubClient.DEFAULT_BASE_URL,
    /** 应用 AppID（app_ 开头），与 appKey 成对出现。 */
    val appId: String? = null,
    /** 应用 AppKey（ak_ 开头）。 */
    val appKey: String? = null,
    /** 沙箱密钥（sbx_ 开头）；配置后进入沙箱模式，不能与 appId / appKey 同时使用。 */
    val sandboxKey: String? = null,
    /** 终端用户初始 token。 */
    val token: String? = null,
    /** token 持久化适配；登录注册自动写入，登出与失效自动清除。 */
    val tokenStore: TokenStore? = null,
    /** 单次请求超时毫秒数，默认 15000。 */
    val timeoutMs: Long = 15_000L,
    /** 附加请求头（不会覆盖鉴权相关头）。 */
    val headers: Map<String, String> = emptyMap(),
)

/** 注册参数（POST /auth/register）。 */
data class RegisterParams(
    val email: String,
    val username: String,
    val password: String,
    /** 注册邮箱验证码；应用开启注册邮箱验证时必填。 */
    val code: String? = null,
)

/** 登录参数（POST /auth/login）。 */
data class LoginParams(
    /** 邮箱或用户名。 */
    val account: String,
    val password: String,
)

/** 修改密码参数（POST /auth/password/change）。 */
data class ChangePasswordParams(
    val oldPassword: String,
    val newPassword: String,
)

/** 发送邮箱验证码参数（POST /auth/email-code/send）。 */
data class SendEmailCodeParams(
    val email: String,
    /** register / login / reset_password。 */
    val scene: String,
)

/** 邮箱验证码重置密码参数（POST /auth/password/reset）。 */
data class ResetPasswordParams(
    val email: String,
    val code: String,
    val newPassword: String,
)

/** 记录列表查询参数（GET /data/{table}/records）。 */
data class ListQuery(
    val page: Int? = null,
    /** 每页条数，1 至 100，默认 20。 */
    val per: Int? = null,
    /** 过滤条件，对应接口的 where 参数：JSON 字符串、JSONObject 或 Map。 */
    val where: Any? = null,
    /** 排序，格式「字段:asc|desc」，如 id:desc、cf_score:desc。 */
    val sort: String? = null,
)
