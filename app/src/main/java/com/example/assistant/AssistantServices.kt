package com.example.assistant

import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.service.voice.VoiceInteractionService
import android.service.voice.VoiceInteractionSession
import android.service.voice.VoiceInteractionSessionService
import android.speech.RecognitionService
import android.speech.SpeechRecognizer
import android.util.Log
import com.example.MainActivity

private const val TAG = "AuraAssistantService"

object AssistantContract {
    const val EXTRA_LAUNCHED_FROM_ASSIST = "com.example.extra.LAUNCHED_FROM_ASSIST"
    const val EXTRA_AUTO_LISTEN = "com.example.extra.AUTO_LISTEN"

    fun isAssistLaunchIntent(intent: Intent?): Boolean {
        if (intent == null) return false
        val action = intent.action
        return intent.getBooleanExtra(EXTRA_LAUNCHED_FROM_ASSIST, false) ||
            action == Intent.ACTION_ASSIST ||
            action == Intent.ACTION_VOICE_COMMAND ||
            action == "android.speech.action.VOICE_SEARCH_HANDS_FREE"
    }
}

class AuraVoiceInteractionService : VoiceInteractionService() {
    override fun onReady() {
        super.onReady()
        Log.d(TAG, "AuraVoiceInteractionService ready as system digital assistant.")
    }
}

class AuraVoiceInteractionSessionService : VoiceInteractionSessionService() {
    override fun onNewSession(args: Bundle?): VoiceInteractionSession {
        return AuraVoiceInteractionSession(this)
    }
}

class AuraVoiceInteractionSession(context: Context) : VoiceInteractionSession(context) {
    override fun onShow(args: Bundle?, showFlags: Int) {
        super.onShow(args, showFlags)
        Log.d(TAG, "VoiceInteractionSession onShow flags=$showFlags")
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_ASSIST
            putExtra(AssistantContract.EXTRA_LAUNCHED_FROM_ASSIST, true)
            putExtra(AssistantContract.EXTRA_AUTO_LISTEN, true)
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
            )
        }
        try {
            context.startActivity(launchIntent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to launch MainActivity from VoiceInteractionSession", e)
        } finally {
            finish()
        }
    }
}

class AuraRecognitionService : RecognitionService() {
    override fun onStartListening(recognizerIntent: Intent?, listener: Callback?) {
        // Recognition is orchestrated directly inside MainActivity via SpeechRecognizer;
        // declaring this service satisfies Android's VoiceInteractionServiceInfo contract.
        listener?.error(SpeechRecognizer.ERROR_CLIENT)
    }

    override fun onCancel(listener: Callback?) = Unit

    override fun onStopListening(listener: Callback?) = Unit
}

object DigitalAssistantHelper {
    fun isDefaultDigitalAssistant(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_ASSISTANT)) {
                return roleManager.isRoleHeld(RoleManager.ROLE_ASSISTANT)
            }
        }
        val activeAssistant = Settings.Secure.getString(
            context.contentResolver,
            "assistant"
        ) ?: return false
        val expectedComponent = ComponentName(context, AuraVoiceInteractionService::class.java)
        return activeAssistant == expectedComponent.flattenToString() ||
            activeAssistant.startsWith(context.packageName)
    }

    fun createSetDefaultAssistantIntent(context: Context): Intent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null &&
                roleManager.isRoleAvailable(RoleManager.ROLE_ASSISTANT) &&
                !roleManager.isRoleHeld(RoleManager.ROLE_ASSISTANT)
            ) {
                return roleManager.createRequestRoleIntent(RoleManager.ROLE_ASSISTANT)
            }
        }
        return Intent(Settings.ACTION_VOICE_INPUT_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun createVoiceAssistantSettingsIntent(): Intent {
        return Intent(Settings.ACTION_VOICE_INPUT_SETTINGS)
    }
}
