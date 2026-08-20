package com.example.data.repository

import kotlinx.coroutines.channels.awaitClose

import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

import android.content.Context
import android.util.Log
import com.example.data.model.PostItem
import com.example.data.model.ReactionType
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class PostRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("frndom_posts_prefs", Context.MODE_PRIVATE)

    private val dbRef: DatabaseReference? by lazy {
        try {
            if (com.google.firebase.FirebaseApp.getApps(context).isNotEmpty()) {
                FirebaseDatabase.getInstance().getReference("posts")
            } else {
                null
            }
        } catch (e: Exception) {
            Log.w("PostRepository", "FirebaseDatabase not initialized: ${e.message}")
            null
        }
    }

    private val _postsFlow = MutableStateFlow<List<PostItem>>(getLocalPosts())
    val postsFlow = _postsFlow.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing = _isRefreshing.asStateFlow()

    init {
        listenToFirebasePosts()
    }

    private fun listenToFirebasePosts() {
        try {
            dbRef?.addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val list = mutableListOf<PostItem>()
                    for (child in snapshot.children) {
                        val post = child.getValue(PostItem::class.java)
                        if (post != null) {
                            list.add(post)
                        }
                    }
                    val sortedList = list.sortedByDescending { it.createdAt }
                    saveLocalPosts(sortedList)
                    _postsFlow.value = sortedList
                    _isRefreshing.value = false
                }

                override fun onCancelled(error: DatabaseError) {
                    Log.w("PostRepository", "Firebase posts cancelled: ${error.message}")
                    _isRefreshing.value = false
                }
            })
        } catch (e: Exception) {
            Log.e("PostRepository", "Error setting up posts listener: ${e.message}")
        }
    }

    fun refreshPosts() {
        _isRefreshing.value = true
        try {
            dbRef?.get()?.addOnSuccessListener { snapshot ->
                val list = mutableListOf<PostItem>()
                for (child in snapshot.children) {
                    val post = child.getValue(PostItem::class.java)
                    if (post != null) {
                        list.add(post)
                    }
                }
                val sortedList = list.sortedByDescending { it.createdAt }
                
                // Add a small artificial delay to make the shimmer effect visible and feel like a real refresh
                kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main).launch {
                    kotlinx.coroutines.delay(1200)
                    saveLocalPosts(sortedList)
                    _postsFlow.value = sortedList
                    _isRefreshing.value = false
                }
            }?.addOnFailureListener {
                _isRefreshing.value = false
            } ?: run {
                _isRefreshing.value = false
            }
        } catch (e: Exception) {
            _isRefreshing.value = false
        }
    }

    fun getLocalPosts(): List<PostItem> {
        val json = prefs.getString("cached_posts", null) ?: return emptyList()
        val list = mutableListOf<PostItem>()
        try {
            val arr = JSONArray(json)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val likedByMap = mutableMapOf<String, Boolean>()
                if (obj.has("likedByMap")) {
                    val likedObj = obj.getJSONObject("likedByMap")
                    val keys = likedObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        likedByMap[k] = likedObj.getBoolean(k)
                    }
                }

                val reactionsMap = mutableMapOf<String, String>()
                if (obj.has("reactionsMap")) {
                    val reactObj = obj.getJSONObject("reactionsMap")
                    val keys = reactObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        reactionsMap[k] = reactObj.getString(k)
                    }
                }

                val mediaUrlsList = mutableListOf<String>()
                if (obj.has("mediaUrls")) {
                    val mArr = obj.getJSONArray("mediaUrls")
                    for (m in 0 until mArr.length()) {
                        mediaUrlsList.add(mArr.getString(m))
                    }
                }

                list.add(
                    PostItem(
                        id = obj.optString("id", UUID.randomUUID().toString()),
                        authorId = obj.optString("authorId", ""),
                        authorName = obj.optString("authorName", "User"),
                        authorAvatarUrl = obj.optString("authorAvatarUrl", ""),
                        content = obj.optString("content", ""),
                        backgroundStyle = obj.optString("backgroundStyle", "none"),
                        fontSize = obj.optInt("fontSize", 24),
                        textAlign = obj.optString("textAlign", "center"),
                        mediaType = obj.optString("mediaType", "text"),
                        mediaUrl = obj.optString("mediaUrl", ""),
                        mediaUrls = mediaUrlsList,
                        audience = obj.optString("audience", "Public"),
                        likesCount = obj.optInt("likesCount", 0),
                        commentsCount = obj.optInt("commentsCount", 0),
                        sharesCount = obj.optInt("sharesCount", 0),
                        likedByMap = likedByMap,
                        reactionsMap = reactionsMap,
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        } catch (e: Exception) {
            Log.e("PostRepository", "Error parsing cached posts: ${e.message}")
        }
        return list.sortedByDescending { it.createdAt }
    }

    fun saveLocalPosts(posts: List<PostItem>) {
        try {
            val arr = JSONArray()
            for (p in posts) {
                val obj = JSONObject().apply {
                    put("id", p.id)
                    put("authorId", p.authorId)
                    put("authorName", p.authorName)
                    put("authorAvatarUrl", p.authorAvatarUrl)
                    put("content", p.content)
                    put("backgroundStyle", p.backgroundStyle)
                    put("fontSize", p.fontSize)
                    put("textAlign", p.textAlign)
                    put("mediaType", p.mediaType)
                    put("mediaUrl", p.mediaUrl)
                    val mArr = JSONArray()
                    p.mediaUrls.forEach { mArr.put(it) }
                    put("mediaUrls", mArr)
                    put("audience", p.audience)
                    put("likesCount", p.likesCount)
                    put("commentsCount", p.commentsCount)
                    put("sharesCount", p.sharesCount)
                    put("createdAt", p.createdAt)
                    val likedObj = JSONObject()
                    p.likedByMap.forEach { (k, v) -> likedObj.put(k, v) }
                    put("likedByMap", likedObj)
                    val reactObj = JSONObject()
                    p.reactionsMap.forEach { (k, v) -> reactObj.put(k, v) }
                    put("reactionsMap", reactObj)
                }
                arr.put(obj)
            }
            prefs.edit().putString("cached_posts", arr.toString()).apply()
        } catch (e: Exception) {
            Log.e("PostRepository", "Error saving cached posts: ${e.message}")
        }
    }

    fun createPost(post: PostItem) {
        val newPost = if (post.id.isBlank()) post.copy(id = UUID.randomUUID().toString()) else post
        val current = _postsFlow.value.toMutableList()
        current.add(0, newPost)
        _postsFlow.value = current
        saveLocalPosts(current)

        try {
            dbRef?.child(newPost.id)?.setValue(newPost.toMap())
        } catch (e: Exception) {
            Log.e("PostRepository", "Firebase create post error: ${e.message}")
        }
    }

    fun setReaction(postId: String, userId: String, reaction: ReactionType?) {
        val current = _postsFlow.value.toMutableList()
        val index = current.indexOfFirst { it.id == postId }
        if (index >= 0) {
            val post = current[index]
            val prevReaction = post.getUserReaction(userId)
            val updatedReactionsMap = post.reactionsMap.toMutableMap()
            val updatedLikedByMap = post.likedByMap.toMutableMap()

            var newLikesCount = post.likesCount

            if (reaction == null) {
                // Remove reaction
                if (prevReaction != null) {
                    newLikesCount = (newLikesCount - 1).coerceAtLeast(0)
                }
                updatedReactionsMap.remove(userId)
                updatedLikedByMap.remove(userId)
            } else {
                // Add or update reaction
                if (prevReaction == null) {
                    newLikesCount += 1
                }
                updatedReactionsMap[userId] = reaction.key
                updatedLikedByMap[userId] = true
            }

            val updatedPost = post.copy(
                likesCount = newLikesCount,
                likedByMap = updatedLikedByMap,
                reactionsMap = updatedReactionsMap
            )
            current[index] = updatedPost
            _postsFlow.value = current
            saveLocalPosts(current)

            try {
                dbRef?.child(postId)?.child("likesCount")?.setValue(newLikesCount)
                dbRef?.child(postId)?.child("reactionsMap")?.child(userId)?.setValue(reaction?.key)
                dbRef?.child(postId)?.child("likedByMap")?.child(userId)?.setValue(if (reaction != null) true else null)
            } catch (e: Exception) {
                Log.e("PostRepository", "Firebase setReaction error: ${e.message}")
            }
        }
    }

    fun toggleLike(postId: String, userId: String) {
        val current = _postsFlow.value.toMutableList()
        val index = current.indexOfFirst { it.id == postId }
        if (index >= 0) {
            val post = current[index]
            val hasReacted = post.getUserReaction(userId) != null
            if (hasReacted) {
                setReaction(postId, userId, null)
            } else {
                setReaction(postId, userId, ReactionType.LIKE)
            }
        }
    }

    fun addComment(postId: String) {
        val current = _postsFlow.value.toMutableList()
        val index = current.indexOfFirst { it.id == postId }
        if (index >= 0) {
            val post = current[index]
            val updated = post.copy(commentsCount = post.commentsCount + 1)
            current[index] = updated
            _postsFlow.value = current
            saveLocalPosts(current)

            try {
                dbRef?.child(postId)?.child("commentsCount")?.setValue(updated.commentsCount)
            } catch (e: Exception) {
                Log.e("PostRepository", "Firebase comment error: ${e.message}")
            }
        }
    }

    fun incrementShare(postId: String) {
        val current = _postsFlow.value.toMutableList()
        val index = current.indexOfFirst { it.id == postId }
        if (index >= 0) {
            val post = current[index]
            val updated = post.copy(sharesCount = post.sharesCount + 1)
            current[index] = updated
            _postsFlow.value = current
            saveLocalPosts(current)

            try {
                dbRef?.child(postId)?.child("sharesCount")?.setValue(updated.sharesCount)
            } catch (e: Exception) {
                Log.e("PostRepository", "Firebase share error: ${e.message}")
            }
        }

    }

    fun addDetailedComment(comment: com.example.data.model.CommentItem) {
        val commentsRef = FirebaseDatabase.getInstance().getReference("post_comments").child(comment.postId)
        commentsRef.child(comment.id).setValue(comment.toMap())
        // Also increment count
        addComment(comment.postId)
    }

    fun getCommentsFlow(postId: String): kotlinx.coroutines.flow.Flow<List<com.example.data.model.CommentItem>> = kotlinx.coroutines.flow.callbackFlow {
        val commentsRef = FirebaseDatabase.getInstance().getReference("post_comments").child(postId)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = mutableListOf<com.example.data.model.CommentItem>()
                for (child in snapshot.children) {
                    child.getValue(com.example.data.model.CommentItem::class.java)?.let { list.add(it) }
                }
                list.sortBy { it.createdAt }
                trySend(list)
            }
            override fun onCancelled(error: DatabaseError) {
                trySend(emptyList())
            }
        }
        commentsRef.addValueEventListener(listener)
        awaitClose { commentsRef.removeEventListener(listener) }
    }
}
