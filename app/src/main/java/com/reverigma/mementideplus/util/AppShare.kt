package com.reverigma.mementideplus.util

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File

/**
 * 分享软件：
 * - 分享下载链接（始终可用）
 * - 若本机已有更新下载留下的安装包，可直接把 APK 分享给朋友（走 FileProvider）
 */
object AppShare {

    /** 与 AndroidManifest 中 FileProvider 的 authorities 保持一致 */
    const val AUTHORITY = "com.reverigma.mementideplus.fileprovider"

    private const val APK_MIME = "application/vnd.android.package-archive"

    /** 更新流程把安装包固定下到这里（filesDir 不会被系统清理） */
    private fun apkFile(context: Context) = File(context.filesDir, "share/mementide-update.apk")

    /** 本机是否有可分享的安装包 */
    fun downloadedApk(context: Context): File? =
        apkFile(context).takeIf { it.exists() && it.length() > 0 }

    /** 分享文案 */
    private fun shareText(source: String, version: String) = buildString {
        append("推荐一个打卡 / 强制自律 App：Mementide Plus\n")
        append("版本 v").append(version).append("\n")
        append("下载：").append(UpdateChecker.releasePageUrl(source))
    }

    /** 分享下载链接（纯文本） */
    fun shareLink(context: Context, source: String, version: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Mementide Plus")
            putExtra(Intent.EXTRA_TEXT, shareText(source, version))
        }
        context.startActivity(Intent.createChooser(intent, "分享软件"))
    }

    /** 直接把安装包分享出去（部分聊天软件会以文件形式发送） */
    fun shareApk(context: Context, file: File, source: String, version: String) {
        val uri = FileProvider.getUriForFile(context, AUTHORITY, file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = APK_MIME
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Mementide Plus v$version")
            putExtra(Intent.EXTRA_TEXT, shareText(source, version))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "分享安装包"))
    }
}
