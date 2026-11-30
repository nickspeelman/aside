package com.nickspeelman.localjournal.notifications

import android.content.Context
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

internal data class CheckInPace(
    val missed: Int = 0,
    val pendingUntil: Long = 0,
    val recoveryDays: Set<Long> = emptySet(),
    val lastPromptAt: Long = 0
) {
    val level: Int get() = when {
        missed >= 13 -> 3
        missed >= 10 -> 2
        missed >= 5 -> 1
        else -> 0
    }

    fun settle(now: Long): CheckInPace =
        if (pendingUntil in 1..now) copy(missed = missed + 1, pendingUntil = 0) else this

    fun checkIn(day: Long): CheckInPace {
        val days = recoveryDays.filter { it in (day - 6)..day }.toSet() + day
        return if (level > 0 && days.size >= 3) {
            CheckInPace(missed = listOf(0, 0, 5, 10)[level], lastPromptAt = lastPromptAt)
        } else {
            copy(missed = listOf(0, 5, 10, 13)[level], pendingUntil = 0,
                recoveryDays = if (level == 0) emptySet() else days)
        }
    }
}

internal object AdaptiveCheckIns {
    private val changes = MutableStateFlow(0)
    val revision = changes.asStateFlow()

    private fun file(context: Context) = android.util.AtomicFile(
        File(context.noBackupFilesDir, "check_in_pace")
    )

    @Synchronized
    fun read(context: Context): CheckInPace = try {
        val fields = file(context).readFully().decodeToString().split(',')
        CheckInPace(
            missed = fields[0].toInt(),
            pendingUntil = fields[1].toLong(),
            lastPromptAt = fields[2].toLong(),
            recoveryDays = fields.drop(3).map { it.toLong() }.toSet()
        )
    } catch (_: java.io.IOException) {
        CheckInPace()
    } catch (_: IllegalArgumentException) {
        CheckInPace()
    } catch (_: IndexOutOfBoundsException) {
        CheckInPace()
    }

    @Synchronized
    fun update(context: Context, change: (CheckInPace) -> CheckInPace): Pair<CheckInPace, CheckInPace> {
        val before = read(context)
        val after = change(before)
        if (after != before) {
            val target = file(context)
            val stream = target.startWrite()
            try {
                stream.write((listOf(after.missed.toLong(), after.pendingUntil, after.lastPromptAt) + after.recoveryDays)
                    .joinToString(",").encodeToByteArray())
                target.finishWrite(stream)
                changes.update { it + 1 }
            } catch (failure: java.io.IOException) {
                target.failWrite(stream)
                throw failure
            }
        }
        return before to after
    }

    suspend fun ratedCheckIn(context: Context) = withContext(Dispatchers.IO) {
        try {
            val (before, after) = update(context) {
                it.settle(System.currentTimeMillis()).checkIn(LocalDate.now().toEpochDay())
            }
            if (before.level != after.level) RandomPromptAlarmScheduler.reschedule(context)
        } catch (failure: java.io.IOException) {
            android.util.Log.w("AdaptiveCheckIns", "Could not save check-in pace", failure)
        }
    }
}
