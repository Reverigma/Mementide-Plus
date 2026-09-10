package com.reverigma.mementideplus.data.repo

import com.reverigma.mementideplus.data.dao.ContractDao
import com.reverigma.mementideplus.data.dao.EvidenceDao
import com.reverigma.mementideplus.data.model.EvidenceRecord
import com.reverigma.mementideplus.data.model.RULE_GPS_TOLERANCE_METERS
import com.reverigma.mementideplus.util.DateUtils
import com.reverigma.mementideplus.util.EvidenceUtils
import kotlinx.coroutines.flow.Flow
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 证据上传（本地）：
 * - 生成当日 4 位验证码
 * - 计算视频 SHA-256（原视频留本地，只存哈希+时间戳+GPS）
 * - 防作弊校验：GPS 与首次参照点距离 >10km → 该次作废；参照物不一致 → 作废
 * - 作废计数回写契约
 */
@Singleton
class EvidenceRepository @Inject constructor(
    private val evidenceDao: EvidenceDao,
    private val contractDao: ContractDao
) {
    fun records(contractId: String): Flow<List<EvidenceRecord>> = evidenceDao.observeByContract(contractId)

    suspend fun todayCode(contractId: String): String = EvidenceUtils.dailyCode(contractId, DateUtils.todayStr())

    /**
     * 提交一次证据。
     * @param videoFile 本地视频（可空=仅占位提交）
     * @param lat/lng 当前 GPS（0,0 表示未取到）
     * @param refOk 参照物是否与首次一致（由用户勾选/后续图像比对）
     * @return 提交结果（含是否有效、作废原因）
     */
    suspend fun submit(
        contractId: String,
        videoFile: File?,
        lat: Double,
        lng: Double,
        code: String,
        refOk: Boolean = true
    ): EvidenceRecord {
        val contract = contractDao.getById(contractId)
        val today = DateUtils.todayStr()
        val now = System.currentTimeMillis()

        var voidReason = ""
        if (!refOk) voidReason = "参照物与首次不一致"
        // GPS 校验（首次作为参照点）
        if (voidReason.isEmpty() && contract != null && contract.refLat != 0.0 && lat != 0.0) {
            val dist = EvidenceUtils.distanceMeters(contract.refLat, contract.refLng, lat, lng)
            if (dist > RULE_GPS_TOLERANCE_METERS) voidReason = "GPS 与首次相距 ${(dist / 1000).toInt()}km（>10km）"
        }

        val hash = videoFile?.let { EvidenceUtils.sha256(it) }.orEmpty()
        val record = EvidenceRecord(
            id = UUID.randomUUID().toString(),
            contractId = contractId,
            date = today,
            submittedAt = now,
            code = code,
            videoPath = videoFile?.absolutePath.orEmpty(),
            videoHash = hash,
            gpsLat = lat,
            gpsLng = lng,
            refOk = refOk,
            valid = voidReason.isEmpty(),
            voidReason = voidReason
        )
        evidenceDao.upsert(record)

        // 首次提交：把当前 GPS/参照物设为参照点
        if (contract != null && contract.refLat == 0.0 && lat != 0.0) {
            contractDao.update(contract.copy(refLat = lat, refLng = lng, refNote = "默认参照物"))
        }
        // 作废计数回写
        if (voidReason.isNotEmpty() && contract != null) {
            contractDao.update(contract.copy(voidCount = contract.voidCount + 1))
        }
        return record
    }
}
