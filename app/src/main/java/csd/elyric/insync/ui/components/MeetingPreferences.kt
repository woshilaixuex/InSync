package csd.elyric.insync.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import csd.elyric.insync.R
import csd.elyric.insync.data.Profile

@Composable
fun MeetingPreferences(profile: Profile, onChange: (Profile) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier) {
        Option(R.drawable.ic_mic, R.string.enable_mic, profile.microphoneOn) {
            onChange(profile.copy(microphoneOn = it))
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Option(R.drawable.ic_meeting, R.string.enable_camera, profile.cameraOn) {
            onChange(profile.copy(cameraOn = it))
        }
    }
}

@Composable
private fun Option(@DrawableRes icon: Int, @StringRes label: Int, enabled: Boolean, change: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).toggleable(enabled, role = Role.Switch, onValueChange = change),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(painterResource(icon), null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(stringResource(label), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked = enabled, onCheckedChange = null)
    }
}
