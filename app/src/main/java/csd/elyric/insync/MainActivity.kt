package csd.elyric.insync

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import csd.elyric.insync.ui.components.MessageDialog
import csd.elyric.insync.ui.theme.InSyncTheme

class MainActivity : ComponentActivity() {
    private val model: InSyncViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            InSyncTheme {
                val workspace by model.workspace.collectAsStateWithLifecycle()
                val error by model.storageError.collectAsStateWithLifecycle()
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    val data = workspace
                    if (data == null) {
                        Box(contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    } else {
                        InSyncApp(
                            workspace = data,
                            saveProfile = model::saveProfile,
                            saveFriend = model::saveFriend,
                            removeFriend = model::removeFriend,
                            saveMeeting = model::saveMeeting,
                            removeMeeting = model::removeMeeting,
                        )
                    }
                    if (error) {
                        MessageDialog(stringResource(R.string.app_name), stringResource(R.string.storage_error)) {
                            model.dismissStorageError()
                        }
                    }
                }
            }
        }
    }
}
