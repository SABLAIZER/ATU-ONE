package com.example.utils

import com.example.data.CampusLocation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class WalkingStep(
    val instruction: String,
    val distanceText: String,
    val durationText: String,
    val maneuver: String = "",
    val endLat: Double = 0.0,
    val endLng: Double = 0.0
)

data class WalkingDirectionsResult(
    val points: List<Pair<Double, Double>>,
    val distanceMeters: Double,
    val distanceText: String,
    val durationMinutes: Int,
    val durationText: String,
    val sourceLabel: String,
    val steps: List<WalkingStep> = emptyList()
)

object CampusLocationUtils {

    private const val EARTH_RADIUS_METERS = 6_371_000.0
    private const val WALK_METERS_PER_MINUTE = 80.0
    private const val DEFAULT_MAPS_PLACEHOLDER = "MAPS_API_KEY_DEFAULT_VALUE"
    const val ARRIVAL_THRESHOLD_METERS = 20.0
    const val STEP_ADVANCE_THRESHOLD_METERS = 18.0

    fun stripHtmlInstructions(raw: String): String {
        if (raw.isBlank()) return ""
        return raw
            .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("</?div[^>]*>", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("<[^>]+>"), "")
            .replace("&amp;", "&")
            .replace("&nbsp;", " ")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&quot;", "\"")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun parseGoogleDirectionsSteps(legJson: JSONObject): List<WalkingStep> {
        val arr = legJson.optJSONArray("steps") ?: return emptyList()
        val result = mutableListOf<WalkingStep>()
        for (i in 0 until arr.length()) {
            val stepObj = arr.optJSONObject(i) ?: continue
            val instruction = stripHtmlInstructions(stepObj.optString("html_instructions"))
            if (instruction.isBlank()) continue
            val distText = stepObj.optJSONObject("distance")?.optString("text").orEmpty()
            val durText = stepObj.optJSONObject("duration")?.optString("text").orEmpty()
            val maneuver = stepObj.optString("maneuver").orEmpty()
            val endLoc = stepObj.optJSONObject("end_location")
            val endLat = endLoc?.optDouble("lat", 0.0) ?: 0.0
            val endLng = endLoc?.optDouble("lng", 0.0) ?: 0.0
            result.add(
                WalkingStep(
                    instruction = instruction,
                    distanceText = distText,
                    durationText = durText,
                    maneuver = maneuver,
                    endLat = endLat,
                    endLng = endLng
                )
            )
        }
        return result
    }

    fun buildFallbackWalkingSteps(
        location: CampusLocation,
        distanceMeters: Double,
        durationMinutes: Int
    ): List<WalkingStep> {
        val steps = mutableListOf<WalkingStep>()
        location.stepsFromGate.forEach { raw ->
            val clean = raw.trim()
            if (clean.isNotEmpty()) {
                steps.add(
                    WalkingStep(
                        instruction = clean,
                        distanceText = "",
                        durationText = "",
                        maneuver = inferManeuverFromText(clean)
                    )
                )
            }
        }
        if (location.landmarkHint.isNotBlank()) {
            steps.add(
                WalkingStep(
                    instruction = "Watch for landmark: ${location.landmarkHint.trim()}",
                    distanceText = "",
                    durationText = "",
                    maneuver = "straight"
                )
            )
        }
        if (location.floorLevel.isNotBlank()) {
            steps.add(
                WalkingStep(
                    instruction = "Inside building: go to ${location.floorLevel.trim()}",
                    distanceText = "",
                    durationText = "",
                    maneuver = "straight"
                )
            )
        }
        if (steps.isEmpty()) {
            steps.add(
                WalkingStep(
                    instruction = "Walk straight toward ${location.name}",
                    distanceText = formatDistance(distanceMeters),
                    durationText = "$durationMinutes min",
                    maneuver = "straight",
                    endLat = location.latitude,
                    endLng = location.longitude
                )
            )
        }
        return steps
    }

    private fun inferManeuverFromText(text: String): String = when {
        text.contains("turn left", ignoreCase = true) || text.contains("keep left", ignoreCase = true) -> "turn-left"
        text.contains("turn right", ignoreCase = true) || text.contains("keep right", ignoreCase = true) -> "turn-right"
        text.contains("u-turn", ignoreCase = true) -> "uturn-left"
        else -> "straight"
    }

