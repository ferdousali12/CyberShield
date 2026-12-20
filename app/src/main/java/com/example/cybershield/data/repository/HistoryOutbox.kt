package com.example.cybershield.data.repository

import android.content.Context
import android.util.AtomicFile
import org.json.JSONObject
import java.io.File
import java.io.FileNotFoundException

/** Persists writes that have yet to be acknowledged, separately for each signed-in account. */
internal class HistoryOutbox(context: Context) {
    private val directory = context.noBackupFilesDir

    fun read(uid: String, collection: String): Map<String, Map<String, Any>> = synchronized(lock) {
        val data = read(file(uid, collection))
        data.keys().asSequence().associateWith { id ->
            val record = data.getJSONObject(id)
            record.keys().asSequence().associateWith { record.get(it) }
        }
    }

    fun put(uid: String, collection: String, id: String, record: Map<String, Any>) =
        update(uid, collection) { it.put(id, JSONObject(record)) }

    fun remove(uid: String, collection: String, id: String) = update(uid, collection) { it.remove(id) }

    private fun update(uid: String, collection: String, change: (JSONObject) -> Unit) = synchronized(lock) {
        val file = file(uid, collection)
        val value = read(file)
        change(value)
        val output = file.startWrite()
        try {
            output.write(value.toString().toByteArray(Charsets.UTF_8))
            file.finishWrite(output)
        } catch (error: Exception) {
            file.failWrite(output)
            throw error
        }
    }

    private fun file(uid: String, collection: String): AtomicFile {
        val key = android.util.Base64.encodeToString(
            uid.toByteArray(Charsets.UTF_8),
            android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP or android.util.Base64.NO_PADDING
        )
        return AtomicFile(File(directory, "history-$key-$collection.json"))
    }

    private fun read(file: AtomicFile): JSONObject = try {
        JSONObject(file.readFully().toString(Charsets.UTF_8))
    } catch (_: FileNotFoundException) {
        JSONObject()
    }

    private companion object {
        val lock = Any()
    }
}
