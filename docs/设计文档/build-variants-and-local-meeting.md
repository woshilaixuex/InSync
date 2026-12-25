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

## 试用会议

在“会议”页选择“快速会议”，或者从“加入会议”输入数字会议号。入会前勾选的开关只影响本次会议。“个人”页和“入会设置”可以修改长期默认值。

- 打开麦克风后，AudioRecord 在本机读取 PCM 并计算音量。关闭时停止采集。音频不外放，音视频不写入文件。
- 打开视频后，CameraX 显示实时画面。设备有前后摄像头时可以翻转。切到后台暂停采集，结束会议或系统返回会释放设备。
- 会议号只作本机标识。应用尚未连接其他设备，当前构建无需网络权限。

连接带前后摄像头、麦克风的 Android 测试设备或模拟器后，可以分开运行单元测试和界面测试。

```powershell
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:connectedDebugAndroidTest
```