    fun findActiveStepIndex(
        steps: List<WalkingStep>,
        userLat: Double?,
        userLng: Double?
    ): Int {
        if (steps.isEmpty()) return 0
        if (userLat == null || userLng == null) return 0
        val hasCoordinates = steps.any { it.endLat != 0.0 || it.endLng != 0.0 }
        if (!hasCoordinates) return 0
        for (i in steps.indices) {
            val s = steps[i]
            if (s.endLat == 0.0 && s.endLng == 0.0) continue
            val d = distanceMeters(userLat, userLng, s.endLat, s.endLng)
            if (d > STEP_ADVANCE_THRESHOLD_METERS) return i
        }
        return steps.lastIndex
    }

    fun isMapsApiKeyConfigured(rawKey: String?): Boolean {
        val cleaned = rawKey?.trim().orEmpty()
        return cleaned.isNotEmpty() && cleaned != DEFAULT_MAPS_PLACEHOLDER
    }

    fun resolveEffectiveMapsApiKey(buildConfigKey: String?, settingsKey: String?): String {
        val userKey = settingsKey?.trim().orEmpty()
        if (isMapsApiKeyConfigured(userKey)) return userKey
        val envKey = buildConfigKey?.trim().orEmpty()
        return if (isMapsApiKeyConfigured(envKey)) envKey else ""
    }

    fun hasArrived(distanceMeters: Double): Boolean =
        distanceMeters >= 0.0 && distanceMeters < ARRIVAL_THRESHOLD_METERS

    fun isValidOptionalPhotoUrl(rawUrl: String?): Boolean {
        val cleaned = rawUrl?.trim().orEmpty()
        if (cleaned.isEmpty()) return true
        return (cleaned.startsWith("https://") || cleaned.startsWith("http://")) && cleaned.length <= 500
    }

    fun distanceMeters(
        fromLat: Double,
        fromLng: Double,
        toLat: Double,
        toLng: Double
    ): Double {
        val dLat = Math.toRadians(toLat - fromLat)
        val dLng = Math.toRadians(toLng - fromLng)
        val rLat1 = Math.toRadians(fromLat)
        val rLat2 = Math.toRadians(toLat)
        val a = sin(dLat / 2.0) * sin(dLat / 2.0) +
            cos(rLat1) * cos(rLat2) * sin(dLng / 2.0) * sin(dLng / 2.0)
        val c = 2.0 * atan2(sqrt(a), sqrt(1.0 - a))
        return EARTH_RADIUS_METERS * c
    }

    fun formatDistance(meters: Double): String {
        val safe = meters.coerceAtLeast(0.0)
        return if (safe < 1000.0) {
            "${safe.roundToInt()} m"
        } else {
            val km = (safe / 100.0).roundToInt() / 10.0
            "$km km"
        }
    }

    fun estimateWalkMinutes(meters: Double): Int =
        (meters.coerceAtLeast(0.0) / WALK_METERS_PER_MINUTE).roundToInt().coerceAtLeast(1)

    /**
     * Decodes a Google Encoded Polyline string into (latitude, longitude) coordinate pairs.
     */
    fun decodePolyline(encoded: String): List<Pair<Double, Double>> {
        val poly = mutableListOf<Pair<Double, Double>>()
        var index = 0
        val len = encoded.length
        var lat = 0
        var lng = 0

        while (index < len) {
            var b: Int
            var shift = 0
            var result = 0
            do {
                if (index >= len) return poly
                b = encoded[index++].code - 63
                result = result or ((b and 0x1f) shl shift)
                shift += 5
            } while (b >= 0x20)
            val dLat = if ((result and 1) != 0) (result shr 1).inv() else result shr 1
            lat += dLat

            shift = 0
            result = 0
            do {
                if (index >= len) return poly
                b = encoded[index++].code - 63
                result = result or ((b and 0x1f) shl shift)
                shift += 5
            } while (b >= 0x20)
            val dLng = if ((result and 1) != 0) (result shr 1).inv() else result shr 1
            lng += dLng

            poly.add(Pair(lat / 1E5, lng / 1E5))
        }
        return poly
    }

