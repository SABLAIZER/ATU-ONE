package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.LocalLibrary
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.AtuCatalog
import com.example.data.CampusLocation
import com.example.ui.AtuUiState
import com.example.ui.components.AtuBadge
import com.example.ui.components.AtuFilterPill
import com.example.ui.components.AtuIconCircle
import com.example.ui.components.AtuSectionHeader
import com.example.ui.components.AtuSurfaceCard
import com.example.ui.components.AtuTopBar
import com.example.ui.theme.AtuGold
import com.example.ui.theme.AtuNavyDeep
import com.example.ui.theme.AtuTheme
import kotlin.math.roundToInt

@Composable
fun CampusMapScreen(
    uiState: AtuUiState,
    onStatusMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    val colors = AtuTheme.colors
    val context = LocalContext.current

    var isCibtMode by remember { mutableStateOf(uiState.mapCibtRouteMode) }
    var selectedLocationId by remember { mutableStateOf(uiState.selectedMapLocationId) }
    var selectedCategory by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }
    var selectedTransitId by remember { mutableStateOf(AtuCatalog.cibtTransitOptions.first().id) }

    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    LaunchedEffect(uiState.selectedMapLocationId, uiState.mapCibtRouteMode) {
        selectedLocationId = uiState.selectedMapLocationId
        isCibtMode = uiState.mapCibtRouteMode
        zoomScale = 1f
        panOffset = Offset.Zero
    }

    val atuMainLocations = remember {
        AtuCatalog.campusLocations.filter { !it.isCibt }
    }
    val selectedLocation = remember(selectedLocationId, isCibtMode) {
        if (isCibtMode) {
            AtuCatalog.campusLocations.first { it.isCibt }
        } else {
            atuMainLocations.find { it.id == selectedLocationId } ?: atuMainLocations.first()
        }
    }

    val filteredDirectory = remember(selectedCategory, searchQuery) {
        AtuCatalog.campusLocations.filter { loc ->
            val matchesCat = selectedCategory == "All" || loc.category == selectedCategory
            val matchesQuery = searchQuery.isBlank() ||
                loc.name.contains(searchQuery, ignoreCase = true) ||
                loc.shortLabel.contains(searchQuery, ignoreCase = true) ||
                loc.roomsAndServices.contains(searchQuery, ignoreCase = true)
            matchesCat && matchesQuery
        }
    }

    val visibleAtuPins = remember(selectedCategory, searchQuery) {
        atuMainLocations.filter { loc ->
            val matchesCat = selectedCategory == "All" || loc.category == selectedCategory
            val matchesQuery = searchQuery.isBlank() ||
                loc.name.contains(searchQuery, ignoreCase = true) ||
                loc.shortLabel.contains(searchQuery, ignoreCase = true) ||
                loc.roomsAndServices.contains(searchQuery, ignoreCase = true)
            matchesCat && matchesQuery
        }
    }

    val openGoogleMapsDirections: (CampusLocation, String) -> Unit = { dest, travelMode ->
        val uri = Uri.parse(
            "https://www.google.com/maps/dir/?api=1&origin=5.5526,-0.2063" +
                "&destination=${dest.latitude},${dest.longitude}&travelmode=$travelMode"
        )
        val launched = runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }.isSuccess
        if (!launched) {
            onStatusMessage("GPS Coordinates: ${dest.latitude}, ${dest.longitude} (${dest.name})")
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.backgroundBrush),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
        ) {
            AtuTopBar(
                title = "Campus & CIBT Map",
                onBack = onBack,
                trailingAction = {
                    IconButton(
                        onClick = {
                            zoomScale = 1f
                            panOffset = Offset.Zero
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("map_reset_view")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MyLocation,
                            contentDescription = "Reset map view",
                            tint = colors.goldAccent
                        )
                    }
                }
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Mode Switcher: ATU Main Campus vs Way to CIBT Campus
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AtuFilterPill(
                            label = "ATU Main (Tudu)",
                            selected = !isCibtMode,
                            onClick = {
                                isCibtMode = false
                                zoomScale = 1f
                                panOffset = Offset.Zero
                                if (selectedLocationId == "loc_cibt") {
                                    selectedLocationId = "loc_library"
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("map_mode_atu")
                        )
                        AtuFilterPill(
                            label = "Route to CIBT",
                            selected = isCibtMode,
                            onClick = {
                                isCibtMode = true
                                selectedLocationId = "loc_cibt"
                                zoomScale = 1f
                                panOffset = Offset.Zero
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("map_mode_cibt")
                        )
                    }
                }

                // Search Bar + Categories (in ATU Main view)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = {
                                Text(
                                    "Find Library, A-Block, Admin, ICT Lab, CIBT…",
                                    color = colors.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = colors.blue) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = colors.textSecondary)
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = colors.input,
                                unfocusedContainerColor = colors.input,
                                focusedBorderColor = colors.blue,
                                unfocusedBorderColor = colors.border,
                                focusedTextColor = colors.textPrimary,
                                unfocusedTextColor = colors.textPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("map_search_input")
                        )

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf("All", "Lecture Halls", "Library", "Admin", "CIBT")) { category ->
                                AtuFilterPill(
                                    label = category,
                                    selected = selectedCategory == category,
                                    onClick = {
                                        selectedCategory = category
                                        if (category == "CIBT") {
                                            isCibtMode = true
                                            selectedLocationId = "loc_cibt"
                                        } else if (isCibtMode && category != "All") {
                                            isCibtMode = false
                                            val firstMatch = atuMainLocations.firstOrNull { it.category == category }
                                            if (firstMatch != null) selectedLocationId = firstMatch.id
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                // Interactive Pan & Zoom Map Canvas
                item {
                    if (!isCibtMode) {
                        AtuInteractiveCampusCanvas(
                            locations = visibleAtuPins,
                            allLocations = atuMainLocations,
                            selectedLocation = selectedLocation,
                            zoomScale = zoomScale,
                            panOffset = panOffset,
                            onZoomPan = { scaleChange, panDelta, maxW, maxH ->
                                val nextScale = (zoomScale * scaleChange).coerceIn(1f, 2.6f)
                                zoomScale = nextScale
                                val limitX = (maxW * (nextScale - 1f)) / 2f
                                val limitY = (maxH * (nextScale - 1f)) / 2f
                                panOffset = Offset(
                                    x = (panOffset.x + panDelta.x).coerceIn(-limitX, limitX),
                                    y = (panOffset.y + panDelta.y).coerceIn(-limitY, limitY)
                                )
                            },
                            onZoomIn = { zoomScale = (zoomScale + 0.35f).coerceAtMost(2.6f) },
                            onZoomOut = {
                                val next = (zoomScale - 0.35f).coerceAtLeast(1f)
                                zoomScale = next
                                if (next == 1f) panOffset = Offset.Zero
                            },
                            onSelectLocation = { loc ->
                                selectedLocationId = loc.id
                            }
                        )
                    } else {
                        CibtCorridorMapCard(
                            selectedTransitMode = AtuCatalog.cibtTransitOptions.find { it.id == selectedTransitId }
                                ?: AtuCatalog.cibtTransitOptions.first()
                        )
                    }
                }

                // Selected Building / CIBT Detail Card
                item {
                    SelectedLocationDetailCard(
                        location = selectedLocation,
                        isCibtMode = isCibtMode,
                        selectedTransitId = selectedTransitId,
                        onSelectTransitId = { selectedTransitId = it },
                        onOpenDirections = {
                            val mode = if (isCibtMode && selectedTransitId != "cibt_walk") "driving" else "walking"
                            openGoogleMapsDirections(selectedLocation, mode)
                        },
                        onSwitchToCibt = {
                            isCibtMode = true
                            selectedLocationId = "loc_cibt"
                        }
                    )
                }

                // Directory of Buildings & Offices
                item {
                    AtuSectionHeader(
                        title = "Campus Directory (${filteredDirectory.size})",
                        subtitle = "Tap any building or office to pin it on the map"
                    )
                }

                items(filteredDirectory, key = { it.id }) { loc ->
                    val isSelected = loc.id == selectedLocation.id
                    AtuSurfaceCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("map_dir_${loc.id}"),
                        borderColor = if (isSelected) colors.gold else colors.border,
                        onClick = {
                            isCibtMode = loc.isCibt
                            selectedLocationId = loc.id
                            zoomScale = 1f
                            panOffset = Offset.Zero
                        }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AtuIconCircle(
                                icon = iconForLocationCategory(loc.category),
                                tint = colorForLocationCategory(loc.category, colors),
                                backgroundColor = colorForLocationCategory(loc.category, colors).copy(alpha = 0.16f),
                                sizeDp = 44
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = loc.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                }
                                Text(
                                    text = loc.roomsAndServices,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AtuBadge(
                                        text = loc.category,
                                        backgroundColor = colors.blueContainer,
                                        contentColor = colors.textPrimary
                                    )
                                    AtuBadge(
                                        text = if (loc.walkMinutesFromGate == 0) "Start Point" else "${loc.walkMinutesFromGate} min walk",
                                        backgroundColor = colors.goldContainer,
                                        contentColor = colors.goldAccent
                                    )
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun AtuInteractiveCampusCanvas(
    locations: List<CampusLocation>,
    allLocations: List<CampusLocation>,
    selectedLocation: CampusLocation,
    zoomScale: Float,
    panOffset: Offset,
    onZoomPan: (scaleChange: Float, panDelta: Offset, maxWidthPx: Float, maxHeightPx: Float) -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onSelectLocation: (CampusLocation) -> Unit
) {
    val colors = AtuTheme.colors
    val density = LocalDensity.current
    val pulseTransition = rememberInfiniteTransition(label = "pin_pulse")
    val pulseRadius by pulseTransition.animateFloat(
        initialValue = 16f,
        targetValue = 30f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_radius"
    )

    val mainGate = remember(allLocations) {
        allLocations.find { it.id == "loc_main_gate" } ?: allLocations.first()
    }

    val mapBgTop = if (colors.isDark) Color(0xFF0E2346) else Color(0xFFEAF2FC)
    val mapBgBottom = if (colors.isDark) Color(0xFF0A1931) else Color(0xFFD9E8FA)
    val roadColor = if (colors.isDark) Color(0xFF1F3860) else Color(0xFFFFFFFF)
    val quadColor = if (colors.isDark) Color(0xFF133A3E) else Color(0xFFCDEBD7)
    val buildingFootprint = if (colors.isDark) Color(0xFF1A3259) else Color(0xFFC6D8F0)

    Surface(
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.5.dp, colors.blue.copy(alpha = 0.55f)),
        color = mapBgBottom,
        modifier = Modifier
            .fillMaxWidth()
            .height(340.dp)
            .testTag("atu_interactive_map_canvas")
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val widthPx = with(density) { maxWidth.toPx() }
            val heightPx = with(density) { maxHeight.toPx() }

            fun transformPoint(normX: Float, normY: Float): Offset {
                val baseX = normX * widthPx
                val baseY = normY * heightPx
                val centerX = widthPx / 2f
                val centerY = heightPx / 2f
                return Offset(
                    x = centerX + (baseX - centerX) * zoomScale + panOffset.x,
                    y = centerY + (baseY - centerY) * zoomScale + panOffset.y
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(widthPx, heightPx) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            onZoomPan(zoom, pan, widthPx, heightPx)
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        brush = Brush.verticalGradient(listOf(mapBgTop, mapBgBottom)),
                        size = size
                    )

                    // Subtle grid lines
                    val gridStep = 48.dp.toPx() * zoomScale
                    var gx = ((panOffset.x % gridStep) + gridStep) % gridStep
                    while (gx < size.width) {
                        drawLine(
                            color = colors.border.copy(alpha = 0.25f),
                            start = Offset(gx, 0f),
                            end = Offset(gx, size.height),
                            strokeWidth = 1f
                        )
                        gx += gridStep
                    }
                    var gy = ((panOffset.y % gridStep) + gridStep) % gridStep
                    while (gy < size.height) {
                        drawLine(
                            color = colors.border.copy(alpha = 0.25f),
                            start = Offset(0f, gy),
                            end = Offset(size.width, gy),
                            strokeWidth = 1f
                        )
                        gy += gridStep
                    }

                    // Liberia Road (top horizontal corridor toward CIBT)
                    val liberiaStart = transformPoint(0.02f, 0.09f)
                    val liberiaEnd = transformPoint(0.98f, 0.09f)
                    drawLine(
                        color = roadColor,
                        start = liberiaStart,
                        end = liberiaEnd,
                        strokeWidth = 18.dp.toPx() * zoomScale
                    )

                    // Barnes Road (bottom horizontal main frontage road)
                    val barnesStart = transformPoint(0.02f, 0.93f)
                    val barnesEnd = transformPoint(0.98f, 0.93f)
                    drawLine(
                        color = roadColor,
                        start = barnesStart,
                        end = barnesEnd,
                        strokeWidth = 22.dp.toPx() * zoomScale
                    )

                    // Central Campus Avenue (vertical spine from Tudu Gate)
                    val spineStart = transformPoint(0.48f, 0.91f)
                    val spineEnd = transformPoint(0.48f, 0.11f)
                    drawLine(
                        color = roadColor.copy(alpha = 0.85f),
                        start = spineStart,
                        end = spineEnd,
                        strokeWidth = 12.dp.toPx() * zoomScale,
                        cap = StrokeCap.Round
                    )

                    // Central green quad lawn
                    val quadTopLeft = transformPoint(0.32f, 0.56f)
                    val quadBottomRight = transformPoint(0.56f, 0.78f)
                    drawRoundRect(
                        color = quadColor,
                        topLeft = quadTopLeft,
                        size = Size(
                            width = (quadBottomRight.x - quadTopLeft.x).coerceAtLeast(10f),
                            height = (quadBottomRight.y - quadTopLeft.y).coerceAtLeast(10f)
                        ),
                        cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                    )

                    // Building footprints
                    allLocations.filter { it.id != "loc_main_gate" }.forEach { loc ->
                        val p = transformPoint(loc.mapX, loc.mapY)
                        val bw = 54.dp.toPx() * zoomScale
                        val bh = 32.dp.toPx() * zoomScale
                        drawRoundRect(
                            color = if (loc.id == selectedLocation.id) {
                                colors.blue.copy(alpha = 0.35f)
                            } else {
                                buildingFootprint
                            },
                            topLeft = Offset(p.x - bw / 2f, p.y - bh / 2f),
                            size = Size(bw, bh),
                            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                        )
                    }

                    // Dashed walking route from Tudu Main Gate to selected location
                    if (selectedLocation.id != mainGate.id && !selectedLocation.isCibt) {
                        val startPt = transformPoint(mainGate.mapX, mainGate.mapY)
                        val midPt = transformPoint(mainGate.mapX, selectedLocation.mapY)
                        val endPt = transformPoint(selectedLocation.mapX, selectedLocation.mapY)
                        val dash = PathEffect.dashPathEffect(floatArrayOf(16f, 10f), 0f)
                        drawLine(
                            color = AtuGold,
                            start = startPt,
                            end = midPt,
                            strokeWidth = 3.5.dp.toPx(),
                            pathEffect = dash,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = AtuGold,
                            start = midPt,
                            end = endPt,
                            strokeWidth = 3.5.dp.toPx(),
                            pathEffect = dash,
                            cap = StrokeCap.Round
                        )
                    }

                    // Animated pulse ring behind selected building pin
                    if (!selectedLocation.isCibt) {
                        val selPos = transformPoint(selectedLocation.mapX, selectedLocation.mapY)
                        drawCircle(
                            color = AtuGold.copy(alpha = 0.28f),
                            radius = pulseRadius * zoomScale,
                            center = selPos
                        )
                        drawCircle(
                            color = AtuGold,
                            radius = (pulseRadius * 0.72f) * zoomScale,
                            center = selPos,
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }

                // Road & Wayfinding Labels
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.surface.copy(alpha = 0.88f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = "↑ Liberia Rd (Way to CIBT)",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.blue,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colors.surface.copy(alpha = 0.88f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = "Barnes Road • Tudu Campus Frontage",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.goldAccent,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                // Clickable Building Pins
                locations.forEach { loc ->
                    val pos = transformPoint(loc.mapX, loc.mapY)
                    if (pos.x in -30f..(widthPx + 30f) && pos.y in -20f..(heightPx + 20f)) {
                        val isSelected = loc.id == selectedLocation.id
                        val pinColor = colorForLocationCategory(loc.category, colors)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        x = (pos.x - with(density) { 42.dp.toPx() }).roundToInt(),
                                        y = (pos.y - with(density) { 24.dp.toPx() }).roundToInt()
                                    )
                                }
                                .width(84.dp)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectLocation(loc) }
                                .testTag("map_pin_${loc.id}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (isSelected) 34.dp else 28.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) AtuGold else pinColor)
                                    .border(2.dp, Color.White, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = iconForLocationCategory(loc.category),
                                    contentDescription = loc.name,
                                    tint = if (isSelected) AtuNavyDeep else Color.White,
                                    modifier = Modifier.size(if (isSelected) 18.dp else 15.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (isSelected) AtuGold else colors.card.copy(alpha = 0.94f),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isSelected) AtuNavyDeep else colors.border
                                )
                            ) {
                                Text(
                                    text = loc.shortLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) AtuNavyDeep else colors.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }

                // Zoom Controls
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.card.copy(alpha = 0.95f),
                        border = BorderStroke(1.dp, colors.border)
                    ) {
                        Column {
                            IconButton(
                                onClick = onZoomIn,
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("map_zoom_in")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "Zoom in", tint = colors.textPrimary)
                            }
                            IconButton(
                                onClick = onZoomOut,
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("map_zoom_out")
                            ) {
                                Icon(Icons.Filled.Remove, contentDescription = "Zoom out", tint = colors.textPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CibtCorridorMapCard(
    selectedTransitMode: com.example.data.CibtTransitOption
) {
    val colors = AtuTheme.colors
    val infinite = rememberInfiniteTransition(label = "cibt_route_flow")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 40f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cibt_dash"
    )

    val mapBg = if (colors.isDark) Color(0xFF0E2346) else Color(0xFFE9F2FD)

    Surface(
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.5.dp, colors.gold.copy(alpha = 0.65f)),
        color = mapBg,
        modifier = Modifier
            .fillMaxWidth()
            .height(270.dp)
            .testTag("cibt_corridor_map")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val start = Offset(size.width * 0.16f, size.height * 0.78f)
                val liberia = Offset(size.width * 0.36f, size.height * 0.54f)
                val cathedral = Offset(size.width * 0.62f, size.height * 0.36f)
                val cibtEnd = Offset(size.width * 0.84f, size.height * 0.22f)

                val dash = PathEffect.dashPathEffect(floatArrayOf(18f, 12f), -phase)
                val pts = listOf(start, liberia, cathedral, cibtEnd)
                for (i in 0 until pts.lastIndex) {
                    drawLine(
                        color = colors.blue.copy(alpha = 0.35f),
                        start = pts[i],
                        end = pts[i + 1],
                        strokeWidth = 8.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = AtuGold,
                        start = pts[i],
                        end = pts[i + 1],
                        strokeWidth = 3.5.dp.toPx(),
                        pathEffect = dash,
                        cap = StrokeCap.Round
                    )
                }

                // Waypoint circles
                pts.forEachIndexed { idx, pt ->
                    drawCircle(
                        color = if (idx == 0 || idx == pts.lastIndex) AtuGold else colors.blue,
                        radius = if (idx == 0 || idx == pts.lastIndex) 10.dp.toPx() else 7.dp.toPx(),
                        center = pt
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 4.dp.toPx(),
                        center = pt
                    )
                }
            }

            // Header badge
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = colors.card.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.Directions, contentDescription = null, tint = colors.gold, modifier = Modifier.size(16.dp))
                    Text(
                        text = "ATU Tudu → CIBT Adabraka • ${selectedTransitMode.durationLabel}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Waypoint Labels
            RouteLabelChip(
                label = "CIBT Campus (Adabraka)",
                highlight = true,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 48.dp, end = 12.dp)
            )
            RouteLabelChip(
                label = "Holy Spirit Cathedral / Castle Rd",
                highlight = false,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 18.dp, start = 36.dp)
            )
            RouteLabelChip(
                label = "Liberia Rd Junction",
                highlight = false,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(top = 44.dp, start = 16.dp)
            )
            RouteLabelChip(
                label = "ATU Tudu Gate (Barnes Rd)",
                highlight = true,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(bottom = 12.dp, start = 12.dp)
            )
        }
    }
}

@Composable
private fun RouteLabelChip(
    label: String,
    highlight: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = AtuTheme.colors
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (highlight) AtuGold else colors.card.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, if (highlight) AtuNavyDeep else colors.border),
        modifier = modifier
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (highlight) AtuNavyDeep else colors.textPrimary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun SelectedLocationDetailCard(
    location: CampusLocation,
    isCibtMode: Boolean,
    selectedTransitId: String,
    onSelectTransitId: (String) -> Unit,
    onOpenDirections: () -> Unit,
    onSwitchToCibt: () -> Unit
) {
    val colors = AtuTheme.colors
    val accent = colorForLocationCategory(location.category, colors)

    AtuSurfaceCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("map_selected_detail_card"),
        borderColor = accent.copy(alpha = 0.65f)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AtuIconCircle(
                    icon = iconForLocationCategory(location.category),
                    tint = accent,
                    backgroundColor = accent.copy(alpha = 0.16f),
                    sizeDp = 46
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = location.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary
                    )
                    Text(
                        text = "${location.distanceLabel} • ${if (location.walkMinutesFromGate == 0) "Campus Start" else "${location.walkMinutesFromGate} min walk"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.goldAccent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                AtuBadge(
                    text = location.category,
                    backgroundColor = accent.copy(alpha = 0.16f),
                    contentColor = accent
                )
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
                        text = "Key Rooms & Services",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.goldAccent
                    )
                    Text(
                        text = location.roomsAndServices,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textPrimary
                    )
                }
            }

            if (isCibtMode) {
                Text(
                    text = "How to Get to CIBT Campus",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary
                )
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
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = activeTransit.routeSummary,
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            AtuBadge(
                                text = activeTransit.costLabel,
                                backgroundColor = colors.goldContainer,
                                contentColor = colors.goldAccent
                            )
                        }
                        activeTransit.steps.forEachIndexed { idx, step ->
                            Text(
                                text = "${idx + 1}. $step",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            } else {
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
                    onClick = onOpenDirections,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("map_open_gps_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.blue,
                        contentColor = Color.White
                    )
                ) {
                    Icon(Icons.Filled.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Open in Maps", fontWeight = FontWeight.Bold)
                }
                if (!isCibtMode) {
                    OutlinedButton(
                        onClick = onSwitchToCibt,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("map_quick_cibt_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.gold)
                    ) {
                        Icon(
                            Icons.Filled.DirectionsWalk,
                            contentDescription = null,
                            tint = colors.goldAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Way to CIBT", color = colors.goldAccent, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private fun iconForLocationCategory(category: String): ImageVector = when (category) {
    "Library" -> Icons.Filled.LocalLibrary
    "Admin" -> Icons.Filled.AccountBalance
    "Lecture Halls" -> Icons.Filled.School
    "CIBT" -> Icons.Filled.DirectionsBus
    else -> Icons.Filled.LocationOn
}

private fun colorForLocationCategory(category: String, colors: com.example.ui.theme.AtuExtendedColors): Color = when (category) {
    "Library" -> colors.goldAccent
    "Admin" -> colors.success
    "Lecture Halls" -> colors.blue
    "CIBT" -> colors.gold
    else -> colors.blue
}
