package com.reverigma.mementideplus.data.repo

import androidx.room.withTransaction
import com.reverigma.mementideplus.data.dao.AnniversaryDao
import com.reverigma.mementideplus.data.dao.ContractDao
import com.reverigma.mementideplus.data.dao.EvidenceDao
import com.reverigma.mementideplus.data.dao.HabitDao
import com.reverigma.mementideplus.data.dao.HabitRecordDao
import com.reverigma.mementideplus.data.db.AppDatabase
import com.reverigma.mementideplus.data.model.Anniversary
import com.reverigma.mementideplus.data.model.CALENDAR_LUNAR
import com.reverigma.mementideplus.data.model.CALENDAR_SOLAR
import com.reverigma.mementideplus.data.model.Contract
import com.reverigma.mementideplus.data.model.EvidenceRecord
import com.reverigma.mementideplus.data.model.Habit
import com.reverigma.mementideplus.data.model.HabitRecord
import com.reverigma.mementideplus.data.model.REPEAT_YEARLY
import com.reverigma.mementideplus.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 本机备份：把所有习惯 / 打卡记录 / 契约 / 契约打卡记录 / 纪念日导出为 JSON，或从 JSON 导入覆盖。
 * 纯本地，不依赖任何云端或联网权限。
 * 备份格式 version 2（含契约数据）；导入兼容 version 1（无契约数据，契约相关表清空）。
 */
