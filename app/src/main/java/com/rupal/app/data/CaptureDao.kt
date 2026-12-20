package com.rupal.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CaptureDao {
    @Query("SELECT * FROM capture_events ORDER BY receivedAt DESC")
    fun observeAll(): Flow<List<CaptureEvent>>

    @Query("SELECT * FROM capture_events ORDER BY receivedAt DESC")
    suspend fun all(): List<CaptureEvent>

    /** Candidates for duplicate checks: originals only, never items already marked as duplicates. */
    @Query(
        "SELECT * FROM capture_events WHERE duplicateOfId IS NULL AND amountPaise IS NOT NULL " +
            "AND verdict NOT IN ('NOT_RECEIPT', 'FAILED') AND receivedAt BETWEEN :from AND :to"
    )
    suspend fun dedupCandidates(from: Long, to: Long): List<CaptureEvent>

    @Query("SELECT * FROM capture_events WHERE upiRef = :ref AND duplicateOfId IS NULL LIMIT 1")
    suspend fun byRef(ref: String): CaptureEvent?

    @Query("SELECT COUNT(*) FROM capture_events WHERE textHash = :hash")
    suspend fun countByHash(hash: String): Int

    @Insert
    suspend fun insert(event: CaptureEvent): Long

    @Query("DELETE FROM capture_events")
    suspend fun deleteAll()
}
