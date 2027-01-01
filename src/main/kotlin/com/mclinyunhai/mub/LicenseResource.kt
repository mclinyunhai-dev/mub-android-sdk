package com.mclinyunhai.mub

import org.json.JSONObject

/** 授权码与授权状态接口（/license 下的接口）。 */
class LicenseResource internal constructor(private val client: MubClient) {

    /** 核销授权码（POST /license/redeem），返回 { grant }。 */
    suspend fun redeem(code: String): JSONObject? =
        client.send("POST", "/license/redeem", body = JSONObject().put("code", code.trim()))

    /** 当前用户全部授权状态（GET /license/status），返回 { items }。 */
    suspend fun listStatus(): JSONObject? = client.send("GET", "/license/status")

    /** 指定授权类型的状态（GET /license/status/{typeCode}），返回 { grant }。 */
    suspend fun getStatus(typeCode: String): JSONObject? =
        client.send("GET", "/license/status/${encodeSegment(typeCode)}")
}
