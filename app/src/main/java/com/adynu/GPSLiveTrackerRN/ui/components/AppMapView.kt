package com.adynu.GPSLiveTrackerRN.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.adynu.GPSLiveTrackerRN.core.constants.AppConstants
import com.adynu.GPSLiveTrackerRN.core.math.LatLngPoint
import com.adynu.GPSLiveTrackerRN.domain.model.MapCameraCommand
import com.adynu.GPSLiveTrackerRN.domain.model.MemberData
import com.adynu.GPSLiveTrackerRN.domain.model.RouteDest
import com.adynu.GPSLiveTrackerRN.domain.model.RouteMode
import kotlinx.coroutines.flow.SharedFlow
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory.lineCap
import org.maplibre.android.style.layers.PropertyFactory.lineColor
import org.maplibre.android.style.layers.PropertyFactory.lineJoin
import org.maplibre.android.style.layers.PropertyFactory.lineOpacity
import org.maplibre.android.style.layers.PropertyFactory.lineWidth
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point

private const val ROUTE_SOURCE_ID = "route-src"
private const val ROUTE_LAYER_ID = "route-lyr"

@Composable
fun AppMapView(
    styleUrl: String,
    cameraCommands: SharedFlow<MapCameraCommand>,
    members: Map<String, MemberData>,
    memberNumbers: Map<String, Int>,
    myId: String?,
    myHeading: Float?,
    navMode: Boolean,
    showLabels: Boolean,
    routeMode: RouteMode,
    routeDest: RouteDest?,
    routeCoordinates: List<LatLngPoint>,
    onMapTap: (Double, Double) -> Unit,
    onUserDragMap: () -> Unit,
    onMarkerClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current

    val mapView = remember {
        MapView(context).apply {
            onCreate(null)
        }
    }

    var mapInstance by remember { mutableStateOf<MapLibreMap?>(null) }
    var currentLoadedStyleUrl by remember { mutableStateOf<String?>(null) }
    var cameraTick by remember { mutableIntStateOf(0) }

    // Keep latest callbacks without re-binding listeners
    val latestOnMapTap = remember { mutableStateOf(onMapTap) }.apply { value = onMapTap }
    val latestOnDrag = remember { mutableStateOf(onUserDragMap) }.apply { value = onUserDragMap }
    val latestRouteCoords = remember { mutableStateOf(routeCoordinates) }.apply { value = routeCoordinates }

    fun attachOrUpdateRouteLayer(style: Style, coords: List<LatLngPoint>) {
        val existingSource = style.getSourceAs<GeoJsonSource>(ROUTE_SOURCE_ID)
        if (coords.size < 2) {
            existingSource?.setGeoJson(LineString.fromLngLats(emptyList()))
            return
        }
        val points = coords.map { Point.fromLngLat(it.lng, it.lat) }
        val lineString = LineString.fromLngLats(points)
        if (existingSource != null) {
            existingSource.setGeoJson(lineString)
        } else {
            style.addSource(GeoJsonSource(ROUTE_SOURCE_ID, lineString))
            style.addLayer(
                LineLayer(ROUTE_LAYER_ID, ROUTE_SOURCE_ID).withProperties(
                    lineColor("#4a90d9"),
                    lineWidth(6f),
                    lineOpacity(0.85f),
                    lineCap(Property.LINE_CAP_ROUND),
                    lineJoin(Property.LINE_JOIN_ROUND),
                ),
            )
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Load or switch map style when theme changes
    LaunchedEffect(mapInstance, styleUrl) {
        val map = mapInstance ?: return@LaunchedEffect
        if (currentLoadedStyleUrl == styleUrl) return@LaunchedEffect
        currentLoadedStyleUrl = styleUrl
        map.setStyle(Style.Builder().fromUri(styleUrl)) { loadedStyle ->
            attachOrUpdateRouteLayer(loadedStyle, latestRouteCoords.value)
        }
    }

    // Update route polyline when coordinates change
    LaunchedEffect(mapInstance, routeCoordinates) {
        val style = mapInstance?.style ?: return@LaunchedEffect
        attachOrUpdateRouteLayer(style, routeCoordinates)
    }

    // Execute one-shot camera commands
    LaunchedEffect(mapInstance, cameraCommands) {
        val map = mapInstance ?: return@LaunchedEffect
        val padLeft = with(density) { 50.dp.roundToPx() }
        val padTop = with(density) { 80.dp.roundToPx() }
        val padRight = with(density) { 50.dp.roundToPx() }
        val padBottom = with(density) { 160.dp.roundToPx() }

        cameraCommands.collect { cmd ->
            when (cmd) {
                is MapCameraCommand.FlyTo -> {
                    val builder = CameraPosition.Builder()
                        .target(LatLng(cmd.target.lat, cmd.target.lng))
                    if (cmd.zoom != null) builder.zoom(cmd.zoom)
                    map.animateCamera(
                        CameraUpdateFactory.newCameraPosition(builder.build()),
                        cmd.durationMs,
                    )
                }

                is MapCameraCommand.EaseTo -> {
                    val position = CameraPosition.Builder()
                        .target(LatLng(cmd.target.lat, cmd.target.lng))
                        .bearing(cmd.bearing.toDouble())
                        .tilt(cmd.pitch)
                        .build()
                    map.easeCamera(
                        CameraUpdateFactory.newCameraPosition(position),
                        cmd.durationMs,
                    )
                }

                MapCameraCommand.ZoomIn -> {
                    val nextZoom = (map.cameraPosition.zoom + AppConstants.ZOOM_STEP)
                        .coerceAtMost(AppConstants.MAX_ZOOM)
                    map.animateCamera(CameraUpdateFactory.zoomTo(nextZoom), AppConstants.ZOOM_DURATION_MS)
                }

                MapCameraCommand.ZoomOut -> {
                    val nextZoom = (map.cameraPosition.zoom - AppConstants.ZOOM_STEP)
                        .coerceAtLeast(AppConstants.MIN_ZOOM)
                    map.animateCamera(CameraUpdateFactory.zoomTo(nextZoom), AppConstants.ZOOM_DURATION_MS)
                }

                MapCameraCommand.ResetCompass -> {
                    val pos = CameraPosition.Builder()
                        .target(map.cameraPosition.target)
                        .zoom(AppConstants.RESET_COMPASS_ZOOM)
                        .bearing(0.0)
                        .tilt(0.0)
                        .build()
                    map.animateCamera(
                        CameraUpdateFactory.newCameraPosition(pos),
                        AppConstants.RESET_COMPASS_DURATION_MS,
                    )
                }

                MapCameraCommand.NavZoom -> {
                    val pos = CameraPosition.Builder()
                        .target(map.cameraPosition.target)
                        .zoom(AppConstants.NAV_MODE_ZOOM)
                        .tilt(AppConstants.NAV_MODE_PITCH)
                        .build()
                    map.animateCamera(
                        CameraUpdateFactory.newCameraPosition(pos),
                        AppConstants.NAV_ZOOM_DURATION_MS,
                    )
                }

                is MapCameraCommand.FitAll -> {
                    if (cmd.points.isEmpty()) return@collect
                    var minLat = cmd.points.minOf { it.lat }
                    var maxLat = cmd.points.maxOf { it.lat }
                    var minLng = cmd.points.minOf { it.lng }
                    var maxLng = cmd.points.maxOf { it.lng }

                    val minDelta = AppConstants.FIT_ALL_MIN_DELTA_DEG
                    if (maxLat - minLat < minDelta) {
                        val mid = (minLat + maxLat) / 2.0
                        minLat = mid - minDelta / 2.0
                        maxLat = mid + minDelta / 2.0
                    }
                    if (maxLng - minLng < minDelta) {
                        val mid = (minLng + maxLng) / 2.0
                        minLng = mid - minDelta / 2.0
                        maxLng = mid + minDelta / 2.0
                    }

                    val bounds = LatLngBounds.Builder()
                        .include(LatLng(minLat, minLng))
                        .include(LatLng(maxLat, maxLng))
                        .build()
                    map.animateCamera(
                        CameraUpdateFactory.newLatLngBounds(bounds, padLeft, padTop, padRight, padBottom),
                        AppConstants.FIT_ALL_DURATION_MS,
                    )
                }
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            factory = {
                mapView.apply {
                    getMapAsync { map ->
                        map.uiSettings.isCompassEnabled = false
                        map.uiSettings.isAttributionEnabled = false
                        map.uiSettings.isLogoEnabled = false
                        map.setMinZoomPreference(AppConstants.MIN_ZOOM)
                        map.setMaxZoomPreference(AppConstants.MAX_ZOOM)
                        map.cameraPosition = CameraPosition.Builder()
                            .target(LatLng(AppConstants.INITIAL_LAT, AppConstants.INITIAL_LNG))
                            .zoom(AppConstants.INITIAL_ZOOM)
                            .build()

                        map.addOnCameraMoveListener {
                            cameraTick++
                        }
                        map.addOnCameraIdleListener {
                            cameraTick++
                        }
                        map.addOnCameraMoveStartedListener { reason ->
                            if (reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE) {
                                latestOnDrag.value()
                            }
                        }
                        map.addOnMapClickListener { latLng ->
                            latestOnMapTap.value(latLng.latitude, latLng.longitude)
                            true
                        }

                        mapInstance = map
                    }
                }
            },
            modifier = Modifier.fillMaxSize(),
        )

        mapInstance?.let { map ->
            MemberMarkerOverlay(
                map = map,
                cameraTick = cameraTick,
                members = members,
                memberNumbers = memberNumbers,
                myId = myId,
                myHeading = myHeading,
                navMode = navMode,
                showLabels = showLabels,
                routeMode = routeMode,
                routeDest = routeDest,
                onMarkerClick = onMarkerClick,
            )
        }
    }
}
