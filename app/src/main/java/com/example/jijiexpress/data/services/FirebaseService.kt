// File: data/services/FirebaseService.kt
package com.example.jijiexpress.data.services

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.storage.FirebaseStorage

object FirebaseService {

    // Firebase Auth instance
    val auth: FirebaseAuth = FirebaseAuth.getInstance()

    // Firebase Realtime Database instance
    val database: FirebaseDatabase = FirebaseDatabase.getInstance()

    // Firebase Storage instance
    val storage: FirebaseStorage = FirebaseStorage.getInstance()

    // Get the current user's UID (null if not logged in)
    fun getCurrentUserId(): String? {
        return auth.currentUser?.uid
    }

    // Check if a user is currently logged in
    fun isUserLoggedIn(): Boolean {
        return auth.currentUser != null
    }
}
