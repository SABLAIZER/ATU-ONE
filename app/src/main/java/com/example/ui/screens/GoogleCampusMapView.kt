package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CampusLocation
import com.example.ui.theme.AtuGold
import com.example.ui.theme.AtuNavyDeep
import com.example.ui.theme.AtuTheme
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.DragState
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapType
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState

@Composable
fun LiveGoogleCampusMapCard(
    locations: List<CampusLocation>,
    selectedLocation: CampusLocation,
    userLatLng: LatLng?,
    hasLocationPermission: Boolean,
    isCibtMode: Boolean,
    focusUserTick: Int,
    isAdminManageMode: Boolean = false,
    draftPinLatLng: LatLng? = null,
    routePoints: List<LatLng> = emptyList(),
    hasArrived: Boolean = false,
    onMapTapForPin: (LatLng) -> Unit = {},
    onPinDragged: (CampusLocation, LatLng) -> Unit = { _, _ -> },
    onSelectLocation: (CampusLocation) -> Unit,
    onRequestUserLocation: () -> Unit
) {
    val colors = AtuTheme.colors
    var mapType by remember { mutableStateOf(MapType.HYBRID) }

    val defaultTarget = remember(selectedLocation) {
        LatLng(selectedLocation.latitude, selectedLocation.longitude)
    }
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(defaultTarget, if (isCibtMode) 15.2f else 17.5f)
    }

    LaunchedEffect(selectedLocation.id, selectedLocation.latitude, selectedLocation.longitude, isCibtMode, isAdminManageMode) {
        if (isAdminManageMode) return@LaunchedEffect
        val target = LatLng(selectedLocation.latitude, selectedLocation.longitude)
        val zoom = if (isCibtMode) 15.0f else if (selectedLocation.hardToFind) 18.4f else 17.6f
        cameraPositionState.animate(
            update = CameraUpdateFactory.newLatLngZoom(target, zoom),
            durationMs = 650
        )
    }

    LaunchedEffect(focusUserTick, userLatLng) {
        if (focusUserTick > 0 && userLatLng != null) {
            cameraPositionState.animate(
                update = CameraUpdateFactory.newLatLngZoom(userLatLng, 18.0f),
                durationMs = 600
            )
        }
    }

    val mapProperties = remember(mapType, hasLocationPermission) {
        MapProperties(
            mapType = mapType,
            isMyLocationEnabled = hasLocationPermission
        )
    }
    val uiSettings = remember {
        MapUiSettings(
            zoomControlsEnabled = true,
            compassEnabled = true,
            myLocationButtonEnabled = false,
            mapToolbarEnabled = false
        )
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(
            width = if (isAdminManageMode) 2.dp else 1.5.dp,
            color = when {
                hasArrived -> colors.success
                isAdminManageMode -> Color(0xFFFF9800)
                else -> colors.gold.copy(alpha = 0.6f)
            }
        ),
        color = colors.card,
        modifier = Modifier
            .fillMaxWidth()
            .height(370.dp)
            .testTag("google_live_campus_map")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                properties = mapProperties,
                uiSettings = uiSettings,
                onMapClick = { latLng ->
                    if (isAdminManageMode) onMapTapForPin(latLng)
                }
            ) {
                locations.forEach { loc ->
                    val isSelected = loc.id == selectedLocation.id
                    val hue = when {
                        isSelected -> BitmapDescriptorFactory.HUE_YELLOW
                        loc.hardToFind -> BitmapDescriptorFactory.HUE_ORANGE
                        loc.isCibt || loc.category.equals("CIBT", true) -> BitmapDescriptorFactory.HUE_AZURE
                        loc.category.equals("Clinic", true) -> BitmapDescriptorFactory.HUE_ROSE
                        loc.category.equals("Bank", true) -> BitmapDescriptorFactory.HUE_GREEN
                        loc.category.equals("Auditorium", true) -> BitmapDescriptorFactory.HUE_VIOLET
                        loc.category.equals("Library", true) -> BitmapDescriptorFactory.HUE_VIOLET
                        loc.category.equals("Admin", true) -> BitmapDescriptorFactory.HUE_GREEN
                        else -> BitmapDescriptorFactory.HUE_BLUE
                    }
                    val markerState = remember(loc.id, loc.latitude, loc.longitude) {
                        MarkerState(position = LatLng(loc.latitude, loc.longitude))
                    }
                    LaunchedEffect(markerState.dragState) {
                        if (isAdminManageMode && markerState.dragState == DragState.END) {
                            onPinDragged(loc, markerState.position)
                        }
                    }

                    Marker(
                        state = markerState,
                        title = loc.name,
                        snippet = loc.roomsAndServices.ifBlank { loc.category },
                        draggable = isAdminManageMode,
                        icon = BitmapDescriptorFactory.defaultMarker(hue),
                        onClick = {
                            onSelectLocation(loc)
                            false
                        }
                    )
                }

                if (isAdminManageMode && draftPinLatLng != null) {
                    val draftState = remember(draftPinLatLng.latitude, draftPinLatLng.longitude) {
                        MarkerState(position = draftPinLatLng)
                    }
                    LaunchedEffect(draftState.dragState) {
                        if (draftState.dragState == DragState.END) {
                            onMapTapForPin(draftState.position)
                        }
                    }
                    Marker(
                        state = draftState,
                        title = "New Campus Pin",
                        snippet = "Drag or tap map to adjust",
                        draggable = true,
                        icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED)
                    )
                }

                if (routePoints.size >= 2) {
                    Polyline(
                        points = routePoints,
                        color = Color(0xFF1E88E5),
                        width = 12f
                    )
                }
            }

            // Top-left Live / Admin / Arrival badge
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = when {
                    hasArrived -> colors.success
                    isAdminManageMode -> Color(0xFFFF7A00)
                    else -> AtuNavyDeep.copy(alpha = 0.88f)
                },
                border = BorderStroke(
                    1.dp,
                    if (hasArrived || isAdminManageMode) Color.White.copy(alpha = 0.7f) else colors.success.copy(alpha = 0.65f)
                ),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    when {
                        hasArrived -> {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                            Text("You have arrived", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                        isAdminManageMode -> {
                            Icon(Icons.Filled.AddLocationAlt, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                            Text("Tap map to add • Drag pins to move", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                        else -> {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(colors.success)
                            )
                            Text(
                                text = "Live • ${locations.size} pins",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Top-right controls: Layer cycle + Center on my GPS
            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.End
            ) {
                Surface(
                    onClick = {
                        mapType = when (mapType) {
                            MapType.HYBRID -> MapType.NORMAL
                            MapType.NORMAL -> MapType.SATELLITE
                            else -> MapType.HYBRID
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = AtuNavyDeep.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("google_map_layer_toggle")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Layers, contentDescription = "Switch map layer", tint = AtuGold, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = when (mapType) {
                                MapType.HYBRID -> "Hybrid"
                                MapType.SATELLITE -> "Satellite"
                                else -> "Street"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Surface(
                    onClick = onRequestUserLocation,
                    shape = CircleShape,
                    color = AtuNavyDeep.copy(alpha = 0.88f),
                    border = BorderStroke(
                        1.dp,
                        if (hasLocationPermission && userLatLng != null) colors.success else AtuGold
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("google_map_my_location_button")
                ) {
                    Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.MyLocation,
                            contentDescription = "Center on my live GPS location",
                            tint = if (hasLocationPermission && userLatLng != null) colors.success else AtuGold,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
