package com.reverigma.mementideplus.util

import java.io.File
import java.security.MessageDigest

/**
 * 证据工具：当日验证码 + 视频哈希。
 * - 验证码：由 契约id+日期 确定性生成 4 位数字（同日恒定、跨日变化）。
 *   正式版应由服务端下发以保证全局唯一；离线桩用确定性生成，行为等价。
 * - 哈希：视频文件 SHA-256（PRD：只把哈希入库/上传，原始视频留本地）。
 */
object EvidenceUtils {

    fun dailyCode(contractId: String, date: String): String {
        val seed = "$contractId|$date|mementide-platformb"
        val md = MessageDigest.getInstance("SHA-256")
        val h = md.digest(seed.toByteArray())
        val n = ((h[0].toInt() and 0xFF) shl 8) or (h[1].toInt() and 0xFF)
        return "%04d".format(n % 10000)
    }

    fun sha256(file: File): String {
        if (!file.exists() || !file.isFile) return ""
        return try {
            val md = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val buf = ByteArray(8192)
                var read: Int
                while (input.read(buf).also { read = it } != -1) {
                    md.update(buf, 0, read)
                }
            }
            md.digest().joinToString("") { "%02x".format(it) }
        } catch (_: Exception) {
            ""
        }
    }

    /** 两点间距离（米），Haversine */
    fun distanceMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val r = 6371000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
            Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
            Math.sin(dLng / 2) * Math.sin(dLng / 2)
        return 2 * r * Math.asin(Math.sqrt(a))
    }
}
