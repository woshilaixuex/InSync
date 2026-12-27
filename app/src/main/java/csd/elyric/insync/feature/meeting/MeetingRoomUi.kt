package csd.elyric.insync.feature.meeting

import android.os.SystemClock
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import csd.elyric.insync.BuildConfig
import csd.elyric.insync.R
import csd.elyric.insync.media.LiveCamera
import csd.elyric.insync.ui.components.BuildVariantContent
import kotlinx.coroutines.delay
import java.util.Locale

private val mint = Color(0xFF65E3C2)
private val secondary = Color(0xFFBDCAE1)
private val overlay = Color(0xA60D1526)

@Composable
internal fun RoomHeader(room: String, openAudioSettings: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.local_meeting), style = MaterialTheme.typography.titleLarge)
            Text(
                stringResource(R.string.meeting_room_number, room), color = secondary,
                style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        RoomTimer()
        if (BuildConfig.SHOW_MEETING_DIAGNOSTICS) {
            IconButton(onClick = openAudioSettings) {
                Icon(
                    painterResource(R.drawable.ic_sliders), stringResource(R.string.audio_settings),
                    modifier = Modifier.size(23.dp), tint = mint,
                )
            }
        }
    }
}

@Composable
private fun RoomTimer() {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val start by rememberSaveable { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    val seconds by produceState(0L, lifecycle, start) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val elapsed = (SystemClock.elapsedRealtime() - start).coerceAtLeast(0)
                value = elapsed / 1000
                delay(1000 - elapsed % 1000)
            }
        }
    }
    val time = formatMeetingTime(seconds)
    val label = stringResource(R.string.meeting_elapsed, time)
    Row(
        Modifier.background(Color(0xFF1D2B39), CircleShape).padding(horizontal = 12.dp, vertical = 7.dp)
            .semantics { contentDescription = label },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Box(Modifier.size(7.dp).background(mint, CircleShape))
        Text(time, color = mint, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.labelLarge)
    }
}

internal fun formatMeetingTime(seconds: Long): String {
    val minutes = seconds / 60
    return if (minutes < 60) "%02d:%02d".format(Locale.ROOT, minutes, seconds % 60)
    else "%d:%02d:%02d".format(Locale.ROOT, minutes / 60, minutes % 60, seconds % 60)
}

