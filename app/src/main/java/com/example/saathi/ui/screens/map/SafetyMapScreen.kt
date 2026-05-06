package com.example.saathi.ui.screens.map

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.saathi.ui.viewmodel.SafetyViewModel
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*

fun getMapStyle(): com.google.android.gms.maps.model.MapStyleOptions {
    return com.google.android.gms.maps.model.MapStyleOptions(
        "[\n" +
                "  {\n" +
                "    \"elementType\": \"geometry\",\n" +
                "    \"stylers\": [\n" +
                "      {\n" +
                "        \"color\": \"#212121\"\n" +
                "      }\n" +
                "    ]\n" +
                "  },\n" +
                "  {\n" +
                "    \"elementType\": \"labels.icon\",\n" +
                "    \"stylers\": [\n" +
                "      {\n" +
                "        \"visibility\": \"off\"\n" +
                "      }\n" +
                "    ]\n" +
                "  },\n" +
                "  {\n" +
                "    \"elementType\": \"labels.text.fill\",\n" +
                "    \"stylers\": [\n" +
                "      {\n" +
                "        \"color\": \"#757575\"\n" +
                "      }\n" +
                "    ]\n" +
                "  },\n" +
                "  {\n" +
                "    \"elementType\": \"labels.text.stroke\",\n" +
                "    \"stylers\": [\n" +
                "      {\n" +
                "        \"color\": \"#212121\"\n" +
                "      }\n" +
                "    ]\n" +
                "  },\n" +
                "  {\n" +
                "    \"featureType\": \"administrative\",\n" +
                "    \"elementType\": \"geometry\",\n" +
                "    \"stylers\": [\n" +
                "      {\n" +
                "        \"color\": \"#757575\"\n" +
                "      }\n" +
                "    ]\n" +
                "  },\n" +
                "  {\n" +
                "    \"featureType\": \"poi\",\n" +
                "    \"elementType\": \"geometry\",\n" +
                "    \"stylers\": [\n" +
                "      {\n" +
                "        \"color\": \"#181818\"\n" +
                "      }\n" +
                "    ]\n" +
                "  },\n" +
                "  {\n" +
                "    \"featureType\": \"road\",\n" +
                "    \"elementType\": \"geometry.fill\",\n" +
                "    \"stylers\": [\n" +
                "      {\n" +
                "        \"color\": \"#2c2c2c\"\n" +
                "      }\n" +
                "    ]\n" +
                "  },\n" +
                "  {\n" +
                "    \"featureType\": \"water\",\n" +
                "    \"elementType\": \"geometry\",\n" +
                "    \"stylers\": [\n" +
                "      {\n" +
                "        \"color\": \"#000000\"\n" +
                "      }\n" +
                "    ]\n" +
                "  }\n" +
                "]"
    )
}

@SuppressLint("MissingPermission")
@Composable
fun SafetyMapScreen(viewModel: SafetyViewModel = viewModel()) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    
    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(20.5937, 78.9629), 4f)
    }

    LaunchedEffect(hasLocationPermission) {
        if (hasLocationPermission) {
            viewModel.updateLocation(context)
        }
    }

    // Centering the map based on ViewModel state (whether from GPS or Search)
    // We'll simulate getting coordinates from the ViewModel's nearby zones or add a direct lat/lng to state
    // For now, let's just use the first nearby zone or a default if available.
    LaunchedEffect(uiState.locationName) {
        if (uiState.nearbyZones.isNotEmpty()) {
            val center = LatLng(uiState.nearbyZones[0].lat - 0.005, uiState.nearbyZones[0].lng - 0.005)
            cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(center, 14f))
        }
    }

    var showHeatmap by remember { mutableStateOf(true) }
    var showSafeZones by remember { mutableStateOf(true) }

    Box(modifier = Modifier.fillMaxSize()) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            properties = MapProperties(
                isMyLocationEnabled = hasLocationPermission,
                mapStyleOptions = if (uiState.isDarkMode) getMapStyle() else null
            ),
            uiSettings = MapUiSettings(
                zoomControlsEnabled = false,
                myLocationButtonEnabled = true
            ),
            onMapLoaded = {
                if (uiState.nearbyZones.isNotEmpty()) {
                    val center = LatLng(uiState.nearbyZones[0].lat - 0.005, uiState.nearbyZones[0].lng - 0.005)
                    cameraPositionState.move(CameraUpdateFactory.newLatLngZoom(center, 14f))
                }
            }
        ) {
            // Main user/selected location marker
            if (uiState.nearbyZones.isNotEmpty()) {
                val center = LatLng(uiState.nearbyZones[0].lat - 0.005, uiState.nearbyZones[0].lng - 0.005)
                Marker(
                    state = rememberMarkerState(position = center),
                    title = uiState.locationName,
                    icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED)
                )
            }

            if (showSafeZones) {
                uiState.nearbyZones.forEach { zone ->
                    Marker(
                        state = rememberMarkerState(position = LatLng(zone.lat, zone.lng)),
                        title = zone.name,
                        snippet = zone.type,
                        icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)
                    )
                }
            }

            if (showHeatmap) {
                uiState.nearbyZones.forEachIndexed { index, zone ->
                    Circle(
                        center = LatLng(zone.lat, zone.lng),
                        radius = 180.0 + (index * 60.0),
                        fillColor = if (uiState.isDarkMode) Color(0x3342A5F5) else Color(0x332196F3),
                        strokeColor = Color.Transparent,
                        strokeWidth = 0f
                    )
                }
            }
        }

        if (!hasLocationPermission) {
            Card(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f))
            ) {
                Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Location permission needed", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Allow location to center the map on your current area and show nearby safe zones.",
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
                    )
                }
            }
        }

        // Overlay UI
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .align(Alignment.TopCenter)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1A1A1A).copy(alpha = 0.9f), RoundedCornerShape(12.dp)),
                placeholder = { Text("Search location...", color = Color.Gray) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color.Gray) },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { 
                            viewModel.updateLocationFromName(context, searchQuery)
                            searchQuery = ""
                        }) {
                            Icon(Icons.Default.ArrowForward, contentDescription = "Search", tint = Color(0xFFFF5252))
                        }
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = Color(0xFFFF5252),
                    unfocusedBorderColor = Color.Transparent
                )
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = showHeatmap,
                    onClick = { showHeatmap = !showHeatmap },
                    label = { Text("Heatmap") },
                    leadingIcon = if (showHeatmap) {
                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    } else null
                )
                FilterChip(
                    selected = showSafeZones,
                    onClick = { showSafeZones = !showSafeZones },
                    label = { Text("Safe Zones") },
                    leadingIcon = if (showSafeZones) {
                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    } else null
                )
            }
        }

        // Legend
        Card(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp)
                .padding(bottom = 80.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
        ) {
            Column(modifier = Modifier.padding(8.dp)) {
                Text("Risk Level", style = MaterialTheme.typography.labelSmall)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(12.dp).background(Color.Red))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("High", style = MaterialTheme.typography.bodySmall)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(12.dp).background(Color.Yellow))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Medium", style = MaterialTheme.typography.bodySmall)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(12.dp).background(Color.Green))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Low", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
