package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.model.StoryItem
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

class StoryRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("frndom_stories_prefs", Context.MODE_PRIVATE)

    private val dbRef: DatabaseReference? by lazy {
        try {
            if (com.google.firebase.FirebaseApp.getApps(context).isNotEmpty()) {
                FirebaseDatabase.getInstance().getReference("stories")
            } else {
                null
            }
        } catch (e: Exception) {
            Log.w("StoryRepository", "FirebaseDatabase not ready: ${e.message}")
            null
        }
    }

    private val _storiesFlow = MutableStateFlow<List<StoryItem>>(getLocalStories())
    val storiesFlow = _storiesFlow.asStateFlow()

    init {
        listenToFirebaseStories()
    }

    private fun listenToFirebaseStories() {
        try {
            dbRef?.addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val list = mutableListOf<StoryItem>()
                    val now = System.currentTimeMillis()
                    for (child in snapshot.children) {
                        val story = child.getValue(StoryItem::class.java)
                        if (story != null && story.expiresAt > now) {
                            list.add(story)
                        }
                    }
                    val sorted = list.sortedByDescending { it.createdAt }
                    saveLocalStories(sorted)
                    _storiesFlow.value = sorted
                }

                override fun onCancelled(error: DatabaseError) {
                    Log.w("StoryRepository", "Firebase stories cancelled: ${error.message}")
                }
            })
        } catch (e: Exception) {
            Log.e("StoryRepository", "Error setting up stories listener: ${e.message}")
        }
    }

    fun getLocalStories(): List<StoryItem> {
        val json = prefs.getString("cached_stories", null) ?: return emptyList()
        val list = mutableListOf<StoryItem>()
        val now = System.currentTimeMillis()
        try {
            val arr = JSONArray(json)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val expiresAt = obj.optLong("expiresAt", now + 86400000)
                if (expiresAt > now) {
                    list.add(
                        StoryItem(
                            id = obj.optString("id", UUID.randomUUID().toString()),
                            userId = obj.optString("userId", ""),
                            userName = obj.optString("userName", "User"),
                            userAvatar = obj.optString("userAvatar", ""),
                            mediaUrl = obj.optString("mediaUrl", ""),
                            mediaType = obj.optString("mediaType", "image"),
                            caption = obj.optString("caption", ""),
                            backgroundStyle = obj.optString("backgroundStyle", "none"),
                            createdAt = obj.optLong("createdAt", now),
                            expiresAt = expiresAt
                        )
                    )
                }
            }
        } catch (e: Exception) {
            Log.e("StoryRepository", "Error parsing stories: ${e.message}")
        }
        return list.sortedByDescending { it.createdAt }
    }

    fun saveLocalStories(stories: List<StoryItem>) {
        try {
            val arr = JSONArray()
            for (s in stories) {
                val obj = JSONObject().apply {
                    put("id", s.id)
                    put("userId", s.userId)
                    put("userName", s.userName)
                    put("userAvatar", s.userAvatar)
                    put("mediaUrl", s.mediaUrl)
                    put("mediaType", s.mediaType)
                    put("caption", s.caption)
                    put("backgroundStyle", s.backgroundStyle)
                    put("createdAt", s.createdAt)
                    put("expiresAt", s.expiresAt)
                }
                arr.put(obj)
            }
            prefs.edit().putString("cached_stories", arr.toString()).apply()
        } catch (e: Exception) {
            Log.e("StoryRepository", "Error saving cached stories: ${e.message}")
        }
    }

    fun createStory(story: StoryItem) {
        val newStory = if (story.id.isBlank()) story.copy(id = UUID.randomUUID().toString()) else story
        val current = _storiesFlow.value.toMutableList()
        current.add(0, newStory)
        _storiesFlow.value = current
        saveLocalStories(current)

        try {
            dbRef?.child(newStory.id)?.setValue(newStory.toMap())
        } catch (e: Exception) {
            Log.e("StoryRepository", "Firebase create story error: ${e.message}")
        }
    }
}
