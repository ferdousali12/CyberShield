package com.example.cybershield.data.repository

import com.example.cybershield.core.util.PasswordStrength
import com.example.cybershield.data.model.QuizResultRecord
import com.example.cybershield.data.model.ScanHistoryRecord
import com.google.firebase.FirebaseApp
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.Source
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

data class HistoryRead<T>(val records: List<T>, val syncMessage: String?)
enum class HistorySave { SYNCED, SAVED_ON_DEVICE }

class HistoryRepository {
    private val currentUserId: String?
        get() = runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull()

    suspend fun savePasswordStrength(strength: PasswordStrength): Result<HistorySave> =
        save(scans, mapOf(
            "type" to "PASSWORD",
            "result" to strength.label,
            "scannedAt" to System.currentTimeMillis()
        ))

    suspend fun saveUrl(target: String, result: String, source: String, scannedAt: Long): Result<HistorySave> =
        save(scans, mapOf("type" to "URL", "target" to target, "result" to result,
            "source" to source, "scannedAt" to scannedAt))

    suspend fun saveQuiz(score: Int, totalQuestions: Int, completedAt: Long, attemptId: String): Result<HistorySave> =
        save(quizzes, mapOf("score" to score, "totalQuestions" to totalQuestions, "completedAt" to completedAt),
            id = attemptId)

    suspend fun loadScans(): Result<HistoryRead<ScanHistoryRecord>> = load(scans) { id, data ->
        ScanHistoryRecord(
            scanId = id,
            type = data["type"] as? String ?: "URL",
            target = data["target"] as? String ?: "",
            result = data["result"] as? String ?: "Unknown",
            scannedAt = data.timestamp("scannedAt"),
            source = data["source"] as? String ?: "local"
        )
    }.map { history -> history.copy(records = history.records.sortedByDescending { it.scannedAt }) }

    suspend fun loadQuizResults(): Result<HistoryRead<QuizResultRecord>> = load(quizzes) { id, data ->
        QuizResultRecord(
            resultId = id,
            score = (data["score"] as? Number)?.toInt() ?: 0,
            totalQuestions = (data["totalQuestions"] as? Number)?.toInt() ?: 10,
            completedAt = data.timestamp("completedAt"),
            percentage = (data["percentage"] as? Number)?.toInt()
        )
    }.map { history -> history.copy(records = history.records.sortedByDescending { it.completedAt }) }

    suspend fun getScans(): Result<List<ScanHistoryRecord>> = loadScans().map { it.records }
    suspend fun getQuizResults(): Result<List<QuizResultRecord>> = loadQuizResults().map { it.records }

    suspend fun deleteScan(scanId: String): Result<Boolean> = withContext(Dispatchers.IO) {
        attempt {
            val uid = requireUser()
            val outbox = outbox()
            val db = FirebaseFirestore.getInstance()
            val ref = db.collection("users").document(uid).collection(scans).document(scanId)
            val deleted = withTimeoutOrNull(syncTimeoutMillis) { ref.delete().await(); true }
            check(deleted == true) { "Scan deletion needs a connection. Try again online." }
            outbox.remove(uid, scans, scanId)
            true
        }
    }

    private suspend fun save(
        collection: String,
        record: Map<String, Any>,
        id: String = UUID.randomUUID().toString()
    ): Result<HistorySave> = withContext(Dispatchers.IO) {
        attempt {
            val uid = requireUser()
            val outbox = outbox()
            outbox.put(uid, collection, id, record)
            val synced = attempt {
                val db = FirebaseFirestore.getInstance()
                val ref = db.collection("users").document(uid).collection(collection).document(id)
                val write = ref.set(record)
                write.addOnSuccessListener(Dispatchers.IO.asExecutor()) {
                    runCatching { outbox.remove(uid, collection, id) }
                }
                withTimeoutOrNull(syncTimeoutMillis) { write.await(); true }
            }.getOrNull() == true
            if (synced) HistorySave.SYNCED else HistorySave.SAVED_ON_DEVICE
        }
    }

    private suspend fun <T> load(
        collection: String,
        decode: (String, Map<String, Any>) -> T
    ): Result<HistoryRead<T>> = withContext(Dispatchers.IO) {
        attempt {
            val uid = requireUser()
            val outbox = outbox()
            val documents = FirebaseFirestore.getInstance().collection("users").document(uid).collection(collection)
            val pending = outbox.read(uid, collection)
            val remote = attempt {
                withTimeoutOrNull(syncTimeoutMillis) { documents.get(Source.SERVER).await() }
            }
            val server = remote.getOrNull()
            val snapshot: QuerySnapshot? = server ?: attempt {
                withTimeoutOrNull(syncTimeoutMillis) { documents.get(Source.CACHE).await() }
            }.getOrNull()
            val cached = snapshot?.documents.orEmpty().mapNotNull { doc ->
                doc.data?.let { doc.id to it }
            }.toMap()
            val message = when {
                server == null && (remote.exceptionOrNull() as? FirebaseFirestoreException)?.code ==
                    FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    "Cloud access is blocked. Showing activity saved on this device."
                server == null -> "Cloud history is unavailable. Showing activity saved on this device."
                pending.keys.any { it !in cached } -> "Some activity is saved on this device and waiting to sync."
                else -> null
            }
            if (server != null && currentUserId == uid) {
                val confirmed = server.documents.filterNot { it.metadata.hasPendingWrites() }.map { it.id }.toSet()
                pending.forEach { (id, record) ->
                    if (id in confirmed) {
                        outbox.remove(uid, collection, id)
                    } else if (id !in cached) {
                        documents.document(id).set(record).addOnSuccessListener(Dispatchers.IO.asExecutor()) {
                            runCatching { outbox.remove(uid, collection, id) }
                        }
                    }
                }
            }
            HistoryRead((cached + pending + outbox.read(uid, collection)).map { (id, data) -> decode(id, data) }, message)
        }
    }

    private fun outbox() = HistoryOutbox(FirebaseApp.getInstance().applicationContext)
    private fun requireUser(): String = checkNotNull(currentUserId) { "Sign in to access your history." }

    private fun Map<String, Any>.timestamp(key: String): Long = when (val value = this[key]) {
        is Number -> value.toLong()
        is Timestamp -> value.toDate().time
        else -> 0L
    }

    private inline fun <T> attempt(operation: () -> T): Result<T> = try {
        Result.success(operation())
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        Result.failure(error)
    }

    private companion object {
        const val scans = "scans"
        const val quizzes = "quizResults"
        const val syncTimeoutMillis = 3000L
    }
}
