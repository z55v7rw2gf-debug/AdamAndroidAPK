package com.adam.android

import android.content.Context
import android.content.Intent
import android.net.Uri

object BezlikieSupport {

    const val PACKAGE = "com.aliskhan.Bezlikie"
    const val FUNDRAISER_URL = "https://m.bezlikie.com/app/1XvLoSMKHG5uv2Wf7"
    const val DOWNLOAD_URL = "https://new.bezlikie.com/"

    fun open(context: Context) {
        val pm = context.packageManager
        val installed = runCatching {
            pm.getPackageInfo(PACKAGE, 0)
            true
        }.getOrDefault(false)

        if (installed) {
            val deep = Intent(Intent.ACTION_VIEW, Uri.parse(FUNDRAISER_URL)).apply {
                setPackage(PACKAGE)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (runCatching { context.startActivity(deep) }.isSuccess) return
            val launch = pm.getLaunchIntentForPackage(PACKAGE)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (launch != null && runCatching { context.startActivity(launch) }.isSuccess) return
        }

        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(DOWNLOAD_URL)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
    }
}
