package csd.elyric.insync

import csd.elyric.insync.data.Friend
import csd.elyric.insync.data.Meeting
import csd.elyric.insync.data.Profile
import csd.elyric.insync.data.Workspace
import csd.elyric.insync.data.ProfileSerializer
import csd.elyric.insync.data.StoredProfile
import csd.elyric.insync.feature.meeting.nextSlot
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.time.LocalDateTime

class WorkspaceTest {
    private val friend = Friend("a", "小林", "Lin01")
    private val meeting = Meeting("1", "组会", 100, 630)

    @Test
    fun contactSearchTrimsWhitespaceAndMatchesEitherField() {
        val contacts = Workspace().withFriend(friend).withFriend(Friend("b", "另一位", "two"))
        assertEquals(listOf(friend), contacts.searchFriends("  liN0  "))
        assertEquals(listOf(friend), contacts.searchFriends("林"))
        assertTrue(contacts.searchFriends("none").isEmpty())
        assertEquals(2, contacts.searchFriends("").size)
    }

    @Test
    fun editFriendReplacesOriginalRecord() {
        val updated = friend.copy(name = "林同学")
        assertEquals(listOf(updated), Workspace().withFriend(friend).withFriend(updated).friends)
    }

    @Test
    fun editingAnAppointmentMovesItAndKeepsTheAgendaSorted() {
        val earlier = meeting.copy(id = "2", minuteOfDay = 515)
        val agenda = Workspace().withMeeting(meeting).withMeeting(earlier)
        assertEquals(listOf(earlier, meeting), agenda.meetingsOn(100))
        val moved = meeting.copy(epochDay = 101)
        val edited = agenda.withMeeting(moved)
        assertEquals(listOf(earlier), edited.meetingsOn(100))
        assertEquals(listOf(moved), edited.meetingsOn(101))
    }

    @Test
    fun defaultSlotCrossesMidnightButHonorsExplicitlySelectedDay() {
        val now = LocalDateTime.parse("2026-12-31T23:56:31")
        assertEquals(LocalDateTime.parse("2027-01-01T00:00"), nextSlot(now.toLocalDate(), now))
        assertEquals(LocalDateTime.parse("2027-01-02T09:00"), nextSlot(now.plusDays(2).toLocalDate(), now))
    }

    @Test
    fun legacyWorkspaceOnlyRestoresAndWritesProfile() = runBlocking {
        val old = """{"profile":{"nickname":"阿蓝","microphoneOn":true},"friends":[{}],"meetings":[{}]}"""
        val saved = ProfileSerializer.readFrom(old.byteInputStream())
        assertEquals(StoredProfile(Profile("阿蓝", microphoneOn = true)), saved)
        val bytes = ByteArrayOutputStream()
        ProfileSerializer.writeTo(saved, bytes)
        assertTrue("friends" !in bytes.toString("UTF-8") && "meetings" !in bytes.toString("UTF-8"))
        assertEquals(saved, ProfileSerializer.readFrom(bytes.toByteArray().inputStream()))
    }
}
