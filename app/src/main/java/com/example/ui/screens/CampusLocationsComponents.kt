package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.EditLocationAlt
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocalLibrary
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stairs
import androidx.compose.material.icons.filled.Straight
import androidx.compose.material.icons.filled.TheaterComedy
import androidx.compose.material.icons.filled.TurnLeft
import androidx.compose.material.icons.filled.TurnRight
import androidx.compose.material.icons.filled.UTurnLeft
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.AtuCatalog
import com.example.data.CampusLocation
import com.example.ui.components.AtuBadge
import com.example.ui.components.AtuFilterPill
import com.example.ui.components.AtuIconCircle
import com.example.ui.components.AtuSurfaceCard
import com.example.ui.theme.AtuTheme
import com.example.utils.CampusLocationUtils
import com.example.utils.WalkingDirectionsResult
import com.example.utils.WalkingStep
import com.google.android.gms.maps.model.LatLng

@Composable
fun CampusDirectoryItemCard(
    loc: CampusLocation,
    isSelected: Boolean,
    userLatLng: LatLng?,
    onClick: () -> Unit
) {
    val colors = AtuTheme.colors
    val liveMeters = userLatLng?.let {
        CampusLocationUtils.distanceMeters(it.latitude, it.longitude, loc.latitude, loc.longitude)
    }
    val arrived = liveMeters != null && CampusLocationUtils.hasArrived(liveMeters)

    AtuSurfaceCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("map_dir_${loc.id}"),
        borderColor = when {
            arrived -> colors.success
            isSelected -> colors.gold
            else -> colors.border
        },
        onClick = onClick
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (CampusLocationUtils.isValidOptionalPhotoUrl(loc.photoUrl) && loc.photoUrl.isNotBlank()) {
                AsyncImage(
                    model = loc.photoUrl,
                    contentDescription = loc.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            } else {
                AtuIconCircle(
                    icon = iconForCampusCategory(loc.category),
                    tint = colorForCampusCategory(loc.category, colors),
                    backgroundColor = colorForCampusCategory(loc.category, colors).copy(alpha = 0.16f),
                    sizeDp = 48
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = loc.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = loc.roomsAndServices.ifBlank { loc.directionsSummary },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AtuBadge(
                        text = loc.category,
                        backgroundColor = colors.blueContainer,
                        contentColor = colors.textPrimary
                    )
                    if (loc.hardToFind) {
                        AtuBadge(
                            text = "Hard to Find",
                            backgroundColor = Color(0xFFFF9800).copy(alpha = 0.2f),
                            contentColor = Color(0xFFFF9800),
                            icon = Icons.Filled.WarningAmber
                        )
                    }
                    AtuBadge(
                        text = when {
                            arrived -> "You have arrived"
                            liveMeters != null -> "${CampusLocationUtils.formatDistance(liveMeters)} • ${CampusLocationUtils.estimateWalkMinutes(liveMeters)} min"
                            loc.walkMinutesFromGate == 0 -> "Start Point"
                            else -> "${loc.walkMinutesFromGate} min walk"
                        },
                        backgroundColor = if (arrived) colors.success.copy(alpha = 0.2f) else colors.goldContainer,
                        contentColor = if (arrived) colors.success else colors.goldAccent
                    )
                }
            }
        }
    }
}

@Composable
fun LiveNextTurnBanner(
    destinationName: String,
    steps: List<WalkingStep>,
    activeStepIndex: Int,
    distanceText: String,
    durationText: String,
    hasArrived: Boolean,
    isLoading: Boolean
) {
    val colors = AtuTheme.colors
    val bannerColor = if (hasArrived) colors.success else Color(0xFF1565C0)
    val safeIndex = activeStepIndex.coerceIn(0, (steps.size - 1).coerceAtLeast(0))
    val currentStep = steps.getOrNull(safeIndex)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bannerColor,
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("map_live_turn_banner")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.White.copy(alpha = 0.2f),
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    imageVector = iconForManeuver(currentStep?.maneuver.orEmpty(), hasArrived),
                    contentDescription = if (hasArrived) "Arrived" else "Next turn",
                    tint = Color.White,
                    modifier = Modifier.padding(10.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when {
                        hasArrived -> "You have arrived!"
                        isLoading && currentStep == null -> "Calculating live walking steps…"
                        currentStep != null -> currentStep.instruction
                        else -> "Walk toward $destinationName"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = when {
                        hasArrived -> destinationName
                        currentStep != null && currentStep.distanceText.isNotBlank() ->
                            "In ${currentStep.distanceText} • Step ${safeIndex + 1} of ${steps.size}"
                        steps.isNotEmpty() ->
                            "Step ${safeIndex + 1} of ${steps.size} • $distanceText ($durationText)"
                        else -> "$distanceText • $durationText remaining"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.88f)
                )
            }
            if (!hasArrived && distanceText.isNotBlank()) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = durationText.ifBlank { "Live" },
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = distanceText,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
        }
    }
}

