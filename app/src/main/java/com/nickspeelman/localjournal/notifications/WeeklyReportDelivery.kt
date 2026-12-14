package com.nickspeelman.localjournal.notifications

import android.content.Context
import com.nickspeelman.localjournal.analytics.MonthlyReportAnalytics
import com.nickspeelman.localjournal.analytics.WeeklyReportAnalytics
import com.nickspeelman.localjournal.data.MoodDatabase
import com.nickspeelman.localjournal.data.MoodRepository
import com.nickspeelman.localjournal.data.PrivacySettings
import com.nickspeelman.localjournal.data.UserSettings
import java.time.ZoneId
import java.time.ZonedDateTime

/** Shared local report calculation and posting for alarm delivery and legacy scheduled work. */
internal object WeeklyReportDelivery {
    suspend fun post(
        context: Context,
        settings: UserSettings,
        privacy: PrivacySettings
    ): Boolean {
        if (!settings.weeklyReportEnabled) return false

        val appContext = context.applicationContext
        val entries = MoodRepository(MoodDatabase.getDatabase(appContext).moodDao()).snapshot()
        val zoneId = ZoneId.systemDefault()
        val endDate = WeeklyReportScheduler.reportEndDateForExecution(
            ZonedDateTime.now(zoneId),
            settings
        )
        val notificationHelper = NotificationHelper(appContext)

        return if (MonthlyReportScheduler.shouldReplaceWeeklyReport(endDate, settings)) {
            val report = MonthlyReportAnalytics.build(entries, settings, endDate, zoneId)
                ?: return false
            notificationHelper.showMonthlyReport(report, settings, privacy)
        } else {
            val report = WeeklyReportAnalytics.build(entries, settings, endDate, zoneId)
                ?: return false
            notificationHelper.showWeeklyReport(report, settings, privacy)
        }
    }
}
