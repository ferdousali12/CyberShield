package com.example.cybershield.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

class AuthRepository {
    private val auth: FirebaseAuth?
        get() = try {
            FirebaseAuth.getInstance()
        } catch (_: Exception) {
            null
        }

    val currentUser: FirebaseUser?
        get() = try {
            auth?.currentUser
        } catch (_: Exception) {
            null
        }

    suspend fun login(email: String, pass: String): Result<FirebaseUser?> {
        val firebaseAuth = auth ?: return Result.failure(
            Exception("Firebase not initialized. Please add google-services.json to the app/ folder.")
        )
        return try {
            val result = firebaseAuth.signInWithEmailAndPassword(email, pass).await()
            Result.success(result.user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun register(email: String, pass: String, name: String): Result<FirebaseUser?> {
        val firebaseAuth = auth ?: return Result.failure(
            Exception("Firebase not initialized. Please add google-services.json to the app/ folder.")
        )
        return try {
            val result = firebaseAuth.createUserWithEmailAndPassword(email, pass).await()
            val user = result.user
            if (user != null) {
                val profile = UserProfileChangeRequest.Builder().setDisplayName(name).build()
                // Account creation already succeeded. Profile can fall back to the email username.
                try {
                    user.updateProfile(profile).await()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                }
            }
            Result.success(user)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun logout() {
        try {
            auth?.signOut()
        } catch (_: Exception) {}
    }
}
