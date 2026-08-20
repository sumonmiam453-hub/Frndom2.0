package com.example.ui.chats

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.ChatMessage
import com.example.data.model.UserProfile
import com.example.data.repository.ChatRepository
import com.example.data.service.MediaUploadService
import com.example.ui.components.FrndomVideoPlayer
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ChatDetailScreen(
    currentUserId: String,
    currentUserName: String,
    currentUserAvatar: String,
    peerProfile: UserProfile,
    chatRepository: ChatRepository,
    mediaUploadService: MediaUploadService?,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val messages by chatRepository.getMessagesFlow(currentUserId, peerProfile.uid).collectAsState(initial = emptyList())
    var messageText by remember { mutableStateOf("") }
    var isUploadingMedia by remember { mutableStateOf(false) }

    val peerDisplayName = when {
        peerProfile.fullName.isNotBlank() -> peerProfile.fullName
        peerProfile.firstName.isNotBlank() -> "${peerProfile.firstName} ${peerProfile.lastName}".trim()
        else -> "User"
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null && mediaUploadService != null) {
            isUploadingMedia = true
            scope.launch {
                val res = mediaUploadService.uploadImageUri(uri, folder = "chats")
                val url = res.getOrDefault("")
                isUploadingMedia = false
                if (url.isNotBlank()) {
                    chatRepository.sendMessage(
                        senderId = currentUserId,
                        senderName = currentUserName,
                        senderAvatar = currentUserAvatar,
                        receiverId = peerProfile.uid,
                        receiverName = peerDisplayName,
                        receiverAvatar = peerProfile.profilePictureUrl,
                        text = "",
                        mediaType = "image",
                        mediaUrl = url
                    )
                }
            }
        }
    }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null && mediaUploadService != null) {
            isUploadingMedia = true
            scope.launch {
                val res = mediaUploadService.uploadVideoUri(uri, folder = "chats")
                val url = res.getOrDefault("")
                isUploadingMedia = false
                if (url.isNotBlank()) {
                    chatRepository.sendMessage(
                        senderId = currentUserId,
                        senderName = currentUserName,
                        senderAvatar = currentUserAvatar,
                        receiverId = peerProfile.uid,
                        receiverName = peerDisplayName,
                        receiverAvatar = peerProfile.profilePictureUrl,
                        text = "",
                        mediaType = "video",
                        mediaUrl = url
                    )
                }
            }
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .navigationBarsPadding()
            .testTag("chat_detail_screen")
    ) {
        // Top Header
        Surface(
            color = Color.White,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBackClick) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color(0xFF050505)
                    )
                }

                Surface(
                    modifier = Modifier.size(40.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    if (peerProfile.profilePictureUrl.isNotBlank()) {
                        AsyncImage(
                            model = peerProfile.profilePictureUrl,
                            contentDescription = peerDisplayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = peerDisplayName.firstOrNull()?.uppercase() ?: "U",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = peerDisplayName,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF050505)
                    )
                    Text(
                        text = "Active in Frndom",
                        fontSize = 12.sp,
                        color = Color(0xFF31A24C)
                    )
                }
            }
        }

        // Messages List
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color(0xFFF0F2F5))
        ) {
            if (messages.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Surface(
                        modifier = Modifier.size(72.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        if (peerProfile.profilePictureUrl.isNotBlank()) {
                            AsyncImage(
                                model = peerProfile.profilePictureUrl,
                                contentDescription = peerDisplayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = peerDisplayName.firstOrNull()?.uppercase() ?: "U",
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = peerDisplayName,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF050505)
                    )
                    Text(
                        text = "Say hello to start the conversation!",
                        fontSize = 14.sp,
                        color = Color(0xFF65676B)
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(messages, key = { it.id }) { msg ->
                        val isMe = msg.senderId == currentUserId
                        ChatMessageBubble(message = msg, isMe = isMe)
                    }
                }
            }
        }

        // Uploading indicator
        if (isUploadingMedia) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFE4E6EB))
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "Uploading media to cloud...", fontSize = 12.sp, color = Color(0xFF050505))
            }
        }

        // Bottom Input Bar
        Surface(
            color = Color.White,
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Photo picker
                IconButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Image,
                        contentDescription = "Send Photo",
                        tint = Color(0xFF1877F2),
                        modifier = Modifier.size(24.dp)
                    )
                }

                // Video picker
                IconButton(
                    onClick = {
                        videoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                        )
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Videocam,
                        contentDescription = "Send Video",
                        tint = Color(0xFF1877F2),
                        modifier = Modifier.size(26.dp)
                    )
                }

                // Voice / Mic
                IconButton(
                    onClick = {
                        chatRepository.sendMessage(
                            senderId = currentUserId,
                            senderName = currentUserName,
                            senderAvatar = currentUserAvatar,
                            receiverId = peerProfile.uid,
                            receiverName = peerDisplayName,
                            receiverAvatar = peerProfile.profilePictureUrl,
                            text = "🎤 Voice message (0:05)",
                            mediaType = "audio",
                            mediaUrl = ""
                        )
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = "Send Voice",
                        tint = Color(0xFF1877F2),
                        modifier = Modifier.size(24.dp)
                    )
                }

                // Text Input
                OutlinedTextField(
                    value = messageText,
                    onValueChange = { messageText = it },
                    placeholder = { Text("Aa", color = Color(0xFF8A8D91), fontSize = 15.sp) },
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color(0xFFF0F2F5),
                        unfocusedContainerColor = Color(0xFFF0F2F5),
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp),
                    maxLines = 4
                )

                // Send Button
                IconButton(
                    onClick = {
                        if (messageText.isNotBlank()) {
                            chatRepository.sendMessage(
                                senderId = currentUserId,
                                senderName = currentUserName,
                                senderAvatar = currentUserAvatar,
                                receiverId = peerProfile.uid,
                                receiverName = peerDisplayName,
                                receiverAvatar = peerProfile.profilePictureUrl,
                                text = messageText.trim(),
                                mediaType = "text"
                            )
                            messageText = ""
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send",
                        tint = if (messageText.isNotBlank()) Color(0xFF1877F2) else Color(0xFFB0B3B8),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatMessageBubble(
    message: ChatMessage,
    isMe: Boolean
) {
    val bubbleColor = if (isMe) Color(0xFF0866FF) else Color.White
    val textColor = if (isMe) Color.White else Color(0xFF050505)
    val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
    val formattedTime = timeFormat.format(Date(message.timestamp))

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isMe) Alignment.End else Alignment.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isMe) 16.dp else 4.dp,
                bottomEnd = if (isMe) 4.dp else 16.dp
            ),
            color = bubbleColor,
            shadowElevation = if (isMe) 0.dp else 1.dp,
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            Column(modifier = Modifier.padding(if (message.mediaType == "text") 12.dp else 4.dp)) {
                if (message.mediaType == "image" && message.mediaUrl.isNotBlank()) {
                    AsyncImage(
                        model = message.mediaUrl,
                        contentDescription = "Image message",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(width = 220.dp, height = 220.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                } else if (message.mediaType == "video" && message.mediaUrl.isNotBlank()) {
                    FrndomVideoPlayer(
                        videoUrl = message.mediaUrl,
                        modifier = Modifier
                            .size(width = 220.dp, height = 220.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }

                if (message.text.isNotBlank()) {
                    if (message.mediaType != "text") {
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                    Text(
                        text = message.text,
                        color = textColor,
                        fontSize = 15.sp
                    )
                }
            }
        }

        Text(
            text = formattedTime,
            fontSize = 10.sp,
            color = Color(0xFF65676B),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}
