package com.nickspeelman.localjournal.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.work.WorkManager
import com.nickspeelman.localjournal.data.SettingsManager
import com.nickspeelman.localjournal.data.UserSettings
import kotlinx.coroutines.flow.first
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.temporal.TemporalAdjusters

/**
 * Schedules the next weekly report as a persisted, one-shot alarm.
 *
 * A weekly report is a user-timed notification rather than deferrable maintenance work. An
 * inexact allow-while-idle alarm can wake the app near the requested time, while still allowing
 * Android to batch delivery and avoiding exact-alarm special access. Recomputing each occurrence
 * also keeps the selected local day and time stable through daylight-saving changes.
 */
object WeeklyReportScheduler {
    private const val TAG = "WeeklyReportAlarm"
    private const val PREFS_NAME = "weekly_report_alarm"
    private const val KEY_NEXT_TRIGGER_AT = "next_trigger_at"
    private const val REQUEST_CODE = 4102
    private const val LEGACY_WORK_NAME = "weekly_summary"

    /**
     * Repairs the alarm on ordinary app startup without moving an existing target.
     *
     * Registering a saved target that is already overdue makes AlarmManager deliver it promptly,
     * so opening Aside can recover a report whose alarm was cleared or missed.
     */
    suspend fun ensureScheduled(context: Context) {
        val appContext = context.applicationContext
        cancelLegacyWorkManagerSchedule(appContext)
        val settings = SettingsManager(appContext).settingsFlow.first()
        if (!settings.weeklyReportEnabled) {
            cancel(appContext)
            return
        }

        val savedTrigger = prefs(appContext).getLong(KEY_NEXT_TRIGGER_AT, 0L)
        if (savedTrigger > 0L) {
            registerAlarm(appContext, savedTrigger)
            Log.i(TAG, "Restored weekly report alarm for $savedTrigger")
        } else {
            scheduleFresh(appContext, settings)
        }
    }

    /** Rebuilds the schedule after a clock/time-zone change. */
    suspend fun reschedule(context: Context) {
        val appContext = context.applicationContext
        cancelLegacyWorkManagerSchedule(appContext)
        reschedule(appContext, SettingsManager(appContext).settingsFlow.first())
    }

    /** Called after the user changes weekly-report or sleep-schedule settings. */
    fun reschedule(context: Context, settings: UserSettings) {
        val appContext = context.applicationContext
        cancelLegacyWorkManagerSchedule(appContext)
        if (settings.weeklyReportEnabled) {
            scheduleFresh(appContext, settings)
        } else {
            cancel(appContext)
        }
    }

    /** Called as soon as an alarm fires so report generation cannot break recurrence. */
    fun scheduleNextAfterAlarm(context: Context, settings: UserSettings) {
        val appContext = context.applicationContext
        if (settings.weeklyReportEnabled) {
            scheduleFresh(appContext, settings)
        } else {
            cancel(appContext)
        }
    }

    fun schedulingInputsChanged(old: UserSettings, new: UserSettings): Boolean {
        if (old.weeklyReportEnabled != new.weeklyReportEnabled) return true
        if (old.weeklyReportDay != new.weeklyReportDay) return true
        if (old.weeklyReportUseBedtimeOffset != new.weeklyReportUseBedtimeOffset) return true
        return if (new.weeklyReportUseBedtimeOffset) {
            old.sleepStartHour != new.sleepStartHour ||
                old.sleepStartMinute != new.sleepStartMinute ||
                old.sleepEndHour != new.sleepEndHour ||
                old.sleepEndMinute != new.sleepEndMinute
        } else {
            old.weeklyReportHour != new.weeklyReportHour ||
                old.weeklyReportMinute != new.weeklyReportMinute
        }
    }

