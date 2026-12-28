package com.example.cybershield.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

internal class EmailVerificationRequired : Exception("Verify your email before signing in.")

class AuthRepository {
    private val auth: FirebaseAuth?
        get() = try {
            FirebaseAuth.getInstance()
        } catch (_: Exception) {
            null
        }

    val currentUser: FirebaseUser?
        get() = auth?.currentUser

    suspend fun login(email: String, pass: String): Result<FirebaseUser> {
        val firebaseAuth = auth ?: return unavailable()
        var keepSession = false
        try {
            val user = checkNotNull(firebaseAuth.signInWithEmailAndPassword(email, pass).await().user)
            user.reload().await()
            val verifiedUser = checkNotNull(firebaseAuth.currentUser)
            if (!verifiedUser.isEmailVerified) return Result.failure(EmailVerificationRequired())
            keepSession = true
            return Result.success(verifiedUser)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return Result.failure(e)
        } finally {
            if (!keepSession) firebaseAuth.signOut()
        }
    }

    // A false result means the account exists and the email must be resent.
    suspend fun register(email: String, pass: String, name: String): Result<Boolean> {
        val firebaseAuth = auth ?: return unavailable()
        try {
            val user = checkNotNull(firebaseAuth.createUserWithEmailAndPassword(email, pass).await().user)
            val profile = UserProfileChangeRequest.Builder().setDisplayName(name).build()
            try {
                user.updateProfile(profile).await()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // The account can use the email address as its display name.
            }
            return try {
                user.sendEmailVerification().await()
                Result.success(true)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                Result.success(false)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return Result.failure(e)
        } finally {
            firebaseAuth.signOut()
        }
    }

    suspend fun resendVerification(email: String, pass: String): Result<Boolean> {
        val firebaseAuth = auth ?: return unavailable()
        try {
            val user = checkNotNull(firebaseAuth.signInWithEmailAndPassword(email, pass).await().user)
            user.reload().await()
            if (firebaseAuth.currentUser?.isEmailVerified == true) return Result.success(false)
            user.sendEmailVerification().await()
            return Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return Result.failure(e)
        } finally {
            firebaseAuth.signOut()
        }
    }

    fun logout() {
        auth?.signOut()
    }

    private fun <T> unavailable(): Result<T> =
        Result.failure(IllegalStateException("Firebase Authentication is unavailable."))
}