@Composable
fun CampusLocationDetailCard(
    location: CampusLocation,
    userLatLng: LatLng?,
    isCibtMode: Boolean,
    selectedTransitId: String,
    isDirectionsActive: Boolean,
    activeRoute: WalkingDirectionsResult?,
    walkingSteps: List<WalkingStep> = emptyList(),
    activeStepIndex: Int = 0,
    isLoadingDirections: Boolean,
    hasArrived: Boolean,
    isAdminUser: Boolean,
    onSelectTransitId: (String) -> Unit,
    onToggleDirections: () -> Unit,
    onOpenExternalMaps: () -> Unit,
    onShareLocation: () -> Unit = {},
    onEditLocation: () -> Unit,
    onDeleteLocation: () -> Unit
) {
    val colors = AtuTheme.colors
    val accent = when {
        hasArrived -> colors.success
        location.hardToFind -> Color(0xFFFF9800)
        else -> colorForCampusCategory(location.category, colors)
    }
    val liveDistanceMeters = remember(userLatLng, location.latitude, location.longitude) {
        userLatLng?.let {
            CampusLocationUtils.distanceMeters(it.latitude, it.longitude, location.latitude, location.longitude)
        }
    }

    AtuSurfaceCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("map_selected_detail_card"),
        borderColor = accent.copy(alpha = 0.7f)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (CampusLocationUtils.isValidOptionalPhotoUrl(location.photoUrl) && location.photoUrl.isNotBlank()) {
                AsyncImage(
                    model = location.photoUrl,
                    contentDescription = location.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
            }

            if (hasArrived) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.success.copy(alpha = 0.16f),
                    border = BorderStroke(1.5.dp, colors.success),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("map_arrived_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = colors.success, modifier = Modifier.size(22.dp))
                        Text(
                            text = "You have arrived at ${location.name}!",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.success,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AtuIconCircle(
                    icon = iconForCampusCategory(location.category),
                    tint = accent,
                    backgroundColor = accent.copy(alpha = 0.16f),
                    sizeDp = 46
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = location.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = when {
                            isDirectionsActive && activeRoute != null ->
                                "${activeRoute.distanceText} • ${activeRoute.durationText} (${activeRoute.sourceLabel})"
                            liveDistanceMeters != null ->
                                "${CampusLocationUtils.formatDistance(liveDistanceMeters)} from you • ~${CampusLocationUtils.estimateWalkMinutes(liveDistanceMeters)} min walk"
                            else ->
                                "${location.distanceLabel} • ${if (location.walkMinutesFromGate == 0) "Campus Start" else "${location.walkMinutesFromGate} min walk"}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isDirectionsActive) Color(0xFF42A5F5) else colors.goldAccent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                AtuBadge(
                    text = if (location.hardToFind) "Hard to Find" else location.category,
                    backgroundColor = accent.copy(alpha = 0.16f),
                    contentColor = accent,
                    icon = if (location.hardToFind) Icons.Filled.WarningAmber else null
                )
            }

            if (location.floorLevel.isNotBlank() || location.landmarkHint.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFFF9800).copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, Color(0xFFFF9800).copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (location.floorLevel.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Filled.Stairs, contentDescription = null, tint = Color(0xFFFF9800), modifier = Modifier.size(16.dp))
                                Text(
                                    text = "Floor / Wing: ${location.floorLevel}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        if (location.landmarkHint.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Filled.Place, contentDescription = null, tint = Color(0xFFFF9800), modifier = Modifier.size(16.dp))
                                Text(
                                    text = "Landmark Hint: ${location.landmarkHint}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textPrimary
                                )
                            }
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Filled.Schedule, contentDescription = null, tint = colors.blue, modifier = Modifier.size(16.dp))
                Text(
                    text = location.openHours,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.input,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Description & Services",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.goldAccent
                    )
                    Text(
                        text = location.roomsAndServices.ifBlank { location.directionsSummary },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textPrimary
                    )
                }
            }

            if (isDirectionsActive && walkingSteps.isNotEmpty()) {
                Column(
                    modifier = Modifier.testTag("map_turn_by_turn_steps"),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Turn-by-Turn Walking Steps",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        AtuBadge(
                            text = "${walkingSteps.size} steps",
                            backgroundColor = Color(0xFF1E88E5).copy(alpha = 0.16f),
                            contentColor = Color(0xFF42A5F5)
                        )
                    }
                    walkingSteps.forEachIndexed { idx, step ->
                        val isCompleted = hasArrived || idx < activeStepIndex
                        val isCurrent = !hasArrived && idx == activeStepIndex
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = when {
                                isCurrent -> Color(0xFF1E88E5).copy(alpha = 0.14f)
                                isCompleted -> colors.success.copy(alpha = 0.08f)
                                else -> colors.input
                            },
                            border = BorderStroke(
                                width = if (isCurrent) 1.5.dp else 1.dp,
                                color = when {
                                    isCurrent -> Color(0xFF42A5F5)
                                    isCompleted -> colors.success.copy(alpha = 0.35f)
                                    else -> colors.border
                                }
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (isCompleted) Icons.Filled.CheckCircle else iconForManeuver(step.maneuver, false),
                                    contentDescription = null,
                                    tint = when {
                                        isCompleted -> colors.success
                                        isCurrent -> Color(0xFF42A5F5)
                                        else -> colors.textSecondary
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${idx + 1}. ${step.instruction}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isCompleted) colors.textMuted else colors.textPrimary,
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal
                                    )
                                    if (step.distanceText.isNotBlank() || step.durationText.isNotBlank()) {
                                        Text(
                                            text = listOf(step.distanceText, step.durationText)
                                                .filter { it.isNotBlank() }
                                                .joinToString(" • "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isCurrent) Color(0xFF42A5F5) else colors.textMuted
                                        )
                                    }
                                }
                                if (isCurrent) {
                                    AtuBadge(
                                        text = "NOW",
                                        backgroundColor = Color(0xFF1E88E5),
                                        contentColor = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (isCibtMode) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AtuCatalog.cibtTransitOptions, key = { it.id }) { opt ->
                        AtuFilterPill(
                            label = "${opt.mode} (${opt.durationLabel})",
                            selected = selectedTransitId == opt.id,
                            onClick = { onSelectTransitId(opt.id) }
                        )
                    }
                }
                val activeTransit = AtuCatalog.cibtTransitOptions.find { it.id == selectedTransitId }
                    ?: AtuCatalog.cibtTransitOptions.first()
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.blueContainer.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, colors.blue.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${activeTransit.routeSummary} • ${activeTransit.costLabel}",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textPrimary
                        )
                        activeTransit.steps.forEachIndexed { idx, step ->
                            Text(
                                text = "${idx + 1}. $step",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            } else if (location.stepsFromGate.isNotEmpty()) {
                Text(
                    text = "Walking Directions from Tudu Main Gate",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary
                )
                location.stepsFromGate.forEachIndexed { idx, step ->
                    Text(
                        text = "${idx + 1}. $step",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onToggleDirections,
                    modifier = Modifier
                        .weight(1.3f)
                        .height(48.dp)
                        .testTag("map_get_directions_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDirectionsActive) Color(0xFF1E88E5) else colors.blue,
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        imageVector = if (isDirectionsActive) Icons.Filled.Close else Icons.AutoMirrored.Filled.DirectionsWalk,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when {
                            isLoadingDirections -> "Routing..."
                            isDirectionsActive -> "Stop Route"
                            else -> "Get Directions"
                        },
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
                OutlinedButton(
                    onClick = onOpenExternalMaps,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("map_open_gps_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, colors.gold)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Directions,
                        contentDescription = null,
                        tint = colors.goldAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Maps App", color = colors.goldAccent, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }

            OutlinedButton(
                onClick = onShareLocation,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("map_share_pin_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, colors.success.copy(alpha = 0.7f))
            ) {
                Icon(
                    imageVector = Icons.Filled.Share,
                    contentDescription = null,
                    tint = colors.success,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Share Pin on WhatsApp",
                    color = colors.success,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }

            if (isAdminUser) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onEditLocation,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("map_admin_edit_pin"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.gold.copy(alpha = 0.7f))
                    ) {
                        Icon(Icons.Filled.EditLocationAlt, contentDescription = null, tint = colors.goldAccent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Edit Pin", color = colors.goldAccent, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onDeleteLocation,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("map_admin_delete_pin"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.error.copy(alpha = 0.7f))
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = null, tint = colors.error, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Delete", color = colors.error, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

fun iconForManeuver(maneuver: String, hasArrived: Boolean): ImageVector = when {
    hasArrived -> Icons.Filled.CheckCircle
    maneuver.contains("left", ignoreCase = true) && maneuver.contains("uturn", ignoreCase = true) -> Icons.Filled.UTurnLeft
    maneuver.contains("left", ignoreCase = true) -> Icons.Filled.TurnLeft
    maneuver.contains("right", ignoreCase = true) -> Icons.Filled.TurnRight
    maneuver.contains("straight", ignoreCase = true) -> Icons.Filled.Straight
    else -> Icons.AutoMirrored.Filled.DirectionsWalk
}

fun iconForCampusCategory(category: String): ImageVector = when (category) {
    "Block", "Lecture Halls" -> Icons.Filled.School
    "Canteen" -> Icons.Filled.Restaurant
    "Auditorium" -> Icons.Filled.TheaterComedy
    "Bank" -> Icons.Filled.AccountBalance
    "Clinic" -> Icons.Filled.LocalHospital
    "Library" -> Icons.Filled.LocalLibrary
    "Admin" -> Icons.Filled.AccountBalance
    "CIBT" -> Icons.Filled.DirectionsBus
    else -> Icons.Filled.LocationOn
}

fun colorForCampusCategory(category: String, colors: com.example.ui.theme.AtuExtendedColors): Color = when (category) {
    "Block", "Lecture Halls" -> colors.blue
    "Canteen" -> Color(0xFFFF7043)
    "Auditorium" -> Color(0xFFAB47BC)
    "Bank", "Admin" -> colors.success
    "Clinic" -> Color(0xFFEF5350)
    "Library" -> colors.goldAccent
    "CIBT" -> colors.gold
    else -> colors.blue
}
