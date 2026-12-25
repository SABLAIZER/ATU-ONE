package com.example.utils

import android.content.Context
import kotlin.math.ceil
import kotlin.math.floor

enum class AttendanceStatus {
    NO_DATA,
    SAFE,
    AT_RISK,
    BELOW_75
}

data class CourseAttendanceRecord(
    val courseCode: String,
    val courseTitle: String,
    val attended: Int = 0,
    val missed: Int = 0
) {
    val total: Int get() = (attended.coerceAtLeast(0)) + (missed.coerceAtLeast(0))

    val percentage: Float
        get() = if (total == 0) 0f else (attended.coerceAtLeast(0).toFloat() / total.toFloat()) * 100f

    val status: AttendanceStatus
        get() = when {
            total == 0 -> AttendanceStatus.NO_DATA
            percentage < 75f -> AttendanceStatus.BELOW_75
            percentage < 80f -> AttendanceStatus.AT_RISK
            else -> AttendanceStatus.SAFE
        }

    /**
     * Exact consecutive classes the student must attend to reach >= 75% attendance.
     * Formula: (attended + x) / (total + x) >= 0.75  =>  x >= 3*total - 4*attended
     */
    fun classesNeededFor75(): Int {
        if (total == 0 || percentage >= 75f) return 0
        val raw = (3.0 * total) - (4.0 * attended)
        return ceil(raw).toInt().coerceAtLeast(1)
    }

    /**
     * Exact consecutive classes the student can safely miss while staying >= 75% attendance.
     * Formula: attended / (total + y) >= 0.75  =>  y <= (4*attended - 3*total) / 3
     */
    fun classesCanSkipSafely(): Int {
        if (total == 0 || percentage < 75f) return 0
        val raw = ((4.0 * attended) - (3.0 * total)) / 3.0
        return floor(raw).toInt().coerceAtLeast(0)
    }

    fun guidanceLine(): String = when (status) {
        AttendanceStatus.NO_DATA -> "Tap Present or Absent after each lecture"
        AttendanceStatus.BELOW_75 -> {
            val need = classesNeededFor75()
            "Exam warning: attend next $need ${if (need == 1) "class" else "classes"} to hit 75%"
        }
        AttendanceStatus.AT_RISK -> {
            val skip = classesCanSkipSafely()
            if (skip == 0) "Close to 75% limit — don't miss the next lecture"
            else "Close to 75% limit • safe margin: $skip"
        }
        AttendanceStatus.SAFE -> {
            val skip = classesCanSkipSafely()
            if (skip == 0) "Eligible for exams (75%+)"
            else "Eligible • can miss up to $skip ${if (skip == 1) "class" else "classes"} safely"
        }
    }
}

object AttendanceTrackerUtils {

    fun mergeWithTimetableCourses(
        stored: List<CourseAttendanceRecord>,
        timetableCourses: List<Pair<String, String>>
    ): List<CourseAttendanceRecord> {
        val byCode = linkedMapOf<String, CourseAttendanceRecord>()
        stored.forEach { rec ->
            val key = normalizeCode(rec.courseCode)
            if (key.isNotBlank()) {
                byCode[key] = rec.copy(courseCode = key)
            }
        }
        timetableCourses.forEach { (rawCode, rawTitle) ->
            val key = normalizeCode(rawCode)
            if (key.isNotBlank() && !byCode.containsKey(key)) {
                byCode[key] = CourseAttendanceRecord(
                    courseCode = key,
                    courseTitle = rawTitle.trim().ifBlank { key }
                )
            }
        }
        return byCode.values.sortedWith(
            compareBy<CourseAttendanceRecord> { statusPriority(it.status) }
                .thenBy { it.courseCode }
        )
    }

    fun normalizeCode(raw: String): String =
        raw.trim().uppercase().replace(Regex("\\s+"), "")

    private fun statusPriority(status: AttendanceStatus): Int = when (status) {
        AttendanceStatus.BELOW_75 -> 0
        AttendanceStatus.AT_RISK -> 1
        AttendanceStatus.SAFE -> 2
        AttendanceStatus.NO_DATA -> 3
    }

    private fun escapeField(value: String): String =
        value
            .replace("\\", "\\\\")
            .replace("\t", "\\t")
            .replace("\n", "\\n")
            .replace("\r", "\\r")

    private fun unescapeField(value: String): String = buildString(value.length) {
        var i = 0
        while (i < value.length) {
            val ch = value[i]
            if (ch == '\\' && i + 1 < value.length) {
                when (value[i + 1]) {
                    '\\' -> append('\\')
                    't' -> append('\t')
                    'n' -> append('\n')
                    'r' -> append('\r')
                    else -> append(value[i + 1])
                }
                i += 2
            } else {
                append(ch)
                i++
            }
        }
    }

    fun serialize(records: List<CourseAttendanceRecord>): String =
        records.joinToString("\n") { rec ->
            listOf(
                escapeField(rec.courseCode),
                escapeField(rec.courseTitle),
                rec.attended.coerceAtLeast(0).toString(),
                rec.missed.coerceAtLeast(0).toString()
            ).joinToString("\t")
        }

    fun deserialize(raw: String?): List<CourseAttendanceRecord> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.lineSequence()
            .filter { it.isNotBlank() }
            .mapNotNull { line ->
                val parts = line.split('\t')
                if (parts.size < 4) return@mapNotNull null
                val code = normalizeCode(unescapeField(parts[0]))
                if (code.isBlank()) return@mapNotNull null
                val title = unescapeField(parts[1]).ifBlank { code }
                val attended = parts[2].toIntOrNull()?.coerceAtLeast(0) ?: 0
                val missed = parts[3].toIntOrNull()?.coerceAtLeast(0) ?: 0
                CourseAttendanceRecord(
                    courseCode = code,
                    courseTitle = title,
                    attended = attended,
                    missed = missed
                )
            }
            .toList()
    }
}

object AttendanceStorage {
    private const val PREFS_NAME = "atu_attendance_prefs"
    private const val KEY_RECORDS = "records_v1"

    fun load(context: Context): List<CourseAttendanceRecord> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return AttendanceTrackerUtils.deserialize(prefs.getString(KEY_RECORDS, null))
    }

    fun save(context: Context, records: List<CourseAttendanceRecord>) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_RECORDS, AttendanceTrackerUtils.serialize(records)).apply()
    }
}
