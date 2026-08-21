package com.example.ui.menu

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.GroupItem
import com.example.data.model.PostItem
import com.example.data.model.UserProfile
import com.example.data.repository.GroupPageRepository
import com.example.data.repository.PostRepository
import com.example.ui.components.CommentsBottomSheet
import com.example.ui.create.PostBackgroundStyle
import com.example.ui.home.PostCardItem
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GroupDetailView(
    group: GroupItem,
    userProfile: UserProfile?,
    groupPageRepository: GroupPageRepository,
    postRepository: PostRepository,
    onBack: () -> Unit,
    onUserClick: (UserProfile) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val allPosts by postRepository.postsFlow.collectAsState()
    val groupPosts = allPosts.filter { it.groupId == group.id }

    val currentUid = userProfile?.uid ?: ""
    val isCreator = group.creatorId == currentUid

    var isJoined by remember { mutableStateOf(isCreator || group.membersCount > 0) }
    var memberCount by remember { mutableIntStateOf(group.membersCount.coerceAtLeast(1)) }
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Posts", "About", "Members")

    var showCreatePostSheet by remember { mutableStateOf(false) }
    var showCommentsSheet by remember { mutableStateOf<PostItem?>(null) }
    var showGroupOptionsSheet by remember { mutableStateOf(false) }

    // In-group post composer states
    var postText by remember { mutableStateOf("") }
    var selectedBgStyle by remember { mutableStateOf(PostBackgroundStyle.NONE) }
    var mediaUrlInput by remember { mutableStateOf("") }
    var showMediaUrlDialog by remember { mutableStateOf(false) }

    val isPrivate = group.privacy.equals("Private", ignoreCase = true)
    val canViewFeed = !isPrivate || isJoined || isCreator

    val displayName = userProfile?.fullName.orEmpty().ifBlank { "${userProfile?.firstName} ${userProfile?.lastName}".trim() }.ifBlank { "User" }
    val userAvatar = userProfile?.profilePictureUrl.orEmpty()
    val initial = displayName.firstOrNull()?.uppercase() ?: "U"

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF0F2F5))
            .testTag("group_detail_view")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top App Bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color.White,
                shadowElevation = 1.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.Default.ArrowBack,
                                contentDescription = "Back",
                                tint = Color(0xFF050505)
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = group.name,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF050505),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = {
                            val link = "https://frndom.app/group/${group.id}"
                            clipboardManager.setText(AnnotatedString(link))
                            Toast.makeText(context, "Group link copied to clipboard!", Toast.LENGTH_SHORT).show()
                        }) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Share",
                                tint = Color(0xFF050505)
                            )
                        }
                        IconButton(onClick = { showGroupOptionsSheet = true }) {
                            Icon(
                                imageVector = Icons.Default.MoreHoriz,
                                contentDescription = "More Options",
                                tint = Color(0xFF050505)
                            )
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            ) {
                // 1. Group Cover Photo & Header Banner
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(170.dp)
                        ) {
                            if (group.coverUrl.isNotBlank()) {
                                AsyncImage(
                                    model = group.coverUrl,
                                    contentDescription = group.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color(0xFF1877F2), Color(0xFF0C59CF))
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Group,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.8f),
                                        modifier = Modifier.size(56.dp)
                                    )
                                }
                            }
                        }

                        // Group Title, Privacy, Stats
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Text(
                                text = group.name,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF050505)
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isPrivate) Icons.Default.Lock else Icons.Default.Public,
                                    contentDescription = group.privacy,
                                    tint = Color(0xFF65676B),
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "${if (isPrivate) "Private" else "Public"} group • $memberCount member${if (memberCount > 1) "s" else ""}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF65676B)
                                )
                            }

                            if (group.description.isNotBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = group.description,
                                    fontSize = 14.sp,
                                    color = Color(0xFF1C1E21),
                                    lineHeight = 19.sp
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Action Buttons Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Join / Joined Button
                                Button(
                                    onClick = {
                                        isJoined = !isJoined
                                        if (isJoined) {
                                            memberCount++
                                            Toast.makeText(context, "You joined ${group.name}", Toast.LENGTH_SHORT).show()
                                        } else {
                                            memberCount = (memberCount - 1).coerceAtLeast(1)
                                            Toast.makeText(context, "You left ${group.name}", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isJoined) Color(0xFFE4E6EB) else Color(0xFF1877F2),
                                        contentColor = if (isJoined) Color(0xFF050505) else Color.White
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isJoined) Icons.Default.Check else Icons.Default.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isJoined) "Joined" else "Join Group",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                // Invite Button
                                Button(
                                    onClick = {
                                        val inviteLink = "https://frndom.app/group/${group.id}"
                                        val sendIntent = Intent().apply {
                                            action = Intent.ACTION_SEND
                                            putExtra(Intent.EXTRA_TEXT, "Join my group '${group.name}' on Frndom: $inviteLink")
                                            type = "text/plain"
                                        }
                                        context.startActivity(Intent.createChooser(sendIntent, "Invite friends to group"))
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFE4E6EB),
                                        contentColor = Color(0xFF050505)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PersonAdd,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Invite",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        // Tabs: Posts, About, Members
                        TabRow(
                            selectedTabIndex = selectedTab,
                            containerColor = Color.White,
                            contentColor = Color(0xFF1877F2)
                        ) {
                            tabs.forEachIndexed { index, title ->
                                Tab(
                                    selected = selectedTab == index,
                                    onClick = { selectedTab = index },
                                    text = {
                                        Text(
                                            text = title,
                                            fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal,
                                            fontSize = 14.sp
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                when (selectedTab) {
                    0 -> {
                        // POSTS TAB
                        if (!canViewFeed) {
                            // Private group banner
                            item {
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color.White)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = Color(0xFFF0F2F5),
                                            modifier = Modifier.size(60.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Default.Lock,
                                                    contentDescription = "Private Group",
                                                    tint = Color(0xFF65676B),
                                                    modifier = Modifier.size(30.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Text(
                                            text = "This Group is Private",
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF050505)
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "Only members can see who's in the group and what they post. Join this group to view and create posts.",
                                            fontSize = 13.sp,
                                            color = Color(0xFF65676B),
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(modifier = Modifier.height(16.dp))
                                        Button(
                                            onClick = {
                                                isJoined = true
                                                memberCount++
                                                Toast.makeText(context, "You joined ${group.name}", Toast.LENGTH_SHORT).show()
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1877F2))
                                        ) {
                                            Text(text = "Join Group to View Posts", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        } else {
                            // "Write something in this group..." Post Composer Bar
                            item {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 10.dp),
                                    color = Color.White,
                                    shadowElevation = 0.5.dp
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape),
                                            shape = CircleShape,
                                            color = Color(0xFFE4E6EB)
                                        ) {
                                            if (userAvatar.isNotBlank()) {
                                                AsyncImage(
                                                    model = userAvatar,
                                                    contentDescription = "Avatar",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            } else {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = initial,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFF1877F2),
                                                        fontSize = 16.sp
                                                    )
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.width(10.dp))

                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(20.dp))
                                                .background(Color(0xFFF0F2F5))
                                                .clickable { showCreatePostSheet = true }
                                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                        ) {
                                            Text(
                                                text = "Write something in this group...",
                                                color = Color(0xFF65676B),
                                                fontSize = 14.sp
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(8.dp))

                                        IconButton(onClick = {
                                            showMediaUrlDialog = true
                                        }) {
                                            Icon(
                                                imageVector = Icons.Default.Image,
                                                contentDescription = "Photo/Video",
                                                tint = Color(0xFF45BD62),
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Group Posts Feed
                            if (groupPosts.isEmpty()) {
                                item {
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = CardDefaults.cardColors(containerColor = Color.White)
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(32.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = Color(0xFFEBF5FF),
                                                modifier = Modifier.size(64.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Default.Group,
                                                        contentDescription = null,
                                                        tint = Color(0xFF1877F2),
                                                        modifier = Modifier.size(32.dp)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(14.dp))
                                            Text(
                                                text = "No Posts Yet in this Group",
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF050505)
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "Be the first member to start a discussion or share something!",
                                                fontSize = 13.sp,
                                                color = Color(0xFF65676B),
                                                textAlign = TextAlign.Center
                                            )
                                            Spacer(modifier = Modifier.height(16.dp))
                                            Button(
                                                onClick = { showCreatePostSheet = true },
                                                shape = RoundedCornerShape(8.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1877F2))
                                            ) {
                                                Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(text = "Post in Group", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            } else {
                                items(groupPosts, key = { it.id }) { post ->
                                    PostCardItem(
                                        post = post,
                                        currentUserId = currentUid,
                                        onUserClick = {},
                                        onLikeClick = { postRepository.toggleLike(post.id, currentUid) },
                                        onReactionClick = { reaction -> postRepository.setReaction(post.id, currentUid, reaction) },
                                        onCommentClick = { showCommentsSheet = post },
                                        onShareClick = {
                                            val sendIntent = Intent().apply {
                                                action = Intent.ACTION_SEND
                                                putExtra(Intent.EXTRA_TEXT, "Check out this post from ${group.name} on Frndom: https://frndom.app/post/${post.id}")
                                                type = "text/plain"
                                            }
                                            context.startActivity(Intent.createChooser(sendIntent, "Share Group Post"))
                                        }
                                    )
                                }
                            }
                        }
                    }
                    1 -> {
                        // ABOUT TAB
                        item {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Text(
                                        text = "About this group",
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF050505)
                                    )

                                    if (group.description.isNotBlank()) {
                                        Text(
                                            text = group.description,
                                            fontSize = 14.sp,
                                            color = Color(0xFF1C1E21),
                                            lineHeight = 20.sp
                                        )
                                        Divider(thickness = 0.5.dp, color = Color(0xFFE4E6EB))
                                    }

                                    Row(verticalAlignment = Alignment.Top) {
                                        Icon(
                                            imageVector = if (isPrivate) Icons.Default.Lock else Icons.Default.Public,
                                            contentDescription = null,
                                            tint = Color(0xFF65676B),
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = if (isPrivate) "Private" else "Public",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = Color(0xFF050505)
                                            )
                                            Text(
                                                text = if (isPrivate)
                                                    "Only members can see who's in the group and what they post."
                                                else
                                                    "Anyone can see who's in the group and what they post.",
                                                fontSize = 12.sp,
                                                color = Color(0xFF65676B)
                                            )
                                        }
                                    }

                                    Row(verticalAlignment = Alignment.Top) {
                                        Icon(
                                            imageVector = Icons.Default.Info,
                                            contentDescription = null,
                                            tint = Color(0xFF65676B),
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = "History",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = Color(0xFF050505)
                                            )
                                            Text(
                                                text = "Group created on Frndom",
                                                fontSize = 12.sp,
                                                color = Color(0xFF65676B)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    2 -> {
                        // MEMBERS TAB
                        item {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = "Members • $memberCount",
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF050505)
                                    )

                                    Divider(thickness = 0.5.dp, color = Color(0xFFE4E6EB))

                                    // Creator / Admin item
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            modifier = Modifier.size(44.dp),
                                            shape = CircleShape,
                                            color = Color(0xFFEBF5FF)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Default.Group,
                                                    contentDescription = null,
                                                    tint = Color(0xFF1877F2)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = if (isCreator) displayName else "Group Admin",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = Color(0xFF050505)
                                            )
                                            Text(
                                                text = "Admin • Creator",
                                                fontSize = 12.sp,
                                                color = Color(0xFF1877F2),
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal Bottom Sheet: Write Post in Group
    if (showCreatePostSheet) {
        ModalBottomSheet(
            onDismissRequest = {
                showCreatePostSheet = false
                postText = ""
                selectedBgStyle = PostBackgroundStyle.NONE
                mediaUrlInput = ""
            },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Create Group Post",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF050505)
                    )
                    Button(
                        onClick = {
                            if (postText.isNotBlank() || mediaUrlInput.isNotBlank()) {
                                val newPost = PostItem(
                                    id = UUID.randomUUID().toString(),
                                    authorId = currentUid,
                                    authorName = displayName,
                                    authorAvatarUrl = userAvatar,
                                    content = postText.trim(),
                                    backgroundStyle = selectedBgStyle.id,
                                    mediaType = if (mediaUrlInput.isNotBlank()) "photo" else "text",
                                    mediaUrl = mediaUrlInput.trim(),
                                    groupId = group.id,
                                    groupName = group.name,
                                    audience = group.privacy,
                                    createdAt = System.currentTimeMillis()
                                )
                                postRepository.createPost(newPost)
                                Toast.makeText(context, "Posted in ${group.name}!", Toast.LENGTH_SHORT).show()
                                showCreatePostSheet = false
                                postText = ""
                                selectedBgStyle = PostBackgroundStyle.NONE
                                mediaUrlInput = ""
                            }
                        },
                        enabled = postText.isNotBlank() || mediaUrlInput.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1877F2)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Post", fontWeight = FontWeight.Bold)
                    }
                }

                Divider(thickness = 0.5.dp, color = Color(0xFFE4E6EB), modifier = Modifier.padding(vertical = 10.dp))

                // Author + Group context badge
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        modifier = Modifier.size(40.dp),
                        shape = CircleShape,
                        color = Color(0xFFE4E6EB)
                    ) {
                        if (userAvatar.isNotBlank()) {
                            AsyncImage(
                                model = userAvatar,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(contentAlignment = Alignment.Center) {
                                Text(initial, fontWeight = FontWeight.Bold, color = Color(0xFF1877F2))
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = displayName,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color(0xFF050505)
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Posting to ${group.name}",
                                fontSize = 12.sp,
                                color = Color(0xFF1877F2),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Post Input Field / Canvas
                if (selectedBgStyle != PostBackgroundStyle.NONE) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .then(
                                if (selectedBgStyle.isGradient) {
                                    Modifier.background(Brush.linearGradient(selectedBgStyle.gradientColors))
                                } else {
                                    Modifier.background(selectedBgStyle.singleColor)
                                }
                            )
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        OutlinedTextField(
                            value = postText,
                            onValueChange = { postText = it },
                            placeholder = {
                                Text(
                                    "Write something in ${group.name}...",
                                    color = selectedBgStyle.textColor.copy(alpha = 0.7f),
                                    textAlign = TextAlign.Center,
                                    fontSize = 18.sp
                                )
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent,
                                focusedTextColor = selectedBgStyle.textColor,
                                unfocusedTextColor = selectedBgStyle.textColor
                            ),
                            textStyle = androidx.compose.ui.text.TextStyle(
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            ),
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = postText,
                        onValueChange = { postText = it },
                        placeholder = { Text("What's on your mind in ${group.name}?") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedContainerColor = Color(0xFFF0F2F5),
                            unfocusedContainerColor = Color(0xFFF0F2F5)
                        )
                    )

                    if (mediaUrlInput.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(10.dp))
                        ) {
                            AsyncImage(
                                model = mediaUrlInput,
                                contentDescription = "Attached Photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Background Style Selector Buttons
                Text(
                    text = "Background Themes",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF65676B)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PostBackgroundStyle.entries.take(6).forEach { bg ->
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .then(
                                    if (bg.isGradient) {
                                        Modifier.background(Brush.linearGradient(bg.gradientColors))
                                    } else {
                                        Modifier.background(bg.singleColor)
                                    }
                                )
                                .then(
                                    if (selectedBgStyle == bg) {
                                        Modifier.border(2.dp, Color(0xFF1877F2), CircleShape)
                                    } else {
                                        Modifier.border(1.dp, Color(0xFFCED0D4), CircleShape)
                                    }
                                )
                                .clickable { selectedBgStyle = bg }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Attach Image Dialog Shortcut
                Button(
                    onClick = { showMediaUrlDialog = true },
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFF0F2F5),
                        contentColor = Color(0xFF050505)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Image,
                        contentDescription = null,
                        tint = Color(0xFF45BD62),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (mediaUrlInput.isNotBlank()) "Change Image URL" else "Attach Photo URL",
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    // Attach Photo URL Dialog
    if (showMediaUrlDialog) {
        var tempUrl by remember { mutableStateOf(mediaUrlInput) }
        AlertDialog(
            onDismissRequest = { showMediaUrlDialog = false },
            title = { Text("Attach Photo URL", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = tempUrl,
                    onValueChange = { tempUrl = it },
                    label = { Text("Image URL") },
                    placeholder = { Text("https://example.com/photo.jpg") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        mediaUrlInput = tempUrl.trim()
                        if (mediaUrlInput.isNotBlank()) {
                            selectedBgStyle = PostBackgroundStyle.NONE
                        }
                        showMediaUrlDialog = false
                        showCreatePostSheet = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1877F2))
                ) {
                    Text("Attach")
                }
            },
            dismissButton = {
                TextButton(onClick = { showMediaUrlDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Group Options Bottom Sheet
    if (showGroupOptionsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showGroupOptionsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = group.name,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF050505)
                )
                Text(
                    text = "${group.privacy} Group • $memberCount members",
                    fontSize = 13.sp,
                    color = Color(0xFF65676B)
                )

                Divider(thickness = 0.5.dp, color = Color(0xFFE4E6EB), modifier = Modifier.padding(vertical = 4.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            val link = "https://frndom.app/group/${group.id}"
                            clipboardManager.setText(AnnotatedString(link))
                            Toast.makeText(context, "Group link copied to clipboard!", Toast.LENGTH_SHORT).show()
                            showGroupOptionsSheet = false
                        }
                        .padding(vertical = 12.dp, horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Copy Link",
                        tint = Color(0xFF050505),
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = "Copy Link to Group",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF050505)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // Comments Bottom Sheet
    showCommentsSheet?.let { post ->
        CommentsBottomSheet(
            postRepository = postRepository,
            postId = post.id,
            userProfile = userProfile,
            onDismiss = { showCommentsSheet = null },
            onCommentAdded = {}
        )
    }
}
