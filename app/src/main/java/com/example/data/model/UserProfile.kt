package com.example.data.model

import com.google.firebase.database.IgnoreExtraProperties

@IgnoreExtraProperties
data class UserProfile(
    val uid: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val fullName: String = "",
    val identifierType: String = "email", // "email" or "phone"
    val email: String = "",
    val phoneNumber: String = "",
    val gender: String = "",
    val birthDay: Int = 1,
    val birthMonth: Int = 1,
    val birthYear: Int = 2000,
    val formattedBirthDate: String = "",
    val profilePictureUrl: String = "",
    val coverPictureUrl: String = "",
    val bio: String = "",
    val work: String = "",
    val education: String = "",
    val currentCity: String = "",
    val hometown: String = "",
    val relationshipStatus: String = "",
    val followersCount: Int = 0,
    val followingCount: Int = 0,
    val followersMap: Map<String, Boolean> = emptyMap(),
    val followingMap: Map<String, Boolean> = emptyMap(),
    val createdAt: Long = System.currentTimeMillis(),
    val lastLoginAt: Long = System.currentTimeMillis()
) {
    fun toMap(): Map<String, Any> {
        return mapOf(
            "uid" to uid,
            "firstName" to firstName,
            "lastName" to lastName,
            "fullName" to fullName,
            "identifierType" to identifierType,
            "email" to email,
            "phoneNumber" to phoneNumber,
            "gender" to gender,
            "birthDay" to birthDay,
            "birthMonth" to birthMonth,
            "birthYear" to birthYear,
            "formattedBirthDate" to formattedBirthDate,
            "profilePictureUrl" to profilePictureUrl,
            "coverPictureUrl" to coverPictureUrl,
            "bio" to bio,
            "work" to work,
            "education" to education,
            "currentCity" to currentCity,
            "hometown" to hometown,
            "relationshipStatus" to relationshipStatus,
            "followersCount" to followersCount,
            "followingCount" to followingCount,
            "followersMap" to followersMap,
            "followingMap" to followingMap,
            "createdAt" to createdAt,
            "lastLoginAt" to lastLoginAt
        )
    }
}