    /**
     * Calls Google Maps Directions API (travelMode = walking) when an API key is configured.
     * Returns null on missing key, network failure, or API error so callers can seamlessly fall back
     * to live GPS straight-line distance/ETA routing.
     */
    suspend fun fetchGoogleWalkingDirections(
        originLat: Double,
        originLng: Double,
        destLat: Double,
        destLng: Double,
        apiKey: String
    ): WalkingDirectionsResult? = withContext(Dispatchers.IO) {
        if (!isMapsApiKeyConfigured(apiKey)) return@withContext null
        var conn: HttpURLConnection? = null
        try {
            val urlStr = "https://maps.googleapis.com/maps/api/directions/json" +
                "?origin=$originLat,$originLng" +
                "&destination=$destLat,$destLng" +
                "&mode=walking" +
                "&key=${apiKey.trim()}"
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6_000
                readTimeout = 6_000
                requestMethod = "GET"
            }
            if (conn.responseCode !in 200..299) return@withContext null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            if (json.optString("status") != "OK") return@withContext null
            val route = json.optJSONArray("routes")?.optJSONObject(0) ?: return@withContext null
            val leg = route.optJSONArray("legs")?.optJSONObject(0) ?: return@withContext null
            val distObj = leg.optJSONObject("distance")
            val durObj = leg.optJSONObject("duration")
            val meters = distObj?.optDouble("value") ?: distanceMeters(originLat, originLng, destLat, destLng)
            val distText = distObj?.optString("text")?.takeIf { it.isNotBlank() } ?: formatDistance(meters)
            val seconds = durObj?.optInt("value") ?: (estimateWalkMinutes(meters) * 60)
            val mins = (seconds / 60.0).roundToInt().coerceAtLeast(1)
            val durText = durObj?.optString("text")?.takeIf { it.isNotBlank() } ?: "$mins min"
            val encoded = route.optJSONObject("overview_polyline")?.optString("points").orEmpty()
            val decoded = if (encoded.isNotBlank()) decodePolyline(encoded) else emptyList()
            val pts = if (decoded.size >= 2) decoded else listOf(
                originLat to originLng,
                destLat to destLng
            )
            val parsedSteps = parseGoogleDirectionsSteps(leg)
            WalkingDirectionsResult(
                points = pts,
                distanceMeters = meters,
                distanceText = distText,
                durationMinutes = mins,
                durationText = durText,
                sourceLabel = "Google Walking Route",
                steps = parsedSteps
            )
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    fun findLocationForRoom(
        roomOrQuery: String,
        locations: List<CampusLocation>
    ): CampusLocation? {
        val q = roomOrQuery.trim()
        if (q.isEmpty() || locations.isEmpty()) return null

        // First prefer exact or partial match on live Admin-managed pins & services
        locations.firstOrNull { loc ->
            loc.name.contains(q, ignoreCase = true) ||
                loc.shortLabel.contains(q, ignoreCase = true) ||
                loc.roomsAndServices.contains(q, ignoreCase = true) ||
                loc.floorLevel.contains(q, ignoreCase = true) ||
                loc.landmarkHint.contains(q, ignoreCase = true)
        }?.let { return it }

        return when {
            q.contains("cibt", ignoreCase = true) -> locations.find { it.isCibt }
            q.contains("b-tech", ignoreCase = true) || q.contains("btech", ignoreCase = true) ->
                locations.find { it.id == "loc_btech_block" }
            q.contains("k-block", ignoreCase = true) -> locations.find { it.id == "loc_k_block" }
            q.contains("n-block", ignoreCase = true) -> locations.find { it.id == "loc_n_block" }
            q.contains("canteen", ignoreCase = true) -> locations.find { it.category.equals("Canteen", ignoreCase = true) }
            q.contains("clinic", ignoreCase = true) -> locations.find { it.category.equals("Clinic", ignoreCase = true) }
            q.contains("bank", ignoreCase = true) || q.contains("atm", ignoreCase = true) ->
                locations.find { it.category.equals("Bank", ignoreCase = true) }
            q.contains("library", ignoreCase = true) ->
                locations.find { it.category.equals("Library", ignoreCase = true) || it.id == "loc_btech_block" }
            q.contains("ict", ignoreCase = true) || q.contains("lab", ignoreCase = true) ->
                locations.find { it.id == "loc_ict_labs" || it.roomsAndServices.contains("lab", ignoreCase = true) }
            q.contains("a-block", ignoreCase = true) -> locations.find { it.id == "loc_a_block" }
            q.contains("b-block", ignoreCase = true) -> locations.find { it.id == "loc_b_block" }
            q.contains("auditorium", ignoreCase = true) ->
                locations.find { it.id == "loc_new_auditorium" || it.id == "loc_auditorium" }
            q.contains("admin", ignoreCase = true) || q.contains("registry", ignoreCase = true) ->
                locations.find { it.category.equals("Admin", ignoreCase = true) }
            q.contains("finance", ignoreCase = true) || q.contains("cash", ignoreCase = true) ->
                locations.find { it.id == "loc_finance" }
            else -> null
        }
    }
}
