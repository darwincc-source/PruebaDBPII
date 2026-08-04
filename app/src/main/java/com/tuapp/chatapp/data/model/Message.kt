package com.tuapp.chatapp.data.model

import java.util.Date
import java.util.UUID

data class Message(
    val id: String = UUID.randomUUID().toString(),
    val senderId: String,
    val receiverId: String,
    val content: String,
    val timestamp: Date = Date(),
    val isSentByMe: Boolean
)