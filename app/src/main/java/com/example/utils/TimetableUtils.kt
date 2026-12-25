package com.example.utils

import com.example.data.AtuCatalog
import com.example.data.CampusLocation
import com.example.data.TimetableClassEntity
import java.util.Calendar

data class NextClassInfo(
    val entry: TimetableClassEntity,
    val statusLabel: String,
    val isLiveNow: Boolean,
    val startsSoon: Boolean,
    val minutesUntilStart: Int,
    val isToday: Boolean,
    val matchedLocation: CampusLocation?
)

data class ExamCountdownInfo(
    val entry: TimetableClassEntity,
    val remainingMillis: Long,
    val days: Long,
    val hours: Long,
    val minutes: Long,
    val seconds: Long,
    val isToday: Boolean,
    val isImminent: Boolean,
    val matchedLocation: CampusLocation?
)

enum class ExamCelebrationState {
    NONE,
    EXAM_STARTED,
    ALL_EXAMS_COMPLETED
}

object TimetableUtils {

    private val orderedDays = listOf("Mon", "Tue", "Wed", "Thu", "Fri")

    private fun dayIndex(dayOfWeek: String): Int = when (dayOfWeek.trim().lowercase()) {
        "mon", "monday" -> 0
        "tue", "tuesday" -> 1
        "wed", "wednesday" -> 2
        "thu", "thursday" -> 3
        "fri", "friday" -> 4
        else -> -1
    }

    private fun calendarDayToIndex(calendarDayOfWeek: Int): Int = when (calendarDayOfWeek) {
        Calendar.MONDAY -> 0
        Calendar.TUESDAY -> 1
        Calendar.WEDNESDAY -> 2
        Calendar.THURSDAY -> 3
        Calendar.FRIDAY -> 4
        else -> -1
    }

    fun formatHourMinute12h(hour24: Int, minute: Int): String {
        val h = hour24.coerceIn(0, 23)
        val m = minute.coerceIn(0, 59)
        val suffix = if (h >= 12) "PM" else "AM"
        val displayHour = when {
            h == 0 -> 12
            h > 12 -> h - 12
            else -> h
        }
        return if (m == 0) "$displayHour:00 $suffix" else String.format("%d:%02d %s", displayHour, m, suffix)
    }

    /**
     * Parses a slot such as "08:00 AM - 10:00 AM" or "14:00 - 16:00" into
     * Pair(startHour to startMinute, endHour to endMinute). Defaults duration to 2 hours.
     */
    fun parseTimeRange(timeSlot: String): Pair<Pair<Int, Int>, Pair<Int, Int>> {
        val start = AtuCatalog.parseStartTime(timeSlot)
        val endPart = if (timeSlot.contains("-")) timeSlot.substringAfter("-").trim() else ""
        val end = if (endPart.isNotBlank()) {
            AtuCatalog.parseStartTime(endPart)
        } else {
            ((start.first + 2).coerceAtMost(23)) to start.second
        }
        val startMins = start.first * 60 + start.second
        val endMins = end.first * 60 + end.second
        return if (endMins > startMins) {
            start to end
        } else {
            start to (((start.first + 2).coerceAtMost(23)) to start.second)
        }
    }

