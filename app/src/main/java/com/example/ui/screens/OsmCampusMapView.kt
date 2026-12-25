package com.example.ui.screens

import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.drawable.GradientDrawable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.CampusLocation
import com.example.ui.theme.AtuGold
import com.example.ui.theme.AtuNavyDeep
import com.example.ui.theme.AtuTheme
import com.google.android.gms.maps.model.LatLng
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import java.io.File

@Composable
fun LiveOsmCampusMapCard(
    locations: List<CampusLocation>,
    selectedLocation: CampusLocation,
    userLatLng: LatLng?,
    hasLocationPermission: Boolean,
    isCibtMode: Boolean,
    focusUserTick: Int,
    isAdminManageMode: Boolean,
    draftPinLatLng: LatLng?,
    routePoints: List<LatLng>,
    hasArrived: Boolean,
    onMapTapForPin: (LatLng) -> Unit,
    onPinDragged: (CampusLocation, LatLng) -> Unit,
    onSelectLocation: (CampusLocation) -> Unit,
    onRequestUserLocation: () -> Unit
) {
    val colors = AtuTheme.colors
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val currentOnMapTap by rememberUpdatedState(onMapTapForPin)
    val currentOnPinDragged by rememberUpdatedState(onPinDragged)
    val currentOnSelect by rememberUpdatedState(onSelectLocation)
    val currentAdminMode by rememberUpdatedState(isAdminManageMode)

    remember(context) {
        val osmBase = File(context.cacheDir, "osmdroid").apply { mkdirs() }
        val osmTiles = File(osmBase, "tiles").apply { mkdirs() }
        Configuration.getInstance().apply {
            userAgentValue = "${context.packageName}/1.0"
            osmdroidBasePath = osmBase
            osmdroidTileCache = osmTiles
        }
        true
    }

    var mapViewRef by remember { mutableStateOf<MapView?>(null) }

    DisposableEffect(lifecycleOwner, mapViewRef) {
        val mapView = mapViewRef ?: return@DisposableEffect onDispose {}
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching {
                mapView.onPause()
                mapView.onDetach()
            }
        }
    }

    LaunchedEffect(selectedLocation.id, selectedLocation.latitude, selectedLocation.longitude, isCibtMode, isAdminManageMode) {
        if (isAdminManageMode) return@LaunchedEffect
        val mv = mapViewRef ?: return@LaunchedEffect
        val target = GeoPoint(selectedLocation.latitude, selectedLocation.longitude)
        val zoom = when {
            isCibtMode -> 15.2
            selectedLocation.hardToFind -> 18.6
            else -> 17.6
        }
        mv.controller.animateTo(target, zoom, 600L)
    }

    LaunchedEffect(focusUserTick, userLatLng) {
        if (focusUserTick > 0 && userLatLng != null) {
            val mv = mapViewRef ?: return@LaunchedEffect
            mv.controller.animateTo(GeoPoint(userLatLng.latitude, userLatLng.longitude), 18.3, 550L)
        }
    }

    LaunchedEffect(draftPinLatLng, isAdminManageMode) {
        if (isAdminManageMode && draftPinLatLng != null) {
            val mv = mapViewRef ?: return@LaunchedEffect
            mv.controller.animateTo(GeoPoint(draftPinLatLng.latitude, draftPinLatLng.longitude), 18.5, 450L)
        }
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
            .testTag("osm_live_campus_map")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    MapView(ctx).apply {
                        setTileSource(TileSourceFactory.MAPNIK)
                        setMultiTouchControls(true)
                        zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
                        minZoomLevel = 12.0
                        maxZoomLevel = 20.0
                        controller.setZoom(if (isCibtMode) 15.2 else 17.6)
                        controller.setCenter(GeoPoint(selectedLocation.latitude, selectedLocation.longitude))
                        mapViewRef = this
                    }
                },
                update = { mv ->
                    mv.overlays.clear()

                    val eventsOverlay = MapEventsOverlay(object : MapEventsReceiver {
                        override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                            if (currentAdminMode && p != null) {
                                currentOnMapTap(LatLng(p.latitude, p.longitude))
                                return true
                            }
                            return false
                        }

                        override fun longPressHelper(p: GeoPoint?): Boolean {
                            if (currentAdminMode && p != null) {
                                currentOnMapTap(LatLng(p.latitude, p.longitude))
                                return true
                            }
                            return false
                        }
                    })
                    mv.overlays.add(eventsOverlay)

                    // Blue walking route line when directions are active
                    val polylinePts = routePoints.map { GeoPoint(it.latitude, it.longitude) }
                    if (polylinePts.size >= 2) {
                        val line = Polyline().apply {
                            setPoints(polylinePts)
                            outlinePaint.apply {
                                color = AndroidColor.parseColor("#1E88E5")
                                strokeWidth = 11f
                                strokeCap = Paint.Cap.ROUND
                                strokeJoin = Paint.Join.ROUND
                            }
                        }
                        mv.overlays.add(line)
                    }

                    // Existing campus pins (draggable in Admin Manage Mode)
                    val density = mv.context.resources.displayMetrics.density
                    locations.forEach { loc ->
                        val isSelected = loc.id == selectedLocation.id
                        val pinColorInt = when {
                            isSelected -> AndroidColor.parseColor("#F5B700")
                            loc.hardToFind -> AndroidColor.parseColor("#FF7A00")
                            loc.isCibt || loc.category.equals("CIBT", true) -> AndroidColor.parseColor("#0288D1")
                            loc.category.equals("Canteen", true) -> AndroidColor.parseColor("#E65100")
                            loc.category.equals("Clinic", true) -> AndroidColor.parseColor("#D32F2F")
                            loc.category.equals("Bank", true) -> AndroidColor.parseColor("#2E7D32")
                            loc.category.equals("Auditorium", true) -> AndroidColor.parseColor("#7E57C2")
                            loc.category.equals("Library", true) -> AndroidColor.parseColor("#7E57C2")
                            loc.category.equals("Admin", true) -> AndroidColor.parseColor("#2E7D32")
                            else -> AndroidColor.parseColor("#1565C0")
                        }
                        val sizePx = ((if (isSelected) 28 else 22) * density).toInt()
                        val markerDrawable = GradientDrawable().apply {
                            shape = GradientDrawable.OVAL
                            setColor(pinColorInt)
                            setStroke((2.5f * density).toInt(), AndroidColor.WHITE)
                            setSize(sizePx, sizePx)
                        }
                        val marker = Marker(mv).apply {
                            position = GeoPoint(loc.latitude, loc.longitude)
                            title = loc.name
                            snippet = loc.roomsAndServices.ifBlank { loc.category }
                            icon = markerDrawable
                            isDraggable = isAdminManageMode
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                            setOnMarkerClickListener { _, _ ->
                                currentOnSelect(loc)
                                true
                            }
                            if (isAdminManageMode) {
                                setOnMarkerDragListener(object : Marker.OnMarkerDragListener {
                                    override fun onMarkerDrag(m: Marker?) = Unit
                                    override fun onMarkerDragStart(m: Marker?) = Unit
                                    override fun onMarkerDragEnd(m: Marker?) {
                                        val p = m?.position ?: return
                                        currentOnPinDragged(loc, LatLng(p.latitude, p.longitude))
                                    }
                                })
                            }
                        }
                        mv.overlays.add(marker)
                    }

                    // Live student GPS blue dot
                    if (userLatLng != null) {
                        val gpsSize = (18 * density).toInt()
                        val gpsDot = GradientDrawable().apply {
                            shape = GradientDrawable.OVAL
                            setColor(AndroidColor.parseColor("#1E88E5"))
                            setStroke((3 * density).toInt(), AndroidColor.WHITE)
                            setSize(gpsSize, gpsSize)
                        }
                        val userMarker = Marker(mv).apply {
                            position = GeoPoint(userLatLng.latitude, userLatLng.longitude)
                            title = "You are here"
                            icon = gpsDot
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        }
                        mv.overlays.add(userMarker)
                    }

                    // Owner draft pin marker while dropping/moving a new pin
                    if (isAdminManageMode && draftPinLatLng != null) {
                        val draftSize = (32 * density).toInt()
                        val draftIcon = GradientDrawable().apply {
                            shape = GradientDrawable.OVAL
                            setColor(AndroidColor.parseColor("#E53935"))
                            setStroke((3.5f * density).toInt(), AndroidColor.WHITE)
                            setSize(draftSize, draftSize)
                        }
                        val draftMarker = Marker(mv).apply {
                            position = GeoPoint(draftPinLatLng.latitude, draftPinLatLng.longitude)
                            title = "New Campus Pin"
                            snippet = "Drag or tap map to adjust"
                            icon = draftIcon
                            isDraggable = true
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                            setOnMarkerDragListener(object : Marker.OnMarkerDragListener {
                                override fun onMarkerDrag(m: Marker?) = Unit
                                override fun onMarkerDragStart(m: Marker?) = Unit
                                override fun onMarkerDragEnd(m: Marker?) {
                                    val p = m?.position ?: return
                                    currentOnMapTap(LatLng(p.latitude, p.longitude))
                                }
                            })
                        }
                        mv.overlays.add(draftMarker)
                    }

                    mv.invalidate()
                }
            )

            // Top-left live status badge / Pin-Drop banner / Arrival banner
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = when {
                    hasArrived -> colors.success
                    isAdminManageMode -> Color(0xFFFF7A00)
                    else -> AtuNavyDeep.copy(alpha = 0.88f)
                },
                border = BorderStroke(
                    1.dp,
                    when {
                        hasArrived || isAdminManageMode -> Color.White.copy(alpha = 0.7f)
                        else -> colors.success.copy(alpha = 0.65f)
                    }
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
                            Text(
                                text = "You have arrived",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        isAdminManageMode -> {
                            Icon(Icons.Filled.AddLocationAlt, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                            Text(
                                text = "Tap map to add • Drag pins to move",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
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

            Surface(
                shape = RoundedCornerShape(6.dp),
                color = AtuNavyDeep.copy(alpha = 0.72f),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
            ) {
                Text(
                    text = "© OpenStreetMap • Live Campus Map",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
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
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("osm_map_my_location_button")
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

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = AtuNavyDeep.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, colors.border.copy(alpha = 0.6f)),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
            ) {
                Column {
                    IconButton(
                        onClick = { mapViewRef?.controller?.zoomIn() },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("osm_map_zoom_in")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Zoom in", tint = Color.White)
                    }
                    IconButton(
                        onClick = { mapViewRef?.controller?.zoomOut() },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("osm_map_zoom_out")
                    ) {
                        Icon(Icons.Filled.Remove, contentDescription = "Zoom out", tint = Color.White)
                    }
                }
            }
        }
    }
}
