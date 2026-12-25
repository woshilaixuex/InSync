package csd.elyric.insync.data

import android.content.Context
import androidx.datastore.core.CorruptionException
import androidx.datastore.core.Serializer
import androidx.datastore.dataStore
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.io.OutputStream

// One small, device-local workspace until remote accounts are introduced.
val Context.workspaceStore by dataStore(
    fileName = "workspace.json",
    serializer = WorkspaceSerializer,
)

internal object WorkspaceSerializer : Serializer<Workspace> {
    private val json = Json { ignoreUnknownKeys = true }
    override val defaultValue = Workspace()

    override suspend fun readFrom(input: InputStream): Workspace = try {
        json.decodeFromString<Workspace>(input.readBytes().decodeToString())
    } catch (e: SerializationException) {
        throw CorruptionException("Invalid workspace", e)
    }

    override suspend fun writeTo(t: Workspace, output: OutputStream) {
        output.write(json.encodeToString(t).encodeToByteArray())
    }
}
