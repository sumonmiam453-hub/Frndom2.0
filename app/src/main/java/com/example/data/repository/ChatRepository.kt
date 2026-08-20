package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.model.ChatConversation
import com.example.data.model.ChatMessage
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import java.util.UUID

class ChatRepository(private val context: Context) {

    private val dbRef: DatabaseReference? by lazy {
        try {
            if (com.google.firebase.FirebaseApp.getApps(context).isNotEmpty()) {
                FirebaseDatabase.getInstance().reference
            } else {
                null
            }
        } catch (e: Exception) {
            Log.w("ChatRepository", "FirebaseDatabase not initialized: ${e.message}")
            null
        }
    }

    private fun getConversationId(userA: String, userB: String): String {
        return if (userA < userB) "${userA}_$userB" else "${userB}_$userA"
    }

    fun getConversationsFlow(currentUserId: String): Flow<List<ChatConversation>> = callbackFlow {
        if (currentUserId.isBlank() || dbRef == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val conversationsRef = dbRef?.child("user_conversations")?.child(currentUserId)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = mutableListOf<ChatConversation>()
                for (child in snapshot.children) {
                    val peerId = child.key ?: ""
                    val peerName = child.child("peerName").getValue(String::class.java) ?: "User"
                    val peerAvatarUrl = child.child("peerAvatarUrl").getValue(String::class.java) ?: ""
                    val lastMsg = child.child("lastMessage").getValue(String::class.java) ?: ""
                    val lastTime = child.child("lastMessageTime").getValue(Long::class.java) ?: 0L
                    list.add(
                        ChatConversation(
                            peerId = peerId,
                            peerName = peerName,
                            peerAvatarUrl = peerAvatarUrl,
                            lastMessage = lastMsg,
                            lastMessageTime = lastTime
                        )
                    )
                }
                trySend(list.sortedByDescending { it.lastMessageTime })
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(emptyList())
            }
        }

        conversationsRef?.addValueEventListener(listener)
        awaitClose {
            conversationsRef?.removeEventListener(listener)
        }
    }

    fun getMessagesFlow(currentUserId: String, peerId: String): Flow<List<ChatMessage>> = callbackFlow {
        if (currentUserId.isBlank() || peerId.isBlank() || dbRef == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val convId = getConversationId(currentUserId, peerId)
        val messagesRef = dbRef?.child("messages")?.child(convId)

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = mutableListOf<ChatMessage>()
                for (child in snapshot.children) {
                    val msg = child.getValue(ChatMessage::class.java)
                    if (msg != null) {
                        list.add(msg)
                    }
                }
                trySend(list.sortedBy { it.timestamp })
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(emptyList())
            }
        }

        messagesRef?.addValueEventListener(listener)
        awaitClose {
            messagesRef?.removeEventListener(listener)
        }
    }

    fun sendMessage(
        senderId: String,
        senderName: String,
        senderAvatar: String,
        receiverId: String,
        receiverName: String,
        receiverAvatar: String,
        text: String,
        mediaType: String = "text",
        mediaUrl: String = ""
    ) {
        if (senderId.isBlank() || receiverId.isBlank() || dbRef == null) return

        val convId = getConversationId(senderId, receiverId)
        val msgId = UUID.randomUUID().toString()
        val timestamp = System.currentTimeMillis()

        val msg = ChatMessage(
            id = msgId,
            senderId = senderId,
            senderName = senderName,
            receiverId = receiverId,
            text = text,
            mediaType = mediaType,
            mediaUrl = mediaUrl,
            timestamp = timestamp
        )

        // 1. Save to messages node
        dbRef?.child("messages")?.child(convId)?.child(msgId)?.setValue(msg.toMap())

        val displaySnippet = when (mediaType) {
            "image" -> "📷 Sent a photo"
            "video" -> "🎥 Sent a video"
            "audio" -> "🎤 Sent a voice message"
            else -> text
        }

        // 2. Update conversation for sender
        dbRef?.child("user_conversations")?.child(senderId)?.child(receiverId)?.setValue(
            mapOf(
                "peerName" to receiverName,
                "peerAvatarUrl" to receiverAvatar,
                "lastMessage" to displaySnippet,
                "lastMessageTime" to timestamp
            )
        )

        // 3. Update conversation for receiver
        dbRef?.child("user_conversations")?.child(receiverId)?.child(senderId)?.setValue(
            mapOf(
                "peerName" to senderName,
                "peerAvatarUrl" to senderAvatar,
                "lastMessage" to displaySnippet,
                "lastMessageTime" to timestamp
            )
        )
    }
}
