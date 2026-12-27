package csd.elyric.insync

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import csd.elyric.insync.data.Friend
import csd.elyric.insync.data.ListStatus
import csd.elyric.insync.data.Meeting
import csd.elyric.insync.data.Profile
import csd.elyric.insync.data.StoredProfile
import csd.elyric.insync.data.Workspace
import csd.elyric.insync.data.profileStore
import csd.elyric.insync.network.WorkspaceApi
import csd.elyric.insync.network.createRetrofit
import csd.elyric.insync.network.networkRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.Response
import java.io.IOException

class InSyncViewModel(application: Application) : AndroidViewModel(application) {
    private val store = application.profileStore
    private val configured = BuildConfig.MOCK_NETWORK || BuildConfig.API_BASE_URL.isNotEmpty()
    private val api by lazy { createRetrofit(application).create(WorkspaceApi::class.java) }
    private val initialStatus = if (configured) ListStatus.Idle else ListStatus.Unconfigured
    private val _workspace = MutableStateFlow(
        Workspace(friendsStatus = initialStatus, meetingsStatus = initialStatus),
    )
    val workspace = _workspace.asStateFlow()
    private val _error = MutableStateFlow<Int?>(null)
    val error = _error.asStateFlow()
    fun dismissError() { _error.value = null }

    init {
        viewModelScope.launch {
            store.data.catch { error ->
                if (error !is IOException) throw error
                _error.value = R.string.storage_error
            }.collectLatest { saved ->
                val profile = saved?.profile ?: if (configured) {
                    try {
                        networkRequest { api.profile() }
                    } catch (_: IOException) {
                        null
                    }
                } else null
                _workspace.update { it.copy(profile = profile ?: Profile()) }
            }
        }
    }

    fun saveProfile(profile: Profile) {
        viewModelScope.launch {
            try {
                store.updateData { StoredProfile(profile) }
            } catch (_: IOException) {
                _error.value = R.string.storage_error
            }
        }
    }

    fun loadFriends() = request(ListKind.Friends, { friends() }) { copy(friends = it.orEmpty()) }
    fun loadMeetings() = request(ListKind.Meetings, { meetings() }) { copy(meetings = it.orEmpty()) }

    fun saveFriend(friend: Friend) = request(ListKind.Friends, { saveFriend(friend.id, friend) }, true) {
        withFriend(friend)
    }

    fun removeFriend(id: String) = request(ListKind.Friends, { this.removeFriend(id) }, true) {
        copy(friends = friends.filterNot { it.id == id })
    }

    fun saveMeeting(meeting: Meeting) = request(ListKind.Meetings, { saveMeeting(meeting.id, meeting) }, true) {
        withMeeting(meeting)
    }

    fun removeMeeting(id: String) = request(ListKind.Meetings, { this.removeMeeting(id) }, true) {
        copy(meetings = meetings.filterNot { it.id == id })
    }

    private enum class ListKind { Friends, Meetings }

    private fun <T> request(
        kind: ListKind,
        call: suspend WorkspaceApi.() -> Response<T>,
        writing: Boolean = false,
        applyResult: Workspace.(T?) -> Workspace,
    ) {
        val friends = kind == ListKind.Friends
        val status = if (friends) workspace.value.friendsStatus else workspace.value.meetingsStatus
        if (writing && status != ListStatus.Ready) return
        if (!writing && status != ListStatus.Idle && status != ListStatus.Failed) return

        fun Workspace.withStatus(next: ListStatus) =
            if (friends) copy(friendsStatus = next) else copy(meetingsStatus = next)

        _workspace.update { it.withStatus(if (writing) ListStatus.Saving else ListStatus.Loading) }
        viewModelScope.launch {
            try {
                val result = networkRequest { api.call() }
                _workspace.update { it.applyResult(result).withStatus(ListStatus.Ready) }
            } catch (_: IOException) {
                if (writing) _error.value = R.string.write_error
                _workspace.update { it.withStatus(if (writing) ListStatus.Ready else ListStatus.Failed) }
            }
        }
    }
}
