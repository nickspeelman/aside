package com.nickspeelman.localjournal.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.nickspeelman.localjournal.data.SettingsManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Receives weekly-report alarms and system events that require their schedule to be restored. */
class WeeklyReportAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    ACTION_WEEKLY_REPORT -> deliverAndScheduleNext(appContext)

                    Intent.ACTION_BOOT_COMPLETED,
                    Intent.ACTION_MY_PACKAGE_REPLACED -> WeeklyReportScheduler.ensureScheduled(appContext)

                    Intent.ACTION_TIME_CHANGED,
                    Intent.ACTION_TIMEZONE_CHANGED -> WeeklyReportScheduler.reschedule(appContext)
                }
            } catch (error: Exception) {
                Log.e(TAG, "Unable to handle weekly report alarm", error)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun deliverAndScheduleNext(context: Context) {
        val settingsManager = SettingsManager(context)
        val settings = settingsManager.settingsFlow.first()

        // Persist the following alarm before querying the journal or rendering the report. A
        // failure below can lose one delivery, but it cannot permanently end the schedule. If the
        // user changes report settings while this work runs, that later reschedule replaces this.
        WeeklyReportScheduler.scheduleNextAfterAlarm(context, settings)

        try {
            if (settings.weeklyReportEnabled) {
                val privacy = settingsManager.privacySettingsFlow.first()
                WeeklyReportDelivery.post(context, settings, privacy)
            }
        } catch (error: Exception) {
            Log.e(TAG, "Unable to deliver weekly report", error)
        }
    }

    companion object {
        private const val TAG = "WeeklyReportAlarm"
        const val ACTION_WEEKLY_REPORT =
            "com.nickspeelman.localjournal.action.WEEKLY_REPORT"
    }
}
