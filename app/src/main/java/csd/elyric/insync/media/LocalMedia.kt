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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.log10
import kotlin.math.roundToInt

/** 16-bit PCM power relative to full scale. -60 dBFS is the bottom of the meter. */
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

/** Only the level leaves this worker. The PCM buffer is reused and never persisted. */
internal suspend fun captureMicrophone(context: Context, onLevel: (Int) -> Unit) = withContext(Dispatchers.IO) {
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
        throw SecurityException("Microphone permission revoked")
    }
    val rate = 16_000
    val channel = AudioFormat.CHANNEL_IN_MONO
    val encoding = AudioFormat.ENCODING_PCM_16BIT
    val minimumBytes = AudioRecord.getMinBufferSize(rate, channel, encoding)
    check(minimumBytes > 0) { "Audio input format unavailable" }
    val buffer = ShortArray(rate / 10)
    val recorder = AudioRecord(
        MediaRecorder.AudioSource.MIC, rate, channel, encoding,
        maxOf(minimumBytes, buffer.size * Short.SIZE_BYTES * 2),
    )
    try {
        check(recorder.state == AudioRecord.STATE_INITIALIZED)
        recorder.startRecording()
        check(recorder.recordingState == AudioRecord.RECORDSTATE_RECORDING)
        while (currentCoroutineContext().isActive) {
            val count = recorder.read(buffer, 0, buffer.size, AudioRecord.READ_BLOCKING)
            check(count > 0) { "Audio input stopped ($count)" }
            val level = pcmDbfs(buffer, count)
            withContext(Dispatchers.Main.immediate) { onLevel(level) }
        }
    } finally {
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
