# InSync 构建配置和本机会议

在 Android Studio 的 **Build Variants** 面板选择 app 的 `debug` 或 `release`，然后运行。也可以在 InSync 根目录运行 Gradle Wrapper，单独打包时只保留对应的任务名。

```powershell
.\gradlew.bat :app:assembleDebug :app:assembleRelease
```

| 构建 | 应用 ID | APK（相对工程根目录） | 会议状态区 |
| --- | --- | --- | --- |
| debug | `csd.elyric.insync.debug` | `app/build/outputs/apk/debug/InSyncDebug.apk` | 开麦后显示输入电平，视频出图后显示前后镜头 |
| release | `csd.elyric.insync` | `app/build/outputs/apk/release/InSyncRelease.apk` | 显示静音或开麦状态 |

两个应用可以同时安装，权限和本机数据各自独立。Release 沿用原应用 ID，安装在之前同包名且同签名的开发版本上会更新原应用。当前 Release 已开启 R8 优化，关闭调试，使用本机开发证书供试装。正式分发前需要在 Gradle 中配置独立发布签名。

## 从 Gradle 给应用传值

修改 [app/build.gradle.kts](../../app/build.gradle.kts) 的 `android.buildTypes`，同步并重新构建相应版本。Gradle 用 `resValue` 生成应用名，用 `buildConfigField` 为同一个字段写入不同的值。

```kotlin
debug {
    buildConfigField("boolean", "SHOW_MEETING_DIAGNOSTICS", "true")
}
release {
    buildConfigField("boolean", "SHOW_MEETING_DIAGNOSTICS", "false")
}
```

在 Kotlin 中导入 `csd.elyric.insync.BuildConfig`，即可读取 `BuildConfig.SHOW_MEETING_DIAGNOSTICS`。两个包共用 namespace。可以在各自的 `app/build/generated/source/buildConfig/<构建名>/csd/elyric/insync/BuildConfig.java` 检查生成结果。构建字段会编进 APK，适合非敏感的功能开关和配置。

## 网络请求与本地 JSON

Debug 默认启用 `BuildConfig.MOCK_NETWORK`。通过 [createRetrofit](../../app/src/main/java/csd/elyric/insync/network/Network.kt) 创建的客户端在联网前读取 [app/src/debug/assets/mock/](../../app/src/debug/assets/mock/) 中的 UTF-8 文件。修改文件后重新构建并启动应用。

| Retrofit 注解 | 相对 mock 目录的文件 | 内容 |
| --- | --- | --- |
| `@GET("api/profile")` | `api/profile.json` | 个人资料对象 |
| `@GET("api/friends")` | `api/friends.json` | 好友数组 |
| `@GET("api/meetings")` | `api/meetings.json` | 日程数组，默认 `[]` |

新增接口时沿用 [WorkspaceApi](../../app/src/main/java/csd/elyric/insync/network/WorkspaceApi.kt) 的 `suspend fun ...(): Response<T>` 写法，按注解路径加上 `.json`。例如 `@GET("api/users/{id}")` 的所有 ID 共用 `api/users/{id}.json`。同路径的不同请求方法和查询参数共用文件。使用动态 `@Url` 时取实际 URL 的路径。

未找到文件、文件为空白或内容为 `null` 时，拦截器返回 HTTP 204，`body()` 为 `null`。页面使用默认资料和空列表。通过 [networkRequest](../../app/src/main/java/csd/elyric/insync/network/Network.kt) 调用接口时，Mock 响应在 IO 协程中挂起 1.5 秒后返回。关闭 Mock 后没有额外等待。

首次进入会议页和好友页分别请求对应列表，加载失败时可重试。切换标签保留已加载的数据。新增和编辑通过 `PUT api/friends/{id}` 或 `PUT api/meetings/{id}` 提交完整对象，删除使用同路径的 `DELETE`。成功后更新内存列表。Mock 编辑不会改写 APK 内的文件，重启进程后重新读取 JSON。DataStore 只保存昵称和入会偏好，忽略旧文件中的好友和日程。

