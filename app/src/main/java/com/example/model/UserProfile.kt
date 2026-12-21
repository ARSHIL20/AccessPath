package com.example.model

/**
 * Data model for User Profile.
 * Note: isEmailVerified defaults to false for guest/sample profiles and reflects
 * FirebaseAuth.currentUser?.isEmailVerified when authenticated via Google Sign-In.
 */
data class UserProfile(
    val id: String = "guest_local",
    val fullName: String = "Guest Explorer",
    val email: String = "",
    val phone: String = "",
    val location: String = "San Francisco, CA",
    val avatarIndex: Int = 0,
    val preferredProfile: AccessibilityProfile = AccessibilityProfile.WHEELCHAIR,
    val bio: String = "Exploring step-free entrances, elevators, accessible washrooms, and calm sensory environments.",
    val isEmailVerified: Boolean = false,
    val reviewsCount: Int = 0,
    val helpfulVotesCount: Int = 0,
    val savedPlacesCount: Int = 0
)
