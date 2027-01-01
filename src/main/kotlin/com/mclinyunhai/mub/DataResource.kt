package com.mclinyunhai.mub

import org.json.JSONObject

/** 数据表记录接口（/data/{table}/records 系列），所有读写仅作用于当前登录用户自己的记录。 */
class DataResource internal constructor(
    private val client: MubClient,
    /** 表标识（users 或自定义表 table_key）。 */
    val table: String,
) {

    private fun basePath(): String = "/data/${encodeSegment(table)}"

    private fun recordPath(id: Any): String = "${basePath()}/records/${encodeSegment(id.toString())}"

    /** 查询记录列表（GET /data/{table}/records）。 */
    suspend fun list(query: ListQuery? = null): JSONObject? {
        val params = LinkedHashMap<String, Any?>()
        if (query != null) {
            query.page?.let { params["page"] = it }
            query.per?.let { params["per"] = it }
            query.sort?.takeIf { it.isNotEmpty() }?.let { params["sort"] = it }
            val where = query.where
            if (where != null) {
                params["where"] = when (where) {
                    is String -> where
                    is JSONObject -> where.toString()
                    is Map<*, *> -> JSONObject(where).toString()
                    else -> where.toString()
                }
            }
        }
        return client.send("GET", "${basePath()}/records", query = params)
    }

    /** 新建记录（POST /data/{table}/records）；users 系统表不支持。 */
    suspend fun create(fields: JSONObject): JSONObject? =
        client.send("POST", "${basePath()}/records", body = fields)

    /** 读取单条记录（GET /data/{table}/records/{id}）。 */
    suspend fun get(id: Any): JSONObject? = client.send("GET", recordPath(id))

    /** 部分更新记录（PATCH /data/{table}/records/{id}）。 */
    suspend fun update(id: Any, fields: JSONObject): JSONObject? =
        client.send("PATCH", recordPath(id), body = fields)

    /** 删除记录（DELETE /data/{table}/records/{id}）；users 系统表不支持。 */
    suspend fun delete(id: Any): JSONObject? = client.send("DELETE", recordPath(id))

    /** 校验加密字段（POST /data/{table}/records/{id}/fields/{field}/verify），返回 { match }。 */
    suspend fun verifyField(id: Any, field: String, value: String): JSONObject? {
        val path = "${recordPath(id)}/fields/${encodeSegment(field)}/verify"
        return client.send("POST", path, body = JSONObject().put("value", value))
    }
}
