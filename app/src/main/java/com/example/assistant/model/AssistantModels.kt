package com.example.assistant.model

enum class AssistantState {
    IDLE,
    LISTENING,
    PROCESSING,
    SPEAKING
}

enum class AssistantActionType {
    CONVERSATION,
    SET_ALARM,
    SET_TIMER,
    WEB_SEARCH,
    OPEN_URL,
    DIAL_PHONE,
    SEND_MESSAGE,
    CALENDAR_EVENT,
    DEVICE_SETTINGS
}

data class AssistantAction(
    val type: AssistantActionType,
    val label: String,
    val queryOrTarget: String,
    val secondaryParam: String = "",
    val executed: Boolean = false
)

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val action: AssistantAction? = null,
    val isStreaming: Boolean = false
)
