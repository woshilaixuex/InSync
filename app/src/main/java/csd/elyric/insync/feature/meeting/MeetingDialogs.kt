package csd.elyric.insync.feature.meeting

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import csd.elyric.insync.R
import csd.elyric.insync.data.Meeting
import csd.elyric.insync.data.Profile
import csd.elyric.insync.ui.components.EditorDialog
import csd.elyric.insync.ui.components.MeetingPreferences
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

@Composable
internal fun DateButton(date: LocalDate, select: (LocalDate) -> Unit, label: @Composable () -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Box(Modifier.clip(RoundedCornerShape(16.dp)).clickable(role = Role.Button) { expanded = true }) {
        label()
    }
    if (expanded) DatePicker(date, select) { expanded = false }
}

@Composable
private fun DatePicker(date: LocalDate, select: (LocalDate) -> Unit, dismiss: () -> Unit) {
    val context = LocalContext.current
    DisposableEffect(context) {
        val dialog = DatePickerDialog(
            context,
            { _, year, month, day -> select(LocalDate.of(year, month + 1, day)) },
            date.year, date.monthValue - 1, date.dayOfMonth,
        )
        dialog.setOnDismissListener { dismiss() }
        dialog.show()
        onDispose {
            dialog.setOnDismissListener(null)
            dialog.dismiss()
        }
    }
}

internal fun showTime(minutes: Int): String = "%02d:%02d".format(Locale.ROOT, minutes / 60, minutes % 60)

private val longDate = DateTimeFormatter.ofPattern("yyyy年M月d日  EEEE", Locale.SIMPLIFIED_CHINESE)

@Composable
internal fun MeetingEditor(
    date: LocalDate,
    editing: Meeting?,
    dismiss: () -> Unit,
    onSave: (Meeting) -> Unit,
    onDelete: (String) -> Unit,
) {
    val context = LocalContext.current
    var title by rememberSaveable { mutableStateOf(editing?.title.orEmpty()) }
    var showDate by rememberSaveable { mutableStateOf(false) }
    var showTimePicker by rememberSaveable { mutableStateOf(false) }
    val suggested = nextSlot(date, LocalDateTime.now())
    var day by rememberSaveable { mutableLongStateOf(editing?.epochDay ?: suggested.toLocalDate().toEpochDay()) }
    var minutes by rememberSaveable { mutableIntStateOf(editing?.minuteOfDay ?: (suggested.hour * 60 + suggested.minute)) }
    if (showDate) DatePicker(LocalDate.ofEpochDay(day), { day = it.toEpochDay() }) { showDate = false }
    if (showTimePicker) {
        DisposableEffect(context) {
            val dialog = TimePickerDialog(
                context, { _, h, m -> minutes = h * 60 + m },
                minutes / 60, minutes % 60, true,
            )
            dialog.setOnDismissListener { showTimePicker = false }
            dialog.show()
            onDispose {
                dialog.setOnDismissListener(null)
                dialog.dismiss()
            }
        }
    }
    EditorDialog(
        title = if (editing == null) R.string.schedule_meeting else R.string.edit_meeting,
        canSave = title.isNotBlank(),
        dismiss = dismiss,
        save = { onSave(Meeting(editing?.id ?: UUID.randomUUID().toString(), title.trim(), day, minutes)) },
        delete = editing?.let { { onDelete(it.id) } },
        itemName = editing?.title.orEmpty(),
    ) {
        OutlinedTextField(
            title, { if (it.length <= 60) title = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text(stringResource(R.string.meeting_title)) },
        )
        OutlinedButton(
            onClick = { showDate = true },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(painterResource(R.drawable.ic_calendar), stringResource(R.string.pick_day))
            Text("  " + LocalDate.ofEpochDay(day).format(longDate))
        }
        OutlinedButton(
            onClick = { showTimePicker = true },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(painterResource(R.drawable.ic_time), stringResource(R.string.pick_time))
            Text("  " + showTime(minutes))
        }
        Text(stringResource(R.string.local_schedule_hint), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
internal fun MeetingOptions(
    action: MeetingAction,
    profile: Profile,
    roomDraft: String,
    dismiss: () -> Unit,
    save: (Profile) -> Unit,
    startMeeting: (LocalMeetingRequest) -> Unit,
) {
    var room by rememberSaveable { mutableStateOf(roomDraft) }
    var microphone by rememberSaveable { mutableStateOf(profile.microphoneOn) }
    var camera by rememberSaveable { mutableStateOf(profile.cameraOn) }
    val draft = profile.copy(microphoneOn = microphone, cameraOn = camera)
    val launchesMeeting = action == MeetingAction.Quick || action == MeetingAction.Join
    EditorDialog(
        title = action.label, canSave = action != MeetingAction.Join || room.isNotBlank(),
        dismiss = dismiss,
        save = {
            if (launchesMeeting) {
                val localRoom = if (action == MeetingAction.Quick) kotlin.random.Random.nextInt(100_000, 1_000_000).toString() else room
                startMeeting(LocalMeetingRequest(localRoom, microphone, camera))
            } else save(draft)
        },
        saveLabel = if (launchesMeeting) R.string.start_local_meeting else R.string.done,
    ) {
        if (action == MeetingAction.Join) {
            OutlinedTextField(
                value = room, onValueChange = { room = it.filter { c -> c in '0'..'9' }.take(12) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                label = { Text(stringResource(R.string.meeting_number)) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Text(
            stringResource(
                when (action) {
                    MeetingAction.Preferences -> R.string.preferences_note
                    MeetingAction.Join -> R.string.join_service_hint
                    else -> R.string.meeting_service_hint
                },
            ),
            style = MaterialTheme.typography.bodyMedium,
        )
        MeetingPreferences(draft, onChange = {
            microphone = it.microphoneOn
            camera = it.cameraOn
        })
    }
}
