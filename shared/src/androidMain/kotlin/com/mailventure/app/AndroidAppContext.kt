package com.mailventure.app

import android.content.Context

/**
 * Holds the application context for small platform services that are created
 * deep inside shared code (for example session storage).
 */
object AndroidAppContext {
    private var applicationContext: Context? = null

    fun init(context: Context) {
        applicationContext = context.applicationContext
    }

    val context: Context?
        get() = applicationContext
}
