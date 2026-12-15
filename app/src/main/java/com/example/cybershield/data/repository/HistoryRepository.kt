package com.example.cybershield.data.repository

import com.example.cybershield.core.util.PasswordStrength
import com.example.cybershield.data.model.QuizResultRecord
import com.example.cybershield.data.model.ScanHistoryRecord
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

class HistoryRepository {
    private val firestore: FirebaseFirestore?
        get() = try {
            FirebaseFirestore.getInstance()
        } catch (_: Exception) {
            null
        }

    private val auth: FirebaseAuth?
        get() = try {
            FirebaseAuth.getInstance()
        } catch (_: Exception) {
            null
        }

    private val currentUserId: String?
        get() = try {
            auth?.currentUser?.uid
        } catch (_: Exception) {
            null
        }

    suspend fun savePasswordStrength(strength: PasswordStrength): Result<Unit> {
        val db = firestore
        val uid = currentUserId
        if (db == null || uid == null) {
            return Result.failure(IllegalStateException("Sign in to save a password rating."))
        }

        return try {
            // The entered text and derived hashes never enter the history write.
            val record = mapOf(
                "type" to "PASSWORD",
                "result" to strength.label,
                "scannedAt" to System.currentTimeMillis()
            )
            db.collection("users").document(uid).collection("scans").add(record).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getScans(): Result<List<ScanHistoryRecord>> {
        val db = firestore
        val uid = currentUserId
        if (db == null || uid == null) {
            return Result.failure(IllegalStateException("Sign in to access your history."))
        }

        return try {
            val snapshot = db.collection("users")
                .document(uid)
                .collection("scans")
                .orderBy("scannedAt", Query.Direction.DESCENDING)
                .get()
                .await()

            val scans = snapshot.documents.mapNotNull { doc ->
                doc.toObject(ScanHistoryRecord::class.java)?.copy(scanId = doc.id)
            }
            Result.success(scans)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getQuizResults(): Result<List<QuizResultRecord>> {
        val db = firestore
        val uid = currentUserId
        if (db == null || uid == null) {
            return Result.failure(IllegalStateException("Sign in to access your history."))
        }

        return try {
            val snapshot = db.collection("users")
                .document(uid)
                .collection("quizResults")
                .orderBy("completedAt", Query.Direction.DESCENDING)
                .get()
                .await()

            val results = snapshot.documents.mapNotNull { doc ->
                doc.toObject(QuizResultRecord::class.java)?.copy(resultId = doc.id)
            }
            Result.success(results)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteScan(scanId: String): Result<Boolean> {
        val db = firestore
        val uid = currentUserId
        if (db == null || uid == null) {
            return Result.failure(IllegalStateException("Sign in to delete a scan."))
        }

        return try {
            db.collection("users")
                .document(uid)
                .collection("scans")
                .document(scanId)
                .delete()
                .await()
            Result.success(true)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
