package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.assistant.AssistantContract
import com.example.assistant.AssistantViewModel
import com.example.assistant.DigitalAssistantHelper
import com.example.assistant.configureAppCheck
import com.example.ui.AuraAssistantScreen
import com.example.ui.theme.AuraVozTheme

class MainActivity : ComponentActivity() {

    private val assistantViewModel: AssistantViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before UI/ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        val launchedAsAssistant = AssistantContract.isAssistLaunchIntent(intent)

        setContent {
            val uiState by assistantViewModel.uiState.collectAsStateWithLifecycle()
            val lifecycleOwner = LocalLifecycleOwner.current

            val micPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { granted ->
                assistantViewModel.refreshSystemStatus(granted)
                if (granted) {
                    assistantViewModel.startVoiceCapture()
                }
            }

            val assistantRoleLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult()
            ) {
                val hasMic = ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                assistantViewModel.refreshSystemStatus(hasMic)
            }

            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        val hasMic = ContextCompat.checkSelfPermission(
                            this@MainActivity,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        assistantViewModel.refreshSystemStatus(hasMic)
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            LaunchedEffect(launchedAsAssistant) {
                val hasMic = ContextCompat.checkSelfPermission(
                    this@MainActivity,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                assistantViewModel.refreshSystemStatus(hasMic)
                if (launchedAsAssistant) {
                    if (hasMic) {
                        assistantViewModel.triggerPowerButtonActivation()
                    } else {
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                }
            }

            AuraVozTheme {
                AuraAssistantScreen(
                    uiState = uiState,
                    onPowerButtonActivate = {
                        assistantViewModel.triggerPowerButtonActivation()
                    },
                    onMicActivate = {
                        assistantViewModel.triggerPowerButtonActivation()
                    },
                    onSubmitText = { text ->
                        assistantViewModel.submitCommand(text)
                    },
                    onToggleVoiceReply = {
                        assistantViewModel.toggleVoiceReply()
                    },
                    onClearChat = {
                        assistantViewModel.clearConversation()
                    },
                    onDismissError = {
                        assistantViewModel.dismissError()
                    },
                    onRequestMicPermission = {
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    onOpenDigitalAssistantSetup = {
                        val roleIntent = DigitalAssistantHelper.createSetDefaultAssistantIntent(this)
                        runCatching { assistantRoleLauncher.launch(roleIntent) }
                    },
                    onOpenSystemVoiceSettings = {
                        runCatching {
                            startActivity(DigitalAssistantHelper.createVoiceAssistantSettingsIntent())
                        }
                    },
                    onExecuteAction = { action ->
                        assistantViewModel.executeMessageAction(action)
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (AssistantContract.isAssistLaunchIntent(intent)) {
            val hasMic = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            assistantViewModel.refreshSystemStatus(hasMic)
            if (hasMic) {
                assistantViewModel.triggerPowerButtonActivation()
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_ASSIST || keyCode == KeyEvent.KEYCODE_VOICE_ASSIST) {
            assistantViewModel.triggerPowerButtonActivation()
            return true
        }
        return super.onKeyDown(keyCode, event)
    }
}