@Composable
internal fun ParticipantTile(
    nickname: String,
    microphone: Boolean,
    level: State<Int?>,
    camera: Boolean,
    streaming: LiveCamera?,
    monitoring: Boolean,
    preview: @Composable () -> Unit,
) {
    val name = if (nickname.isBlank()) stringResource(R.string.participant_local)
        else stringResource(R.string.participant_named, nickname)
    BoxWithConstraints(
        Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF223855), Color(0xFF1B2941), Color(0xFF142735)))),
    ) {
        val compact = maxHeight < 250.dp
        preview()
        if (streaming == null) {
            Column(
                Modifier.align(Alignment.Center).padding(horizontal = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Image(
                    painterResource(R.drawable.avatar), null,
                    Modifier.size(if (compact) 64.dp else 112.dp)
                        .drawBehind {
                            val r = size.minDimension / 2
                            drawCircle(Color.White.copy(.075f), r * 1.16f)
                            drawCircle(Color.White.copy(.09f), r * 1.39f, style = Stroke(1.dp.toPx()))
                        }.clip(CircleShape),
                )
                if (!compact) {
                    Text(name, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        stringResource(if (camera) R.string.camera_starting else R.string.camera_off),
                        color = secondary, style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
        Row(
            Modifier.align(Alignment.TopStart).padding(12.dp).background(overlay, CircleShape)
                .padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(painterResource(R.drawable.ic_brand), null, Modifier.size(15.dp), tint = Color(0xFF97BEFF))
            Text(stringResource(R.string.local_only_badge), style = MaterialTheme.typography.labelSmall)
            if (microphone && monitoring && level.value != null) {
                Text(stringResource(R.string.monitor_active), color = mint, style = MaterialTheme.typography.labelSmall)
            }
        }
        Row(
            Modifier.align(Alignment.BottomStart).padding(12.dp)
                .background(overlay, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            InputMeter(microphone, level)
            BuildVariantContent(
                useDebug = BuildConfig.SHOW_MEETING_DIAGNOSTICS,
                debug = {
                    val dbfs = level.value
                    val sound = when {
                        !microphone -> stringResource(R.string.mic_muted)
                        dbfs == null -> stringResource(R.string.audio_meter_waiting)
                        else -> stringResource(R.string.audio_level, dbfs)
                    }
                    val lens = streaming?.let { stringResource(if (it.front) R.string.camera_front else R.string.camera_back) }
                    Text(
                        listOfNotNull("DEBUG", sound, lens).joinToString(" · "),
                        color = Color(0xFFBEDAFF), style = MaterialTheme.typography.labelSmall,
                    )
                },
                release = {
                    val status = if (microphone) stringResource(R.string.microphone_on) else stringResource(R.string.mic_muted)
                    Text(
                        if (streaming == null && !compact) status else "$name · $status",
                        style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                },
            )
        }
    }
}

@Composable
private fun InputMeter(enabled: Boolean, level: State<Int?>) {
    if (!enabled) {
        Icon(painterResource(R.drawable.ic_mic_off), null, Modifier.size(17.dp), tint = Color(0xFFFF9B9F))
        return
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier.height(18.dp),
    ) {
        val volume = ((level.value ?: -60) + 60) / 60f
        repeat(5) { index ->
            val scale = 1f - kotlin.math.abs(index - 2) * .29f
            Spacer(Modifier.width(3.dp).height((3f + 15f * volume * scale).dp).background(mint, CircleShape))
        }
    }
}

@Composable
internal fun MeetingControls(
    microphone: Boolean,
    camera: Boolean,
    canFlip: Boolean,
    toggleMicrophone: () -> Unit,
    toggleCamera: () -> Unit,
    flip: () -> Unit,
    leave: () -> Unit,
) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Row(Modifier.widthIn(max = 500.dp).fillMaxWidth().padding(vertical = 14.dp)) {
            Control(
                Modifier.weight(1f), if (microphone) R.drawable.ic_mic else R.drawable.ic_mic_off,
                if (microphone) R.string.mic_live else R.string.mic_unmute,
                if (microphone) R.string.microphone_on else R.string.microphone_off,
                active = microphone, click = toggleMicrophone,
            )
            Control(
                Modifier.weight(1f), if (camera) R.drawable.ic_meeting else R.drawable.ic_video_off,
                if (camera) R.string.camera_stop else R.string.camera_start,
                if (camera) R.string.camera_on else R.string.camera_off,
                active = camera, click = toggleCamera,
            )
            Control(
                Modifier.weight(1f), R.drawable.ic_flip_camera, R.string.camera_switch,
                R.string.flip_camera, enabled = canFlip, click = flip,
            )
            Control(
                Modifier.weight(1f), R.drawable.ic_hangup, R.string.leave_meeting,
                R.string.leave_meeting, end = true, click = leave,
            )
        }
    }
}

@Composable
private fun Control(
    modifier: Modifier,
    @DrawableRes icon: Int,
    @StringRes label: Int,
    @StringRes description: Int,
    active: Boolean = false,
    enabled: Boolean = true,
    end: Boolean = false,
    click: () -> Unit,
) {
    val text = stringResource(description)
    val color = when {
        end -> Color(0xFFEB4956)
        active -> Color(0xFFE3EDFF)
        else -> Color(0xFF263348)
    }
    val tint = if (enabled) Color.White else Color(0xFF8997AC)
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).clickable(enabled, role = Role.Button, onClick = click)
            .semantics { contentDescription = text }.padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Box(Modifier.size(52.dp).background(color, CircleShape), contentAlignment = Alignment.Center) {
            Icon(painterResource(icon), null, Modifier.size(25.dp), tint = if (active) Color(0xFF18418A) else tint)
        }
        Text(stringResource(label), style = MaterialTheme.typography.labelSmall, color = tint)
    }
}