    fun findNextClass(
        classes: List<TimetableClassEntity>,
        locations: List<CampusLocation>,
        nowMillis: Long = System.currentTimeMillis()
    ): NextClassInfo? {
        val regularClasses = classes.filter { !it.isPlannerEvent && dayIndex(it.dayOfWeek) >= 0 }
        if (regularClasses.isEmpty()) return null

        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val todayIdx = calendarDayToIndex(cal.get(Calendar.DAY_OF_WEEK))
        val nowMinutesOfDay = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val poolLocations = locations.ifEmpty { AtuCatalog.campusLocations }

        if (todayIdx >= 0) {
            val todayName = orderedDays[todayIdx]
            val todayParsed = regularClasses
                .filter { dayIndex(it.dayOfWeek) == todayIdx }
                .map { cls ->
                    val (start, end) = parseTimeRange(cls.timeSlot)
                    Triple(cls, start.first * 60 + start.second, end.first * 60 + end.second)
                }
                .sortedBy { it.second }

            // 1. Currently in progress
            todayParsed.firstOrNull { (_, startM, endM) ->
                nowMinutesOfDay in startM until endM
            }?.let { (cls, _, endM) ->
                val remaining = (endM - nowMinutesOfDay).coerceAtLeast(1)
                return NextClassInfo(
                    entry = cls,
                    statusLabel = "In Progress • ${remaining}m left",
                    isLiveNow = true,
                    startsSoon = false,
                    minutesUntilStart = 0,
                    isToday = true,
                    matchedLocation = CampusLocationUtils.findLocationForRoom(cls.room, poolLocations)
                )
            }

            // 2. Later today
            todayParsed.firstOrNull { (_, startM, _) ->
                startM > nowMinutesOfDay
            }?.let { (cls, startM, _) ->
                val minsUntil = startM - nowMinutesOfDay
                val (startPair, _) = parseTimeRange(cls.timeSlot)
                val label = if (minsUntil <= 60) {
                    "Starts in $minsUntil min"
                } else {
                    "Today • ${formatHourMinute12h(startPair.first, startPair.second)}"
                }
                return NextClassInfo(
                    entry = cls,
                    statusLabel = label,
                    isLiveNow = false,
                    startsSoon = minsUntil <= 60,
                    minutesUntilStart = minsUntil,
                    isToday = true,
                    matchedLocation = CampusLocationUtils.findLocationForRoom(cls.room, poolLocations)
                )
            }

            // Ignore warning about unused todayName
            todayName.length
        }

        // 3. Next upcoming weekday class (wrapping cleanly across weekends)
        val searchStartIdx = if (todayIdx >= 0) (todayIdx + 1) % 5 else 0
        for (offset in 0 until 5) {
            val idx = (searchStartIdx + offset) % 5
            val dayName = orderedDays[idx]
            val candidate = regularClasses
                .filter { dayIndex(it.dayOfWeek) == idx }
                .minByOrNull { cls ->
                    val (start, _) = parseTimeRange(cls.timeSlot)
                    start.first * 60 + start.second
                }
            if (candidate != null) {
                val (start, _) = parseTimeRange(candidate.timeSlot)
                val daysAhead = if (todayIdx >= 0) {
                    ((idx - todayIdx + 7) % 7).coerceAtLeast(1)
                } else {
                    // Saturday (7) -> Mon is 2 days; Sunday (1) -> Mon is 1 day
                    val satOrSun = cal.get(Calendar.DAY_OF_WEEK)
                    val baseToMon = if (satOrSun == Calendar.SATURDAY) 2 else 1
                    baseToMon + offset
                }
                val minsUntil = (daysAhead * 24 * 60) + (start.first * 60 + start.second) - nowMinutesOfDay
                return NextClassInfo(
                    entry = candidate,
                    statusLabel = "Next: $dayName • ${formatHourMinute12h(start.first, start.second)}",
                    isLiveNow = false,
                    startsSoon = false,
                    minutesUntilStart = minsUntil.coerceAtLeast(1),
                    isToday = false,
                    matchedLocation = CampusLocationUtils.findLocationForRoom(candidate.room, poolLocations)
                )
            }
        }

        return null
    }

    fun findNextUpcomingExam(
        plannerEvents: List<TimetableClassEntity>,
        locations: List<CampusLocation>,
        nowMillis: Long = System.currentTimeMillis()
    ): ExamCountdownInfo? {
        val nextExam = plannerEvents
            .filter { it.entryType == TimetableClassEntity.ENTRY_EXAM && it.eventTimestampMillis > nowMillis }
            .minByOrNull { it.eventTimestampMillis }
            ?: return null

        val remainingMs = (nextExam.eventTimestampMillis - nowMillis).coerceAtLeast(0L)
        val totalSeconds = remainingMs / 1_000L
        val days = totalSeconds / 86_400L
        val hours = (totalSeconds % 86_400L) / 3_600L
        val minutes = (totalSeconds % 3_600L) / 60L
        val seconds = totalSeconds % 60L
        val poolLocations = locations.ifEmpty { AtuCatalog.campusLocations }

        return ExamCountdownInfo(
            entry = nextExam,
            remainingMillis = remainingMs,
            days = days,
            hours = hours,
            minutes = minutes,
            seconds = seconds,
            isToday = remainingMs < 24L * 3_600_000L,
            isImminent = remainingMs < 48L * 3_600_000L,
            matchedLocation = CampusLocationUtils.findLocationForRoom(nextExam.room, poolLocations)
        )
    }

    /**
     * Determines whether the Exam Countdown card should celebrate:
     * - ALL_EXAMS_COMPLETED when at least one exam exists and every exam timestamp is <= nowMillis
     * - EXAM_STARTED when an exam hit zero within the last 2 minutes while later exams remain
     * - NONE when no exams are saved yet or all exams are still upcoming
     */
    fun evaluateExamCelebration(
        plannerEvents: List<TimetableClassEntity>,
        nowMillis: Long = System.currentTimeMillis(),
        recentWindowMillis: Long = 120_000L
    ): ExamCelebrationState {
        val exams = plannerEvents.filter {
            it.entryType == TimetableClassEntity.ENTRY_EXAM && it.eventTimestampMillis > 0L
        }
        if (exams.isEmpty()) return ExamCelebrationState.NONE

        val hasUpcoming = exams.any { it.eventTimestampMillis > nowMillis }
        if (!hasUpcoming) return ExamCelebrationState.ALL_EXAMS_COMPLETED

        val justStarted = exams.any {
            val elapsed = nowMillis - it.eventTimestampMillis
            elapsed in 0L..recentWindowMillis
        }
        return if (justStarted) ExamCelebrationState.EXAM_STARTED else ExamCelebrationState.NONE
    }
}
