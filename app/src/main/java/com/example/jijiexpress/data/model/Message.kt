package com.example.jijiexpress.data.model

data class Message(
    val id: String = "",
    val sender: String = "",
    val content: String = "",
    val timestamp: Long = 0L,
    val senderType: String = "user",
    val isRead: Boolean = false
)