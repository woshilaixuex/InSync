package csd.elyric.insync

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import csd.elyric.insync.data.Friend
import csd.elyric.insync.data.Meeting
import csd.elyric.insync.data.Profile
import csd.elyric.insync.data.Workspace
import csd.elyric.insync.data.workspaceStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.IOException

class InSyncViewModel(application: Application) : AndroidViewModel(application) {
    private val store = application.workspaceStore
    private val _storageError = MutableStateFlow(false)
    val storageError = _storageError.asStateFlow()
    fun dismissStorageError() { _storageError.value = false }

    val workspace = store.data.catch { error ->
        if (error !is IOException) throw error
        _storageError.value = true
        emit(Workspace())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun saveProfile(profile: Profile) = update { copy(profile = profile) }
    fun saveFriend(friend: Friend) = update { withFriend(friend) }
    fun removeFriend(id: String) = update { copy(friends = friends.filterNot { it.id == id }) }
    fun saveMeeting(meeting: Meeting) = update { withMeeting(meeting) }
    fun removeMeeting(id: String) = update { copy(meetings = meetings.filterNot { it.id == id }) }

    private fun update(change: Workspace.() -> Workspace) {
        viewModelScope.launch {
            try {
                store.updateData { it.change() }
            } catch (_: IOException) {
                _storageError.value = true
            }
        }
    }
}
