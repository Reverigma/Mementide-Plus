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

    @Insert
    suspend fun insert(contract: Contract)

    @Update
    suspend fun update(contract: Contract)

    @Query("SELECT * FROM contracts ORDER BY createdAt DESC")
    suspend fun getAll(): List<Contract>
}
