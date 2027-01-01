package com.mclinyunhai.mub

/**
 * 终端用户 token 持久化适配。
 *
 * Android 端建议用 SharedPreferences 实现，见 README 示例。
 */
interface TokenStore {
    /** 读取 token；没有时返回 null。 */
    fun get(): String?

    /** 保存 token；传 null 表示清除。 */
    fun save(token: String?)
}

/** 内存 token 存储，适合测试或单次会话。 */
class MemoryTokenStore(initial: String? = null) : TokenStore {
    private var token: String? = initial?.takeIf { it.isNotEmpty() }

    override fun get(): String? = token

    override fun save(token: String?) {
        this.token = token?.takeIf { it.isNotEmpty() }
    }
}
