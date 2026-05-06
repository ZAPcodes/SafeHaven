package com.example.saathi.ui.screens.home

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.saathi.ui.viewmodel.SafetyViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmergencyHubScreen(
    onActivateSOS: () -> Unit,
    onNavigateToProfile: () -> Unit,
    viewModel: SafetyViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    
    val scope = rememberCoroutineScope()
    var isHolding by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollState = rememberScrollState()
    
    var showLocationSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    
    var showEmbassyPopup by remember { mutableStateOf(false) }
    var embassyInfo by remember { mutableStateOf("") }
    var isEmbassyLoading by remember { mutableStateOf(false) }

    fun getEmergencyNumber(type: String, country: String): String? {
        val c = country.lowercase().trim()
        return when {
            c.contains("india") -> when (type) {
                "Police" -> "100"
                "Ambulance" -> "102"
                "Fire" -> "101"
                else -> "112"
            }
            c.contains("united states") || c.contains("usa") -> "911"
            c.contains("united kingdom") || c.contains("uk") -> "999"
            c.contains("canada") -> "911"
            c.contains("australia") -> "000"
            c.contains("france") || c.contains("germany") || c.contains("italy") || c.contains("spain") -> "112"
            c.contains("united arab emirates") || c.contains("uae") -> when (type) {
                "Police" -> "999"
                "Ambulance" -> "998"
                "Fire" -> "997"
                else -> "999"
            }
            c.contains("japan") -> when (type) {
                "Police" -> "110"
                else -> "119"
            }
            c.contains("china") -> when (type) {
                "Police" -> "110"
                "Ambulance" -> "120"
                "Fire" -> "119"
                else -> "110"
            }
            else -> null // Signal to use AI fallback
        }
    }

    fun handleEmergencyAction(type: String) {
        scope.launch {
            if (type == "Embassy") {
                isEmbassyLoading = true
                showEmbassyPopup = true
                
                val currentUser = viewModel.getCurrentUser(context)
                val nationality = currentUser?.nationality ?: "Not Specified"
                val location = uiState.locationName
                val country = uiState.countryName
                
                val address = viewModel.getEmbassyAddressAI(nationality, location, country)
                
                if (address != null) {
                    embassyInfo = address
                } else {
                    embassyInfo = "Unable to fetch embassy details. Please check your connection."
                }
                isEmbassyLoading = false
            } else {
                val location = uiState.locationName
                val country = uiState.countryName
                
                // 1. Check Hardcoded First (Instant)
                val staticNumber = getEmergencyNumber(type, country)
                
                if (staticNumber != null) {
                    snackbarHostState.showSnackbar("$type has been informed")
                    delay(800)
                    val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$staticNumber"))
                    context.startActivity(dialIntent)
                } else {
                    // 2. Fallback to AI (Real-time)
                    snackbarHostState.showSnackbar("Finding local $type number for $location...")
                    val aiNumber = viewModel.getEmergencyNumberAI(type, location, country)
                    
                    if (aiNumber != null) {
                        snackbarHostState.showSnackbar("$type has been informed")
                        delay(800)
                        val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$aiNumber"))
                        context.startActivity(dialIntent)
                    } else {
                        snackbarHostState.showSnackbar("Could not fetch local number. Dialing 112.")
                        delay(800)
                        val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:112"))
                        context.startActivity(dialIntent)
                    }
                }
            }
        }
    }
    LaunchedEffect(Unit) {
        viewModel.updateLocation(context)
    }

    LaunchedEffect(isHolding) {
        if (isHolding) {
            val startTime = System.currentTimeMillis()
            while (isHolding && progress < 1f) {
                val elapsed = System.currentTimeMillis() - startTime
                progress = (elapsed / 3000f).coerceAtMost(1f)
                if (progress >= 1f) {
                    onActivateSOS()
                    break
                }
                delay(16)
            }
        } else {
            progress = 0f
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("SafeHaven", color = Color(0xFFFF5252), fontWeight = FontWeight.Bold) 
                    }
                },
                navigationIcon = {
                    IconButton(onClick = {}) {
                        Icon(Icons.Default.Shield, contentDescription = null, tint = Color(0xFFFF5252))
                    }
                },
                actions = {
                    IconButton(onClick = onNavigateToProfile) {
                        Icon(Icons.Default.AccountCircle, contentDescription = "Profile", tint = Color.Gray)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF0F0F0F)
                )
            )
        },
        containerColor = Color(0xFF0F0F0F),
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // Dynamic Location Card
            Surface(
                onClick = { showLocationSearch = true },
                modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp),
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF1E1C1C).copy(alpha = 0.8f),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF2D2F36))
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier.size(44.dp),
                        shape = CircleShape,
                        color = Color(0xFF252830)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = Color(0xFF42A5F5), modifier = Modifier.size(24.dp))
                        }
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(uiState.locationName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("Change Location", color = Color.Gray, fontSize = 12.sp)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("${uiState.safetyScore}", color = when {
                            uiState.safetyScore > 80 -> Color(0xFF81C784)
                            uiState.safetyScore > 60 -> Color(0xFFFFB74D)
                            else -> Color(0xFFFF5252)
                        }, fontWeight = FontWeight.Bold, fontSize = 28.sp)
                        Text("SAFETY", color = Color.Gray, fontSize = 10.sp)
                    }
                }
            }

            if (showLocationSearch) {
                AlertDialog(
                    onDismissRequest = { showLocationSearch = false },
                    title = { Text("Search Location", color = Color.White) },
                    containerColor = Color(0xFF1A1C22),
                    text = {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            label = { Text("Enter city or area") },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            if (searchQuery.isNotBlank()) {
                                viewModel.updateLocationFromName(context, searchQuery)
                                showLocationSearch = false
                                searchQuery = ""
                            }
                        }) {
                            Text("Search", color = Color(0xFFFF5252))
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = {
                            viewModel.updateLocation(context)
                            showLocationSearch = false
                        }) {
                            Text("Use My Location", color = Color.Gray)
                        }
                    }
                )
            }

            if (showEmbassyPopup) {
                AlertDialog(
                    onDismissRequest = { 
                        showEmbassyPopup = false
                        embassyInfo = ""
                    },
                    title = { Text("Embassy Details", color = Color.White, fontWeight = FontWeight.Bold) },
                    containerColor = Color(0xFF1A1C22),
                    text = {
                        if (isEmbassyLoading) {
                            Box(modifier = Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = Color(0xFFFF5252))
                            }
                        } else {
                            Text(
                                text = embassyInfo,
                                color = Color.White,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { 
                            showEmbassyPopup = false
                            embassyInfo = ""
                        }) {
                            Text("Close", color = Color(0xFFFF5252))
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(40.dp))

            // SOS Button Area with Animated Glow
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(240.dp)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                try {
                                    isHolding = true
                                    awaitRelease()
                                } finally {
                                    isHolding = false
                                }
                            }
                        )
                    }
            ) {
                // Background Glow Rings
                Canvas(modifier = Modifier.size(240.dp)) {
                    drawCircle(color = Color(0xFFFF5252).copy(alpha = 0.05f), radius = size.minDimension / 2)
                    drawCircle(color = Color(0xFFFF5252).copy(alpha = 0.1f), radius = size.minDimension / 2.6f)
                    drawCircle(color = Color(0xFFFF5252).copy(alpha = 0.15f), radius = size.minDimension / 3.4f)
                }

                // SOS Button
                Surface(
                    shape = CircleShape,
                    color = Color(0xFFFF5252),
                    modifier = Modifier.size(130.dp),
                    shadowElevation = 12.dp
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
                        Text("SOS", color = Color.White, fontWeight = FontWeight.Black, fontSize = 20.sp)
                    }
                }

                // Progress Indicator
                CircularProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.size(145.dp),
                    color = Color.White,
                    strokeWidth = 4.dp,
                    trackColor = Color.Transparent
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
            Text(
                "Hold for 3 seconds to alert\nemergency contacts.",
                color = Color.Gray,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )

            Spacer(modifier = Modifier.height(48.dp))

            // Grid Actions
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                EmergencyCard(
                    title = "Police",
                    icon = Icons.Default.Shield,
                    iconTint = Color(0xFF42A5F5),
                    modifier = Modifier.weight(1f),
                    onClick = { handleEmergencyAction("Police") }
                )
                EmergencyCard(
                    title = "Ambulance",
                    icon = Icons.Default.Emergency,
                    iconTint = Color(0xFFFF5252),
                    modifier = Modifier.weight(1f),
                    onClick = { handleEmergencyAction("Ambulance") }
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                EmergencyCard(
                    title = "Fire",
                    icon = Icons.Default.LocalFireDepartment,
                    iconTint = Color(0xFFFFB74D),
                    modifier = Modifier.weight(1f),
                    onClick = { handleEmergencyAction("Fire") }
                )
                EmergencyCard(
                    title = "Embassy",
                    icon = Icons.Default.AccountBalance,
                    iconTint = Color(0xFF81C784),
                    modifier = Modifier.weight(1f),
                    onClick = { handleEmergencyAction("Embassy") }
                )
            }

            Spacer(modifier = Modifier.height(40.dp))

            // Dynamic Area Safety Profile
            Column(modifier = Modifier.fillMaxWidth()) {
                Text("Area Safety Profile", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(modifier = Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SafetyChip("Day: ${if(uiState.safetyScore > 70) "Safe" else "Caution"}", 
                        if(uiState.safetyScore > 70) Color(0xFF2E7D32) else Color(0xFFF9A825), 
                        Icons.Default.WbSunny)
                    SafetyChip("Night: ${if(uiState.safetyScore > 85) "Safe" else "Caution"}", 
                        if(uiState.safetyScore > 85) Color(0xFF2E7D32) else Color(0xFFF9A825), 
                        Icons.Default.NightlightRound)
                }
                Spacer(modifier = Modifier.height(12.dp))
                SafetyChip("Solo: ${uiState.riskLevel}", 
                    when(uiState.riskLevel) {
                        "Safe" -> Color(0xFF2E7D32)
                        "Moderate" -> Color(0xFF1565C0)
                        else -> Color(0xFFF9A825)
                    }, 
                    Icons.Default.Person)
            }

            Spacer(modifier = Modifier.height(40.dp))

            // Dynamic City Knowledge Base
            Column(modifier = Modifier.fillMaxWidth()) {
                Text("City Knowledge Base", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(modifier = Modifier.height(16.dp))
                
                if (uiState.isKnowledgeLoading) {
                    Box(modifier = Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Color(0xFFFF5252))
                    }
                } else if (uiState.cityKnowledge != null) {
                    val info = uiState.cityKnowledge!!
                    KnowledgeCard("🌟 What's Famous", info.famous)
                    Spacer(modifier = Modifier.height(12.dp))
                    KnowledgeCard("⚖️ Local Laws to Note", info.localLaws)
                    Spacer(modifier = Modifier.height(12.dp))
                    KnowledgeCard("👔 Dress Code", info.dressCode)
                    Spacer(modifier = Modifier.height(12.dp))
                    KnowledgeCard("💵 Tipping Culture", info.tipping)
                    Spacer(modifier = Modifier.height(12.dp))
                    KnowledgeCard("⚠️ Scam Alerts", info.scams)
                    Spacer(modifier = Modifier.height(12.dp))
                    KnowledgeCard("🚇 Transport Tips", info.transport)
                } else {
                    val message = if (uiState.locationName == "Unknown Location" || uiState.locationName.isBlank()) {
                        "Select a location to see city insights."
                    } else {
                        "City insights are unavailable right now."
                    }
                    Text(message, color = Color.Gray, fontSize = 14.sp)
                    uiState.knowledgeError?.let { error ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Error: $error", color = Color(0xFFFFB74D), fontSize = 12.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(40.dp))

            // Dynamic Nearest Safe Zones
            Column(modifier = Modifier.fillMaxWidth()) {
                Text("Nearest Safe Zones", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(modifier = Modifier.height(20.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(uiState.nearbyZones) { zone ->
                        SafeZoneCard(
                            name = zone.name,
                            subtitle = zone.type,
                            distance = zone.distance,
                            icon = if(zone.iconType == "police") Icons.Default.Shield else Icons.Default.AddBox,
                            iconTint = if(zone.iconType == "police") Color(0xFF81C784) else Color(0xFF42A5F5),
                            onClick = {
                                val gmmIntentUri = Uri.parse("google.navigation:q=${zone.lat},${zone.lng}")
                                val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri)
                                mapIntent.setPackage("com.google.android.apps.maps")
                                if (mapIntent.resolveActivity(context.packageManager) != null) {
                                    context.startActivity(mapIntent)
                                } else {
                                    // Fallback to browser if Google Maps app is not installed
                                    val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/dir/?api=1&destination=${zone.lat},${zone.lng}"))
                                    context.startActivity(browserIntent)
                                }
                            }
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
fun EmergencyCard(title: String, icon: ImageVector, iconTint: Color, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(90.dp),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF1A1C22)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.Center) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.height(10.dp))
            Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }
}

@Composable
fun SafetyChip(text: String, color: Color, icon: ImageVector) {
    Surface(
        color = color.copy(alpha = 0.15f),
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(text, color = color, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun KnowledgeCard(title: String, content: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF1A1C22)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, color = Color(0xFFFF5252), fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Text(content, color = Color.White, fontSize = 13.sp, lineHeight = 18.sp)
        }
    }
}

@Composable
fun SafeZoneCard(name: String, subtitle: String, distance: String, icon: ImageVector, iconTint: Color, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.width(240.dp),
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF1A1C22)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Surface(modifier = Modifier.size(40.dp), shape = CircleShape, color = iconTint.copy(alpha = 0.1f)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
                    }
                }
                Text(distance, color = Color.Gray, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text(name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Text(subtitle, color = Color.Gray, fontSize = 13.sp)
        }
    }
}
