package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.CommentItem
import com.example.data.model.UserProfile
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsBottomSheet(
    postRepository: com.example.data.repository.PostRepository,
    postId: String,
    userProfile: UserProfile?,
    onDismiss: () -> Unit,
    onCommentAdded: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    val comments by postRepository.getCommentsFlow(postId).collectAsState(initial = emptyList<CommentItem>())
    var textInput by remember { mutableStateOf("") }
    var replyingTo by remember { mutableStateOf<CommentItem?>(null) }
    var showEmojiPicker by remember { mutableStateOf(false) }

    val bigEmojis = listOf(
        "😀", "😂", "🤣", "😊", "😍", "🥰", "😘", "😜", "😎", "🤩",
        "😢", "😭", "😡", "😱", "👍", "👎", "👏", "🙌", "❤️", "🔥"
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White
    ) {
        Column(
            modifier = Modifier.fillMaxHeight()
        ) {
            Text(
                text = "Comments",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 8.dp)
            )
            Divider()

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(16.dp)
            ) {
                items(comments) { comment ->
                    CommentRow(
                        comment = comment,
                        onReplyClick = { replyingTo = comment },
                        onLikeClick = {
                            val newLikes = if (comment.likesCount > 0) 0 else 1
                            postRepository.addDetailedComment(comment.copy(likesCount = newLikes))
                        }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }

            if (replyingTo != null) {
                Row(
                    modifier = Modifier.fillMaxWidth().background(Color(0xFFF0F2F5)).padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "Replying to ${replyingTo!!.authorName}", fontSize = 12.sp, color = Color(0xFF65676B))
                    IconButton(onClick = { replyingTo = null }, modifier = Modifier.size(20.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Cancel reply", modifier = Modifier.size(16.dp))
                    }
                }
            }

            if (showEmojiPicker) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth().background(Color(0xFFF0F2F5)).padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(bigEmojis) { emoji ->
                        Text(
                            text = emoji,
                            fontSize = 32.sp,
                            modifier = Modifier.clickable {
                                val newComment = CommentItem(
                                    id = UUID.randomUUID().toString(),
                                    postId = postId,
                                    authorName = userProfile?.fullName ?: "User",
                                    authorAvatarUrl = userProfile?.profilePictureUrl ?: "",
                                    text = "",
                                    emojiSticker = emoji,
                                    replyToAuthorName = replyingTo?.authorName ?: ""
                                )
                                postRepository.addDetailedComment(newComment)
                                showEmojiPicker = false
                                replyingTo = null
                                onCommentAdded()
                            }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { showEmojiPicker = !showEmojiPicker }) {
                    Icon(Icons.Default.EmojiEmotions, contentDescription = "Emoji", tint = Color(0xFF65676B))
                }
                OutlinedTextField(
                    value = textInput,
                    onValueChange = { textInput = it },
                    placeholder = { Text("Write a comment...") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(20.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color(0xFFF0F2F5),
                        unfocusedContainerColor = Color(0xFFF0F2F5),
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent
                    )
                )
                IconButton(
                    onClick = {
                        if (textInput.isNotBlank()) {
                            val newComment = CommentItem(
                                id = UUID.randomUUID().toString(),
                                postId = postId,
                                authorName = userProfile?.fullName ?: "User",
                                authorAvatarUrl = userProfile?.profilePictureUrl ?: "",
                                text = textInput,
                                replyToAuthorName = replyingTo?.authorName ?: ""
                            )
                            postRepository.addDetailedComment(newComment)
                            textInput = ""
                            replyingTo = null
                            showEmojiPicker = false
                            onCommentAdded()
                        }
                    },
                    enabled = textInput.isNotBlank()
                ) {
                    Icon(Icons.Default.Send, contentDescription = "Send", tint = if (textInput.isNotBlank()) Color(0xFF1877F2) else Color(0xFFBCC0C4))
                }
            }
        }
    }
}

@Composable
fun CommentRow(
    comment: CommentItem,
    onReplyClick: () -> Unit,
    onLikeClick: () -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier.size(36.dp),
            shape = CircleShape,
            color = Color(0xFFD8DADF)
        ) {
            if (comment.authorAvatarUrl.isNotBlank()) {
                AsyncImage(
                    model = comment.authorAvatarUrl,
                    contentDescription = "Avatar",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            if (comment.text.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFF0F2F5)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text(text = comment.authorName, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        if (comment.replyToAuthorName.isNotBlank()) {
                            Text(text = "Replying to ${comment.replyToAuthorName}", fontSize = 11.sp, color = Color(0xFF65676B))
                        }
                        Text(text = comment.text, fontSize = 14.sp)
                    }
                }
            } else if (comment.emojiSticker.isNotBlank()) {
                Column(modifier = Modifier.padding(start = 4.dp)) {
                    Text(text = comment.authorName, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    if (comment.replyToAuthorName.isNotBlank()) {
                        Text(text = "Replying to ${comment.replyToAuthorName}", fontSize = 11.sp, color = Color(0xFF65676B))
                    }
                    Text(text = comment.emojiSticker, fontSize = 48.sp, modifier = Modifier.padding(top = 4.dp))
                }
            }
            Row(
                modifier = Modifier.padding(start = 12.dp, top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Just now", fontSize = 12.sp, color = Color(0xFF65676B))
                Text(
                    text = "Like",
                    fontSize = 12.sp,
                    fontWeight = if (comment.likesCount > 0) FontWeight.Bold else FontWeight.Normal,
                    color = if (comment.likesCount > 0) Color(0xFF1877F2) else Color(0xFF65676B),
                    modifier = Modifier.clickable(onClick = onLikeClick)
                )
                Text(
                    text = "Reply",
                    fontSize = 12.sp,
                    color = Color(0xFF65676B),
                    modifier = Modifier.clickable(onClick = onReplyClick)
                )
                if (comment.likesCount > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.ThumbUp, contentDescription = "Like", tint = Color(0xFF1877F2), modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "${comment.likesCount}", fontSize = 12.sp, color = Color(0xFF65676B))
                    }
                }
            }
        }
    }
}
