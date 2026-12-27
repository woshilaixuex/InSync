package csd.elyric.insync.feature.meeting

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import csd.elyric.insync.R
import csd.elyric.insync.data.ListStatus
import csd.elyric.insync.data.Meeting
import csd.elyric.insync.data.Profile
import csd.elyric.insync.data.Workspace
import csd.elyric.insync.ui.components.HeaderAction
import csd.elyric.insync.ui.components.Page
import csd.elyric.insync.ui.theme.InSyncBlue
import csd.elyric.insync.ui.theme.InSyncMint
import csd.elyric.insync.ui.theme.InSyncOrange
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

internal enum class MeetingAction(@param:StringRes val label: Int) {
    Quick(R.string.quick_meeting),
    Join(R.string.join_meeting),
    Schedule(R.string.schedule_meeting),
    Preferences(R.string.preferences),
}

@Serializable
internal data class LocalMeetingRequest(
    val room: String,
    val microphoneOn: Boolean,
    val cameraOn: Boolean,
)

@Composable
internal fun MeetingScreen(
    workspace: Workspace,
    saveProfile: (Profile) -> Unit,
    saveMeeting: (Meeting) -> Unit,
    removeMeeting: (String) -> Unit,
    retry: () -> Unit,
    startLocalMeeting: (LocalMeetingRequest) -> Unit,
) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val now by produceState(LocalDateTime.now(), lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                value = LocalDateTime.now()
                delay(60_000)
            }
        }
    }
    val today = now.toLocalDate()
    var selectedDay by rememberSaveable { mutableStateOf<Long?>(null) }
    val date = selectedDay?.let(LocalDate::ofEpochDay) ?: today
    var action by rememberSaveable { mutableStateOf<MeetingAction?>(null) }
    var roomDraft by rememberSaveable { mutableStateOf("") }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }

    fun select(day: LocalDate) {
        selectedDay = day.takeUnless { it == today }?.toEpochDay()
    }
    fun closeEditor() {
        action = null
        editingId = null
    }

    Page(R.string.meetings, actions = {
        HeaderAction(R.drawable.ic_sliders, R.string.preferences) { action = MeetingAction.Preferences }
    }) {
        LazyColumn {
            item {
                WelcomeBanner(now, workspace.profile.nickname)
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    ActionButton(MeetingAction.Quick, R.drawable.ic_meeting_active, InSyncBlue, Modifier.weight(1f)) {
                        action = MeetingAction.Quick
                    }
                    ActionButton(MeetingAction.Join, R.drawable.ic_plus, InSyncMint, Modifier.weight(1f)) {
                        action = MeetingAction.Join
                    }
                    ActionButton(
                        MeetingAction.Schedule, R.drawable.ic_schedule, InSyncOrange, Modifier.weight(1f),
                        enabled = workspace.meetingsStatus == ListStatus.Ready,
                    ) {
                        action = MeetingAction.Schedule
                    }
                }
            }
            agenda(
                date, today, workspace.meetingsOn(date.toEpochDay()), ::select,
                status = workspace.meetingsStatus, retry = retry,
                onEdit = {
                    editingId = it.id
                    action = MeetingAction.Schedule
                },
            )
            item { Spacer(Modifier.height(18.dp)) }
        }
    }
    when (val current = action) {
        null -> Unit
        MeetingAction.Schedule -> MeetingEditor(
            date = date,
            editing = workspace.meetings.find { it.id == editingId },
            dismiss = ::closeEditor,
            onSave = {
                saveMeeting(it)
                select(LocalDate.ofEpochDay(it.epochDay))
                closeEditor()
            },
            onDelete = {
                removeMeeting(it)
                closeEditor()
            },
        )
        else -> MeetingOptions(
            current, workspace.profile, roomDraft, dismiss = ::closeEditor,
            save = { preferences ->
                saveProfile(preferences)
                closeEditor()
            },
            startMeeting = { request ->
                if (current == MeetingAction.Join) roomDraft = request.room
                closeEditor()
                startLocalMeeting(request)
            },
        )
    }
}

private val bannerDate = DateTimeFormatter.ofPattern("M月d日  EEEE", Locale.SIMPLIFIED_CHINESE)
private val compactDate = DateTimeFormatter.ofPattern("M月d日", Locale.SIMPLIFIED_CHINESE)

@Composable
private fun WelcomeBanner(now: LocalDateTime, nickname: String) {
    val hello = stringResource(
        when (now.hour) {
            in 5..10 -> R.string.greeting_morning
            in 11..13 -> R.string.greeting_noon
            in 14..17 -> R.string.greeting_afternoon
            else -> R.string.greeting_evening
        },
    )
    val light = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val sky = if (light) listOf(Color(0xFFE2EEFF), Color(0xFFCADFFF), Color(0xFFCADDFF))
        else listOf(Color(0xFF213452), Color(0xFF2A446F), Color(0xFF314F85))
    Row(
        Modifier.fillMaxWidth().heightIn(min = 132.dp).clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(sky))
            .drawBehind {
                drawCircle(Color.White.copy(alpha = .14f), size.width * .47f, Offset(size.width * .96f, -size.height * .22f))
                drawCircle(Color.White.copy(alpha = .14f), size.width * .37f, Offset(size.width * .5f, size.height * 1.8f))
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            Modifier.weight(.52f).padding(start = 20.dp, top = 18.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                if (nickname.isBlank()) hello else stringResource(R.string.greeting_named, hello, nickname),
                style = MaterialTheme.typography.headlineSmall,
                color = if (light) Color(0xFF152F61) else Color.White,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            BoxWithConstraints {
                val compact = maxWidth < 122.dp * LocalDensity.current.fontScale
                Text(
                    now.format(if (compact) compactDate else bannerDate),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (light) Color(0xFF475F86) else Color(0xFFCDDEFF),
                )
            }
        }
        Image(
            painterResource(R.drawable.meeting_camera), contentDescription = null,
            modifier = Modifier.weight(.48f).height(132.dp),
        )
    }
}

@Composable
private fun ActionButton(
    action: MeetingAction,
    @DrawableRes icon: Int,
    color: Color,
    modifier: Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Column(
        modifier.alpha(if (enabled) 1f else 0.45f).clip(RoundedCornerShape(18.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick).padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier.size(54.dp).clip(RoundedCornerShape(17.dp)).background(color)
                .background(Brush.linearGradient(listOf(Color.White.copy(.23f), Color.Transparent))),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painterResource(icon), null, Modifier.size(29.dp), tint = Color.White)
        }
        BoxWithConstraints {
            val name = stringResource(action.label)
            val wrap = maxWidth < 61.dp * LocalDensity.current.fontScale
            Text(
                if (wrap) name.chunked(2).joinToString("\n") else name,
                style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center,
            )
        }
    }
}
