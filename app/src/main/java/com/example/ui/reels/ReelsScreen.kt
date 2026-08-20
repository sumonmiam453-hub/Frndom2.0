
package com.example.ui.reels



import androidx.compose.foundation.layout.aspectRatio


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


import androidx.compose.foundation.layout.padding


import androidx.compose.foundation.layout.size


import androidx.compose.foundation.layout.width


import androidx.compose.foundation.lazy.LazyColumn


import androidx.compose.foundation.lazy.items


import androidx.compose.foundation.shape.CircleShape


import androidx.compose.foundation.shape.RoundedCornerShape


import androidx.compose.material.icons.Icons


import androidx.compose.material.icons.filled.Add


import androidx.compose.material.icons.filled.CameraAlt


import androidx.compose.material.icons.filled.ChatBubble


import androidx.compose.material.icons.filled.Favorite


import androidx.compose.material.icons.filled.FavoriteBorder


import androidx.compose.material.icons.filled.MoreVert


import androidx.compose.material.icons.filled.MusicNote


import androidx.compose.material.icons.filled.PlayCircleOutline


import androidx.compose.material.icons.filled.Share


import androidx.compose.material3.Button


import androidx.compose.material3.ButtonDefaults


import androidx.compose.material3.Icon


import androidx.compose.material3.IconButton


import androidx.compose.material3.MaterialTheme


import androidx.compose.material3.Surface


import androidx.compose.material3.Text


import androidx.compose.runtime.Composable


import androidx.compose.runtime.collectAsState


import androidx.compose.runtime.getValue


import androidx.compose.runtime.setValue


import androidx.compose.runtime.mutableStateOf


import androidx.compose.runtime.remember


import androidx.compose.ui.Alignment


import androidx.compose.ui.Modifier


import androidx.compose.ui.draw.clip


import androidx.compose.ui.graphics.Brush


import androidx.compose.ui.graphics.Color


import androidx.compose.ui.platform.testTag


import androidx.compose.ui.text.font.FontWeight


import androidx.compose.ui.text.style.TextAlign


import androidx.compose.ui.unit.dp


import androidx.compose.ui.unit.sp


import com.example.data.model.PostItem


import com.example.data.model.UserProfile


import com.example.data.repository.PostRepository

@Composable
fun ReelsScreen(
    userProfile: UserProfile?,
    postRepository: PostRepository,
    onCreateReelClick: () -> Unit = {},
    onCommentClick: (PostItem) -> Unit = {},
    onShareClick: (PostItem) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val posts by postRepository.postsFlow.collectAsState()
    val reels = posts.filter { it.mediaType == "reel" || it.mediaType == "video" }
    val userId = userProfile?.uid ?: "user_id"

    var showCommentsSheet by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<PostItem?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            )            .background(Color(0xFF0F172A))
            .testTag("reels_screen")
    ) {
        if (reels.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.1f),
                    modifier = Modifier.size(80.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.PlayCircleOutline,
                            contentDescription = "No Reels",
                            tint = Color.White,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "No Reels Yet",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Be the first to share a video reel!",
                    fontSize = 14.sp,
                    color = Color.White.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = onCreateReelClick,
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1877F2))
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = "Create Reel", fontWeight = FontWeight.Bold)
                }
            }
        } else {
            val pagerState = androidx.compose.foundation.pager.rememberPagerState(pageCount = { reels.size })
            androidx.compose.foundation.pager.VerticalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) {
                        { page ->
                    val reel = reels[page]
                    ReelVideoItem(
                        reel = reel,
                        currentUserId = userId,
                        onLikeClick = { postRepository.toggleLike(reel.id, userId) },
                        onCommentClick = {
                            showCommentsSheet = reel
                        },
                        onShareClick = {
                            postRepository.incrementShare(reel.id)
                            onShareClick(reel)
                        }
                    )
                }
            }
        }

        // Top Right Camera / Create Reel Floating Action Icon
        Surface(
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.6f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp)
                .size(44.dp)
                .clickable(onClick = onCreateReelClick)
                .testTag("reels_create_fab")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.CameraAlt,
                    contentDescription = "Create Reel",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        showCommentsSheet?.let { reel ->
            com.example.ui.components.CommentsBottomSheet(
                postRepository = postRepository,
                postId = reel.id,
                userProfile = userProfile,
                onDismiss = { showCommentsSheet = null },
                onCommentAdded = { postRepository.addComment(reel.id) }
            )
        }
    }
}

@Composable
private fun ReelVideoItem(
    reel: PostItem,
    currentUserId: String,
    onLikeClick: () -> Unit,
    onCommentClick: () -> Unit,
    onShareClick: () -> Unit
) {
    val isLiked = reel.likedByMap[currentUserId] == true
    val authorInitial = reel.authorName.firstOrNull()?.uppercase() ?: "U"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("reel_item_${reel.id}")
    ) {
        if (reel.mediaUrl.isNotBlank()) {
            Box(modifier = Modifier.fillMaxSize().aspectRatio(9f / 16f, matchHeightConstraintsFirst = true).align(Alignment.Center)) {
                com.example.ui.components.FrndomVideoPlayer(
                    videoUrl = reel.mediaUrl,
                    modifier = Modifier.fillMaxSize()
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.PlayCircleOutline,
                        contentDescription = "Video",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(64.dp)
                    )
                    if (reel.content.isNotBlank()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = reel.content,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Right Action Bar (Like, Comment, Share)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 24.dp)
        ) {
            // Like
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clickable(onClick = onLikeClick)
                    .testTag("reel_like_${reel.id}")
            ) {
                Icon(
                    imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = "Like",
                    tint = if (isLiked) Color(0xFFFA383E) else Color.White,
                    modifier = Modifier.size(32.dp)
                )
                Text(
                    text = "${reel.likesCount}",
                    fontSize = 12.sp,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Comment
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clickable(onClick = onCommentClick)
                    .testTag("reel_comment_${reel.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.ChatBubble,
                    contentDescription = "Comments",
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
                Text(
                    text = "${reel.commentsCount}",
                    fontSize = 12.sp,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Share
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clickable(onClick = onShareClick)
                    .testTag("reel_share_${reel.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = "Share",
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
                Text(
                    text = if (reel.sharesCount > 0) "${reel.sharesCount}" else "Share",
                    fontSize = 12.sp,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold
                )
            }

            IconButton(onClick = {}) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "Options",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        // Bottom Left Creator Info
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth(0.75f)
                .padding(start = 16.dp, bottom = 24.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    modifier = Modifier.size(38.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = authorInitial,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                Text(
                    text = reel.authorName,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Spacer(modifier = Modifier.width(10.dp))

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF1877F2),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {}
                ) {
                    Text(
                        text = "Follow",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (reel.content.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = reel.content,
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.9f),
                    lineHeight = 18.sp
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = "Audio",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Original Audio • Frndom Studio",
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
        }
    }
}

import 