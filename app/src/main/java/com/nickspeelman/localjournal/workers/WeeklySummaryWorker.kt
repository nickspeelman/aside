package com.nickspeelman.localjournal.workers

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.nickspeelman.localjournal.data.SettingsManager
import com.nickspeelman.localjournal.notifications.WeeklyReportDelivery
import kotlinx.coroutines.flow.first

/** Retained so an already-enqueued pre-alarm WorkManager request can finish during migration. */
class WeeklySummaryWorker(context: Context, workerParams: WorkerParameters) :
    CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        val settingsManager = SettingsManager(applicationContext)
        val settings = settingsManager.settingsFlow.first()
        val privacy = settingsManager.privacySettingsFlow.first()
        WeeklyReportDelivery.post(applicationContext, settings, privacy)
        return Result.success()
    }
}
