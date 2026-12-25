package com.example.utils

import com.example.data.CampusAnnouncement

object AnnouncementFilterUtils {

    const val FILTER_ALL = "All"
    const val FILTER_URGENT = "Urgent"

    fun buildCategories(announcements: List<CampusAnnouncement>): List<String> {
        val dynamic = announcements
            .map { it.category.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
            .sorted()
        val hasUrgent = announcements.any { it.isUrgent }
        return buildList {
            add(FILTER_ALL)
            if (hasUrgent) add(FILTER_URGENT)
            addAll(dynamic)
        }
    }

    fun filter(
        announcements: List<CampusAnnouncement>,
        selectedCategory: String,
        query: String
    ): List<CampusAnnouncement> {
        val normalizedQuery = query.trim().lowercase()
        return announcements.filter { ann ->
            val matchesCategory = when {
                selectedCategory.equals(FILTER_ALL, ignoreCase = true) -> true
                selectedCategory.equals(FILTER_URGENT, ignoreCase = true) -> ann.isUrgent
                else -> ann.category.equals(selectedCategory, ignoreCase = true)
            }
            val matchesQuery = if (normalizedQuery.isBlank()) {
                true
            } else {
                ann.title.lowercase().contains(normalizedQuery) ||
                    ann.summary.lowercase().contains(normalizedQuery) ||
                    ann.fullDetails.lowercase().contains(normalizedQuery) ||
                    ann.category.lowercase().contains(normalizedQuery) ||
                    ann.location.lowercase().contains(normalizedQuery)
            }
            matchesCategory && matchesQuery
        }
    }
}
