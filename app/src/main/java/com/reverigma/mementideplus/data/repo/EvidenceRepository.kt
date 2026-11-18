package com.reverigma.mementideplus.data.repo

import com.reverigma.mementideplus.data.dao.ContractDao
import com.reverigma.mementideplus.data.dao.EvidenceDao
import com.reverigma.mementideplus.data.dao.HabitRecordDao
import com.reverigma.mementideplus.data.model.EvidenceRecord
import com.reverigma.mementideplus.data.model.HabitRecord
import com.reverigma.mementideplus.util.DateUtils
import kotlinx.coroutines.flow.Flow
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 契约打卡（原「证据提交」简化版）：
 * - 每次打卡可附一张图片 / 一段文字，也可什么都不附。
 * - 不再有验证码/视频/GPS/参照物/作废逻辑——所有打卡天然有效。
 * - 每日唯一：同一天重复提交覆盖（更新图片/文字/时间）。
 * - 若契约关联了习惯（linkedHabitId 非空），打卡同时给该习惯写入今日记录，
 *   让习惯的连续天数/本周次数在契约期间照常增长。
 */
@Singleton
class EvidenceRepository @Inject constructor(
    private val evidenceDao: EvidenceDao,
    private val contractDao: ContractDao,
    private val habitRecordDao: HabitRecordDao
) {
    fun records(contractId: String): Flow<List<EvidenceRecord>> = evidenceDao.observeByContract(contractId)

    /** 今天是否已打卡 */
    suspend fun hasToday(contractId: String): Boolean =
        evidenceDao.getByDate(contractId, DateUtils.todayStr()) != null

    /** 取消今天的打卡：删掉今日记录，并同步移除关联习惯今天的打卡 */
    suspend fun undoToday(contractId: String) {
        undo(contractId, DateUtils.todayStr())
    }

    /**
     * 撤回指定日期的契约打卡：删掉该日证据，并同步移除关联习惯当天的打卡记录。
     * 契约只允许「已完成 → 未完成」，绝不允许反向补录，因此这里没有对应的补写方法。
     */
    suspend fun undo(contractId: String, date: String) {
        evidenceDao.deleteByDate(contractId, date)
        val contract = contractDao.getById(contractId)
        if (contract != null && contract.linkedHabitId.isNotBlank()) {
            habitRecordDao.delete(contract.linkedHabitId, date)
        }
    }

    /**
     * 提交一次打卡。
     * @param photoPath 可选图片本地路径（空=无图）
     * @param note 可选文字备注（空=无字）
     * @return 写入的记录
     */
    suspend fun submit(
        contractId: String,
        photoPath: String = "",
        note: String = ""
    ): EvidenceRecord {
        val contract = contractDao.getById(contractId)
        val today = DateUtils.todayStr()
        val now = System.currentTimeMillis()

        // 每日唯一：已有今日记录则覆盖，否则新建
        val existing = evidenceDao.getByDate(contractId, today)
        val record = if (existing != null) {
            existing.copy(photoPath = photoPath, note = note, submittedAt = now, valid = true)
        } else {
            EvidenceRecord(
                id = UUID.randomUUID().toString(),
                contractId = contractId,
                date = today,
                submittedAt = now,
                photoPath = photoPath,
                note = note,
                valid = true
            )
        }
        evidenceDao.upsert(record)

        // 关联习惯自动打卡：契约提交即给关联习惯写今日 done 记录
        if (contract != null && contract.linkedHabitId.isNotBlank()) {
            habitRecordDao.upsert(
                HabitRecord(
                    habitId = contract.linkedHabitId,
                    date = today,
                    done = true,
                    timestamp = now
                )
            )
        }
        return record
    }
}
