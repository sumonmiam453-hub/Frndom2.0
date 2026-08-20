package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.model.StoryItem
import com.example.data.model.UserProfile
import com.example.ui.create.PostBackgroundStyle
import kotlinx.coroutines.delay

@Composable
fun FacebookStoriesTray(
    userProfile: UserProfile?,
    stories: List<StoryItem>,
    onCreateStoryClick: () -> Unit,
    onStoryClick: (StoryItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val initial = userProfile?.firstName?.firstOrNull()?.uppercase()
        ?: userProfile?.fullName?.firstOrNull()?.uppercase()
        ?: "U"

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("facebook_stories_tray"),
        color = Color.White,
        shadowElevation = 0.5.dp
    ) {
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 1. "Create Story" Card (Facebook-Style)
            item {
                Card(
                    modifier = Modifier
                        .width(108.dp)
                        .height(180.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onCreateStoryClick)
                        .testTag("create_story_card"),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF0F2F5)),
                    elevation = CardDefaults.cardElevation(1.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            // Top User Avatar Image Canvas (68%)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(0.68f)
                                    .background(Color(0xFFE4E6EB)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!userProfile?.profilePictureUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = userProfile?.profilePictureUrl,
                                        contentDescription = "User Avatar",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Surface(
                                        modifier = Modifier.size(54.dp),
                                        shape = CircleShape,
                                        color = Color(0xFFD8DADF)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = initial,
                                                fontSize = 24.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }

                            // Bottom White Area with Label (32%)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(0.32f)
                                    .background(Color.White),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                Text(
                                    text = "Create story",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF050505),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )
                            }
                        }

                        // Overlapping Blue '+' FAB Circle
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF1877F2),
                            border = androidx.compose.foundation.BorderStroke(3.dp, Color.White),
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(top = 40.dp)
                                .size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Add Story",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 2. Active User Stories List
            items(stories, key = { it.id }) { story ->
                StoryCardItem(
                    story = story,
                    onClick = { onStoryClick(story) }
                )
            }
        }
    }
}

@Composable
fun StoryCardItem(
    story: StoryItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val authorInitial = story.userName.firstOrNull()?.uppercase() ?: "U"
    val bgStyle = PostBackgroundStyle.entries.firstOrNull { it.id == story.backgroundStyle } ?: PostBackgroundStyle.BG_SUNSET

    Card(
        modifier = modifier
            .width(108.dp)
            .height(180.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("story_card_${story.id}"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (story.mediaUrl.isNotBlank()) {
                        Modifier
                    } else if (bgStyle.isGradient) {
                        Modifier.background(Brush.linearGradient(bgStyle.gradientColors))
                    } else if (bgStyle != PostBackgroundStyle.NONE) {
                        Modifier.background(bgStyle.singleColor)
                    } else {
                        Modifier.background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFF3B82F6), Color(0xFF1E3A8A))
                            )
                        )
                    }
                )
        ) {
            // Media Image if available from Cloudflare R2
            if (story.mediaUrl.isNotBlank()) {
                AsyncImage(
                    model = story.mediaUrl,
                    contentDescription = story.caption,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Dark gradient overlay for text legibility
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.35f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.7f)
                            )
                        )
                    )
            )

            // Story Text in Center if no photo
            if (story.mediaUrl.isBlank() && story.caption.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = story.caption,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Top-Left User Avatar with Blue Border Ring (Facebook style)
            Surface(
                shape = CircleShape,
                color = Color(0xFF1877F2),
                border = androidx.compose.foundation.BorderStroke(2.dp, Color(0xFF1877F2)),
                modifier = Modifier
                    .padding(8.dp)
                    .size(36.dp)
                    .align(Alignment.TopStart)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = authorInitial,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            // Bottom Author Name
            Text(
                text = story.userName,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
fun FullScreenStoryViewer(
    story: StoryItem,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var progress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(story.id) {
        progress = 0f
        val step = 0.02f
        while (progress < 1f) {
            delay(100)
            progress += step
        }
        onDismiss()
    }

    val authorInitial = story.userName.firstOrNull()?.uppercase() ?: "U"
    val bgStyle = PostBackgroundStyle.entries.firstOrNull { it.id == story.backgroundStyle } ?: PostBackgroundStyle.BG_SUNSET

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color.Black)
                .testTag("story_viewer_dialog")
        ) {
            // Background Image / Video / Gradient
            if (story.mediaUrl.isNotBlank()) {
                if (story.mediaType == "video") {
                    FrndomVideoPlayer(
                        videoUrl = story.mediaUrl,
                        modifier = Modifier.fillMaxSize(),
                        autoPlay = true,
                        isLooping = true
                    )
                } else {
                    AsyncImage(
                        model = story.mediaUrl,
                        contentDescription = story.caption,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (bgStyle.isGradient) {
                                Modifier.background(Brush.linearGradient(bgStyle.gradientColors))
                            } else {
                                Modifier.background(bgStyle.singleColor)
                            }
                        )
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = story.caption,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Top Header: Progress Bar + Author Row + Close Button
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(top = 16.dp, start = 16.dp, end = 16.dp)
            ) {
                // Progress Bar
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = Color.White,
                    trackColor = Color.White.copy(alpha = 0.35f)
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF1877F2),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = authorInitial,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column {
                            Text(
                                text = story.userName,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Just now",
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Story",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            // Bottom Reaction Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White.copy(alpha = 0.2f),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.CenterStart,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    ) {
                        Text(
                            text = "Send a reply...",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 14.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                IconButton(onClick = {}) {
                    Icon(
                        imageVector = Icons.Default.ThumbUp,
                        contentDescription = "Like",
                        tint = Color(0xFF1877F2),
                        modifier = Modifier.size(28.dp)
                    )
                }

                IconButton(onClick = {}) {
                    Icon(
                        imageVector = Icons.Default.Favorite,
                        contentDescription = "Heart",
                        tint = Color(0xFFFA383E),
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }
}
