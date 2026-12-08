package com.ae.apps.stickerapp.analytics

import android.content.Context
import android.os.Bundle
import com.ae.apps.stickerapp.R
import com.google.firebase.analytics.FirebaseAnalytics
import java.util.Calendar

/** A basic analytics component on top of Firebase Analytics */
class Analytics private constructor(context: Context) {
    private val firebaseAnalytics = FirebaseAnalytics.getInstance(context)
    private val paramNameStartTime = context.resources.getString(R.string.analytics_key_start_time)
    private val paramNameAppVersion = context.resources.getString(R.string.analytics_key_app_version)
    private val paramValueAppVersion = context.resources.getString(R.string.app_version)

    fun logAppStart() {
        val bundle = Bundle()
        bundle.putString(paramNameStartTime, Calendar.getInstance().time.toString())
        bundle.putString(paramNameAppVersion, paramValueAppVersion)
        logEvent(APP_START, bundle)
    }

    fun logEvent(eventType: String, bundle: Bundle) {
        firebaseAnalytics.logEvent(eventType, bundle)
    }

    fun logEvent(eventType: String, paramName: String, paramValue: String) {
        val bundle = Bundle()
        bundle.putString(paramName, paramValue)
        logEvent(eventType, bundle)
    }

    companion object {
        const val VIEW_ITEM = "view_item"
        private const val APP_START = "app_start"

        @Volatile
        private var instance: Analytics? = null

        fun getInstance(context: Context): Analytics =
            instance ?: synchronized(this) {
                instance ?: Analytics(context).also { instance = it }
            }
    }
}
