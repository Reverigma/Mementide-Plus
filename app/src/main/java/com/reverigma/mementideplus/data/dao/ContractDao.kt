package com.reverigma.mementideplus.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.reverigma.mementideplus.data.model.Contract
import kotlinx.coroutines.flow.Flow

@Dao
interface ContractDao {

    /** 观察所有契约（最新在前） */
    @Query("SELECT * FROM contracts ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<Contract>>

    @Query("SELECT * FROM contracts WHERE id = :id")
    suspend fun getById(id: String): Contract?

    /** 该习惯当前的非终态契约（cooling/pending/active 最多一个，约束保证唯一） */
    @Query("SELECT * FROM contracts WHERE linkedHabitId = :habitId AND status IN ('cooling','pending','active') LIMIT 1")
    suspend fun activeForHabit(habitId: String): Contract?

    /** 该习惯的已结束契约（success/failed/cancelled），按判定时间倒序 */
    @Query("SELECT * FROM contracts WHERE linkedHabitId = :habitId AND status IN ('success','failed','cancelled') ORDER BY verdictAt DESC")
    suspend fun historyForHabit(habitId: String): List<Contract>

    @Insert
    suspend fun insert(contract: Contract)

    @Insert
    suspend fun insertAll(list: List<Contract>)

    @Update
    suspend fun update(contract: Contract)

    @Query("SELECT * FROM contracts ORDER BY createdAt DESC")
    suspend fun getAll(): List<Contract>

    /** 冷静期内取消的次数（取消时刻早于冷静期结束） */
    @Query("SELECT COUNT(*) FROM contracts WHERE status = 'cancelled' AND verdictAt > 0 AND verdictAt < coolEndAt")
    suspend fun countCancelledInCooling(): Int

    /** 熬过冷静期后放弃的次数（取消时刻不早于冷静期结束） */
    @Query("SELECT COUNT(*) FROM contracts WHERE status = 'cancelled' AND verdictAt > 0 AND verdictAt >= coolEndAt")
    suspend fun countCancelledAfterCooling(): Int

    /** 未结束契约数量（cooling/pending/active） */
    @Query("SELECT COUNT(*) FROM contracts WHERE status IN ('cooling','pending','active')")
    suspend fun countUnfinished(): Int

    @Query("DELETE FROM contracts")
    suspend fun deleteAll()
}