@Singleton
class BackupRepository @Inject constructor(
    private val db: AppDatabase,
    private val habitDao: HabitDao,
    private val recordDao: HabitRecordDao,
    private val anniDao: AnniversaryDao,
    private val contractDao: ContractDao,
    private val evidenceDao: EvidenceDao
) {
    suspend fun exportJson(): String = withContext(Dispatchers.IO) {
        val habits = habitDao.getAll()
        val records = recordDao.getAll()
        val annis = anniDao.getAll()
        val contracts = contractDao.getAll()
        val evidences = evidenceDao.getAll()

        val root = JSONObject().apply {
            put("app", "Mementide Plus")
            put("version", 2)
            put("exportedAt", DateUtils.todayStr())
        }
        val jh = JSONArray()
        habits.forEach { h ->
            jh.put(JSONObject().apply {
                put("id", h.id)
                put("name", h.name)
                put("emoji", h.emoji)
                put("iconName", h.iconName)
                put("imagePath", h.imagePath)
                put("colorInt", h.colorInt)
                put("targetPerWeek", h.targetPerWeek)
                put("sortOrder", h.sortOrder)
                put("createdAt", h.createdAt)
                put("forgivenScars", h.forgivenScars)
            })
        }
        root.put("habits", jh)

        val jr = JSONArray()
        records.forEach { r ->
            jr.put(JSONObject().apply {
                put("habitId", r.habitId)
                put("date", r.date)
                put("done", r.done)
                put("timestamp", r.timestamp)
            })
        }
        root.put("records", jr)

        val jc = JSONArray()
        contracts.forEach { c ->
            jc.put(JSONObject().apply {
                put("id", c.id)
                put("name", c.name)
                put("linkedHabitId", c.linkedHabitId)
                put("minWeeklySubmits", c.minWeeklySubmits)
                put("periodDays", c.periodDays)
                put("depositAmount", c.depositAmount)
                put("charityIds", c.charityIds)
                put("status", c.status)
                put("createdAt", c.createdAt)
                put("coolEndAt", c.coolEndAt)
                put("activatedAt", c.activatedAt)
                put("decidedCharityId", c.decidedCharityId)
                put("missedWeeks", c.missedWeeks)
                put("verdictAt", c.verdictAt)
                put("preWarned", c.preWarned)
            })
        }
        root.put("contracts", jc)

        val je = JSONArray()
        evidences.forEach { e ->
            je.put(JSONObject().apply {
                put("id", e.id)
                put("contractId", e.contractId)
                put("date", e.date)
                put("submittedAt", e.submittedAt)
                put("photoPath", e.photoPath)
                put("note", e.note)
            })
        }
        root.put("evidences", je)

        val ja = JSONArray()
        annis.forEach { a ->
            ja.put(JSONObject().apply {
                put("id", a.id)
                put("name", a.name)
                put("emoji", a.emoji)
                put("iconName", a.iconName)
                put("imagePath", a.imagePath)
                put("colorInt", a.colorInt)
                put("date", a.date)
                put("repeatType", a.repeatType)
                put("note", a.note)
                put("calendarType", a.calendarType)
                put("createdAt", a.createdAt)
            })
        }
        root.put("anniversaries", ja)

        root.toString(2)
    }

    /**
     * 导入并覆盖现有数据，返回导入的记录总条数。
     * 整体在单个数据库事务中执行：任一步失败则回滚，不会出现"删光了却没写入"的数据丢失。
     * 导入顺序：习惯 → 打卡记录 → 契约 → 契约打卡记录 → 纪念日（保证 linkedHabitId 引用有效）。
     */
    suspend fun importJson(json: String): Int = withContext(Dispatchers.IO) {
        val root = JSONObject(json)
        if (root.optString("app") != "Mementide Plus") {
            throw IllegalArgumentException("文件格式不正确：不是 Mementide Plus 的备份文件")
        }

        val habits = mutableListOf<Habit>()
        val jh = root.optJSONArray("habits") ?: JSONArray()
        for (i in 0 until jh.length()) {
            val o = jh.getJSONObject(i)
            habits.add(
                Habit(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    emoji = o.optString("emoji", "✅"),
                    iconName = o.optString("iconName", ""),
                    imagePath = o.optString("imagePath", ""),
                    colorInt = o.optInt("colorInt", 0xFF1F7FD0.toInt()),
                    targetPerWeek = o.optInt("targetPerWeek", 7),
                    sortOrder = o.optInt("sortOrder", i),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                    forgivenScars = o.optInt("forgivenScars", 0)
                )
            )
        }

        val records = mutableListOf<HabitRecord>()
        val jr = root.optJSONArray("records") ?: JSONArray()
        for (i in 0 until jr.length()) {
            val o = jr.getJSONObject(i)
            records.add(
                HabitRecord(
                    habitId = o.getString("habitId"),
                    date = o.getString("date"),
                    done = o.optBoolean("done", true),
                    timestamp = o.optLong("timestamp", 0L)
                )
            )
        }

        val contracts = mutableListOf<Contract>()
        val jc = root.optJSONArray("contracts") ?: JSONArray()
        for (i in 0 until jc.length()) {
            val o = jc.getJSONObject(i)
            contracts.add(
                Contract(
                    id = o.getString("id"),
                    name = o.optString("name", ""),
                    linkedHabitId = o.optString("linkedHabitId", ""),
                    minWeeklySubmits = o.optInt("minWeeklySubmits", 3),
                    periodDays = o.optInt("periodDays", 30),
                    depositAmount = o.optInt("depositAmount", 100),
                    charityIds = o.optString("charityIds", ""),
                    status = o.optString("status", "cooling"),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                    coolEndAt = o.optLong("coolEndAt", 0L),
                    activatedAt = o.optLong("activatedAt", 0L),
                    decidedCharityId = o.optString("decidedCharityId", ""),
                    missedWeeks = o.optInt("missedWeeks", 0),
                    verdictAt = o.optLong("verdictAt", 0L),
                    preWarned = o.optBoolean("preWarned", false)
                )
            )
        }

        val evidences = mutableListOf<EvidenceRecord>()
        val je = root.optJSONArray("evidences") ?: JSONArray()
        for (i in 0 until je.length()) {
            val o = je.getJSONObject(i)
            evidences.add(
                EvidenceRecord(
                    id = o.getString("id"),
                    contractId = o.getString("contractId"),
                    date = o.getString("date"),
                    submittedAt = o.optLong("submittedAt", 0L),
                    photoPath = o.optString("photoPath", ""),
                    note = o.optString("note", "")
                )
            )
        }

        val annis = mutableListOf<Anniversary>()
        val ja = root.optJSONArray("anniversaries") ?: JSONArray()
        for (i in 0 until ja.length()) {
            val o = ja.getJSONObject(i)
            annis.add(
                Anniversary(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    emoji = o.optString("emoji", "🎉"),
                    iconName = o.optString("iconName", ""),
                    imagePath = o.optString("imagePath", ""),
                    colorInt = o.optInt("colorInt", 0xFF1F7FD0.toInt()),
                    date = o.getString("date"),
                    repeatType = o.optString("repeatType", REPEAT_YEARLY),
                    note = o.optString("note", ""),
                    calendarType = o.optString("calendarType", "").ifEmpty {
                        if (o.getString("date").split("-").size == 3) CALENDAR_SOLAR else CALENDAR_LUNAR
                    },
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }

        db.withTransaction {
            habitDao.deleteAll()
            recordDao.deleteAll()
            contractDao.deleteAll()
            evidenceDao.deleteAll()
            anniDao.deleteAll()
            if (habits.isNotEmpty()) habitDao.insertAll(habits)
            if (records.isNotEmpty()) recordDao.insertAll(records)
            if (contracts.isNotEmpty()) contractDao.insertAll(contracts)
            if (evidences.isNotEmpty()) evidenceDao.insertAll(evidences)
            if (annis.isNotEmpty()) anniDao.insertAll(annis)
        }

        habits.size + records.size + contracts.size + evidences.size + annis.size
    }
}
