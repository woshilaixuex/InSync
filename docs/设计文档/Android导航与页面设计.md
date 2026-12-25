# Android 导航与页面设计

应用启动后进入“会议”。底部导航包含会议、好友和个人三个标签。切换标签保留原页面状态，例如从“个人”返回“好友”时保留搜索词。从其他标签按系统返回键回到“会议”。

![从左到右依次为会议首页、好友通讯录和个人设置](图片/navigation-preview.png)

| 入口 | 主要操作 | 对应源码 |
| --- | --- | --- |
| 会议 | 快速会议、加入会议、预约和管理日程 | [MeetingScreen](../../app/src/main/java/csd/elyric/insync/feature/meeting/MeetingScreen.kt) |
| 好友 | 按昵称或账号搜索，管理本机联系人 | [FriendsScreen](../../app/src/main/java/csd/elyric/insync/feature/friends/FriendsScreen.kt) |
| 个人 | 编辑昵称，修改入会默认设置 | [ProfileScreen](../../app/src/main/java/csd/elyric/insync/feature/profile/ProfileScreen.kt) |

**进入和离开会议**

[导航入口](../../app/src/main/java/csd/elyric/insync/InSyncApp.kt) 将两种入会操作导向同一个[本机会议室](../../app/src/main/java/csd/elyric/insync/feature/meeting/LocalMeetingScreen.kt)。“快速会议”自动生成本机会议号，“加入会议”使用用户输入的数字。入会后隐藏底部导航，挂断或按系统返回键回到会议首页。

**设置生效范围**

在“个人”页或会议首页右上角的“入会设置”修改默认值。打开入会弹窗时读取这些默认值。弹窗和会议室中的开关只影响本次会议。例如默认关闭摄像头时，临时开启视频后挂断，下次入会仍默认关闭。

[会议画面与构建差异](build-variants-and-local-meeting.md) · [文档首页](../README.md)
