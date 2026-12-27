package csd.elyric.insync.data

import kotlinx.serialization.Serializable

@Serializable
data class Profile(
    val nickname: String = "",
    val microphoneOn: Boolean = false,
    val cameraOn: Boolean = false,
)

@Serializable
data class Friend(val id: String, val name: String, val account: String)

@Serializable
data class Meeting(
    val id: String,
    val title: String,
    // A local agenda uses the date and wall-clock time selected by the user.
    val epochDay: Long,
    val minuteOfDay: Int,
)

enum class ListStatus { Idle, Loading, Ready, Saving, Failed, Unconfigured }

data class Workspace(
    val profile: Profile = Profile(),
    val friends: List<Friend> = emptyList(),
    val meetings: List<Meeting> = emptyList(),
    val friendsStatus: ListStatus = ListStatus.Ready,
    val meetingsStatus: ListStatus = ListStatus.Ready,
) {
    fun meetingsOn(day: Long) = meetings.filter { it.epochDay == day }.sortedBy { it.minuteOfDay }

    fun searchFriends(query: String): List<Friend> {
        val term = query.trim()
        return friends.filter {
            it.name.contains(term, ignoreCase = true) || it.account.contains(term, ignoreCase = true)
        }
    }

    fun withFriend(friend: Friend) = copy(friends = listOf(friend) + friends.filterNot { it.id == friend.id })
    fun withMeeting(meeting: Meeting) = copy(meetings = meetings.filterNot { it.id == meeting.id } + meeting)
}
