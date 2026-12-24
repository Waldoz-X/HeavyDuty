package com.example.heavyduty.core.data.crash

import javax.inject.Inject
import javax.inject.Singleton

/**
 * Saves a report when the app crashes, then lets the crash go on as before (Android's own handler
 * closes the app): it records, it doesn't swallow.
 */
@Singleton
class CrashRecorder @Inject constructor(private val store: FileCrashReportStore) {

    fun install() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler(handlerBefore(previous))
    }

    internal fun handlerBefore(previous: Thread.UncaughtExceptionHandler?) = Thread.UncaughtExceptionHandler { thread, error ->
        store.record(thread.name, error)
        previous?.uncaughtException(thread, error)
    }
}
