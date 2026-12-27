package csd.elyric.insync.media

import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.AudioEffect
import android.media.audiofx.AutomaticGainControl
import android.media.audiofx.NoiseSuppressor
import java.io.Closeable
import java.io.Serializable

internal enum class VoiceEffect { AEC, NS, AGC }

internal enum class EffectState { Enabled, Disabled, Unsupported, Unavailable, NoControl, Failed }

internal data class AudioTuning(
    val enabled: Set<VoiceEffect> = setOf(VoiceEffect.AEC, VoiceEffect.NS),
    val volume: Float = 0.35f,
) : Serializable

/** 每次开麦都绑定新的录音会话。某个效果不可用时，其他效果和录音仍能继续。 */
internal class VoiceEffects(sessionId: Int) : Closeable {
    private val effects = mutableMapOf<VoiceEffect, AudioEffect>()
    private val initial = VoiceEffect.entries.associateWith { type ->
        try {
            val supported = when (type) {
                VoiceEffect.AEC -> AcousticEchoCanceler.isAvailable()
                VoiceEffect.NS -> NoiseSuppressor.isAvailable()
                VoiceEffect.AGC -> AutomaticGainControl.isAvailable()
            }
            if (!supported) return@associateWith EffectState.Unsupported
            val effect = when (type) {
                VoiceEffect.AEC -> AcousticEchoCanceler.create(sessionId)
                VoiceEffect.NS -> NoiseSuppressor.create(sessionId)
                VoiceEffect.AGC -> AutomaticGainControl.create(sessionId)
            }
            if (effect != null) effects[type] = effect
            EffectState.Unavailable
        } catch (_: RuntimeException) {
            EffectState.Unavailable
        }
    }

    fun configure(enabled: Set<VoiceEffect>): Map<VoiceEffect, EffectState> =
        initial.mapValues { (type, fallback) ->
            val effect = effects[type] ?: return@mapValues fallback
            val requested = type in enabled
            try {
                when {
                    !effect.hasControl() -> EffectState.NoControl
                    effect.setEnabled(requested) != AudioEffect.SUCCESS -> EffectState.Failed
                    effect.enabled != requested -> EffectState.Failed
                    requested -> EffectState.Enabled
                    else -> EffectState.Disabled
                }
            } catch (_: RuntimeException) {
                EffectState.Failed
            }
        }

    override fun close() {
        effects.values.forEach { effect -> runCatching { effect.release() } }
        effects.clear()
    }
}
