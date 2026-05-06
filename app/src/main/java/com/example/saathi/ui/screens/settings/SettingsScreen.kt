package com.example.saathi.ui.screens.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.saathi.data.ProfileRepository
import com.example.saathi.ui.viewmodel.SafetyViewModel
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(onSignOut: () -> Unit, viewModel: SafetyViewModel = viewModel()) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val profileRepo = remember { ProfileRepository(context) }
    var user by remember { mutableStateOf<com.example.saathi.data.UserEntity?>(null) }
    var contacts by remember { mutableStateOf<List<com.example.saathi.data.ContactEntity>>(emptyList()) }
    var showAddContactDialog by remember { mutableStateOf(false) }
    var newContactName by remember { mutableStateOf("") }
    var newContactPhone by remember { mutableStateOf("") }
    
    val scrollState = rememberScrollState()

    val photoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            user?.let { currentUIUser ->
                val newUser = currentUIUser.copy(profilePictureUri = it.toString())
                scope.launch {
                    profileRepo.updateCurrentUser(newUser)
                    user = newUser
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        user = profileRepo.getCurrentUser()
        contacts = profileRepo.getContacts()
    }

    if (showAddContactDialog) {
        AlertDialog(
            onDismissRequest = { showAddContactDialog = false },
            title = { Text("Add Trusted Contact", color = Color.White) },
            containerColor = Color(0xFF1A1C22),
            text = {
                Column {
                    OutlinedTextField(
                        value = newContactName,
                        onValueChange = { newContactName = it },
                        label = { Text("Name") },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newContactPhone,
                        onValueChange = { newContactPhone = it },
                        label = { Text("Phone Number") },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newContactName.isNotBlank() && newContactPhone.isNotBlank()) {
                        scope.launch {
                            profileRepo.addContact(newContactName, newContactPhone)
                            contacts = profileRepo.getContacts()
                            showAddContactDialog = false
                            newContactName = ""
                            newContactPhone = ""
                        }
                    }
                }) {
                    Text("Add", color = Color(0xFFFF5252))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddContactDialog = false }) {
                    Text("Cancel", color = Color.Gray)
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0F0F0F))
            .verticalScroll(scrollState)
            .padding(16.dp)
    ) {
        Text(
            text = "Settings",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(vertical = 16.dp)
        )

        // Profile Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF1A1C22)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    Surface(
                        modifier = Modifier
                            .size(80.dp)
                            .clickable { photoLauncher.launch("image/*") },
                        shape = CircleShape,
                        color = Color.Gray,
                        border = androidx.compose.foundation.BorderStroke(2.dp, Color(0xFFFF5252))
                    ) {
                        if (user?.profilePictureUri != null) {
                            AsyncImage(
                                model = user?.profilePictureUri,
                                contentDescription = "Profile Picture",
                                modifier = Modifier.fillMaxSize().clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Icon(
                                Icons.Default.Person,
                                contentDescription = null,
                                modifier = Modifier.padding(16.dp),
                                tint = Color.White
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .size(24.dp)
                            .clickable { photoLauncher.launch("image/*") },
                        shape = CircleShape,
                        color = Color(0xFF2D2F36)
                    ) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Edit Profile Picture",
                            modifier = Modifier.padding(4.dp),
                            tint = Color.White
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = user?.name ?: "Loading...",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = user?.email ?: "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.Gray
                )

                Spacer(modifier = Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Badge(text = user?.travelMode ?: "Solo", icon = Icons.Default.Person)
                    Badge(text = user?.nationality ?: "Not Specified", icon = Icons.Default.AccountCircle)
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Trusted Contacts Section
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Trusted Contacts",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            TextButton(onClick = { showAddContactDialog = true }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color(0xFFFF5252))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add", color = Color(0xFFFF5252))
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF1A1C22)
        ) {
            Column {
                if (contacts.isEmpty()) {
                    Text(
                        "No trusted contacts added yet.",
                        modifier = Modifier.padding(16.dp),
                        color = Color.Gray,
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    contacts.forEachIndexed { index, contact ->
                        ContactItem(
                            name = contact.name,
                            phone = contact.phone,
                            isPrimary = contact.isPrimary,
                            onDelete = {
                                scope.launch {
                                    profileRepo.deleteContact(contact)
                                    contacts = profileRepo.getContacts()
                                }
                            }
                        )
                        if (index < contacts.size - 1) {
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = Color.DarkGray)
                        }
                    }
                }
                
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFF252830)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = Color(0xFF64B5F6), modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Add at least 3 contacts for optimal SOS coverage.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.LightGray
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Safety Preferences
        Text(
            text = "Safety Preferences",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF1A1C22)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                PreferenceItem(
                    icon = Icons.Default.Explore,
                    title = "Travel Mode",
                    subtitle = "Adjusts AI context and alerts",
                    trailingContent = {
                        Row(
                            modifier = Modifier
                                .background(Color(0xFF252830), RoundedCornerShape(8.dp))
                                .padding(2.dp)
                        ) {
                            val isSolo = user?.travelMode == "Solo"
                            Text(
                                "Solo",
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if(isSolo) Color(0xFF2D2F36) else Color.Transparent)
                                    .clickable { 
                                        user?.let {
                                            val newUser = it.copy(travelMode = "Solo")
                                            scope.launch {
                                                profileRepo.updateCurrentUser(newUser)
                                                user = newUser
                                            }
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                color = if(isSolo) Color.White else Color.Gray,
                                fontSize = 12.sp
                            )
                            Text(
                                "Group",
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if(user?.travelMode == "Group") Color(0xFF2D2F36) else Color.Transparent)
                                    .clickable { 
                                        user?.let {
                                            val newUser = it.copy(travelMode = "Group")
                                            scope.launch {
                                                profileRepo.updateCurrentUser(newUser)
                                                user = newUser
                                            }
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                color = if(user?.travelMode == "Group") Color.White else Color.Gray,
                                fontSize = 12.sp
                            )
                        }
                    }
                )
                Spacer(modifier = Modifier.height(16.dp))
                PreferenceItem(
                    icon = Icons.Default.VerifiedUser,
                    title = "Gender-Specific Routing",
                    subtitle = "Prioritize well-lit, populated paths",
                    trailingContent = { 
                        Switch(
                            checked = user?.isGenderSpecificRoutingEnabled ?: true, 
                            onCheckedChange = { checked ->
                                user?.let {
                                    val newUser = it.copy(isGenderSpecificRoutingEnabled = checked)
                                    scope.launch {
                                        profileRepo.updateCurrentUser(newUser)
                                        user = newUser
                                    }
                                }
                            }
                        ) 
                    }
                )
                Spacer(modifier = Modifier.height(16.dp))
                PreferenceItem(
                    icon = if (user?.isDarkModeEnabled == true) Icons.Default.NightlightRound else Icons.Default.WbSunny,
                    title = "Eco Mode",
                    subtitle = if (user?.isDarkModeEnabled == true) "Dark theme on" else "Light theme on",
                    trailingContent = { 
                        Switch(
                            checked = user?.isDarkModeEnabled ?: true, 
                            onCheckedChange = { checked ->
                                user?.let {
                                    val newUser = it.copy(isDarkModeEnabled = checked)
                                    scope.launch {
                                        profileRepo.updateCurrentUser(newUser)
                                        user = newUser
                                        viewModel.syncTheme(context)
                                    }
                                }
                            }
                        ) 
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = { onSignOut() },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2D2F36)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.ExitToApp, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Sign Out")
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
fun Badge(text: String, icon: ImageVector) {
    Surface(
        color = Color(0xFF2D2F36),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp), tint = Color(0xFFFF5252))
            Spacer(modifier = Modifier.width(4.dp))
            Text(text, style = MaterialTheme.typography.labelSmall, color = Color.White)
        }
    }
}

@Composable
fun ContactItem(name: String, phone: String, isPrimary: Boolean, onDelete: () -> Unit) {
    var showMenu by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(40.dp),
            shape = CircleShape,
            color = Color(0xFF252830)
        ) {
            Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.padding(8.dp), tint = Color.Gray)
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(name, fontWeight = FontWeight.Bold, color = Color.White)
            Text(phone, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
        }
        if (isPrimary) {
            Surface(
                color = Color(0xFF1B2E2E),
                shape = RoundedCornerShape(4.dp)
            ) {
                Text(
                    "PRIMARY",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    color = Color(0xFF80CBC4),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Box {
            IconButton(onClick = { showMenu = true }) {
                Icon(Icons.Default.MoreVert, contentDescription = null, tint = Color.Gray)
            }
            DropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false },
                modifier = Modifier.background(Color(0xFF2D2F36))
            ) {
                DropdownMenuItem(
                    text = { Text("Delete", color = Color(0xFFFF5252)) },
                    onClick = {
                        onDelete()
                        showMenu = false
                    }
                )
            }
        }
    }
}

@Composable
fun PreferenceItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailingContent: @Composable () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(40.dp),
            shape = CircleShape,
            color = Color(0xFF2D2F36)
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.padding(8.dp), tint = Color.White)
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold, color = Color.White)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
        }
        trailingContent()
    }
}
