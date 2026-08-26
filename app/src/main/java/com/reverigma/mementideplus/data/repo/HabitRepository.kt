package com.reverigma.mementideplus.data.repo

import androidx.room.withTransaction
import com.reverigma.mementideplus.data.dao.HabitDao
import com.reverigma.mementideplus.data.dao.HabitRecordDao
import com.reverigma.mementideplus.data.db.AppDatabase
import com.reverigma.mementideplus.data.model.Habit
import com.reverigma.mementideplus.data.model.HabitRecord
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HabitRepository @Inject constructor(
    private val db: AppDatabase,
    private val habitDao: HabitDao,
    private val recordDao: HabitRecordDao
) {
    fun habits(): Flow<List<Habit>> = habitDao.observeHabits()

    /** 全部打卡记录（响应式流，供首页聚合，替代逐习惯 N+1 查询） */
    fun allRecords(): Flow<List<HabitRecord>> = recordDao.observeAll()

    suspend fun addHabit(h: Habit) = habitDao.insert(h)
    suspend fun updateHabit(h: Habit) = habitDao.update(h)

    /** 删除习惯并级联删除其全部打卡记录（单事务，避免"记录已删、习惯还在"的中间态） */
    suspend fun deleteHabit(h: Habit) {
        db.withTransaction {
            recordDao.deleteByHabit(h.id)
            habitDao.delete(h)
        }
    }

    /** 打卡/撤销打卡；记录打卡时间戳（epoch millis） */
    suspend fun setDone(habitId: String, date: String, done: Boolean, timestamp: Long = System.currentTimeMillis()) {
        recordDao.upsert(HabitRecord(habitId, date, done, timestamp))
    }

    suspend fun isDone(habitId: String, date: String): Boolean =
        recordDao.get(habitId, date)?.done == true

    suspend fun getDoneDates(habitId: String): Set<String> =
        recordDao.getDoneDates(habitId).toSet()
}
