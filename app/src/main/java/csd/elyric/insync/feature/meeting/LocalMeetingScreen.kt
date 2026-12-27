package csd.elyric.insync.feature.meeting

import android.Manifest.permission.CAMERA
import android.Manifest.permission.RECORD_AUDIO
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import csd.elyric.insync.BuildConfig
import csd.elyric.insync.R
import csd.elyric.insync.media.AudioTuning
import csd.elyric.insync.media.EffectState
import csd.elyric.insync.media.VoiceEffect
import csd.elyric.insync.media.LiveCamera
import csd.elyric.insync.media.LocalCameraPreview
import csd.elyric.insync.media.captureMicrophone
import kotlinx.coroutines.CancellationException

@Composable
internal fun LocalMeetingScreen(
    room: String,
    nickname: String,
    initialMicrophoneOn: Boolean,
    initialCameraOn: Boolean,
    onLeave: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val state by lifecycle.currentStateAsState()
    val foreground = state == Lifecycle.State.RESUMED
    var microphone by rememberSaveable { mutableStateOf(false) }
    var camera by rememberSaveable { mutableStateOf(false) }
    var front by rememberSaveable { mutableStateOf(true) }
    var initialized by rememberSaveable { mutableStateOf(false) }
    var denied by rememberSaveable { mutableStateOf<Int?>(null) }
    var failure by remember { mutableStateOf<Int?>(null) }
    val level = remember { mutableStateOf<Int?>(null) }
    var tuning by rememberSaveable { mutableStateOf(AudioTuning()) }
    var showAudioSettings by rememberSaveable { mutableStateOf(false) }
    var effectStates by remember { mutableStateOf(emptyMap<VoiceEffect, EffectState>()) }
    var streaming by remember { mutableStateOf<LiveCamera?>(null) }

    fun granted(permission: String) =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    val request = rememberLauncherForActivityResult(RequestMultiplePermissions()) { result ->
        result[RECORD_AUDIO]?.let { microphone = it }
        result[CAMERA]?.let { camera = it }
        denied = when {
            result[RECORD_AUDIO] == false && result[CAMERA] == false -> R.string.permission_both
            result[RECORD_AUDIO] == false -> R.string.permission_mic
            result[CAMERA] == false -> R.string.permission_camera
            else -> null
        }
    }

    fun enable(mic: Boolean = false, video: Boolean = false) {
        val missing = mutableListOf<String>()
        if (mic) {
            microphone = granted(RECORD_AUDIO)
            if (!microphone) missing.add(RECORD_AUDIO)
        }
        if (video) {
            camera = granted(CAMERA)
            if (!camera) missing.add(CAMERA)
        }
        if (missing.isNotEmpty()) request.launch(missing.toTypedArray())
    }

    // 仅在首次入会时应用入会设置，避免旋转屏幕后自动解除手动静音。
    LaunchedEffect(foreground) {
        if (!foreground) {
            streaming = null
            level.value = null
        } else if (!initialized) {
            initialized = true
            enable(initialMicrophoneOn, initialCameraOn)
        } else {
            if (!granted(RECORD_AUDIO)) microphone = false
            if (!granted(CAMERA)) camera = false
        }
    }
    LaunchedEffect(microphone, foreground) {
        level.value = null
        effectStates = emptyMap()
        if (microphone && foreground && granted(RECORD_AUDIO)) {
            try {
                captureMicrophone(
                    context,
                    tuning = { tuning },
                    onEffects = { effectStates = it },
                    onLevel = { level.value = it },
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: RuntimeException) {
                microphone = false
                failure = R.string.microphone_unavailable
            }
        }
    }

    MeetingSystemBars()
    Surface(Modifier.fillMaxSize(), color = Color(0xFF0F1520), contentColor = Color.White) {
        Column(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp),
        ) {
            RoomHeader(room) { showAudioSettings = true }
            Box(Modifier.fillMaxWidth().weight(1f)) {
                ParticipantTile(nickname, microphone, level, camera, streaming, tuning.volume > 0f) {
                    if (foreground && camera && granted(CAMERA)) {
                        key(front) {
                            LocalCameraPreview(
                                preferFront = front,
                                onStreaming = { streaming = it },
                                onError = {
                                    camera = false
                                    streaming = null
                                    failure = R.string.camera_unavailable
                                },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }
            }
            MeetingControls(
                microphone = microphone,
                camera = camera,
                canFlip = streaming?.canFlip == true,
                toggleMicrophone = {
                    if (microphone) microphone = false else enable(mic = true)
                },
                toggleCamera = {
                    streaming = null
                    if (camera) camera = false else enable(video = true)
                },
                flip = {
                    front = !front
                    streaming = null
                },
                leave = onLeave,
            )
        }
    }

    val message = denied ?: failure
    if (BuildConfig.SHOW_MEETING_DIAGNOSTICS && showAudioSettings && message == null) {
        AudioSettingsDialog(
            tuning = tuning,
            states = effectStates,
            microphone = microphone,
            onChange = { tuning = it },
            onDismiss = { showAudioSettings = false },
        )
    }
    if (message != null) {
        fun dismiss() {
            denied = null
            failure = null
        }
        AlertDialog(
            onDismissRequest = ::dismiss,
            text = { Text(stringResource(message), style = MaterialTheme.typography.bodyLarge) },
            confirmButton = {
                if (denied != null) {
                    TextButton(onClick = {
                        dismiss()
                        context.startActivity(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")),
                        )
                    }) { Text(stringResource(R.string.app_settings)) }
                } else {
                    TextButton(onClick = ::dismiss) { Text(stringResource(R.string.ok)) }
                }
            },
            dismissButton = {
                if (denied != null) TextButton(onClick = ::dismiss) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun MeetingSystemBars() {
    val window = (LocalContext.current as? Activity)?.window ?: return
    DisposableEffect(window) {
        val bars = WindowCompat.getInsetsController(window, window.decorView)
        val status = bars.isAppearanceLightStatusBars
        val navigation = bars.isAppearanceLightNavigationBars
        bars.isAppearanceLightStatusBars = false
        bars.isAppearanceLightNavigationBars = false
        onDispose {
            bars.isAppearanceLightStatusBars = status
            bars.isAppearanceLightNavigationBars = navigation
        }
    }
}
