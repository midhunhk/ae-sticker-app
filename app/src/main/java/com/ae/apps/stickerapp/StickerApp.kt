package com.ae.apps.stickerapp

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import com.ae.apps.stickerapp.analytics.Analytics
import com.ae.apps.stickerapp.reviews.AppReview
import com.facebook.drawee.backends.pipeline.Fresco

class StickerApp : Application() {

    val repository: StickerPackRepository by lazy { StickerPackRepository(this) }

    override fun onCreate() {
        super.onCreate()
        // Here rather than in the first activity: Android can restore any screen directly
        Fresco.initialize(this)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        Analytics.getInstance(this).logAppStart()
        AppReview.init(this)
    }
}
