<div align="center">

# MUB Android SDK

**MCLINYUNHAI USER BACKEND · 凌云海用户数据与授权认证托管服务**

Kotlin / Android 客户端 SDK，覆盖 MUB 对外接口 `mub/v1` 全部能力。

[![platform](https://img.shields.io/static/v1?label=platform&message=Android%20API%2021%2B&color=3DDC84&style=for-the-badge)](#)
[![maven](https://img.shields.io/static/v1?label=Maven&message=com.mclinyunhai:mub-android-sdk&color=C71A36&style=for-the-badge)](#安装)
[![version](https://img.shields.io/static/v1?label=version&message=1.0.0&color=165DFF&style=for-the-badge)](CHANGELOG.md)
[![license](https://img.shields.io/static/v1?label=license&message=Apache-2.0&color=3DA639&style=for-the-badge)](LICENSE)
[![api](https://img.shields.io/static/v1?label=API&message=mub%2Fv1&color=165DFF&style=for-the-badge)](https://docs.mclinyunhai.com/zh-cn/mub/overview)

[快速开始](#快速开始) · [接口方法](#接口方法) · [错误处理](#错误处理) · [更新日志](CHANGELOG.md) · [Apache-2.0](LICENSE)

</div>

---

<table>
  <tr>
    <td align="center" width="25%">
      <strong>Maven 坐标</strong><br/>
      <code>com.mclinyunhai:mub-android-sdk:1.0.0</code>
    </td>
    <td align="center" width="25%">
      <strong>运行环境</strong><br/>
      Android 5.0（API 21）及以上，或任意 JVM
    </td>
    <td align="center" width="25%">
      <strong>SDK 版本</strong><br/>
      <code>MubClient.VERSION</code> = <code>1.0.0</code>
    </td>
    <td align="center" width="25%">
      <strong>核心依赖</strong><br/>
      OkHttp 4.12 / 协程 / org.json
    </td>
  </tr>
</table>

<table>
  <tr>
    <td align="center" width="25%">
      <strong>终端用户认证</strong><br/>
      注册 / 登录 / 会话 / 改密 / 验证码
    </td>
    <td align="center" width="25%">
      <strong>数据表记录</strong><br/>
      增删改查 / 过滤 / 排序 / 分页 / 校验
    </td>
    <td align="center" width="25%">
      <strong>授权与卡密</strong><br/>
      核销授权码 / 查询授权状态
    </td>
    <td align="center" width="25%">
      <strong>上传与沙箱</strong><br/>
      头像上传 / 沙箱联调与重置
    </td>
  </tr>
</table>

## 特性

- **双凭证模式**：正式模式使用 `appId` + `appKey`，沙箱模式只填 `sandboxKey`，SDK 自动切换 `/sandbox` 前缀与请求头
- **全接口覆盖**：认证、数据记录、头像上传、授权码与授权状态、沙箱；免费版到旗舰版的全部可用接口均由 SDK 提供，套餐与配额由服务端校验
- **协程挂起 API**：所有方法均为 `suspend` 函数，内部在 `Dispatchers.IO` 执行，可直接在 `viewModelScope` / `lifecycleScope` 调用
- **token 自动管理**：注册、登录自动保存，登出、重置密码、token 失效自动清除，可通过 `TokenStore` 持久化
- **统一异常模型**：`MubException` 携带错误类别、业务码、HTTP 状态、请求编号、字段错误与可重试判断
- **纯 Kotlin 实现**：仅依赖 OkHttp 与协程，`org.json` 使用 Android 运行时内置版本，不引入额外 JSON 库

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

JVM 工程（非 Android）还需补充：

```kotlin
implementation("org.json:json:20240303")
```

GitHub Release 提供的分发包内为 `mub-android-sdk-1.0.0.jar` 与 `mub-android-sdk-1.0.0-sources.jar`，可直接作为本地 jar 引入（需同时添加 OkHttp 4.12 与协程依赖）。构建需要 Gradle 8.7 及以上与 JDK 17 及以上，源码按 `jvmTarget 1.8` 编译。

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
    val reg = mub.auth.register(
        RegisterParams("user@example.com", "demo_user", "Passw0rd!"),
    )
    val token = reg?.optString("token")

    // 登录后接口自动携带 Authorization: Bearer <token>
    val me = mub.auth.me()
    val email = me?.getJSONObject("user")?.optString("email")

    // 写入与查询自定义表记录
    val notes = mub.data("notes")
    val created = notes.create(
        JSONObject().put("title", "第一条记录").put("content", "hello"),
    )
    val page = notes.list(ListQuery(page = 1, per = 20, sort = "id:desc"))

    // 核销授权码并查询授权状态
    val redeemed = mub.license.redeem("XXXX-XXXX-XXXX")
    val status = mub.license.getStatus("pro")
}
```

## 凭证模式

两种模式二选一，构造时校验，不能混用：

| 模式 | 构造方式 | 请求头 | 地址 |
|:---|:---|:---|:---|
| 正式模式 | `MubOptions(appId, appKey)` 或 `MubClient(appId, appKey)` | `X-App-Id`、`X-App-Key`，登录后附 `Authorization: Bearer <token>` | `{baseUrl}/...` |
| 沙箱模式 | `MubOptions(sandboxKey = "...")` | 只发 `X-Sandbox-Key`，登录后附沙箱 token | `{baseUrl}/sandbox/...` |

- 沙箱预置账号：`demo@mclinyunhai.com / Demo123456`；验证码固定 `123456`
- 沙箱预置表：`notes`（字段 `title` / `content` / `secret`）；预置授权类型 `demo30`，授权码 `SANDBOX-DEMO-30`、`SANDBOX-DEMO-PERM`
- 切换环境只需换构造参数，业务方法不变；沙箱请求不占配额、不计调用量、不写正式数据

```kotlin
val sandbox = MubClient(MubOptions(sandboxKey = "sbx_xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx"))
sandbox.sandbox.reset()
sandbox.auth.login(LoginParams("demo@mclinyunhai.com", "Demo123456"))
```

## 通用调用

任何未单独封装或后续新增的接口都可以用 `request` 直接调用，返回值已解出响应套壳里的 `data`：

```kotlin
val data = mub.request("GET", "/auth/me")
val page = mub.request(
    "GET",
    "/data/notes/records",
    query = mapOf(
        "page" to 1,
        "per" to 20,
        "where" to mapOf("cf_title" to mapOf("contains" to "记录")),
        "sort" to "id:desc",
    ),
)
val created = mub.request(
    "POST",
    "/data/notes/records",
    body = JSONObject().put("title", "直接调用").put("content", "..."),
)
```

- `query` 中的 `JSONObject`、`JSONArray`、`Map` 自动序列化为 JSON 字符串；`body` 自动按 JSON 发送；沙箱模式自动加 `/sandbox` 前缀

## 接口方法

### 终端用户认证 `mub.auth`

| 方法 | HTTP 与路径 | 说明 |
|:---|:---|:---|
| `register(RegisterParams)` | `POST /auth/register` | `RegisterParams(email, username, password, code = null)`；成功后保存 token |
| `login(LoginParams)` | `POST /auth/login` | `LoginParams(account, password)`，`account` 为邮箱或用户名；成功后保存 token |
| `logout()` | `POST /auth/logout` | 当前会话登出，清除本地 token |
| `logoutAll()` | `POST /auth/logout-all` | 登出全部设备，清除本地 token |
| `me()` | `GET /auth/me` | 当前用户对象（内置字段 + 用户表自定义字段） |
| `updateMe(JSONObject)` | `PATCH /auth/me` | 更新用户表自定义字段，仅接受已定义的字段 |
| `changePassword(ChangePasswordParams)` | `POST /auth/password/change` | `ChangePasswordParams(oldPassword, newPassword)` |
| `sendEmailCode(SendEmailCodeParams)` | `POST /auth/email-code/send` | `SendEmailCodeParams(email, scene)`，`scene` 为 `register` / `login` / `reset_password` |
| `resetPassword(ResetPasswordParams)` | `POST /auth/password/reset` | `ResetPasswordParams(email, code, newPassword)`；成功后清除本地 token |

### 数据记录 `mub.data(table)`

`table` 为表标识（`users` 或自定义表 `table_key`）。所有读写只作用于当前登录用户自己的记录。

| 方法 | HTTP 与路径 | 说明 |
|:---|:---|:---|
| `list(ListQuery?)` | `GET /data/{table}/records` | `ListQuery(page, per, where, sort)`；`where` 可传 JSON 字符串、`JSONObject` 或 `Map`；返回 `{items,page,per,pages,total,has_more}` |
| `create(JSONObject)` | `POST /data/{table}/records` | 新建记录；`users` 表不支持 |
| `get(id)` | `GET /data/{table}/records/{id}` | 读取单条记录；`users` 表的 `id` 为 `openid` |
| `update(id, JSONObject)` | `PATCH /data/{table}/records/{id}` | 部分更新记录 |
| `delete(id)` | `DELETE /data/{table}/records/{id}` | 删除记录；`users` 表不支持 |
| `verifyField(id, field, value)` | `POST /data/{table}/records/{id}/fields/{field}/verify` | 校验加密字段，返回 `{match}`；仅 `encrypted_string` 字段可用 |

`id` 可传 `Int`、`Long` 或 `String`。`where` 运算符为 `eq`、`ne`、`gt`、`lt`、`contains`。

记录对象字段为 `cf_` 前缀（如 `cf_title`），系统字段固定为 `id`、`openid`、`created_at`、`updated_at`；`users` 表额外包含 `email`、`username`、`status`。加密字段回显恒为 `null`。

### 文件上传 `mub.upload`

| 方法 | HTTP 与路径 | 说明 |
|:---|:---|:---|
| `avatar(bytes: ByteArray, filename = "avatar", contentType = null)` | `POST /upload/avatar` | 上传头像字节，返回 `{url, size}`；jpg / png / webp，最大 2 MB |
| `avatar(file: File, contentType = null)` | `POST /upload/avatar` | 读取本地文件上传，按扩展名推断类型 |

```kotlin
val result = mub.upload.avatar(pngBytes, "avatar.png", "image/png")
val url = result?.optString("url")
mub.auth.updateMe(JSONObject().put("avatar", url))
```

上传成功后可用 `updateMe` 写入用户资料（`users` 表需先定义 `avatar` 字段）。

### 授权与卡密 `mub.license`

| 方法 | HTTP 与路径 | 说明 |
|:---|:---|:---|
| `redeem(code)` | `POST /license/redeem` | 核销授权码，返回 `{grant}` |
| `listStatus()` | `GET /license/status` | 当前用户全部授权状态 `{items}` |
| `getStatus(typeCode)` | `GET /license/status/{typeCode}` | 指定授权类型状态 `{grant}` |

`grant` 字段：`type_code`、`type_name`、`valid`、`status`（1 有效，0 无效或过期）、`permanent`、`started_at`、`expires_at`。

### 沙箱 `mub.sandbox`

| 方法 | HTTP 与路径 | 说明 |
|:---|:---|:---|
| `reset()` | `POST /sandbox/reset` | 仅沙箱模式可用；重置为预置示例数据并令旧沙箱 token 失效 |

## 配置项（`MubOptions`）

| 字段 | 说明 |
|:---|:---|
| `baseUrl` | 默认 `https://api.mclinyunhai.com/mub/v1`；自建代理或本地联调时覆盖 |
| `appId` / `appKey` | 正式模式必填 |
| `sandboxKey` | 沙箱模式必填，与 `appId` / `appKey` 互斥 |
| `token` | 初始终端用户 token；也可用 `client.setToken(token)` 设置 |
| `tokenStore` | 实现 `get()` 与 `save(token)` 的持久化适配 |
| `timeoutMs` | 单次请求超时毫秒数，默认 `15000`；上传至少 30 秒 |
| `headers` | 附加请求头（不会覆盖鉴权相关头） |

`TokenStore` 示例（Android SharedPreferences）：

```kotlin
import android.content.Context
import com.mclinyunhai.mub.MubClient
import com.mclinyunhai.mub.MubOptions
import com.mclinyunhai.mub.TokenStore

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

val mub = MubClient(
    MubOptions(
        appId = "app_xxx",
        appKey = "ak_xxx",
        tokenStore = PrefsTokenStore(context),
    ),
)
```

## 错误处理

所有失败抛出 `MubException`：

| 属性 | 说明 |
|:---|:---|
| `kind` | `MubErrorKind.API` 业务错误 / `NETWORK` 网络或超时 / `HTTP` 非标准响应 / `CONFIG` 参数错误 |
| `code` | 业务错误码，成功为 `0`；网络与配置错误为 `0` |
| `message` | 错误描述 |
| `httpStatus` | HTTP 状态码 |
| `requestId` | 请求追踪编号，可在应用「调试日志」检索 |
| `payload` | 错误响应中的 `data`（字段校验失败时包含 `errors`） |
| `errors` | `List<MubFieldError>`（`field`、`message`），仅字段校验失败时有值 |
| `retryable` | 是否建议重试：`42901`、`50000`–`50301` 与网络错误为 `true` |
| `isValidationError` | 是否字段校验失败（40002） |
| `isAuthError` | 是否用户登录态失效（40104 / 40105 / 40106） |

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

## 注意事项

- 应用未绑定有效套餐时只允许只读请求（GET），写操作返回 `40303`；套餐配额由服务端控制，SDK 不做本地拦截
- `users` 系统表不支持新建与删除记录，只能读取与更新自定义字段
- 加密字段写入后只存哈希，响应恒为 `null`，只能通过 `verifyField` 比对
- 单设备登录模式下新登录会让旧 token 返回 `40105`，SDK 会自动清除本地保存的 token
- 头像上传的 multipart 字段名固定为 `file`
- 所有挂起函数内部切到 `Dispatchers.IO`，调用方无需再包 `withContext(Dispatchers.IO)`

## 相关链接

- [MUB 产品介绍](https://docs.mclinyunhai.com/zh-cn/mub/overview)
- [API 快速开始](https://docs.mclinyunhai.com/zh-cn/mub/api/quick-start)
- [通用约定](https://docs.mclinyunhai.com/zh-cn/mub/api/conventions)
- [更新日志](CHANGELOG.md)
- [问题反馈](https://github.com/mclinyunhai-dev/mub-android-sdk/issues)

## 许可证

本项目采用 [Apache License 2.0](LICENSE) 开源许可。MUB 服务本身与 MCLINYUNHAI、凌云海等名称与标志不在许可范围内。
