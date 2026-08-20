package com.example.data.model

import com.google.firebase.database.IgnoreExtraProperties

@IgnoreExtraProperties
data class ChatMessage(
    val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val receiverId: String = "",
    val text: String = "",
    val mediaType: String = "text", // "text", "image", "video", "audio"
    val mediaUrl: String = "",
    val timestamp: Long = System.currentTimeMillis()
) {
    fun toMap(): Map<String, Any> {
        return mapOf(
            "id" to id,
            "senderId" to senderId,
            "senderName" to senderName,
            "receiverId" to receiverId,
            "text" to text,
            "mediaType" to mediaType,
            "mediaUrl" to mediaUrl,
            "timestamp" to timestamp
        )
    }
}

@IgnoreExtraProperties
data class ChatConversation(
    val peerId: String = "",
    val peerName: String = "",
    val peerAvatarUrl: String = "",
    val lastMessage: String = "",
    val lastMessageTime: Long = System.currentTimeMillis(),
    val unreadCount: Int = 0
)
