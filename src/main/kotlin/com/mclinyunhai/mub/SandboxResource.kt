package com.mclinyunhai.mub

import org.json.JSONObject

/** 沙箱专用动作。 */
class SandboxResource internal constructor(private val client: MubClient) {

    /** 重置当前沙箱为预置示例数据（POST /sandbox/reset）；仅沙箱模式可用。 */
    suspend fun reset(): JSONObject? {
        if (!client.isSandbox) {
            throw MubException(MubErrorKind.CONFIG, 0, "sandbox.reset 仅在沙箱密钥模式下可用")
        }
        return client.send("POST", "/sandbox/reset", root = true)
    }
}
