package csd.elyric.insync

import android.Manifest
import android.os.ParcelFileDescriptor
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import csd.elyric.insync.data.Workspace
import csd.elyric.insync.ui.theme.InSyncTheme
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class InSyncNavigationTest {
    @get:Rule val ui = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun launch() {
        ui.setContent {
            var workspace by remember { mutableStateOf(Workspace()) }
            InSyncTheme {
                InSyncApp(
                    workspace = workspace,
                    saveProfile = { workspace = workspace.copy(profile = it) },
                    saveFriend = { workspace = workspace.withFriend(it) },
                    removeFriend = { id -> workspace = workspace.copy(friends = workspace.friends.filterNot { it.id == id }) },
                    saveMeeting = { workspace = workspace.withMeeting(it) },
                    removeMeeting = { id -> workspace = workspace.copy(meetings = workspace.meetings.filterNot { it.id == id }) },
                )
            }
        }
    }

    private fun tab(name: String) = ui.onNode(isSelectable() and hasText(name))
    private fun back() = ui.runOnUiThread { ui.activity.onBackPressedDispatcher.onBackPressed() }

    @Test
    fun threeTabsStartAtMeetingsAndBackDoesNotReplayTabHistory() {
        ui.onAllNodes(isSelectable() and (hasText("会议") or hasText("好友") or hasText("个人"))).assertCountEquals(3)
        tab("会议").assertIsSelected()
        ui.onNodeWithText("会议日程").assertIsDisplayed()
        tab("好友").performClick()
        tab("好友").assertIsSelected()
        ui.onNodeWithText("我的好友").assertIsDisplayed()
        tab("个人").performClick()
        tab("个人").performClick()
        tab("个人").assertIsSelected()
        ui.onNodeWithText("入会设置").assertIsDisplayed()
        back()
        tab("会议").assertIsSelected()
    }

    @Test
    fun searchIsRestoredAfterSwitchingTabs() {
        tab("好友").performClick()
        ui.onNode(hasSetTextAction()).performTextInput("Alex")
        tab("个人").performClick()
        tab("好友").performClick()
        ui.onNode(hasText("Alex") and hasSetTextAction()).assertIsDisplayed()
    }

    @Test
    fun profileAndPreferencesAreSharedWithMeetings() {
        tab("个人").performClick()
        ui.onNodeWithText("本地用户").performClick()
        ui.onNode(hasSetTextAction()).performTextInput("Alex")
        ui.onNodeWithText("保存").performClick()
        ui.onNodeWithText("入会时开启麦克风").performClick().assertIsOn()
        tab("会议").performClick()
        ui.onNodeWithText("Alex", substring = true).assertIsDisplayed()
        ui.onNodeWithContentDescription("入会设置").performClick()
        ui.onNodeWithText("入会时开启麦克风").assertIsOn()
    }

    @Test
    fun addingFriendAndEditingMeetingUseSeparateDestinations() {
        tab("好友").performClick()
        ui.onNodeWithContentDescription("添加好友").performClick()
        ui.onNode(hasText("好友昵称") and hasSetTextAction()).performTextInput("Alex")
        ui.onNodeWithText("保存").performClick()
        ui.onNodeWithText("Alex").assertIsDisplayed()
        tab("会议").performClick()
        ui.onNodeWithText("预约会议").performClick()
        ui.onNode(hasSetTextAction()).performTextInput("Review")
        ui.onNodeWithText("保存").performClick()
        ui.onNodeWithText("Review").performClick()
        ui.onNodeWithContentDescription("删除").performClick()
        ui.onNodeWithText("删除").performClick()
        ui.onNodeWithText("Review").assertDoesNotExist()
        tab("好友").performClick()
        ui.onNodeWithText("Alex").assertIsDisplayed()
    }

    @Test
    fun quickMeetingOpensLocalCallAndLeavingRestoresNavigation() {
        ui.onNodeWithText("快速会议").performClick()
        ui.onNodeWithText("开始本地会议").performClick()
        ui.onNodeWithText("本地会议").assertIsDisplayed()
        ui.onNodeWithText("仅本机预览").assertIsDisplayed()
        ui.onNodeWithContentDescription("麦克风已关闭").assertIsDisplayed()
        ui.onNodeWithText("DEBUG · 已静音").assertIsDisplayed()
        tab("个人").assertDoesNotExist()
        ui.onNodeWithText("摄像头已关闭").assertIsDisplayed()
        ui.onNodeWithText("结束会议").performClick()
        ui.onNodeWithText("会议日程").assertIsDisplayed()
        tab("会议").assertIsSelected()
    }

    @Test
    fun localJoinRequiresRoomAndShowsItWithoutConnecting() {
        ui.onNodeWithText("加入会议").performClick()
        ui.onNodeWithText("开始本地会议").assertIsNotEnabled()
        ui.onNode(hasSetTextAction()).performTextInput("123456")
        ui.onNodeWithText("开始本地会议").performClick()
        ui.onNodeWithText("会议号 123456").assertIsDisplayed()
        ui.onNodeWithText("仅本机预览").assertIsDisplayed()
    }

    @Test
    fun audioSettingsCanBeChangedBeforeUnmutingAndReset() {
        tab("会议").performClick()
        ui.onNodeWithText("快速会议").performClick()
        ui.onNodeWithText("开始本地会议").performClick()
        ui.onNodeWithContentDescription("音频调试").performClick()
        ui.onNodeWithText("回声消除 · AEC").assertIsOn().performClick().assertIsOff()
        ui.onNodeWithText("自动增益 · AGC").assertIsOff().performClick().assertIsOn()
        ui.onNodeWithText("完成").performClick()
        ui.onNodeWithContentDescription("麦克风已关闭").assertIsDisplayed()
        ui.onNodeWithContentDescription("音频调试").performClick()
        ui.onNodeWithText("回声消除 · AEC").assertIsOff()
        ui.onNodeWithText("恢复默认").performClick()
        ui.onNodeWithText("回声消除 · AEC").assertIsOn()
        ui.onNodeWithText("自动增益 · AGC").assertIsOff()
    }

    @Test
    fun meetingControlsCanStartAndStopLocalMicrophoneAndCamera() {
        grantMediaPermissions()
        ui.onNodeWithText("快速会议").performClick()
        ui.onNodeWithText("开始本地会议").performClick()
        ui.onNodeWithContentDescription("麦克风已关闭").performClick()
        waitForStatus("dBFS")
        ui.onNodeWithText("耳返中").assertIsDisplayed()
        ui.onNodeWithContentDescription("麦克风已开启").assertIsDisplayed()
        ui.onNodeWithContentDescription("摄像头已关闭").performClick()
        ui.onNodeWithContentDescription("摄像头已开启").assertIsDisplayed()
        waitForStatus("前置摄像头")
        ui.onNodeWithContentDescription("切换前后摄像头").performClick()
        waitForStatus("后置摄像头")
        ui.onNodeWithContentDescription("摄像头已开启").performClick()
        ui.onNodeWithContentDescription("摄像头已关闭").assertIsDisplayed()
        ui.onNodeWithContentDescription("麦克风已开启").performClick()
        ui.onNodeWithContentDescription("麦克风已关闭").assertIsDisplayed()
        ui.onNodeWithText("耳返中").assertDoesNotExist()
        ui.onNodeWithText("结束会议").performClick()
    }

    @Test
    fun entryChoicesAreTemporaryAndBackRestoresTheMeetingTab() {
        grantMediaPermissions()
        ui.onNodeWithText("快速会议").performClick()
        ui.onNodeWithText("入会时开启麦克风").performClick()
        ui.onNodeWithText("入会时开启摄像头").performClick()
        ui.onNodeWithText("开始本地会议").performClick()
        waitForStatus("dBFS")
        waitForStatus("前置摄像头")
        back()
        tab("会议").assertIsSelected()
        ui.onNodeWithText("加入会议").performClick()
        ui.onNodeWithText("入会时开启麦克风").assertIsOff()
        ui.onNodeWithText("入会时开启摄像头").assertIsOff()
        ui.onNodeWithText("开始本地会议").assertIsNotEnabled()
    }

    private fun waitForStatus(status: String) {
        ui.waitUntil(timeoutMillis = 20_000) {
            ui.onAllNodesWithText(status, substring = true).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun grantMediaPermissions() {
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        listOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO).forEach { permission ->
            val shell = automation.executeShellCommand("pm grant ${ui.activity.packageName} $permission")
            ParcelFileDescriptor.AutoCloseInputStream(shell).use { it.readBytes() }
        }
    }
}
