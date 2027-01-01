## 更新日志

### V1.0.0---2027/01/01

-   新增 MUB Android Kotlin 客户端 SDK 首个正式版本，Maven 坐标 `com.mclinyunhai:mub-android-sdk:1.0.0`
-   新增正式模式（`appId` + `appKey`）与沙箱模式（`sandboxKey`）双凭证支持，沙箱自动切换 `/sandbox` 前缀与 `X-Sandbox-Key`
-   新增终端用户认证接口：注册、登录、登出、全部登出、当前用户、更新资料、修改密码、发送邮箱验证码、重置密码
-   新增数据表记录接口：列表查询（分页、`where` 过滤、排序）、新建、详情、更新、删除、加密字段校验
-   新增头像上传（字节与本地文件）、授权码核销、授权状态列表、指定类型授权状态、沙箱重置接口
-   新增通用 `request()` 调用入口，覆盖全部接口并支持后续新增接口
-   新增 `TokenStore` 存储适配与 `MemoryTokenStore`，登录注册自动保存，登出、重置密码与 token 失效自动清除
-   新增 `MubException` 统一异常模型，包含错误类别、业务码、HTTP 状态、请求编号、字段错误与可重试判断
-   新增全部挂起函数 API，内部基于 `Dispatchers.IO` 执行，基于 OkHttp 4.12 支持 PATCH 等方法
-   新增 Gradle `maven-publish` 配置与 POM 许可信息，兼容 Android 5.0 及以上，jvmTarget 1.8
-   修复 无（首个版本）
