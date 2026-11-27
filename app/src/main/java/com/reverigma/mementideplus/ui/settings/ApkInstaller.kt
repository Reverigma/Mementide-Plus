package com.reverigma.mementideplus.ui.settings

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.reverigma.mementideplus.util.AppShare
import java.io.File

/** 用 FileProvider 唤起系统安装界面（安装下载好的 APK） */
internal fun installDownloadedApk(context: Context, filePath: String) {
    val uri = FileProvider.getUriForFile(
        context,
        AppShare.AUTHORITY,
        File(filePath)
    )
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "application/vnd.android.package-archive")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
}