Release 始终关闭 Mock，且不打包样例。关闭 Mock 后，未配置服务地址时列表显示“尚未配置服务地址”。联调时把下方示例域名替换为实际服务地址，保留末尾斜杠。

```powershell
.\gradlew.bat :app:assembleDebug -PmockNetwork=false "-PapiBaseUrl=https://api.example.com/"
```

## 替换一个 Compose 组件

[BuildVariantContent](../../app/src/main/java/csd/elyric/insync/ui/components/BuildVariantContent.kt) 默认读取 `BuildConfig.DEBUG`。可通过 `useDebug` 对单个组件使用独立开关。下面的代码放在任意 `@Composable` 函数中即可。

```kotlin
BuildVariantContent(
    debug = { Text("调试版") },
    release = { Text("正式版") },
)

BuildVariantContent(
    useDebug = BuildConfig.SHOW_MEETING_DIAGNOSTICS,
    debug = { Text("显示会议诊断") },
    release = { Text("仅本机预览") },
)
```

[会议画面](../../app/src/main/java/csd/elyric/insync/feature/meeting/MeetingRoomUi.kt) 在同一个参与者画面内切换状态区。两版共享采集、权限和计时逻辑。要让某个调试依赖完全不进入 Release，可将对应组件实现分别放进 `src/debug` 和 `src/release`，并用 `debugImplementation` 引入调试依赖。

![模拟器从左到右分别显示 Release 关麦关视频、Release 开麦开视频和 Debug 开麦开视频](图片/meeting-preview.png)

图片来自 Android 16 模拟器。两幅开启视频的画面都使用模拟后置镜头。模拟器未连接电脑麦克风，静音输入对应电平下限 −60 dBFS。

## Debug 音频调试

进入 Debug 本地会议，点击计时器旁的调节图标打开“音频调试”。开麦前可以预设，开麦后每次切换都会读取系统返回的效果状态。各项设置只在当前会议内保留。Release 隐藏入口，沿用原有录音设置。

| 项目 | 默认设置 | 用途 |
| --- | --- | --- |
| 回声消除 AEC | 开启 | 减少扬声器声音被麦克风再次采集 |
| 噪声抑制 NS | 开启 | 减少环境噪声 |
| 自动增益 AGC | 关闭 | 自动调节采集增益 |
| 耳返音量 | 35% | 调到 0% 可停止听到自己的回放，电平表仍工作 |

Android 原生音效仅支持开关，具体效果取决于设备和音频路由。“已开启”表示系统已接受请求。AEC 无法消除耳返本身的播放延迟。建议先将耳返音量调为 0%，再逐个切换效果进行对比。

## 试用会议

在“会议”页选择“快速会议”，或者从“加入会议”输入数字会议号。入会前勾选的开关只影响本次会议。“个人”页和“入会设置”可以修改长期默认值。

- 先戴好耳机，调低媒体音量。开麦后对着麦克风说话，确认看到“耳返中”并听到自己的声音。静音或离开会议后回放应停止。切到后台时暂停，返回前台后按麦克风状态恢复。音视频只在本机处理，不写入文件。
- AudioRecord 每帧采集 20 毫秒的 16 kHz 单声道 PCM16，通过 AudioTrack 实时播放。耳返增益为 35%，系统媒体音量由用户控制。实际延迟还包括系统缓冲和输出设备延迟。
- 打开视频后，CameraX 显示实时画面。设备有前后摄像头时可以翻转。切到后台暂停采集，结束会议或系统返回会释放设备。
- 会议号只作本机标识。应用声明了网络权限供 Retrofit 联调使用，会议音视频仍在本机处理。

连接带前后摄像头、麦克风的 Android 测试设备或模拟器后，可以分开运行单元测试和界面测试。

```powershell
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:connectedDebugAndroidTest
```
