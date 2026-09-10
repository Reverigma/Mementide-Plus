package com.reverigma.mementideplus.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.reverigma.mementideplus.data.model.EvidenceRecord
import kotlinx.coroutines.flow.Flow

@Dao
interface EvidenceDao {

    @Query("SELECT * FROM evidence_records WHERE contractId = :contractId ORDER BY date DESC")
    fun observeByContract(contractId: String): Flow<List<EvidenceRecord>>

    @Query("SELECT * FROM evidence_records WHERE contractId = :contractId ORDER BY date ASC")
    suspend fun getByContract(contractId: String): List<EvidenceRecord>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: EvidenceRecord)

    @Query("DELETE FROM evidence_records WHERE contractId = :contractId")
    suspend fun deleteByContract(contractId: String)
}
