package com.regionalfoodscanner.app.data.remote

import com.google.firebase.Firebase
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.firestore
import com.regionalfoodscanner.app.data.model.ScanQuotaStatus
import kotlinx.coroutines.tasks.await
import java.time.LocalDate

/**
 * Tracks per-user scan usage in Firestore (`users/{uid}`) using atomic
 * `FieldValue.increment(1)` counters protected by ownership security rules.
 */
class FirestoreQuotaRepository(
    private val remoteConfigManager: RemoteConfigManager,
) {
    private val firestore by lazy { Firebase.firestore }

    suspend fun getQuotaStatus(uid: String): Result<ScanQuotaStatus> = runCatching {
        val dailyCap = remoteConfigManager.currentConfig().dailyScanQuotaCap
        val today = LocalDate.now().toEpochDay()
        val snapshot = firestore.collection(USERS_COLLECTION).document(uid).get().await()

        val lastScanDay = snapshot.getLong(FIELD_LAST_SCAN_DAY) ?: -1L
        val usedToday = if (lastScanDay == today) {
            (snapshot.getLong(FIELD_DAILY_COUNT) ?: 0L).toInt()
        } else {
            0
        }
        ScanQuotaStatus(usedToday = usedToday, dailyCap = dailyCap)
    }

    suspend fun incrementScanCounter(uid: String): Result<ScanQuotaStatus> = runCatching {
        val dailyCap = remoteConfigManager.currentConfig().dailyScanQuotaCap
        val today = LocalDate.now().toEpochDay()
        val docRef = firestore.collection(USERS_COLLECTION).document(uid)

        val newDailyCount = firestore.runTransaction { transaction ->
            val snapshot = transaction.get(docRef)
            val lastDay = snapshot.getLong(FIELD_LAST_SCAN_DAY) ?: -1L
            val currentDaily = if (lastDay == today) snapshot.getLong(FIELD_DAILY_COUNT) ?: 0L else 0L

            if (currentDaily >= dailyCap) {
                throw QuotaExceededException("Daily scan quota reached ($dailyCap/$dailyCap).")
            }

            if (!snapshot.exists()) {
                transaction.set(
                    docRef,
                    mapOf(
                        FIELD_DAILY_COUNT to 1L,
                        FIELD_TOTAL_COUNT to 1L,
                        FIELD_LAST_SCAN_DAY to today,
                        FIELD_UPDATED_AT to FieldValue.serverTimestamp(),
                    ),
                )
                1L
            } else if (lastDay == today) {
                transaction.update(
                    docRef,
                    mapOf(
                        FIELD_DAILY_COUNT to FieldValue.increment(1),
                        FIELD_TOTAL_COUNT to FieldValue.increment(1),
                        FIELD_UPDATED_AT to FieldValue.serverTimestamp(),
                    ),
                )
                currentDaily + 1L
            } else {
                transaction.update(
                    docRef,
                    mapOf(
                        FIELD_DAILY_COUNT to 1L,
                        FIELD_TOTAL_COUNT to FieldValue.increment(1),
                        FIELD_LAST_SCAN_DAY to today,
                        FIELD_UPDATED_AT to FieldValue.serverTimestamp(),
                    ),
                )
                1L
            }
        }.await()

        ScanQuotaStatus(usedToday = newDailyCount.toInt(), dailyCap = dailyCap)
    }

    private companion object {
        const val USERS_COLLECTION = "users"
        const val FIELD_DAILY_COUNT = "dailyScanCount"
        const val FIELD_TOTAL_COUNT = "totalScanCount"
        const val FIELD_LAST_SCAN_DAY = "lastScanEpochDay"
        const val FIELD_UPDATED_AT = "updatedAt"
    }
}

class QuotaExceededException(message: String) : IllegalStateException(message)
