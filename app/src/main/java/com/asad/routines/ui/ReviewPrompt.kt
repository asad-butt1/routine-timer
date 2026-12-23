package com.asad.routines.ui

import android.app.Activity
import com.google.android.play.core.review.ReviewManagerFactory

/**
 * Google Play's official in-app review box (stars + optional comment, without leaving the app).
 * Play decides whether it actually appears (it has its own quota), and it tells us nothing
 * about what the person chose, so we never ask for a specific rating.
 */
object ReviewPrompt {
    fun show(activity: Activity) {
        runCatching {
            val manager = ReviewManagerFactory.create(activity)
            manager.requestReviewFlow().addOnCompleteListener { request ->
                if (request.isSuccessful && !activity.isFinishing) {
                    runCatching { manager.launchReviewFlow(activity, request.result) }
                }
            }
        }
    }
}
