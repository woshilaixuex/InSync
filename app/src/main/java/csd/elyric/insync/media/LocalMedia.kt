package csd.elyric.insync.media

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.camera.core.CameraSelector
import androidx.camera.core.CameraState
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Observer
import androidx.lifecycle.compose.LocalLifecycleOwner
import csd.elyric.insync.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.log10
import kotlin.math.roundToInt

/** 计算 16 位 PCM 相对于满刻度的电平，电平表下限为 -60 dBFS。 */
internal fun pcmDbfs(samples: ShortArray, length: Int = samples.size): Int {
    val count = length.coerceIn(0, samples.size)
    if (count == 0) return -60
    var sumSquares = 0.0
    for (index in 0 until count) {
        val sample = samples[index] / 32768.0
        sumSquares += sample * sample
    }
    val power = sumSquares / count
    if (power <= 0.000001) return -60
    return (10 * log10(power)).roundToInt().coerceIn(-60, 0)
}

/** 每帧回放 20 毫秒的麦克风音频，每秒最多更新 10 次输入电平。 */
internal suspend fun captureMicrophone(
    context: Context,
    tuning: () -> AudioTuning,
    onEffects: (Map<VoiceEffect, EffectState>) -> Unit,
    onLevel: (Int) -> Unit,
) = withContext(Dispatchers.IO) {
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
        throw SecurityException("Microphone permission revoked")
    }
    val rate = 16_000
    val channel = AudioFormat.CHANNEL_IN_MONO
    val encoding = AudioFormat.ENCODING_PCM_16BIT
    val minimumBytes = AudioRecord.getMinBufferSize(rate, channel, encoding)
    check(minimumBytes > 0) { "Audio input format unavailable" }
    val buffer = ShortArray(rate / 50)
    val recorder = AudioRecord(
        MediaRecorder.AudioSource.MIC, rate, channel, encoding,
        maxOf(minimumBytes, buffer.size * Short.SIZE_BYTES * 2),
    )
    var effects: VoiceEffects? = null
    try {
        check(recorder.state == AudioRecord.STATE_INITIALIZED)
        if (BuildConfig.SHOW_MEETING_DIAGNOSTICS) effects = VoiceEffects(recorder.audioSessionId)
        var volume = tuning().volume
        var enabled: Set<VoiceEffect>? = null
        PcmVoiceOutput(rate, volume).use { output ->
            recorder.startRecording()
            check(recorder.recordingState == AudioRecord.RECORDSTATE_RECORDING)
            var samplesUntilMeter = 0
            while (currentCoroutineContext().isActive) {
                // 在音频线程按帧应用改动，拖动音量滑杆时无需重启录音或重新配置音效。
                val settings = tuning()
                if (effects != null && enabled != settings.enabled) {
                    enabled = settings.enabled
                    val states = effects.configure(settings.enabled)
                    launch(Dispatchers.Main.immediate) { onEffects(states) }
                }
                if (volume != settings.volume) {
                    volume = settings.volume
                    output.setVolume(volume)
                }
                val count = recorder.read(buffer, 0, buffer.size, AudioRecord.READ_BLOCKING)
                check(count > 0) { "Audio input stopped ($count)" }
                output.write(buffer, count)
                samplesUntilMeter -= count
                if (samplesUntilMeter <= 0) {
                    val level = pcmDbfs(buffer, count)
                    launch(Dispatchers.Main.immediate) { onLevel(level) }
                    samplesUntilMeter = rate / 10
                }
            }
        }
    } finally {
        effects?.close()
        recorder.release()
    }
}

internal data class LiveCamera(val front: Boolean, val canFlip: Boolean)

@Composable
internal fun LocalCameraPreview(
    preferFront: Boolean,
    onStreaming: (LiveCamera?) -> Unit,
    onError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val streamChanged = rememberUpdatedState(onStreaming)
    val failed = rememberUpdatedState(onError)
    val view = remember(context) {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    AndroidView(factory = { view }, modifier = modifier)
    DisposableEffect(view, owner, preferFront) {
        var disposed = false
        var detach: (() -> Unit)? = null
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            if (disposed) return@addListener
            try {
                val provider = future.get()
                val hasFront = provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)
                val hasBack = provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)
                check(hasFront || hasBack)
                val front = hasFront && (preferFront || !hasBack)
                val selector = if (front) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
                val preview = Preview.Builder().build()
                preview.setSurfaceProvider(view.surfaceProvider)
                val camera = provider.bindToLifecycle(owner, selector, preview)
                val state = camera.cameraInfo.cameraState
                val errors = Observer<CameraState> { if (it.error != null) failed.value() }
                val stream = Observer<PreviewView.StreamState> {
                    streamChanged.value(
                        if (it == PreviewView.StreamState.STREAMING) LiveCamera(front, hasFront && hasBack)
                        else null,
                    )
                }
                detach = {
                    state.removeObserver(errors)
                    view.previewStreamState.removeObserver(stream)
                    provider.unbind(preview)
                }
                state.observe(owner, errors)
                view.previewStreamState.observe(owner, stream)
            } catch (_: Exception) {
                failed.value()
            }
        }, ContextCompat.getMainExecutor(context))
        onDispose {
            disposed = true
            detach?.invoke()
        }
    }
}
