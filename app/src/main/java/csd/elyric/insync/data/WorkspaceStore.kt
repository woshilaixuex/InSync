package csd.elyric.insync.data

import android.content.Context
import androidx.datastore.core.CorruptionException
import androidx.datastore.core.Serializer
import androidx.datastore.dataStore
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.io.OutputStream

// Keep the old envelope so existing nicknames and preferences survive the upgrade.
@Serializable
internal data class StoredProfile(val profile: Profile = Profile())

internal val Context.profileStore by dataStore(
    fileName = "workspace.json",
    serializer = ProfileSerializer,
)

internal object ProfileSerializer : Serializer<StoredProfile?> {
    private val json = Json { ignoreUnknownKeys = true }
    override val defaultValue: StoredProfile? = null

    override suspend fun readFrom(input: InputStream): StoredProfile = try {
        json.decodeFromString<StoredProfile>(input.readBytes().decodeToString())
    } catch (e: SerializationException) {
        throw CorruptionException("Invalid profile", e)
    }

    override suspend fun writeTo(t: StoredProfile?, output: OutputStream) {
        output.write(json.encodeToString(requireNotNull(t)).encodeToByteArray())
    }
}
