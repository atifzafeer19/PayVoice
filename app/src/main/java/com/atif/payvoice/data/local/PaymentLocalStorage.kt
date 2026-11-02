package com.atif.payvoice.data.local

import com.atif.payvoice.domain.model.Payment
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

class PaymentLocalStorage(
    private val filesDir: File,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {

    private val file = File(filesDir, "payments.json")
    private val tempFile = File(filesDir, "payments.json.tmp")
    private val mutex = Mutex()

    suspend fun save(payment: Payment): Unit = withContext(ioDispatcher) {
        mutex.withLock {
            if (!filesDir.exists()) {
                filesDir.mkdirs()
            }
            FileOutputStream(file, true).bufferedWriter().use { writer ->
                writer.write(payment.toJson())
                writer.write("\n")
                writer.flush()
            }
        }
    }

    suspend fun loadAll(): List<Payment> = withContext(ioDispatcher) {
        mutex.withLock {
            if (!file.exists()) return@withContext emptyList()
            try {
                val list = mutableListOf<Payment>()
                file.forEachLine { line ->
                    val trimmed = line.trim()
                    if (trimmed.isNotEmpty()) {
                        list.add(Payment.fromJson(trimmed))
                    }
                }
                list.sortedByDescending { it.receivedAt }
            } catch (e: Exception) {
                when (e) {
                    is JSONException, is IOException -> emptyList()
                    else -> emptyList()
                }
            }
        }
    }

    suspend fun clear(): Unit = withContext(ioDispatcher) {
        mutex.withLock {
            if (file.exists()) {
                file.delete()
            }
            if (tempFile.exists()) {
                tempFile.delete()
            }
        }
    }

    suspend fun totalAmount(): Double = withContext(ioDispatcher) {
        loadAll().sumOf { it.amount }
    }

    suspend fun count(): Int = withContext(ioDispatcher) {
        loadAll().size
    }
}

fun Payment.toJson(): String {
    val json = JSONObject()
    json.put("id", id)
    json.put("amount", amount)
    json.put("currency", currency)
    json.put("senderName", senderName ?: JSONObject.NULL)
    json.put("sourceApp", sourceApp)
    json.put("transactionReference", transactionReference ?: JSONObject.NULL)
    json.put("receivedAt", receivedAt)
    return json.toString()
}

fun Payment.Companion.fromJson(jsonStr: String): Payment {
    val json = JSONObject(jsonStr)
    val senderName = if (json.has("senderName") && !json.isNull("senderName")) {
        json.getString("senderName")
    } else {
        null
    }
    val transactionReference = if (json.has("transactionReference") && !json.isNull("transactionReference")) {
        json.getString("transactionReference")
    } else {
        null
    }
    return Payment(
        id = json.getString("id"),
        amount = json.getDouble("amount"),
        currency = json.getString("currency"),
        senderName = senderName,
        sourceApp = json.getString("sourceApp"),
        transactionReference = transactionReference,
        receivedAt = json.getLong("receivedAt")
    )
}
