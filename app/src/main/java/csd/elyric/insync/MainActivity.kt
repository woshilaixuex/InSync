package csd.elyric.insync

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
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
                val error by model.error.collectAsStateWithLifecycle()
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    InSyncApp(
                        workspace = workspace,
                        saveProfile = model::saveProfile,
                        saveFriend = model::saveFriend,
                        removeFriend = model::removeFriend,
                        saveMeeting = model::saveMeeting,
                        removeMeeting = model::removeMeeting,
                        loadFriends = model::loadFriends,
                        loadMeetings = model::loadMeetings,
                    )
                    error?.let { message ->
                        MessageDialog(stringResource(R.string.app_name), stringResource(message)) {
                            model.dismissError()
                        }
                    }
                }
            }
        }
    }
}
