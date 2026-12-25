package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.data.AtuCatalog
import com.example.data.CampusLocation
import com.example.ui.AtuUiState
import com.example.ui.components.AtuFilterPill
import com.example.ui.components.AtuSectionHeader
import com.example.ui.components.AtuSurfaceCard
import com.example.ui.components.AtuTopBar
import com.example.ui.theme.AtuGold
import com.example.ui.theme.AtuNavyDeep
import com.example.ui.theme.AtuTheme
import com.example.utils.CampusLocationUtils
import com.example.utils.WalkingDirectionsResult
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.model.LatLng
import kotlinx.coroutines.launch

@Composable
fun CampusMapScreen(
    uiState: AtuUiState,
    onStatusMessage: (String) -> Unit,
    onBack: () -> Unit,
    onSaveCampusPin: (
        id: String?,
        name: String,
        shortLabel: String,
        category: String,
        isCibt: Boolean,
        latitude: Double,
        longitude: Double,
        walkMinutesFromGate: Int,
        distanceLabel: String,
        openHours: String,
        roomsAndServices: String,
        directionsText: String,
        hardToFind: Boolean,
        floorLevel: String,
        landmarkHint: String,
        photoUrl: String,
        onSaved: (String) -> Unit
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
    onMoveCampusPin: (CampusLocation, Double, Double) -> Unit = { _, _, _ -> },
    onDeleteCampusPin: (locationId: String, locationName: String) -> Unit = { _, _ -> }
) {
    val colors = AtuTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // View mode: "map" or "list" (Locations tab)
    var showLocationsList by remember { mutableStateOf(false) }
    var isCibtMode by remember { mutableStateOf(uiState.mapCibtRouteMode) }
    var selectedLocationId by remember { mutableStateOf(uiState.selectedMapLocationId) }
    var selectedCategory by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }
    var selectedTransitId by remember { mutableStateOf(AtuCatalog.cibtTransitOptions.first().id) }

    // Effective Google Maps API Key (Settings key overrides AI Studio Secrets key)
    val hasCompiledGoogleMapsKey = remember {
        CampusLocationUtils.isMapsApiKeyConfigured(BuildConfig.MAPS_API_KEY)
    }
    val effectiveDirectionsApiKey = remember(uiState.session.googleMapsApiKey) {
        CampusLocationUtils.resolveEffectiveMapsApiKey(BuildConfig.MAPS_API_KEY, uiState.session.googleMapsApiKey)
    }

    // Verified admin Manage Map mode (tap-to-add + drag pins to move)
    var isAdminManageMode by remember { mutableStateOf(false) }
    var activePinDraft by remember { mutableStateOf<CampusPinDraft?>(null) }

    // Live GPS & walking directions state
    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }
    var userLatLng by remember { mutableStateOf<LatLng?>(null) }
    var focusUserTick by remember { mutableIntStateOf(0) }
    var isDirectionsActive by remember { mutableStateOf(false) }
    var isLoadingDirections by remember { mutableStateOf(false) }
    var activeRoute by remember { mutableStateOf<WalkingDirectionsResult?>(null) }
    var lastRouteOrigin by remember { mutableStateOf<LatLng?>(null) }
    var lastRouteDestId by remember { mutableStateOf<String?>(null) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPermission = granted
        if (granted) {
            focusUserTick++
            onStatusMessage("Live GPS enabled — tracking your walking distance in real time")
        } else {
            onStatusMessage("Location permission denied — showing campus walking directions from Tudu Gate")
        }
    }

    val requestOrFocusLiveGps: () -> Unit = {
        if (hasLocationPermission) {
            focusUserTick++
            if (userLatLng == null) {
                onStatusMessage("Finding your live GPS position…")
            }
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    DisposableEffect(hasLocationPermission) {
        if (!hasLocationPermission) {
            onDispose { }
        } else {
            val fusedClient = LocationServices.getFusedLocationProviderClient(context)
            val callback = object : LocationCallback() {
                override fun onLocationResult(result: LocationResult) {
                    val loc = result.lastLocation ?: return
                    userLatLng = LatLng(loc.latitude, loc.longitude)
                }
            }
            @SuppressLint("MissingPermission")
            fun startUpdates() {
                runCatching {
                    fusedClient.lastLocation.addOnSuccessListener { last ->
                        if (last != null) {
                            userLatLng = LatLng(last.latitude, last.longitude)
                        }
                    }
                    val req = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 4_000L)
                        .setMinUpdateIntervalMillis(2_000L)
                        .build()
                    fusedClient.requestLocationUpdates(req, callback, Looper.getMainLooper())
                }
            }
            startUpdates()
            onDispose {
                runCatching { fusedClient.removeLocationUpdates(callback) }
            }
        }
    }

    LaunchedEffect(uiState.selectedMapLocationId, uiState.mapCibtRouteMode) {
        selectedLocationId = uiState.selectedMapLocationId
        isCibtMode = uiState.mapCibtRouteMode
    }

    val allLocations = remember(uiState.campusLocations) {
        uiState.campusLocations.ifEmpty { AtuCatalog.campusLocations }
    }
    val hardToFindCount = remember(allLocations) { allLocations.count { it.hardToFind } }
    val selectedLocation = remember(selectedLocationId, isCibtMode, allLocations) {
        if (isCibtMode) {
            allLocations.firstOrNull { it.isCibt || it.category.equals("CIBT", true) } ?: allLocations.first()
        } else {
            allLocations.find { it.id == selectedLocationId } ?: allLocations.first()
        }
    }

    val filteredLocations = remember(selectedCategory, searchQuery, allLocations) {
        allLocations.filter { loc ->
            val matchesCat = when (selectedCategory) {
                "All" -> true
                "Hard to Find" -> loc.hardToFind
                else -> loc.category.equals(selectedCategory, ignoreCase = true)
            }
            val matchesQuery = searchQuery.isBlank() ||
                loc.name.contains(searchQuery, ignoreCase = true) ||
                loc.category.contains(searchQuery, ignoreCase = true) ||
                loc.shortLabel.contains(searchQuery, ignoreCase = true) ||
                loc.roomsAndServices.contains(searchQuery, ignoreCase = true) ||
                loc.floorLevel.contains(searchQuery, ignoreCase = true) ||
                loc.landmarkHint.contains(searchQuery, ignoreCase = true)
            matchesCat && matchesQuery
        }
    }

    val liveDistanceMeters = remember(userLatLng, selectedLocation.latitude, selectedLocation.longitude) {
        userLatLng?.let {
            CampusLocationUtils.distanceMeters(it.latitude, it.longitude, selectedLocation.latitude, selectedLocation.longitude)
        }
    }
    val hasArrived = isDirectionsActive && liveDistanceMeters != null && CampusLocationUtils.hasArrived(liveDistanceMeters)

    // Live walking route refresh (re-fetches Google Directions API if student moves > 15m or changes destination)
    LaunchedEffect(isDirectionsActive, selectedLocation.id, userLatLng, effectiveDirectionsApiKey) {
        if (!isDirectionsActive) {
            activeRoute = null
            lastRouteOrigin = null
            lastRouteDestId = null
            return@LaunchedEffect
        }
        val origin = userLatLng ?: LatLng(5.5526, -0.2063)
        val movedMeters = lastRouteOrigin?.let {
            CampusLocationUtils.distanceMeters(it.latitude, it.longitude, origin.latitude, origin.longitude)
        } ?: Double.MAX_VALUE
        if (lastRouteDestId == selectedLocation.id && movedMeters < 15.0 && activeRoute != null) {
            return@LaunchedEffect
        }
        lastRouteOrigin = origin
        lastRouteDestId = selectedLocation.id

        val directMeters = CampusLocationUtils.distanceMeters(
            origin.latitude, origin.longitude,
            selectedLocation.latitude, selectedLocation.longitude
        )
        val directFallback = WalkingDirectionsResult(
            points = listOf(
                origin.latitude to origin.longitude,
                selectedLocation.latitude to selectedLocation.longitude
            ),
            distanceMeters = directMeters,
            distanceText = CampusLocationUtils.formatDistance(directMeters),
            durationMinutes = CampusLocationUtils.estimateWalkMinutes(directMeters),
            durationText = "${CampusLocationUtils.estimateWalkMinutes(directMeters)} min",
            sourceLabel = if (userLatLng != null) "Live GPS" else "From Tudu Gate"
        )

        if (effectiveDirectionsApiKey.isNotBlank()) {
            isLoadingDirections = true
            val apiResult = CampusLocationUtils.fetchGoogleWalkingDirections(
                originLat = origin.latitude,
                originLng = origin.longitude,
                destLat = selectedLocation.latitude,
                destLng = selectedLocation.longitude,
                apiKey = effectiveDirectionsApiKey
            )
            isLoadingDirections = false
            activeRoute = apiResult ?: directFallback
        } else {
            activeRoute = directFallback
        }
    }

    val routeLatLngPoints = remember(isDirectionsActive, activeRoute, userLatLng, selectedLocation.latitude, selectedLocation.longitude) {
        if (!isDirectionsActive) {
            emptyList()
        } else if (activeRoute != null && activeRoute!!.points.size >= 2) {
            activeRoute!!.points.map { LatLng(it.first, it.second) }
        } else {
            val origin = userLatLng ?: LatLng(5.5526, -0.2063)
            listOf(origin, LatLng(selectedLocation.latitude, selectedLocation.longitude))
        }
    }

    val effectiveWalkingSteps = remember(isDirectionsActive, activeRoute, selectedLocation, liveDistanceMeters) {
        if (!isDirectionsActive) {
            emptyList()
        } else {
            val apiSteps = activeRoute?.steps.orEmpty()
            if (apiSteps.isNotEmpty()) {
                apiSteps
            } else {
                val dist = liveDistanceMeters ?: activeRoute?.distanceMeters ?: 100.0
                val mins = activeRoute?.durationMinutes ?: CampusLocationUtils.estimateWalkMinutes(dist)
                CampusLocationUtils.buildFallbackWalkingSteps(selectedLocation, dist, mins)
            }
        }
    }

    val activeStepIndex = remember(effectiveWalkingSteps, userLatLng) {
        CampusLocationUtils.findActiveStepIndex(
            steps = effectiveWalkingSteps,
            userLat = userLatLng?.latitude,
            userLng = userLatLng?.longitude
        )
    }

    val openExternalGoogleMaps: (CampusLocation, String) -> Unit = { dest, travelMode ->
        val originLat = userLatLng?.latitude ?: 5.5526
        val originLng = userLatLng?.longitude ?: -0.2063
        val uri = Uri.parse(
            "https://www.google.com/maps/dir/?api=1&origin=$originLat,$originLng" +
                "&destination=${dest.latitude},${dest.longitude}&travelmode=$travelMode"
        )
        val launched = runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }.isSuccess
        if (!launched) {
            onStatusMessage("GPS Coordinates: ${dest.latitude}, ${dest.longitude} (${dest.name})")
        }
    }

    val categories = remember {
        listOf("All", "Hard to Find") + AtuCatalog.campusMapCategories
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
                title = if (showLocationsList) "Campus Locations" else "ATU Campus Map",
                onBack = onBack,
                trailingAction = {
                    IconButton(
                        onClick = requestOrFocusLiveGps,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("map_reset_view")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MyLocation,
                            contentDescription = "Use my live GPS location",
                            tint = if (hasLocationPermission && userLatLng != null) colors.success else colors.goldAccent
                        )
                    }
                }
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Top View Switcher: Live Map | Locations List | (Owner Only) Manage Map
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AtuFilterPill(
                            label = "Live Map",
                            selected = !showLocationsList,
                            onClick = { showLocationsList = false },
                            modifier = Modifier.testTag("map_tab_live")
                        )
                        AtuFilterPill(
                            label = "Locations (${allLocations.size})",
                            selected = showLocationsList,
                            onClick = { showLocationsList = true },
                            modifier = Modifier.testTag("map_tab_locations")
                        )
                    }
                }

                // Search bar + Category chips
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = {
                                Text(
                                    "Search K-Block, N-Block, B-Tech, Canteen, Clinic, CIBT…",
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
                            items(categories) { cat ->
                                AtuFilterPill(
                                    label = cat,
                                    selected = selectedCategory == cat,
                                    onClick = {
                                        selectedCategory = cat
                                        if (cat == "CIBT") {
                                            isCibtMode = true
                                            allLocations.firstOrNull { it.isCibt || it.category.equals("CIBT", true) }
                                                ?.let { selectedLocationId = it.id }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                if (!showLocationsList) {
                    // Newbie guide banner (only outside admin manage mode)
                    if (hardToFindCount > 0 && !isAdminManageMode) {
                        item {
                            AtuSurfaceCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("map_newbie_guide_banner"),
                                borderColor = Color(0xFFFF9800).copy(alpha = 0.5f),
                                onClick = {
                                    selectedCategory = if (selectedCategory == "Hard to Find") "All" else "Hard to Find"
                                }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = Color(0xFFFF9800), modifier = Modifier.size(20.dp))
                                    Text(
                                        text = if (selectedCategory == "Hard to Find") {
                                            "Showing $hardToFindCount Hard-to-Find spots for freshers • Tap to show all"
                                        } else {
                                            "New to ATU? Tap to highlight $hardToFindCount Hard-to-Find spots with landmark hints"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    // Live Turn-by-Turn Banner (visible above map while walking directions are active)
                    if (isDirectionsActive) {
                        item {
                            val remainingDistText = liveDistanceMeters?.let { CampusLocationUtils.formatDistance(it) }
                                ?: activeRoute?.distanceText.orEmpty()
                            val remainingDurText = liveDistanceMeters?.let { "${CampusLocationUtils.estimateWalkMinutes(it)} min" }
                                ?: activeRoute?.durationText.orEmpty()
                            LiveNextTurnBanner(
                                destinationName = selectedLocation.name,
                                steps = effectiveWalkingSteps,
                                activeStepIndex = activeStepIndex,
                                distanceText = remainingDistText,
                                durationText = remainingDurText,
                                hasArrived = hasArrived,
                                isLoading = isLoadingDirections
                            )
                        }
                    }

                    // Live Map Surface (Google Maps if compiled with key, otherwise free OpenStreetMap)
                    item {
                        val mapPins = filteredLocations.ifEmpty { allLocations }
                        val handleMapTap: (LatLng) -> Unit = { }
                        if (hasCompiledGoogleMapsKey) {
                            LiveGoogleCampusMapCard(
                                locations = mapPins,
                                selectedLocation = selectedLocation,
                                userLatLng = userLatLng,
                                hasLocationPermission = hasLocationPermission,
                                isCibtMode = isCibtMode,
                                focusUserTick = focusUserTick,
                                isAdminManageMode = false,
                                draftPinLatLng = null,
                                routePoints = routeLatLngPoints,
                                hasArrived = hasArrived,
                                onMapTapForPin = handleMapTap,
                                onPinDragged = { _, _ -> },
                                onSelectLocation = { loc ->
                                    isCibtMode = loc.isCibt || loc.category.equals("CIBT", true)
                                    selectedLocationId = loc.id
                                },
                                onRequestUserLocation = requestOrFocusLiveGps
                            )
                        } else {
                            LiveOsmCampusMapCard(
                                locations = mapPins,
                                selectedLocation = selectedLocation,
                                userLatLng = userLatLng,
                                hasLocationPermission = hasLocationPermission,
                                isCibtMode = isCibtMode,
                                focusUserTick = focusUserTick,
                                isAdminManageMode = false,
                                draftPinLatLng = null,
                                routePoints = routeLatLngPoints,
                                hasArrived = hasArrived,
                                onMapTapForPin = handleMapTap,
                                onPinDragged = { _, _ -> },
                                onSelectLocation = { loc ->
                                    isCibtMode = loc.isCibt || loc.category.equals("CIBT", true)
                                    selectedLocationId = loc.id
                                },
                                onRequestUserLocation = requestOrFocusLiveGps
                            )
                        }
                    }

                    // Student campus map is strictly read-only; editing lives in the separate staff portal.

                    // Selected Location Detail Card with Get Directions
                    item {
                        CampusLocationDetailCard(
                            location = selectedLocation,
                            userLatLng = userLatLng,
                            isCibtMode = isCibtMode,
                            selectedTransitId = selectedTransitId,
                            isDirectionsActive = isDirectionsActive,
                            activeRoute = activeRoute,
                            walkingSteps = effectiveWalkingSteps,
                            activeStepIndex = activeStepIndex,
                            isLoadingDirections = isLoadingDirections,
                            hasArrived = hasArrived,
                            isAdminUser = false,
                            onSelectTransitId = { selectedTransitId = it },
                            onToggleDirections = {
                                if (!isDirectionsActive) {
                                    if (!hasLocationPermission) {
                                        requestOrFocusLiveGps()
                                    }
                                    isDirectionsActive = true
                                    focusUserTick++
                                } else {
                                    isDirectionsActive = false
                                }
                            },
                            onOpenExternalMaps = {
                                val mode = if (isCibtMode && selectedTransitId != "cibt_walk") "driving" else "walking"
                                openExternalGoogleMaps(selectedLocation, mode)
                            },
                            onShareLocation = {
                                val text = com.example.utils.ShareTextUtils.buildCampusPinShareText(selectedLocation)
                                com.example.utils.ShareTextUtils.sharePlainText(
                                    context = context,
                                    text = text,
                                    chooserTitle = "Share ${selectedLocation.name}",
                                    onFallback = { onStatusMessage("Unable to open share sheet right now") }
                                )
                            },
                            onEditLocation = {
                                isAdminManageMode = true
                                activePinDraft = CampusPinDraft(
                                    editingId = selectedLocation.id,
                                    name = selectedLocation.name,
                                    shortLabel = selectedLocation.shortLabel,
                                    category = selectedLocation.category,
                                    isCibt = selectedLocation.isCibt || selectedLocation.category.equals("CIBT", true),
                                    latitude = selectedLocation.latitude,
                                    longitude = selectedLocation.longitude,
                                    openHours = selectedLocation.openHours,
                                    roomsAndServices = selectedLocation.roomsAndServices,
                                    directionsText = selectedLocation.stepsFromGate.joinToString("\n"),
                                    hardToFind = selectedLocation.hardToFind,
                                    floorLevel = selectedLocation.floorLevel,
                                    landmarkHint = selectedLocation.landmarkHint,
                                    photoUrl = selectedLocation.photoUrl
                                )
                            },
                            onDeleteLocation = {
                                onDeleteCampusPin(selectedLocation.id, selectedLocation.name)
                                val fallback = allLocations.firstOrNull { it.id != selectedLocation.id }
                                if (fallback != null) {
                                    selectedLocationId = fallback.id
                                    isCibtMode = fallback.isCibt || fallback.category.equals("CIBT", true)
                                }
                            }
                        )
                    }
                }

                // Directory Header & Cards (shown fully in Locations tab, and below details in Map tab)
                item {
                    AtuSectionHeader(
                        title = "All Campus Locations (${filteredLocations.size})",
                        subtitle = if (showLocationsList) "Tap any place to open it on the live map" else "Tap any place to pin & get walking directions"
                    )
                }

                items(filteredLocations, key = { it.id }) { loc ->
                    CampusDirectoryItemCard(
                        loc = loc,
                        isSelected = loc.id == selectedLocation.id,
                        userLatLng = userLatLng,
                        onClick = {
                            selectedLocationId = loc.id
                            isCibtMode = loc.isCibt || loc.category.equals("CIBT", true)
                            showLocationsList = false
                        }
                    )
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}
