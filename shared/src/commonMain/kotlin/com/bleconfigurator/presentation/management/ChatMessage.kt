package com.bleconfigurator.presentation.management

enum class SendStatus { PENDING, SUCCESS, FAILED }

sealed interface ChatMessage {
    val id: String
    val text: String

    data class Sent(
        override val id: String,
        override val text: String,
        val status: SendStatus
    ) : ChatMessage

    data class Received(
        override val id: String,
        override val text: String
    ) : ChatMessage
}

data class ChatUiState(
    val isConnected: Boolean = false,
    val connectionLabel: String = "Desconectado",
    val messages: List<ChatMessage> = emptyList()
)
