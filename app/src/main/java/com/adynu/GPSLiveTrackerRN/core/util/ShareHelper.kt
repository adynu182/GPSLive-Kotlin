package com.adynu.GPSLiveTrackerRN.core.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import com.adynu.GPSLiveTrackerRN.R

object ShareHelper {
    fun shareRoomCode(context: Context, code: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.share_subject))
            putExtra(Intent.EXTRA_TEXT, Formatters.buildShareText(code))
        }
        val chooser = Intent.createChooser(sendIntent, context.getString(R.string.share_subject)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}

object ClipboardHelper {
    fun copyRoomCode(context: Context, code: String) {
        val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        manager.setPrimaryClip(ClipData.newPlainText("Kode Room", code))
    }
}
