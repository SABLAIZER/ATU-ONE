package com.example.utils

import com.example.data.CourseEntity
import com.example.data.GpaSummary
import java.util.Locale

enum class TargetGpaStatus {
    ALREADY_REACHED,
    ACHIEVABLE,
    STRETCH,
    IMPOSSIBLE,
    INVALID
}

data class TargetGpaPlan(
    val targetCgpa: Double,
    val upcomingCredits: Int,
    val requiredGpa: Double,
    val status: TargetGpaStatus,
    val headline: String,
    val detail: String
)

object GpaPlannerUtils {

    fun distinctSemesters(courses: List<CourseEntity>): List<String> =
        courses.map { it.semester.trim().ifBlank { "Sem 1" } }
            .distinct()
            .sorted()

    fun calculateTargetGpaPlan(
        currentSummary: GpaSummary,
        targetCgpa: Double,
        upcomingCredits: Int
    ): TargetGpaPlan {
        if (upcomingCredits <= 0 || targetCgpa.isNaN() || targetCgpa < 0.0 || targetCgpa > 4.0) {
            return TargetGpaPlan(
                targetCgpa = targetCgpa,
                upcomingCredits = upcomingCredits,
                requiredGpa = 0.0,
                status = TargetGpaStatus.INVALID,
                headline = "Enter a valid target (0.00–4.00)",
                detail = "Pick your desired CGPA and upcoming credit hours."
            )
        }

        val totalFutureCredits = currentSummary.totalCredits + upcomingCredits
        val neededGradePoints = (targetCgpa * totalFutureCredits) - currentSummary.totalGradePoints
        val rawRequired = neededGradePoints / upcomingCredits.toDouble()
        val targetText = String.format(Locale.US, "%.2f", targetCgpa)

        return when {
            rawRequired <= 0.0 -> TargetGpaPlan(
                targetCgpa = targetCgpa,
                upcomingCredits = upcomingCredits,
                requiredGpa = 0.0,
                status = TargetGpaStatus.ALREADY_REACHED,
                headline = "Target secured!",
                detail = "Your current points already guarantee a $targetText CGPA even across $upcomingCredits credits."
            )
            rawRequired > 4.0001 -> {
                val maxPossible = (currentSummary.totalGradePoints + upcomingCredits * 4.0) / totalFutureCredits
                TargetGpaPlan(
                    targetCgpa = targetCgpa,
                    upcomingCredits = upcomingCredits,
                    requiredGpa = rawRequired,
                    status = TargetGpaStatus.IMPOSSIBLE,
                    headline = "Needs ${String.format(Locale.US, "%.2f", rawRequired)} / 4.00",
                    detail = "Above the 4.00 maximum this semester. With straight A's across $upcomingCredits credits, you can reach ${String.format(Locale.US, "%.2f", maxPossible)}."
                )
            }
            rawRequired >= 3.60 -> TargetGpaPlan(
                targetCgpa = targetCgpa,
                upcomingCredits = upcomingCredits,
                requiredGpa = rawRequired,
                status = TargetGpaStatus.STRETCH,
                headline = "Stretch goal: ${String.format(Locale.US, "%.2f", rawRequired)} GPA",
                detail = "Aim mostly for A grades (with a few B+ grades) across your next $upcomingCredits credits to hit $targetText."
            )
            else -> TargetGpaPlan(
                targetCgpa = targetCgpa,
                upcomingCredits = upcomingCredits,
                requiredGpa = rawRequired,
                status = TargetGpaStatus.ACHIEVABLE,
                headline = "Achievable: ${String.format(Locale.US, "%.2f", rawRequired)} GPA",
                detail = "Average ${String.format(Locale.US, "%.2f", rawRequired)} across $upcomingCredits upcoming credits to reach a $targetText CGPA."
            )
        }
    }
}
