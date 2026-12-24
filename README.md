# MUB Android SDK（mub-android-sdk）

凌云海用户数据托管（MUB）Android 客户端 SDK，语言 Kotlin，第一梯队。

- 对接地址：`https://api.mclinyunhai.com/mub/v1`（全部经 API 网关，不直连 MUB 内网接口）
- 鉴权：请求头 `X-App-Id`、`X-App-Key`，终端用户登录后带 `Authorization: Bearer <token>`
- 接口与响应口径见 `.workbuddy/docs/71.5-MUB对外API接口清单.md`、`71.3-MUB对外API响应码规范.md`
- 状态：规划中，尚未实现
