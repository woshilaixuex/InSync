package csd.elyric.insync.feature.friends

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import csd.elyric.insync.R
import csd.elyric.insync.data.Friend
import csd.elyric.insync.data.ListStatus
import csd.elyric.insync.data.Workspace
import csd.elyric.insync.ui.components.EditorDialog
import csd.elyric.insync.ui.components.HeaderAction
import csd.elyric.insync.ui.components.InsetDivider
import csd.elyric.insync.ui.components.ListFeedback
import csd.elyric.insync.ui.components.Page
import java.util.UUID

@Composable
fun FriendsScreen(workspace: Workspace, save: (Friend) -> Unit, remove: (String) -> Unit, retry: () -> Unit) {
    val ready = workspace.friendsStatus == ListStatus.Ready
    var query by rememberSaveable { mutableStateOf("") }
    var adding by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    val friends = remember(workspace.friends, query) { workspace.searchFriends(query) }
    val colors = MaterialTheme.colorScheme
    Page(R.string.friends, actions = {
        HeaderAction(R.drawable.ic_friend_add, R.string.add_friend, enabled = ready) { adding = true }
    }) {
        TextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(stringResource(R.string.search_friend)) },
            leadingIcon = { Icon(painterResource(R.drawable.ic_search), null, Modifier.size(21.dp)) },
            trailingIcon = if (query.isEmpty()) null else {
                {
                    IconButton(onClick = { query = "" }) {
                        Icon(painterResource(R.drawable.ic_close), stringResource(R.string.clear_search))
                    }
                }
            },
            shape = RoundedCornerShape(16.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = colors.surface,
                unfocusedContainerColor = colors.surface,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
            ),
        )
        Row(
            Modifier.padding(top = 24.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.contacts_title), style = MaterialTheme.typography.titleMedium)
            if (ready) Text(friends.size.toString(), color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
        if (!ready) {
            ListFeedback(workspace.friendsStatus, R.string.loading_friends, retry)
        } else if (friends.isEmpty()) {
            LazyColumn(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                item {
                    Spacer(Modifier.height(54.dp))
                    Image(painterResource(R.drawable.empty_friends), null, Modifier.width(162.dp).height(116.dp))
                    Spacer(Modifier.height(16.dp))
                    val noMatch = query.isNotBlank()
                    Text(
                        stringResource(if (noMatch) R.string.no_results else R.string.friends_empty),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (!noMatch) {
                        Text(
                            stringResource(R.string.friends_empty_tip),
                            Modifier.padding(top = 6.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    Button(
                        onClick = { if (noMatch) query = "" else adding = true },
                        modifier = Modifier.padding(vertical = 22.dp),
                    ) { Text(stringResource(if (noMatch) R.string.clear_search else R.string.add_friend)) }
                }
            }
        } else {
            LazyColumn(
                Modifier.padding(bottom = 12.dp).clip(RoundedCornerShape(20.dp)).background(colors.surface),
            ) {
                itemsIndexed(friends, key = { _, friend -> friend.id }) { index, friend ->
                    if (index != 0) InsetDivider()
                    FriendRow(friend) { editingId = friend.id }
                }
            }
        }
    }
    val editing = workspace.friends.find { it.id == editingId }
    if (ready && (adding || editing != null)) {
        fun close() {
            adding = false
            editingId = null
        }
        FriendEditor(
            editing, workspace.friends,
            dismiss = ::close,
            onSave = {
                save(it)
                query = ""
                close()
            },
            onRemove = {
                remove(it)
                close()
            },
        )
    }
}

@Composable
private fun FriendRow(friend: Friend, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        val teal = friend.name.hashCode() % 2 == 0
        Box(
            Modifier.size(44.dp).background(if (teal) colors.secondaryContainer else colors.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            val initial = friend.name.take(if (friend.name.firstOrNull()?.isHighSurrogate() == true) 2 else 1)
            Text(initial.uppercase(), color = if (teal) colors.secondary else colors.primary, style = MaterialTheme.typography.titleMedium)
        }
        Column(Modifier.weight(1f)) {
            Text(friend.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (friend.account.isNotBlank()) {
                Text(friend.account, color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Icon(painterResource(R.drawable.ic_right), null, Modifier.size(18.dp), tint = colors.onSurfaceVariant)
    }
}

@Composable
private fun FriendEditor(
    editing: Friend?,
    all: List<Friend>,
    dismiss: () -> Unit,
    onSave: (Friend) -> Unit,
    onRemove: (String) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(editing?.name.orEmpty()) }
    var account by rememberSaveable { mutableStateOf(editing?.account.orEmpty()) }
    val duplicate = account.isNotBlank() && all.any {
        it.id != editing?.id && it.account.equals(account.trim(), ignoreCase = true)
    }
    EditorDialog(
        title = if (editing == null) R.string.add_friend else R.string.edit_friend,
        canSave = name.isNotBlank() && !duplicate,
        dismiss = dismiss,
        save = {
            onSave(Friend(editing?.id ?: UUID.randomUUID().toString(), name.trim(), account.trim()))
        },
        delete = editing?.let { { onRemove(it.id) } },
        itemName = editing?.name.orEmpty(),
    ) {
        OutlinedTextField(
            name, { if (it.length <= 32) name = it },
            label = { Text(stringResource(R.string.friend_name)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            account, { if (it.length <= 64) account = it },
            label = { Text(stringResource(R.string.friend_account)) },
            singleLine = true,
            isError = duplicate,
            modifier = Modifier.fillMaxWidth(),
        )
        if (duplicate) Text(stringResource(R.string.duplicate_account), color = MaterialTheme.colorScheme.error)
        Text(stringResource(R.string.local_friends_hint), style = MaterialTheme.typography.bodyMedium)
    }
}
