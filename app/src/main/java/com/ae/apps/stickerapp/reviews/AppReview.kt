package com.ae.apps.stickerapp.reviews

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.preference.PreferenceManager
import com.google.android.play.core.review.ReviewInfo
import com.google.android.play.core.review.ReviewManager
import com.google.android.play.core.review.ReviewManagerFactory

/**
 * Decides when to show the In-App Review flow
 * <a href="https://developer.android.com/guide/playcore/in-app-review/kotlin-java">InAppReview</a>
 */
object AppReview {
    private const val REQUEST_REVIEW_THRESHOLD = 5
    private const val PREF_KEY_APP_LAUNCH_COUNT = "key_review_app_launch_count"
    private const val PREF_KEY_TIMES_PROMPTED = "key_review_times_prompted"

    private var preferences: SharedPreferences? = null
    private var timesPrompted = 0
    private var reviewManager: ReviewManager? = null
    private var reviewInfo: ReviewInfo? = null

    /**
     * Counts an app launch and, on every [REQUEST_REVIEW_THRESHOLD]th launch, requests a
     * [ReviewInfo] in the background so that [launchReviewFlow] can use it.
     */
    fun init(context: Context) {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context.applicationContext)
        preferences = prefs
        val launchCount = prefs.getInt(PREF_KEY_APP_LAUNCH_COUNT, 0) + 1
        timesPrompted = prefs.getInt(PREF_KEY_TIMES_PROMPTED, 0)
        prefs.edit { putInt(PREF_KEY_APP_LAUNCH_COUNT, launchCount) }

        val shouldRequest = launchCount % REQUEST_REVIEW_THRESHOLD == 0 &&
            (timesPrompted < REQUEST_REVIEW_THRESHOLD || timesPrompted % REQUEST_REVIEW_THRESHOLD == 0)
        if (shouldRequest) {
            val manager = ReviewManagerFactory.create(context.applicationContext)
            reviewManager = manager
            manager.requestReviewFlow().addOnCompleteListener { task ->
                if (task.isSuccessful) reviewInfo = task.result
            }
        }
    }

    /**
     * Shows the review flow if a [ReviewInfo] is ready. Nothing happens when [init] was not called
     * or the request has not finished yet.
     */
    fun launchReviewFlow(activity: Activity) {
        val prefs = preferences ?: return
        val manager = reviewManager ?: return
        // A ReviewInfo can only be used once
        val info = reviewInfo ?: return
        reviewInfo = null

        timesPrompted++
        prefs.edit { putInt(PREF_KEY_TIMES_PROMPTED, timesPrompted) }

        // The API does not tell whether the user reviewed or whether the dialog was shown,
        // so the app flow continues the same way in every case.
        manager.launchReviewFlow(activity, info)
    }
}
