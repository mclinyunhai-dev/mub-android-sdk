package com.mclinyunhai.mub

import org.json.JSONObject

/** 终端用户认证接口（/auth 下的接口）。 */
class AuthResource internal constructor(private val client: MubClient) {

    /** 注册终端用户（POST /auth/register）；成功后自动保存 token。 */
    suspend fun register(params: RegisterParams): JSONObject? {
        val body = JSONObject()
            .put("email", params.email)
            .put("username", params.username)
            .put("password", params.password)
        if (params.code != null) {
            body.put("code", params.code)
        }
        val data = client.send("POST", "/auth/register", body = body)
        saveTokenFrom(data)
        return data
    }

    /** 邮箱或用户名 + 密码登录（POST /auth/login）；成功后自动保存 token。 */
    suspend fun login(params: LoginParams): JSONObject? {
        val body = JSONObject()
            .put("account", params.account)
            .put("password", params.password)
        val data = client.send("POST", "/auth/login", body = body)
        saveTokenFrom(data)
        return data
    }

    /** 当前会话登出（POST /auth/logout），成功后清除本地 token。 */
    suspend fun logout(): JSONObject? {
        val data = client.send("POST", "/auth/logout")
        client.clearToken()
        return data
    }

    /** 登出全部设备（POST /auth/logout-all），成功后清除本地 token。 */
    suspend fun logoutAll(): JSONObject? {
        val data = client.send("POST", "/auth/logout-all")
        client.clearToken()
        return data
    }

    /** 当前登录用户（GET /auth/me）。 */
    suspend fun me(): JSONObject? = client.send("GET", "/auth/me")

    /** 更新用户表自定义字段（PATCH /auth/me），仅接受已定义的字段。 */
    suspend fun updateMe(fields: JSONObject): JSONObject? =
        client.send("PATCH", "/auth/me", body = fields)

    /** 修改密码（POST /auth/password/change）。 */
    suspend fun changePassword(params: ChangePasswordParams): JSONObject? {
        val body = JSONObject()
            .put("old_password", params.oldPassword)
            .put("new_password", params.newPassword)
        return client.send("POST", "/auth/password/change", body = body)
    }

    /** 发送邮箱验证码（POST /auth/email-code/send）。 */
    suspend fun sendEmailCode(params: SendEmailCodeParams): JSONObject? {
        val body = JSONObject()
            .put("email", params.email)
            .put("scene", params.scene)
        return client.send("POST", "/auth/email-code/send", body = body)
    }

    /** 邮箱验证码重置密码（POST /auth/password/reset）；成功后清除本地 token。 */
    suspend fun resetPassword(params: ResetPasswordParams): JSONObject? {
        val body = JSONObject()
            .put("email", params.email)
            .put("code", params.code)
            .put("new_password", params.newPassword)
        val data = client.send("POST", "/auth/password/reset", body = body)
        client.clearToken()
        return data
    }

    private fun saveTokenFrom(data: JSONObject?) {
        if (data == null) return
        val token = data.optString("token", "")
        if (token.isNotEmpty()) {
            client.setToken(token)
        }
    }
}
