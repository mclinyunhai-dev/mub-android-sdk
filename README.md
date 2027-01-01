<div align="center">

# MUB Android SDK

**MCLINYUNHAI USER BACKEND · 凌云海用户数据与授权认证托管服务**

Kotlin / Android 客户端 SDK，覆盖 MUB 对外接口 `mub/v1` 全部能力。

[![platform](https://img.shields.io/static/v1?label=platform&message=Android%20API%2021%2B&color=3DDC84&style=for-the-badge)](#)
[![maven](https://img.shields.io/static/v1?label=Maven&message=com.mclinyunhai:mub-android-sdk&color=C71A36&style=for-the-badge)](#安装)
[![version](https://img.shields.io/static/v1?label=version&message=1.0.0&color=165DFF&style=for-the-badge)](https://github.com/mclinyunhai-dev/mub-android-sdk/releases/tag/v1.0.0)
[![license](https://img.shields.io/static/v1?label=license&message=Apache-2.0&color=3DA639&style=for-the-badge)](LICENSE)
[![api](https://img.shields.io/static/v1?label=API&message=mub%2Fv1&color=165DFF&style=for-the-badge)](https://docs.mclinyunhai.com/zh-cn/mub/overview)

[快速开始](#快速开始) · [接口速查](#接口速查) · [文档](https://docs.mclinyunhai.com/zh-cn/mub/sdk/quick-start) · [更新日志](CHANGELOG.md) · [Apache-2.0](LICENSE)

</div>

---

<table>
  <tr>
    <td align="center" width="25%">
      <sub>Maven 坐标</sub><br/>
      <strong>com.mclinyunhai:mub-android-sdk:1.0.0</strong>
    </td>
    <td align="center" width="25%">
      <sub>运行环境</sub><br/>
      <strong>Android 5.0（API 21）及以上</strong>
    </td>
    <td align="center" width="25%">
      <sub>SDK 版本</sub><br/>
      <strong>MubClient.VERSION = 1.0.0</strong>
    </td>
    <td align="center" width="25%">
      <sub>核心依赖</sub><br/>
      <strong>OkHttp 4.12 / 协程 / org.json</strong>
    </td>
  </tr>
</table>

> **面向没有自建后端的 Android 应用**：把终端用户账号、会话、业务数据与授权状态交给 MUB 托管，通过一套统一的 HTTP 接口或 SDK 调用，无需自己搭数据库与认证服务。

<table>
  <tr>
    <td align="center" width="25%">
      <strong>用户认证</strong><br/>
      <sub>注册 · 登录 · 会话 · 改密 · 验证码</sub>
    </td>
    <td align="center" width="25%">
      <strong>数据记录</strong><br/>
      <sub>增删改查 · 过滤 · 排序 · 分页 · 字段校验</sub>
    </td>
    <td align="center" width="25%">
      <strong>授权卡密</strong><br/>
      <sub>核销授权码 · 查询授权状态</sub>
    </td>
    <td align="center" width="25%">
      <strong>上传与沙箱</strong><br/>
      <sub>头像上传 · 沙箱联调与重置</sub>
    </td>
  </tr>
</table>

## 为什么用它

<table>
  <tr>
    <td width="33%" valign="top">
      <strong>双凭证模式</strong><br/>
      <sub>正式模式用 appId + appKey；沙箱模式只填 sandboxKey，地址、请求头、数据隔离由 SDK 自动处理。</sub>
    </td>
    <td width="33%" valign="top">
      <strong>全接口覆盖</strong><br/>
      <sub>免费版到旗舰版的全部对外接口都有对应方法，套餐与配额由服务端校验，SDK 不做本地拦截。</sub>
    </td>
    <td width="33%" valign="top">
      <strong>协程挂起 API</strong><br/>
      <sub>所有方法均为 suspend 函数，内部在 Dispatchers.IO 执行，可直接在 viewModelScope 调用。</sub>
    </td>
  </tr>
  <tr>
    <td valign="top">
      <strong>token 自动管理</strong><br/>
      <sub>注册、登录自动保存；登出、重置密码、token 失效自动清除，支持 TokenStore 持久化。</sub>
    </td>
    <td valign="top">
      <strong>统一异常模型</strong><br/>
      <sub>MubException 携带错误类别、业务码、HTTP 状态、请求编号、字段错误与可重试判断。</sub>
    </td>
    <td valign="top">
      <strong>纯 Kotlin 实现</strong><br/>
      <sub>仅依赖 OkHttp 与协程，org.json 使用 Android 运行时内置版本，不引入额外 JSON 库。</sub>
    </td>
  </tr>
</table>

## 安装

仓库已配置 `maven-publish`，发布到本地 Maven 或私有仓库后引入：

```bash
./gradlew publishToMavenLocal
```

```kotlin
dependencies {
    implementation("com.mclinyunhai:mub-android-sdk:1.0.0")
}
```

JVM 工程（非 Android）还需补充 `implementation("org.json:json:20240303")`。GitHub Release 分发包内为 `mub-android-sdk-1.0.0.jar` 与 `-sources.jar`，也可作为本地 jar 引入（需同时添加 OkHttp 4.12 与协程依赖）。构建需要 Gradle 8.7 及以上与 JDK 17 及以上，源码按 `jvmTarget 1.8` 编译。

## 快速开始

```kotlin
import com.mclinyunhai.mub.ListQuery
import com.mclinyunhai.mub.MubClient
import com.mclinyunhai.mub.MubOptions
import com.mclinyunhai.mub.RegisterParams
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

suspend fun demo() = withContext(Dispatchers.IO) {
    val mub = MubClient(
        MubOptions(
            appId = "app_xxxxxxxxxxxxxxxxxx",
            appKey = "ak_xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx",
        ),
    )

    // 注册并自动保存 token
    val reg = mub.auth.register(RegisterParams("user@example.com", "demo_user", "Passw0rd!"))
    val token = reg?.optString("token")

    // 登录后接口自动携带 Authorization: Bearer <token>
    val me = mub.auth.me()

    // 写入与查询自定义表记录
    val notes = mub.data("notes")
    val created = notes.create(JSONObject().put("title", "第一条记录").put("content", "hello"))
    val page = notes.list(ListQuery(page = 1, per = 20, sort = "id:desc"))

    // 核销授权码并查询授权状态
    val redeemed = mub.license.redeem("XXXX-XXXX-XXXX")
    val status = mub.license.getStatus("pro")
}
```

## 双模式

| 模式 | 构造方式 | 请求头 | 地址 |
|:---|:---|:---|:---|
| 正式 | `MubOptions(appId, appKey)` 或 `MubClient(appId, appKey)` | `X-App-Id`、`X-App-Key` + `Bearer <token>` | `{baseUrl}/...` |
| 沙箱 | `MubOptions(sandboxKey = "...")` | 只发 `X-Sandbox-Key` + 沙箱 token | `{baseUrl}/sandbox/...` |

```kotlin
val sandbox = MubClient(MubOptions(sandboxKey = "sbx_xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx"))
sandbox.sandbox.reset()
sandbox.auth.login(LoginParams("demo@mclinyunhai.com", "Demo123456"))
```

> [!NOTE]
> 沙箱预置账号 `demo@mclinyunhai.com / Demo123456`，验证码固定 `123456`；预置表 `notes`，预置授权类型 `demo30`，授权码 `SANDBOX-DEMO-30`、`SANDBOX-DEMO-PERM`。沙箱请求不占配额、不计调用量、不写正式数据。

## 接口速查

<details>
<summary><strong>终端用户认证</strong> · <code>mub.auth</code></summary>

| 方法 | HTTP 与路径 | 说明 |
|:---|:---|:---|
| `register(RegisterParams)` | `POST /auth/register` | `RegisterParams(email, username, password, code = null)`；成功后保存 token |
| `login(LoginParams)` | `POST /auth/login` | `LoginParams(account, password)`；成功后保存 token |
| `logout()` | `POST /auth/logout` | 当前会话登出，清除本地 token |
| `logoutAll()` | `POST /auth/logout-all` | 登出全部设备，清除本地 token |
| `me()` | `GET /auth/me` | 当前用户对象（内置字段 + 用户表自定义字段） |
| `updateMe(JSONObject)` | `PATCH /auth/me` | 更新用户表自定义字段，仅接受已定义的字段 |
| `changePassword(ChangePasswordParams)` | `POST /auth/password/change` | `ChangePasswordParams(oldPassword, newPassword)` |
| `sendEmailCode(SendEmailCodeParams)` | `POST /auth/email-code/send` | `SendEmailCodeParams(email, scene)` |
| `resetPassword(ResetPasswordParams)` | `POST /auth/password/reset` | `ResetPasswordParams(email, code, newPassword)`；成功后清除本地 token |

</details>

<details>
<summary><strong>数据记录</strong> · <code>mub.data(table)</code></summary>

`table` 为表标识（`users` 或自定义表 `table_key`）。所有读写只作用于当前登录用户自己的记录。

| 方法 | HTTP 与路径 | 说明 |
|:---|:---|:---|
| `list(ListQuery?)` | `GET /data/{table}/records` | `ListQuery(page, per, where, sort)`；返回 `{items,page,per,pages,total,has_more}` |
| `create(JSONObject)` | `POST /data/{table}/records` | 新建记录；`users` 表不支持 |
| `get(id)` | `GET /data/{table}/records/{id}` | 读取单条记录；`users` 表的 `id` 为 `openid` |
| `update(id, JSONObject)` | `PATCH /data/{table}/records/{id}` | 部分更新记录 |
| `delete(id)` | `DELETE /data/{table}/records/{id}` | 删除记录；`users` 表不支持 |
| `verifyField(id, field, value)` | `POST /data/{table}/records/{id}/fields/{field}/verify` | 校验加密字段，返回 `{match}`；仅 `encrypted_string` 字段可用 |

`id` 可传 `Int`、`Long` 或 `String`；`where` 可传 JSON 字符串、`JSONObject` 或 `Map`，运算符为 `eq`、`ne`、`gt`、`lt`、`contains`。

</details>

<details>
<summary><strong>文件上传</strong> · <code>mub.upload</code></summary>

| 方法 | HTTP 与路径 | 说明 |
|:---|:---|:---|
| `avatar(bytes: ByteArray, filename = "avatar", contentType = null)` | `POST /upload/avatar` | 上传头像字节，返回 `{url, size}`；jpg / png / webp，最大 2 MB |
| `avatar(file: File, contentType = null)` | `POST /upload/avatar` | 读取本地文件上传，按扩展名推断类型 |

```kotlin
val result = mub.upload.avatar(pngBytes, "avatar.png", "image/png")
mub.auth.updateMe(JSONObject().put("avatar", result?.optString("url")))
```

</details>

<details>
<summary><strong>授权与卡密</strong> · <code>mub.license</code></summary>

| 方法 | HTTP 与路径 | 说明 |
|:---|:---|:---|
| `redeem(code)` | `POST /license/redeem` | 核销授权码，返回 `{grant}` |
| `listStatus()` | `GET /license/status` | 当前用户全部授权状态 `{items}` |
| `getStatus(typeCode)` | `GET /license/status/{typeCode}` | 指定授权类型状态 `{grant}` |

`grant` 字段：`type_code`、`type_name`、`valid`、`status`（1 有效，0 无效或过期）、`permanent`、`started_at`、`expires_at`。

</details>

<details>
<summary><strong>沙箱与通用调用</strong></summary>

| 方法 | 说明 |
|:---|:---|
| `mub.sandbox.reset()` | `POST /sandbox/reset`，仅沙箱模式可用 |
| `mub.request(method, path, query, body)` | 通用入口，`query` 中的对象/Map 自动序列化为 JSON 字符串 |

```kotlin
val data = mub.request("GET", "/auth/me")
val page = mub.request(
    "GET",
    "/data/notes/records",
    query = mapOf("page" to 1, "per" to 20, "sort" to "id:desc"),
)
```

</details>

## 配置与错误

<details>
<summary><strong>配置项 MubOptions</strong></summary>

| 字段 | 说明 |
|:---|:---|
| `baseUrl` | 默认 `https://api.mclinyunhai.com/mub/v1` |
| `appId` / `appKey` | 正式模式必填 |
| `sandboxKey` | 沙箱模式必填，与 `appId` / `appKey` 互斥 |
| `token` | 初始终端用户 token；也可用 `client.setToken(token)` |
| `tokenStore` | 实现 `get()` 与 `save(token)` 的持久化适配 |
| `timeoutMs` | 单次请求超时，默认 `15000`；上传至少 30 秒 |
| `headers` | 附加请求头（不会覆盖鉴权相关头） |

Android `SharedPreferences` 适配：

```kotlin
class PrefsTokenStore(context: Context) : TokenStore {
    private val prefs = context.applicationContext
        .getSharedPreferences("mub_session", Context.MODE_PRIVATE)

    override fun get(): String? = prefs.getString("token", null)

    override fun save(token: String?) {
        prefs.edit().apply {
            if (token == null) remove("token") else putString("token", token)
        }.apply()
    }
}

val mub = MubClient(MubOptions(appId = "app_xxx", appKey = "ak_xxx", tokenStore = PrefsTokenStore(context)))
```

</details>

所有失败抛出 `MubException`，属性包括 `kind`、`code`、`message`、`httpStatus`、`requestId`、`payload`、`errors`、`retryable`、`isValidationError`、`isAuthError`。

```kotlin
try {
    mub.auth.login(LoginParams(account, password))
} catch (e: MubException) {
    when {
        e.isValidationError -> e.errors.forEach { println("${it.field}: ${it.message}") }
        e.isAuthError -> clearLocalSession()
        e.code == 42901 -> delay(60_000)
        else -> Log.w("Mub", "${e.code} ${e.message} ${e.requestId}")
    }
}
```

常见错误码：`40002` 字段校验失败、`40100` 账号或密码错误、`40103` AppKey 错误、`40104` 未登录或 token 失效、`40105` token 已撤销、`40303` 未绑定有效套餐、`40311` 存储已满、`40401` 数据表不存在、`40402` 记录不存在、`40901` 唯一字段冲突、`40904` 账号已存在、`40905` 授权码不可核销、`42901` 请求过于频繁、`42902` 套餐日额度用完。完整列表见[错误码文档](https://docs.mclinyunhai.com/zh-cn/mub/api/errors)。

## 相关链接

<table>
  <tr>
    <td align="center" width="33%">
      <a href="https://docs.mclinyunhai.com/zh-cn/mub/sdk/quick-start"><strong>SDK 接入指南</strong></a><br/>
      <sub>安装、初始化与首次调用</sub>
    </td>
    <td align="center" width="33%">
      <a href="https://docs.mclinyunhai.com/zh-cn/mub/api/quick-start"><strong>API 文档</strong></a><br/>
      <sub>全部对外接口与字段说明</sub>
    </td>
    <td align="center" width="33%">
      <a href="https://github.com/mclinyunhai-dev/mub-android-sdk/releases"><strong>GitHub Releases</strong></a><br/>
      <sub>版本发布包与校验和</sub>
    </td>
  </tr>
</table>

## 许可证

本项目采用 [Apache License 2.0](LICENSE) 开源许可。MUB 服务本身与 MCLINYUNHAI、凌云海等名称与标志不在许可范围内。