    /**
     * Returns the next configured weekly-report delivery time.
     *
     * The default mode treats the selected weekday as the waking/tracking day and delivers two
     * hours before its bedtime. For schedules whose bedtime is after midnight, that can naturally
     * land on the following calendar date. Once the user selects an exact time, the report is sent
     * on the selected weekday at that clock time instead.
     */
    fun calculateInitialDelayMillis(
        now: ZonedDateTime,
        settings: UserSettings
    ): Long {
        val reportDay = configuredDay(settings)
        var reportDate = now.toLocalDate().with(TemporalAdjusters.nextOrSame(reportDay))
        var target = deliveryTimeFor(reportDate, settings, now)
        if (!target.isAfter(now)) {
            reportDate = reportDate.plusWeeks(1)
            target = deliveryTimeFor(reportDate, settings, now)
        }
        return Duration.between(now, target).toMillis().coerceAtLeast(0L)
    }

    /**
     * Finds the report-period end date represented by an alarm, including delayed delivery and
     * the default after-midnight bedtime case.
     */
    fun reportEndDateForExecution(
        now: ZonedDateTime,
        settings: UserSettings
    ): LocalDate {
        val reportDay = configuredDay(settings)
        var reportDate = now.toLocalDate().with(TemporalAdjusters.previousOrSame(reportDay))
        if (deliveryTimeFor(reportDate, settings, now).isAfter(now)) {
            reportDate = reportDate.minusWeeks(1)
        }
        return reportDate
    }

    /** Exact clock time shown in Settings for the default relative schedule. */
    fun bedtimeOffsetClockTime(settings: UserSettings): LocalTime =
        LocalTime.of(settings.sleepStartHour, settings.sleepStartMinute).minusHours(2)

    fun cancel(context: Context) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(pendingIntent(appContext))
        prefs(appContext).edit().remove(KEY_NEXT_TRIGGER_AT).apply()
        Log.i(TAG, "Weekly report alarm cancelled")
    }

    fun nextScheduledAtMillis(context: Context): Long? {
        val value = prefs(context.applicationContext).getLong(KEY_NEXT_TRIGGER_AT, 0L)
        return value.takeIf { it > 0L }
    }

    private fun configuredDay(settings: UserSettings): DayOfWeek =
        DayOfWeek.of(settings.weeklyReportDay.coerceIn(1, 7))

    private fun deliveryTimeFor(
        reportDate: LocalDate,
        settings: UserSettings,
        reference: ZonedDateTime
    ): ZonedDateTime {
        if (!settings.weeklyReportUseBedtimeOffset) {
            return ZonedDateTime.of(
                reportDate,
                LocalTime.of(
                    settings.weeklyReportHour.coerceIn(0, 23),
                    settings.weeklyReportMinute.coerceIn(0, 59)
                ),
                reference.zone
            )
        }

        val wake = LocalTime.of(settings.sleepEndHour, settings.sleepEndMinute)
        val bed = LocalTime.of(settings.sleepStartHour, settings.sleepStartMinute)
        val bedDate = if (!bed.isAfter(wake)) reportDate.plusDays(1) else reportDate
        return ZonedDateTime.of(bedDate, bed, reference.zone).minusHours(2)
    }

    private fun scheduleFresh(context: Context, settings: UserSettings) {
        val now = ZonedDateTime.now()
        val triggerAt = now.plus(Duration.ofMillis(calculateInitialDelayMillis(now, settings)))
            .toInstant()
            .toEpochMilli()
        prefs(context).edit().putLong(KEY_NEXT_TRIGGER_AT, triggerAt).apply()
        registerAlarm(context, triggerAt)
        Log.i(TAG, "Scheduled weekly report for $triggerAt")
    }

    private fun registerAlarm(context: Context, triggerAtMillis: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent(context)
        )
    }

    private fun cancelLegacyWorkManagerSchedule(context: Context) {
        // Releases before this fix used a seven-day periodic request. Cancel it during migration
        // so it cannot later post a duplicate report after the alarm schedule takes over.
        WorkManager.getInstance(context).cancelUniqueWork(LEGACY_WORK_NAME)
    }

    private fun pendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, WeeklyReportAlarmReceiver::class.java).apply {
            action = WeeklyReportAlarmReceiver.ACTION_WEEKLY_REPORT
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}
