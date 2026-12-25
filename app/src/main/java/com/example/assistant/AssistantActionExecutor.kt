package com.example.assistant

import android.app.SearchManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.Settings
import android.util.Log
import com.example.assistant.model.AssistantAction
import com.example.assistant.model.AssistantActionType

private const val TAG = "AssistantActionExec"

object AssistantActionExecutor {

    fun execute(context: Context, action: AssistantAction): Boolean {
        val intent = when (action.type) {
            AssistantActionType.CONVERSATION -> return false
            AssistantActionType.SET_ALARM -> buildSetAlarmIntent(action)
            AssistantActionType.SET_TIMER -> buildSetTimerIntent(action)
            AssistantActionType.WEB_SEARCH -> buildWebSearchIntent(action.queryOrTarget)
            AssistantActionType.OPEN_URL -> buildOpenUrlIntent(action.queryOrTarget)
            AssistantActionType.DIAL_PHONE -> buildDialIntent(action.queryOrTarget)
            AssistantActionType.SEND_MESSAGE -> buildSmsIntent(action.queryOrTarget, action.secondaryParam)
            AssistantActionType.CALENDAR_EVENT -> buildCalendarIntent(action)
            AssistantActionType.DEVICE_SETTINGS -> buildSettingsIntent(action.queryOrTarget)
        } ?: return false

        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            true
        } catch (e: ActivityNotFoundException) {
            Log.w(TAG, "No activity found to handle ${action.type}: ${action.queryOrTarget}", e)
            if (action.type == AssistantActionType.WEB_SEARCH) {
                val fallbackUrl = "https://www.google.com/search?q=${Uri.encode(action.queryOrTarget)}"
                return try {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUrl))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                    true
                } catch (inner: Exception) {
                    Log.e(TAG, "Fallback web search also failed", inner)
                    false
                }
            }
            false
        } catch (e: Exception) {
            Log.e(TAG, "Failed to execute action ${action.type}", e)
            false
        }
    }

    private fun buildSetAlarmIntent(action: AssistantAction): Intent? {
        val match = Regex("(\\d{1,2})[:hH.](\\d{2})").find(action.queryOrTarget)
        val hour = match?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 23) ?: 7
        val minute = match?.groupValues?.getOrNull(2)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
        return Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour)
            putExtra(AlarmClock.EXTRA_MINUTES, minute)
            if (action.secondaryParam.isNotBlank()) {
                putExtra(AlarmClock.EXTRA_MESSAGE, action.secondaryParam)
            }
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        }
    }

    private fun buildSetTimerIntent(action: AssistantAction): Intent {
        val digits = Regex("\\d+").find(action.queryOrTarget)?.value?.toIntOrNull()
        val seconds = (digits ?: 60).coerceAtLeast(1)
        return Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, seconds)
            if (action.secondaryParam.isNotBlank()) {
                putExtra(AlarmClock.EXTRA_MESSAGE, action.secondaryParam)
            }
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        }
    }

    private fun buildWebSearchIntent(query: String): Intent {
        return Intent(Intent.ACTION_WEB_SEARCH).apply {
            putExtra(SearchManager.QUERY, query)
        }
    }

    private fun buildOpenUrlIntent(rawUrl: String): Intent {
        val normalized = if (rawUrl.startsWith("http://") || rawUrl.startsWith("https://")) {
            rawUrl
        } else {
            "https://$rawUrl"
        }
        return Intent(Intent.ACTION_VIEW, Uri.parse(normalized))
    }

    private fun buildDialIntent(target: String): Intent {
        val sanitized = target.filter { it.isDigit() || it == '+' || it == '*' || it == '#' }
        return Intent(Intent.ACTION_DIAL, Uri.parse("tel:$sanitized"))
    }

    private fun buildSmsIntent(target: String, body: String): Intent {
        val sanitized = target.filter { it.isDigit() || it == '+' }
        return Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$sanitized")).apply {
            if (body.isNotBlank()) {
                putExtra("sms_body", body)
            }
        }
    }

    private fun buildCalendarIntent(action: AssistantAction): Intent {
        val title = action.secondaryParam.ifBlank { action.queryOrTarget.ifBlank { "Recordatorio Aura Voz" } }
        return Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, title)
        }
    }

    private fun buildSettingsIntent(target: String): Intent {
        val lower = target.lowercase()
        val actionName = when {
            "wifi" in lower || "wi-fi" in lower || "red" in lower -> Settings.ACTION_WIFI_SETTINGS
            "bluetooth" in lower -> Settings.ACTION_BLUETOOTH_SETTINGS
            "pantalla" in lower || "brillo" in lower || "display" in lower -> Settings.ACTION_DISPLAY_SETTINGS
            "sonido" in lower || "volumen" in lower || "sound" in lower -> Settings.ACTION_SOUND_SETTINGS
            "asistente" in lower || "voz" in lower -> Settings.ACTION_VOICE_INPUT_SETTINGS
            else -> Settings.ACTION_SETTINGS
        }
        return Intent(actionName)
    }
}
