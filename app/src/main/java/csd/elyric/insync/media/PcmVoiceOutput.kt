package csd.elyric.insync.media

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.Closeable

/** 播放解码后的单声道 PCM16 音频。请在工作线程上创建、写入和关闭播放器，避免并发写入。 */
internal class PcmVoiceOutput(sampleRate: Int, volume: Float = 1f) : Closeable {
    private val track: AudioTrack

    init {
        require(volume in 0f..1f)
        val channel = AudioFormat.CHANNEL_OUT_MONO
        val encoding = AudioFormat.ENCODING_PCM_16BIT
        val minimumBytes = AudioTrack.getMinBufferSize(sampleRate, channel, encoding)
        check(minimumBytes > 0) { "Unsupported voice output format" }
        track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setChannelMask(channel)
                    .setEncoding(encoding)
                    .build(),
            )
            .setTransferMode(AudioTrack.MODE_STREAM)
            .setBufferSizeInBytes(minimumBytes)
            .build()
        try {
            check(track.state == AudioTrack.STATE_INITIALIZED)
            setVolume(volume)
            track.play()
        } catch (error: RuntimeException) {
            track.release()
            throw error
        }
    }

    fun setVolume(volume: Float) {
        require(volume in 0f..1f)
        check(track.setVolume(volume) == AudioTrack.SUCCESS)
    }

    suspend fun write(samples: ShortArray, count: Int = samples.size) {
        writePcm(samples, count) { buffer, offset, length ->
            track.write(buffer, offset, length, AudioTrack.WRITE_BLOCKING)
        }
    }

    override fun close() {
        try {
            if (track.playState == AudioTrack.PLAYSTATE_PLAYING) track.pause()
            track.flush()
        } finally {
            track.release()
        }
    }
}

// 若只写入了部分采样点，下次从第一个未写入的采样点继续，避免重复播放。
internal suspend inline fun writePcm(
    samples: ShortArray,
    count: Int,
    write: (ShortArray, Int, Int) -> Int,
) {
    require(count in 0..samples.size)
    var offset = 0
    while (offset < count) {
        currentCoroutineContext().ensureActive()
        val written = write(samples, offset, count - offset)
        check(written in 1..(count - offset)) { "Voice output stopped ($written)" }
        offset += written
    }
}
