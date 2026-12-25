package csd.elyric.insync.feature.profile

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import csd.elyric.insync.R
import csd.elyric.insync.data.Profile
import csd.elyric.insync.ui.components.EditorDialog
import csd.elyric.insync.ui.components.MeetingPreferences
import csd.elyric.insync.ui.components.MessageDialog
import csd.elyric.insync.ui.components.Page
import csd.elyric.insync.ui.components.Section

@Composable
fun ProfileScreen(profile: Profile, saveProfile: (Profile) -> Unit) {
    var editing by rememberSaveable { mutableStateOf(false) }
    var about by rememberSaveable { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val editLabel = stringResource(R.string.edit_profile)
    Page(R.string.profile) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Section {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
                        .clickable { editing = true }.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Image(painterResource(R.drawable.avatar), null, Modifier.size(68.dp).clip(CircleShape))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            profile.nickname.ifBlank { stringResource(R.string.local_user) },
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            stringResource(R.string.profile_local),
                            color = colors.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    Icon(painterResource(R.drawable.ic_edit), editLabel, Modifier.size(20.dp), tint = colors.primary)
                }
            }
            Section {
                Text(
                    stringResource(R.string.preferences),
                    Modifier.padding(start = 18.dp, top = 18.dp, bottom = 6.dp),
                    style = MaterialTheme.typography.titleMedium,
                )
                MeetingPreferences(profile, saveProfile, Modifier.padding(horizontal = 18.dp, vertical = 6.dp))
            }
            Section {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
                        .clickable { about = true }.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        Modifier.size(36.dp).background(colors.primaryContainer, RoundedCornerShape(11.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(painterResource(R.drawable.ic_brand), null, Modifier.size(23.dp), tint = colors.primary)
                    }
                    Text(stringResource(R.string.about_app), Modifier.weight(1f))
                    Icon(painterResource(R.drawable.ic_right), null, Modifier.size(18.dp), tint = colors.onSurfaceVariant)
                }
            }
        }
    }
    if (editing) {
        var name by rememberSaveable { mutableStateOf(profile.nickname) }
        EditorDialog(
            title = R.string.edit_profile,
            canSave = name.isNotBlank(),
            dismiss = { editing = false },
            save = {
                saveProfile(profile.copy(nickname = name.trim()))
                editing = false
            },
        ) {
            OutlinedTextField(
                name, { if (it.length <= 24) name = it },
                label = { Text(stringResource(R.string.my_nickname)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
    if (about) MessageDialog(stringResource(R.string.about_app), stringResource(R.string.about_text)) {
        about = false
    }
}
