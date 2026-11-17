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

    /** 取某契约某天的记录（用于每日唯一：同日重复提交覆盖） */
    @Query("SELECT * FROM evidence_records WHERE contractId = :contractId AND date = :date LIMIT 1")
    suspend fun getByDate(contractId: String, date: String): EvidenceRecord?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: EvidenceRecord)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(list: List<EvidenceRecord>)

    @Query("SELECT * FROM evidence_records")
    suspend fun getAll(): List<EvidenceRecord>

    @Query("DELETE FROM evidence_records WHERE contractId = :contractId")
    suspend fun deleteByContract(contractId: String)

    /** 取消当天打卡：删掉该契约当天的记录 */
    @Query("DELETE FROM evidence_records WHERE contractId = :contractId AND date = :date")
    suspend fun deleteByDate(contractId: String, date: String)

    @Query("DELETE FROM evidence_records")
    suspend fun deleteAll()
}
