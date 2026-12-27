package csd.elyric.insync.feature.meeting

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import csd.elyric.insync.R
import csd.elyric.insync.media.AudioTuning
import csd.elyric.insync.media.EffectState
import csd.elyric.insync.media.VoiceEffect
import kotlin.math.roundToInt

@Composable
internal fun AudioSettingsDialog(
    tuning: AudioTuning,
    states: Map<VoiceEffect, EffectState>,
    microphone: Boolean,
    onChange: (AudioTuning) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.audio_settings)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    stringResource(if (microphone) R.string.tuning_live else R.string.tuning_pending),
                    style = MaterialTheme.typography.bodySmall,
                )
                VoiceEffect.entries.forEach { type ->
                    val label = when (type) {
                        VoiceEffect.AEC -> R.string.audio_aec
                        VoiceEffect.NS -> R.string.audio_ns
                        VoiceEffect.AGC -> R.string.audio_agc
                    }
                    val status = states[type]
                    val checked = type in tuning.enabled
                    val available = status != EffectState.Unsupported && status != EffectState.Unavailable &&
                        status != EffectState.NoControl
                    Row(
                        Modifier.fillMaxWidth().toggleable(
                            value = checked, enabled = available, role = Role.Switch,
                            onValueChange = { enabled ->
                                val next = if (enabled) tuning.enabled + type else tuning.enabled - type
                                onChange(tuning.copy(enabled = next))
                            },
                        ).padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(label), style = MaterialTheme.typography.titleSmall)
                            if (status != null) {
                                Text(
                                    stringResource(status.label()),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (status == EffectState.Failed) MaterialTheme.colorScheme.error
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Switch(checked = checked, onCheckedChange = null, enabled = available)
                    }
                }
                HorizontalDivider(Modifier.padding(vertical = 10.dp))
                val volume = stringResource(R.string.monitor_volume)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(volume, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                    Text("${(tuning.volume * 100).roundToInt()}%", color = MaterialTheme.colorScheme.primary)
                }
                Slider(
                    value = tuning.volume,
                    onValueChange = { onChange(tuning.copy(volume = it)) },
                    modifier = Modifier.semantics { contentDescription = volume },
                )
                Text(stringResource(R.string.monitor_hint), style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.done)) } },
        dismissButton = {
            TextButton(onClick = { onChange(AudioTuning()) }) { Text(stringResource(R.string.reset_audio)) }
        },
    )
}

private fun EffectState.label() = when (this) {
    EffectState.Enabled -> R.string.effect_enabled
    EffectState.Disabled -> R.string.effect_disabled
    EffectState.Unsupported -> R.string.effect_unsupported
    EffectState.Unavailable -> R.string.effect_unavailable
    EffectState.NoControl -> R.string.effect_no_control
    EffectState.Failed -> R.string.effect_failed
}
