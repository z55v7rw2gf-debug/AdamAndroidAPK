package com.adam.android

import android.content.Context
import android.content.Intent
import android.net.Uri

object BezlikieSupport {

    const val PACKAGE = "com.aliskhan.Bezlikie"
    const val FUNDRAISER_URL = "https://m.bezlikie.com/app/1XvLoSMKHG5uv2Wf7"
    const val DOWNLOAD_URL = "http://bezlikie.com/?utm_source=ig&utm_medium=social&utm_content=link_in_bio&fbclid=PAb21jcAWaGLhleHRuA2FlbQIxMQBwZG9mAnNydGMGYXBwX2lkDzU2NzA2NzM0MzM1MjQyNwABp8GgxXy4qcrpmDJDThHPSj5yqFW3f--g_NCdn7ZByJSHhSUx1wiOFVtb5kpQ_aem_m0Jrhpb37KCuYbLn2ddT4g"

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
