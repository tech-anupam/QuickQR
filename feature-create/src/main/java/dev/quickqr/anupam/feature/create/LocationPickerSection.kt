package dev.quickqr.anupam.feature.create

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.location.Geocoder
import android.location.LocationManager
import android.net.Uri
import android.view.MotionEvent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.quickqr.anupam.core.permissions.PermissionHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

private data class QuickCity(val name: String, val lat: Double, val lng: Double)

private val presetCities = listOf(
    QuickCity("New Delhi", 28.6139, 77.2090),
    QuickCity("Mumbai", 19.0760, 72.8777),
    QuickCity("Bengaluru", 12.9716, 77.5946),
    QuickCity("London", 51.5072, -0.1276),
    QuickCity("New York", 40.7128, -74.0060),
    QuickCity("Tokyo", 35.6762, 139.6503),
    QuickCity("Dubai", 25.2048, 55.2708),
    QuickCity("Singapore", 1.3521, 103.8198)
)

@SuppressLint("ClickableViewAccessibility")
@Composable
internal fun LocationPickerSection(
    latText: String,
    lngText: String,
    onCoordinatesChanged: (String, String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    var searchQuery by remember { mutableStateOf("") }
    var statusText by remember { mutableStateOf("Tap anywhere or drag pin on OpenStreetMap") }

    LaunchedEffect(Unit) {
        Configuration.getInstance().load(
            context.applicationContext,
            context.getSharedPreferences("osmdroid_prefs", Context.MODE_PRIVATE)
        )
        Configuration.getInstance().userAgentValue = "${context.packageName}/1.0"
        if (latText.isBlank() && lngText.isBlank()) {
            onCoordinatesChanged("28.6139", "77.2090")
        }
    }

    val lat = latText.toDoubleOrNull()?.coerceIn(-85.0, 85.0) ?: 28.6139
    val lng = lngText.toDoubleOrNull()?.coerceIn(-180.0, 180.0) ?: 77.2090

    val pinMarkerRef = remember { arrayOfNulls<Marker>(1) }
    val mapViewRef = remember { arrayOfNulls<MapView>(1) }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[PermissionHelper.FINE_LOCATION_PERMISSION] == true ||
            result[PermissionHelper.COARSE_LOCATION_PERMISSION] == true
        if (granted) {
            val coords = readLastKnownLocation(context)
            if (coords != null) {
                onCoordinatesChanged(formatCoord(coords.first), formatCoord(coords.second))
                statusText = "Pinned to your current GPS location"
            } else {
                statusText = "GPS signal unavailable; tap map to place pin"
            }
        } else {
            statusText = "Location permission denied; tap map to pick spot"
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapViewRef[0]?.onResume()
                Lifecycle.Event.ON_PAUSE -> mapViewRef[0]?.onPause()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapViewRef[0]?.onDetach()
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search address, landmark, or city...") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            trailingIcon = {
                IconButton(
                    onClick = {
                        val q = searchQuery.trim()
                        if (q.isNotEmpty()) {
                            statusText = "Searching \"$q\"..."
                            scope.launch {
                                val found = resolvePlace(context, q)
                                if (found != null) {
                                    onCoordinatesChanged(formatCoord(found.first), formatCoord(found.second))
                                    mapViewRef[0]?.controller?.setZoom(14.5)
                                    statusText = "Pinned: $q"
                                } else {
                                    statusText = "Place not found; pan or tap map directly"
                                }
                            }
                        }
                    }
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = "Search place")
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(presetCities) { city ->
                FilterChip(
                    selected = kotlin.math.abs(lat - city.lat) < 0.05 && kotlin.math.abs(lng - city.lng) < 0.05,
                    onClick = {
                        onCoordinatesChanged(formatCoord(city.lat), formatCoord(city.lng))
                        mapViewRef[0]?.controller?.setZoom(12.5)
                        statusText = "Pinned: ${city.name}"
                    },
                    label = { Text(city.name, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(276.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFFE5EDF5))
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
        ) {
            AndroidView(
                factory = { ctx ->
                    Configuration.getInstance().load(
                        ctx.applicationContext,
                        ctx.getSharedPreferences("osmdroid_prefs", Context.MODE_PRIVATE)
                    )
                    Configuration.getInstance().userAgentValue = "${ctx.packageName}/1.0"

                    MapView(ctx).apply {
                        setTileSource(TileSourceFactory.MAPNIK)
                        setMultiTouchControls(true)
                        zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
                        isTilesScaledToDpi = true
                        minZoomLevel = 3.0
                        maxZoomLevel = 19.0
                        controller.setZoom(13.0)
                        val startPoint = GeoPoint(lat, lng)
                        controller.setCenter(startPoint)

                        overlays.removeAll { it is CopyrightOverlay }

                        setOnTouchListener { v, ev ->
                            if (ev.action == MotionEvent.ACTION_DOWN || ev.action == MotionEvent.ACTION_MOVE) {
                                v.parent?.requestDisallowInterceptTouchEvent(true)
                            }
                            false
                        }

                        val marker = Marker(this).apply {
                            position = startPoint
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                            icon = createPinDrawable(ctx)
                            isDraggable = true
                            setOnMarkerDragListener(object : Marker.OnMarkerDragListener {
                                override fun onMarkerDrag(m: Marker) {}
                                override fun onMarkerDragEnd(m: Marker) {
                                    onCoordinatesChanged(
                                        formatCoord(m.position.latitude),
                                        formatCoord(m.position.longitude)
                                    )
                                    statusText = "Pin moved to ${formatCoord(m.position.latitude)}, ${formatCoord(m.position.longitude)}"
                                }
                                override fun onMarkerDragStart(m: Marker) {}
                            })
                        }
                        pinMarkerRef[0] = marker

                        val eventsOverlay = MapEventsOverlay(object : MapEventsReceiver {
                            override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
                                marker.position = p
                                onCoordinatesChanged(formatCoord(p.latitude), formatCoord(p.longitude))
                                statusText = "Pinned: ${formatCoord(p.latitude)}, ${formatCoord(p.longitude)}"
                                invalidate()
                                return true
                            }
                            override fun longPressHelper(p: GeoPoint): Boolean = false
                        })

                        overlays.add(eventsOverlay)
                        overlays.add(marker)
                        overlays.removeAll { it is CopyrightOverlay }
                        mapViewRef[0] = this
                    }
                },
                update = { mapView ->
                    mapView.overlays.removeAll { it is CopyrightOverlay }
                    val target = GeoPoint(lat, lng)
                    val marker = pinMarkerRef[0]
                    if (marker != null &&
                        (kotlin.math.abs(marker.position.latitude - lat) > 0.0001 ||
                            kotlin.math.abs(marker.position.longitude - lng) > 0.0001)
                    ) {
                        marker.position = target
                        mapView.controller.animateTo(target)
                        mapView.invalidate()
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            Surface(
                onClick = {
                    if (PermissionHelper.hasLocationPermission(context)) {
                        val coords = readLastKnownLocation(context)
                        if (coords != null) {
                            onCoordinatesChanged(formatCoord(coords.first), formatCoord(coords.second))
                            mapViewRef[0]?.controller?.setZoom(15.5)
                            statusText = "Pinned to your current GPS location"
                        } else {
                            statusText = "GPS signal unavailable; tap map to place pin"
                        }
                    } else {
                        locationLauncher.launch(
                            arrayOf(
                                PermissionHelper.FINE_LOCATION_PERMISSION,
                                PermissionHelper.COARSE_LOCATION_PERMISSION
                            )
                        )
                    }
                },
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.94f),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MyLocation,
                        contentDescription = "Current Location",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "My Location",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
            ) {
                Surface(
                    onClick = { mapViewRef[0]?.controller?.zoomIn() },
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.94f),
                    shadowElevation = 4.dp,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Zoom in",
                            tint = Color(0xFF1E293B),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Surface(
                    onClick = { mapViewRef[0]?.controller?.zoomOut() },
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.94f),
                    shadowElevation = 4.dp,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "Zoom out",
                            tint = Color(0xFF1E293B),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            )
            OutlinedButton(
                onClick = {
                    val uri = Uri.parse("geo:${formatCoord(lat)},${formatCoord(lng)}?q=${formatCoord(lat)},${formatCoord(lng)}")
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                },
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Icon(Icons.Rounded.Map, null, Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Check on Map", style = MaterialTheme.typography.labelSmall)
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = latText,
                onValueChange = { onCoordinatesChanged(it, lngText) },
                label = { Text("Latitude") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = lngText,
                onValueChange = { onCoordinatesChanged(latText, it) },
                label = { Text("Longitude") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

private fun createPinDrawable(context: Context): BitmapDrawable {
    val density = context.resources.displayMetrics.density
    val w = (36f * density).toInt().coerceAtLeast(36)
    val h = (44f * density).toInt().coerceAtLeast(44)
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val cx = w * 0.5f
    val headY = h * 0.40f
    val r = w * 0.34f

    val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x44000000
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, h - 4f * density, 5f * density, shadowPaint)

    val pointerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        style = Paint.Style.FILL
    }
    val pointerPath = android.graphics.Path().apply {
        moveTo(cx - r * 0.62f, headY + r * 0.45f)
        lineTo(cx + r * 0.62f, headY + r * 0.45f)
        lineTo(cx, h - 4f * density)
        close()
    }
    canvas.drawPath(pointerPath, pointerPaint)
    canvas.drawCircle(cx, headY, r + 2.5f * density, pointerPaint)

    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFEA580C.toInt()
        style = Paint.Style.FILL
    }
    val innerPointer = android.graphics.Path().apply {
        moveTo(cx - r * 0.48f, headY + r * 0.4f)
        lineTo(cx + r * 0.48f, headY + r * 0.4f)
        lineTo(cx, h - 7f * density)
        close()
    }
    canvas.drawPath(innerPointer, fillPaint)
    canvas.drawCircle(cx, headY, r, fillPaint)

    val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, headY, r * 0.38f, centerPaint)

    return BitmapDrawable(context.resources, bmp)
}

@SuppressLint("MissingPermission")
private fun readLastKnownLocation(context: Context): Pair<Double, Double>? {
    if (!PermissionHelper.hasLocationPermission(context)) return null
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
    for (p in providers) {
        val loc = runCatching { lm.getLastKnownLocation(p) }.getOrNull()
        if (loc != null) return loc.latitude to loc.longitude
    }
    return null
}

@Suppress("DEPRECATION")
private suspend fun resolvePlace(context: Context, query: String): Pair<Double, Double>? {
    presetCities.firstOrNull { it.name.contains(query, ignoreCase = true) }?.let {
        return it.lat to it.lng
    }
    return withContext(Dispatchers.IO) {
        val fromNominatim = runCatching {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val url = URL("https://nominatim.openstreetmap.org/search?format=json&limit=1&q=$encoded")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 6000
                setRequestProperty("User-Agent", "${context.packageName}/1.0")
            }
            conn.inputStream.bufferedReader().use { reader ->
                val arr = JSONArray(reader.readText())
                if (arr.length() > 0) {
                    val obj = arr.getJSONObject(0)
                    obj.getString("lat").toDouble() to obj.getString("lon").toDouble()
                } else null
            }
        }.getOrNull()
        if (fromNominatim != null) return@withContext fromNominatim

        runCatching {
            val geocoder = Geocoder(context, Locale.getDefault())
            val results = geocoder.getFromLocationName(query, 1)
            val first = results?.firstOrNull()
            if (first != null) first.latitude to first.longitude else null
        }.getOrNull()
    }
}

private fun formatCoord(value: Double): String = String.format(Locale.US, "%.4f", value)
