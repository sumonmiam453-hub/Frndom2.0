package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.model.UserProfile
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

class UserRepository(private val context: Context) {

    private val dbRef: DatabaseReference? by lazy {
        try {
            if (com.google.firebase.FirebaseApp.getApps(context).isNotEmpty()) {
                FirebaseDatabase.getInstance().getReference("users")
            } else {
                null
            }
        } catch (e: Exception) {
            Log.w("UserRepository", "FirebaseDatabase not initialized: ${e.message}")
            null
        }
    }

    fun getUserProfileFlow(uid: String): Flow<UserProfile?> = callbackFlow {
        if (uid.isBlank() || dbRef == null) {
            trySend(null)
            close()
            return@callbackFlow
        }

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val profile = snapshot.getValue(UserProfile::class.java)
                trySend(profile)
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(null)
            }
        }

        val userRef = dbRef?.child(uid)
        userRef?.addValueEventListener(listener)

        awaitClose {
            userRef?.removeEventListener(listener)
        }
    }

    fun getAllUsersFlow(): Flow<List<UserProfile>> = callbackFlow {
        if (dbRef == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = mutableListOf<UserProfile>()
                for (child in snapshot.children) {
                    val user = child.getValue(UserProfile::class.java)
                    if (user != null) {
                        list.add(user)
                    }
                }
                trySend(list)
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(emptyList())
            }
        }

        dbRef?.addValueEventListener(listener)
        awaitClose {
            dbRef?.removeEventListener(listener)
        }
    }

    fun getLocalUserProfile(uid: String): UserProfile? {
        val prefs = context.getSharedPreferences("frndom_user_cache", Context.MODE_PRIVATE)
        val json = prefs.getString("user_$uid", null) ?: return null
        return try {
            val obj = org.json.JSONObject(json)
            UserProfile(
                uid = obj.optString("uid", uid),
                firstName = obj.optString("firstName", ""),
                lastName = obj.optString("lastName", ""),
                fullName = obj.optString("fullName", ""),
                email = obj.optString("email", ""),
                profilePictureUrl = obj.optString("profilePictureUrl", "")
            )
        } catch (_: Exception) {
            null
        }
    }

    fun saveLocalUserProfile(profile: UserProfile) {
        val prefs = context.getSharedPreferences("frndom_user_cache", Context.MODE_PRIVATE)
        val json = org.json.JSONObject().apply {
            put("uid", profile.uid)
            put("firstName", profile.firstName)
            put("lastName", profile.lastName)
            put("fullName", profile.fullName)
            put("email", profile.email)
            put("profilePictureUrl", profile.profilePictureUrl)
        }.toString()
        prefs.edit().putString("user_${profile.uid}", json).apply()

        // Also add to saved accounts set
        val existingAccounts = getSavedAccounts().toMutableList()
        val index = existingAccounts.indexOfFirst { it.uid == profile.uid }
        if (index >= 0) {
            existingAccounts[index] = profile
        } else {
            existingAccounts.add(profile)
        }
        val arr = org.json.JSONArray()
        existingAccounts.forEach { acc ->
            arr.put(org.json.JSONObject().apply {
                put("uid", acc.uid)
                put("firstName", acc.firstName)
                put("lastName", acc.lastName)
                put("fullName", acc.fullName)
                put("email", acc.email)
                put("profilePictureUrl", acc.profilePictureUrl)
            })
        }
        prefs.edit().putString("saved_accounts_list", arr.toString()).apply()
    }

    fun getSavedAccounts(): List<UserProfile> {
        val prefs = context.getSharedPreferences("frndom_user_cache", Context.MODE_PRIVATE)
        val json = prefs.getString("saved_accounts_list", null) ?: return emptyList()
        val list = mutableListOf<UserProfile>()
        try {
            val arr = org.json.JSONArray(json)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    UserProfile(
                        uid = obj.optString("uid", ""),
                        firstName = obj.optString("firstName", ""),
                        lastName = obj.optString("lastName", ""),
                        fullName = obj.optString("fullName", ""),
                        email = obj.optString("email", ""),
                        profilePictureUrl = obj.optString("profilePictureUrl", "")
                    )
                )
            }
        } catch (_: Exception) {}
        return list
    }

    fun updateUserProfile(profile: UserProfile, onComplete: (Boolean) -> Unit = {}) {
        saveLocalUserProfile(profile)
        if (profile.uid.isBlank() || dbRef == null) return
        dbRef?.child(profile.uid)?.setValue(profile.toMap())
            ?.addOnCompleteListener { task ->
                onComplete(task.isSuccessful)
            }
    }

    fun toggleFollow(currentUserId: String, targetUserId: String) {
        if (currentUserId.isBlank() || targetUserId.isBlank() || currentUserId == targetUserId || dbRef == null) return

        val currentUserFollowingRef = dbRef?.child(currentUserId)?.child("followingMap")?.child(targetUserId)
        val targetUserFollowerRef = dbRef?.child(targetUserId)?.child("followersMap")?.child(currentUserId)

        currentUserFollowingRef?.get()?.addOnSuccessListener { snapshot ->
            val isFollowing = snapshot.exists() && snapshot.getValue(Boolean::class.java) == true

            if (isFollowing) {
                // Unfollow
                currentUserFollowingRef.removeValue()
                targetUserFollowerRef?.removeValue()

                // Update count
                dbRef?.child(currentUserId)?.child("followingCount")?.get()?.addOnSuccessListener { snap ->
                    val count = (snap.getValue(Int::class.java) ?: 1) - 1
                    dbRef?.child(currentUserId)?.child("followingCount")?.setValue(count.coerceAtLeast(0))
                }
                dbRef?.child(targetUserId)?.child("followersCount")?.get()?.addOnSuccessListener { snap ->
                    val count = (snap.getValue(Int::class.java) ?: 1) - 1
                    dbRef?.child(targetUserId)?.child("followersCount")?.setValue(count.coerceAtLeast(0))
                }
            } else {
                // Follow
                currentUserFollowingRef.setValue(true)
                targetUserFollowerRef?.setValue(true)

                // Trigger follow notification
                val sender: UserProfile? = getLocalUserProfile(currentUserId)
                val senderName = if (sender != null && sender.fullName.isNotBlank()) {
                    sender.fullName
                } else if (sender != null && (sender.firstName.isNotBlank() || sender.lastName.isNotBlank())) {
                    "${sender.firstName} ${sender.lastName}".trim()
                } else {
                    "Someone"
                }
                val senderAvatar = sender?.profilePictureUrl ?: ""
                NotificationRepository(context).addNotification(
                    com.example.data.model.NotificationItem(
                        recipientId = targetUserId,
                        senderId = currentUserId,
                        senderName = senderName,
                        senderAvatarUrl = senderAvatar,
                        type = "follow",
                        content = "started following you.",
                        timestamp = System.currentTimeMillis()
                    )
                )

                // Update count
                dbRef?.child(currentUserId)?.child("followingCount")?.get()?.addOnSuccessListener { snap ->
                    val count = (snap.getValue(Int::class.java) ?: 0) + 1
                    dbRef?.child(currentUserId)?.child("followingCount")?.setValue(count)
                }
                dbRef?.child(targetUserId)?.child("followersCount")?.get()?.addOnSuccessListener { snap ->
                    val count = (snap.getValue(Int::class.java) ?: 0) + 1
                    dbRef?.child(targetUserId)?.child("followersCount")?.setValue(count)
                }
            }
        }
    }
}
