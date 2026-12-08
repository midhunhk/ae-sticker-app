package com.ae.apps.stickerapp.reviews;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.preference.PreferenceManager;

import com.google.android.gms.tasks.Task;
import com.google.android.play.core.review.ReviewInfo;
import com.google.android.play.core.review.ReviewManager;
import com.google.android.play.core.review.ReviewManagerFactory;

/**
 * App class that manages when to trigger the In-App Review flow
 * <a href="https://developer.android.com/guide/playcore/in-app-review/kotlin-java">InAppReview</a>
 */
public class AppReview {

    private static final int REQUEST_REVIEW_THRESHOLD = 5;
    private static final String PREF_KEY_APP_LAUNCH_COUNT = "key_review_app_launch_count";
    private static final String PREF_KEY_TIMES_PROMPTED = "key_review_times_prompted";

    private static AppReview sInstance;

    private SharedPreferences preferences;
    private int timesPrompted;
    private ReviewManager reviewManager;
    private ReviewInfo reviewInfo;

    public static AppReview getInstance() {
        if (null == sInstance) {
            sInstance = new AppReview();
        }
        return sInstance;
    }

    /**
     * Counts an app launch and, on every {@link #REQUEST_REVIEW_THRESHOLD}th launch, requests a
     * {@link ReviewInfo} in the background so that {@link #launchReviewFlow(Activity)} can use it.
     */
    public void init(@NonNull final Context context) {
        preferences = PreferenceManager.getDefaultSharedPreferences(context.getApplicationContext());
        int launchCount = preferences.getInt(PREF_KEY_APP_LAUNCH_COUNT, 0) + 1;
        timesPrompted = preferences.getInt(PREF_KEY_TIMES_PROMPTED, 0);

        preferences.edit()
                .putInt(PREF_KEY_APP_LAUNCH_COUNT, launchCount)
                .apply();

        boolean shouldRequest = launchCount % REQUEST_REVIEW_THRESHOLD == 0
                && (timesPrompted < REQUEST_REVIEW_THRESHOLD || timesPrompted % REQUEST_REVIEW_THRESHOLD == 0);
        if (shouldRequest) {
            reviewManager = ReviewManagerFactory.create(context.getApplicationContext());
            Task<ReviewInfo> request = reviewManager.requestReviewFlow();
            request.addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    reviewInfo = task.getResult();
                }
            });
        }
    }

    /**
     * Shows the review flow if a {@link ReviewInfo} is ready. Safe to call when {@link #init(Context)}
     * was never called (for example when the app opens a single pack directly) or when the
     * request has not finished yet: nothing happens in those cases.
     */
    public void launchReviewFlow(@NonNull final Activity activity) {
        if (null == preferences || null == reviewManager || null == reviewInfo) {
            return;
        }

        // A ReviewInfo can only be used once
        final ReviewInfo info = reviewInfo;
        reviewInfo = null;

        preferences.edit()
                .putInt(PREF_KEY_TIMES_PROMPTED, ++timesPrompted)
                .apply();

        // The API does not tell whether the user reviewed or whether the dialog was shown,
        // so the app flow continues the same way in every case.
        reviewManager.launchReviewFlow(activity, info);
    }
}
