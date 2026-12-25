package com.example.utils

import android.content.Context
import android.content.Intent
import com.example.data.AtuCatalog
import com.example.data.CampusLocation
import com.example.data.LiveClassScheduleItem

object ShareTextUtils {

    fun buildCampusPinShareText(location: CampusLocation): String {
        val mapsLink = "https://maps.google.com/?q=${location.latitude},${location.longitude}"
        val parts = mutableListOf<String>()
        parts += "ATU ONE Campus Pin: ${location.name}"
        parts += "Category: ${location.category}${if (location.isCibt) " (CIBT)" else ""}"
        if (location.floorLevel.isNotBlank()) {
            parts += "Floor / Wing: ${location.floorLevel}"
        }
        if (location.landmarkHint.isNotBlank()) {
            parts += "Landmark: ${location.landmarkHint}"
        }
        parts += "Hours: ${location.openHours}"
        parts += "Directions: $mapsLink"
        return parts.joinToString("\n")
    }

    fun buildExamCountdownShareText(info: ExamCountdownInfo): String {
        val remainingParts = mutableListOf<String>()
        if (info.days > 0L) remainingParts += "${info.days}d"
        remainingParts += "${info.hours}h"
        remainingParts += "${info.minutes}m"
        val countdownLabel = remainingParts.joinToString(" ")
        val dateLabel = info.entry.eventDateLabel.ifBlank { info.entry.dayOfWeek }
        val lines = mutableListOf<String>()
        lines += "ATU Exam Countdown: ${info.entry.courseCode} - ${info.entry.courseTitle}"
        lines += "When: $dateLabel • ${info.entry.timeSlot}"
        lines += "Venue: ${info.entry.room}"
        lines += "Time left: $countdownLabel"
        info.matchedLocation?.let { loc ->
            lines += "Map: https://maps.google.com/?q=${loc.latitude},${loc.longitude}"
        }
        lines += "Shared from ATU ONE"
        return lines.joinToString("\n")
    }

    fun buildLiveClassShareText(item: LiveClassScheduleItem): String {
        val link = AtuCatalog.jitsiMeetingUrl(item.roomName)
        return buildString {
            appendLine("ATU ONE Live Class: ${item.courseCode} - ${item.courseTitle}")
            appendLine("Status: ${item.statusLabel}")
            appendLine("Time: ${item.timeLabel}")
            appendLine("Lecturer: ${item.lecturer}")
            appendLine("Room Code: ${item.roomName}")
            append("Join link: $link")
        }
    }

    fun sharePlainText(
        context: Context,
        text: String,
        chooserTitle: String,
        onFallback: () -> Unit = {}
    ): Boolean {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launched = runCatching {
            context.startActivity(chooser)
        }.isSuccess
        if (!launched) {
            onFallback()
        }
        return launched
    }
}
