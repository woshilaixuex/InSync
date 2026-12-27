# 2026-12-27 · Retrofit 与本地 JSON Mock

好友和会议日程通过 [WorkspaceApi](../../app/src/main/java/csd/elyric/insync/network/WorkspaceApi.kt) 查询、新增、编辑和删除。两个页面独立加载列表，并提供加载提示和失败重试。DataStore 只保存个人资料和入会偏好。

Debug 默认启用 OkHttp 拦截器。Mock 请求在 IO 协程中等待 1.5 秒后返回，编辑结果只在当前会话中保留。Release 关闭拦截和模拟延迟，排除样例文件。

使用 Retrofit 的 `Response<T>` 接收结果。找不到对应文件时，拦截器直接返回 HTTP 204，`body()` 为 `null`。单个接口缺少数据时，其他接口仍能正常加载。

[文件命名与构建开关](../设计文档/build-variants-and-local-meeting.md#网络请求与本地-json) · [文档首页](../README.md)
