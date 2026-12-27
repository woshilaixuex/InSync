package csd.elyric.insync

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.toRoute
import csd.elyric.insync.data.Friend
import csd.elyric.insync.data.Meeting
import csd.elyric.insync.data.Profile
import csd.elyric.insync.data.Workspace
import csd.elyric.insync.feature.friends.FriendsScreen
import csd.elyric.insync.feature.meeting.LocalMeetingRequest
import csd.elyric.insync.feature.meeting.LocalMeetingScreen
import csd.elyric.insync.feature.meeting.MeetingScreen
import csd.elyric.insync.feature.profile.ProfileScreen
import csd.elyric.insync.ui.theme.InSyncTheme

private enum class Tab(
    @param:StringRes val label: Int,
    @param:DrawableRes val icon: Int,
    @param:DrawableRes val activeIcon: Int,
) {
    Meetings(R.string.meetings, R.drawable.ic_meeting, R.drawable.ic_meeting_active),
    Friends(R.string.friends, R.drawable.ic_friends, R.drawable.ic_friends_active),
    Profile(R.string.profile, R.drawable.ic_profile, R.drawable.ic_profile_active),
}

@Composable
fun InSyncApp(
    workspace: Workspace,
    saveProfile: (Profile) -> Unit,
    saveFriend: (Friend) -> Unit,
    removeFriend: (String) -> Unit,
    saveMeeting: (Meeting) -> Unit,
    removeMeeting: (String) -> Unit,
    loadFriends: () -> Unit = {},
    loadMeetings: () -> Unit = {},
) {
    val navController = rememberNavController()
    val entry by navController.currentBackStackEntryAsState()
    val route = entry?.destination?.route.orEmpty()
    val inLocalMeeting = entry?.destination?.hasRoute<LocalMeetingRequest>() == true
    Scaffold(
        bottomBar = {
            if (!inLocalMeeting) {
                TabBar(route.ifEmpty { Tab.Meetings.name }) { tab ->
                    navController.navigate(tab.name) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            }
        },
    ) { padding ->
        val meetingModifier = if (inLocalMeeting) Modifier.fillMaxSize()
        else Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)
        NavHost(
            navController = navController,
            startDestination = Tab.Meetings.name,
            modifier = meetingModifier,
            enterTransition = { fadeIn(tween(160)) },
            exitTransition = { fadeOut(tween(110)) },
        ) {
            composable(Tab.Meetings.name) {
                LaunchedEffect(Unit) { loadMeetings() }
                MeetingScreen(workspace, saveProfile, saveMeeting, removeMeeting, loadMeetings) { request ->
                    navController.navigate(request) { launchSingleTop = true }
                }
            }
            composable(Tab.Friends.name) {
                LaunchedEffect(Unit) { loadFriends() }
                FriendsScreen(workspace, saveFriend, removeFriend, loadFriends)
            }
            composable(Tab.Profile.name) {
                ProfileScreen(workspace.profile, saveProfile)
            }
            composable<LocalMeetingRequest> { meetingEntry ->
                val request = meetingEntry.toRoute<LocalMeetingRequest>()
                LocalMeetingScreen(
                    room = request.room,
                    nickname = workspace.profile.nickname,
                    initialMicrophoneOn = request.microphoneOn,
                    initialCameraOn = request.cameraOn,
                    onLeave = {
                        if (navController.currentBackStackEntry == meetingEntry) navController.popBackStack()
                    },
                )
            }
        }
    }
}

@Composable
private fun TabBar(route: String, select: (Tab) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column {
        HorizontalDivider(thickness = 0.5.dp, color = colors.outlineVariant)
        NavigationBar(containerColor = colors.surface, tonalElevation = 0.dp) {
            Tab.entries.forEach { tab ->
                val selected = route == tab.name
                NavigationBarItem(
                    selected = selected,
                    onClick = { if (!selected) select(tab) },
                    icon = {
                        Icon(painterResource(if (selected) tab.activeIcon else tab.icon), contentDescription = null)
                    },
                    label = { Text(stringResource(tab.label), style = MaterialTheme.typography.labelSmall) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = colors.primary,
                        selectedTextColor = colors.primary,
                        indicatorColor = Color.Transparent,
                        unselectedIconColor = colors.onSurfaceVariant,
                        unselectedTextColor = colors.onSurfaceVariant,
                    ),
                )
            }
        }
    }
}

@Preview(showSystemUi = true, locale = "zh-rCN")
@Composable
private fun InSyncAppPreview() {
    InSyncTheme { InSyncApp(Workspace(), {}, {}, {}, {}, {}) }
}
