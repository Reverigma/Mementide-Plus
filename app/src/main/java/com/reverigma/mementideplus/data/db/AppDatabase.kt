package com.reverigma.mementideplus.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.reverigma.mementideplus.data.dao.AnniversaryDao
import com.reverigma.mementideplus.data.dao.HabitDao
import com.reverigma.mementideplus.data.dao.HabitRecordDao
import com.reverigma.mementideplus.data.dao.ContractDao
import com.reverigma.mementideplus.data.dao.EvidenceDao
import com.reverigma.mementideplus.data.model.Anniversary
import com.reverigma.mementideplus.data.model.Habit
import com.reverigma.mementideplus.data.model.HabitRecord
import com.reverigma.mementideplus.data.model.Contract
import com.reverigma.mementideplus.data.model.EvidenceRecord

@Database(
    entities = [Habit::class, HabitRecord::class, Anniversary::class, Contract::class, EvidenceRecord::class],
    version = 9,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun habitDao(): HabitDao
    abstract fun habitRecordDao(): HabitRecordDao
    abstract fun anniversaryDao(): AnniversaryDao
    abstract fun contractDao(): ContractDao
    abstract fun evidenceDao(): EvidenceDao

    companion object {
        /** v3 -> v4：habits 加 sortOrder、habit_records 加 timestamp、anniversaries 加 calendarType */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE habits ADD COLUMN sortOrder INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE habit_records ADD COLUMN timestamp INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE anniversaries ADD COLUMN calendarType TEXT NOT NULL DEFAULT 'solar'")
            }
        }

        /** v4 -> v5：habits / anniversaries 加 iconName（空=emoji，非空=Material Icon 名） */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE habits ADD COLUMN iconName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE anniversaries ADD COLUMN iconName TEXT NOT NULL DEFAULT ''")
            }
        }

        /** v5 -> v6：移除 emoji 图标，把空 iconName 的旧数据填充默认图标名（习惯=star，纪念日=cake） */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("UPDATE habits SET iconName = 'star' WHERE iconName = ''")
                db.execSQL("UPDATE anniversaries SET iconName = 'cake' WHERE iconName = ''")
            }
        }

        /** v6 -> v7：habits / anniversaries 加 imagePath（关联图片，海报背景用，默认空=无图） */
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE habits ADD COLUMN imagePath TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE anniversaries ADD COLUMN imagePath TEXT NOT NULL DEFAULT ''")
            }
        }

        /**
         * v7 -> v8：并入「强制自律」契约功能，新增 contracts / evidence_records 两张表。
         * 建表语句直接取自 Room 导出的 schema（app/schemas/.../8.json），
         * 保证与实体期望结构逐字段一致，迁移后不会触发 destructive 清库。
         */
        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `contracts` (" +
                        "`id` TEXT NOT NULL, `goalType` TEXT NOT NULL, `goalValue` TEXT NOT NULL, " +
                        "`periodDays` INTEGER NOT NULL, `depositAmount` INTEGER NOT NULL, `charityIds` TEXT NOT NULL, " +
                        "`status` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `coolEndAt` INTEGER NOT NULL, " +
                        "`activatedAt` INTEGER NOT NULL, `decidedCharityId` TEXT NOT NULL, `refLat` REAL NOT NULL, " +
                        "`refLng` REAL NOT NULL, `refNote` TEXT NOT NULL, `voidCount` INTEGER NOT NULL, " +
                        "`missedWeeks` INTEGER NOT NULL, `verdictAt` INTEGER NOT NULL, `preWarned` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `evidence_records` (" +
                        "`id` TEXT NOT NULL, `contractId` TEXT NOT NULL, `date` TEXT NOT NULL, " +
                        "`submittedAt` INTEGER NOT NULL, `code` TEXT NOT NULL, `videoPath` TEXT NOT NULL, " +
                        "`videoHash` TEXT NOT NULL, `gpsLat` REAL NOT NULL, `gpsLng` REAL NOT NULL, " +
                        "`refOk` INTEGER NOT NULL, `valid` INTEGER NOT NULL, `voidReason` TEXT NOT NULL, " +
                        "PRIMARY KEY(`id`))"
                )
            }
        }

        /**
         * v8 -> v9：把历史习惯/纪念日的「硬编码 Tailwind 亮色」统一迁移到与主题一致的复古暖色。
         * （旧色板与米纸主题冲突：靛蓝/天蓝/翠绿/品红等；仅替换已知的 9 个旧值，其它自定义色不动）
         */
        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val remap = """
                    CASE colorInt
                        WHEN -11581723 THEN -4896469    -- 靛蓝 4F46E5 → 朱砂 B5492B
                        WHEN -15817239 THEN -3905985    -- 天蓝 0EA5E9 → 陶土 C4663F
                        WHEN -15681151 THEN -3110340    -- 翠绿 10B981 → 琥珀 D08A3C
                        WHEN -680437  THEN -4552146     -- 琥珀 F59E0B → 蜂蜜 BA8A2E
                        WHEN -1096636 THEN -8746134     -- 红   EF4444 → 鼠尾草 7A8B6A
                        WHEN -7643914 THEN -11572406    -- 紫   8B5CF6 → 松绿 4F6B4A
                        WHEN -1292135 THEN -7579014     -- 品红 EC4899 → 紫藤 8C5A7A
                        WHEN -15419226 THEN -9745873    -- 青   14B8A6 → 墨棕 6B4A2F
                        WHEN -2024120 THEN -3905985     -- 玫瑰 E11D48 → 陶土 C4663F
                        ELSE colorInt
                    END
                """.trimIndent()
                db.execSQL("UPDATE habits SET colorInt = $remap")
                db.execSQL("UPDATE anniversaries SET colorInt = $remap")
            }
        }
    }
}
