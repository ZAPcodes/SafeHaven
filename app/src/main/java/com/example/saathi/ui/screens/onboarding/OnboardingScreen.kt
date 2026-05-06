package com.example.saathi.ui.screens.onboarding

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.content.ContextCompat
import androidx.compose.ui.platform.LocalContext
import com.example.saathi.R
import com.example.saathi.ui.theme.SafeHavenTheme

@Composable
fun OnboardingScreen(
    onComplete: () -> Unit
) {
    val context = LocalContext.current

    fun isGranted(permission: String): Boolean {
        return ContextCompat.checkSelfPermission(context, permission) == android.content.pm.PackageManager.PERMISSION_GRANTED
    }

    val requiredPermissions = remember {
        buildList {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            add(Manifest.permission.SEND_SMS)
            add(Manifest.permission.READ_CONTACTS)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
            if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2) {
                add(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
        }.distinct()
    }

    val permissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { }

    LaunchedEffect(Unit) {
        permissionsLauncher.launch(requiredPermissions.toTypedArray())
    }

    val locationGranted = isGranted(Manifest.permission.ACCESS_FINE_LOCATION) || isGranted(Manifest.permission.ACCESS_COARSE_LOCATION)
    val smsGranted = isGranted(Manifest.permission.SEND_SMS)
    val contactsGranted = isGranted(Manifest.permission.READ_CONTACTS)
    val notificationsGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || isGranted(Manifest.permission.POST_NOTIFICATIONS)
    val storageGranted = Build.VERSION.SDK_INT > Build.VERSION_CODES.S_V2 || isGranted(Manifest.permission.READ_EXTERNAL_STORAGE)
    val canContinue = locationGranted && smsGranted && contactsGranted && notificationsGranted && storageGranted

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color(0xFF0F0F0F) // Matching the dark background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(40.dp))

            // Logo
            Surface(
                modifier = Modifier.size(60.dp),
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF1A1A1A),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x33FF5252))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.safe_haven_logo),
                    contentDescription = "SafeHaven logo",
                    modifier = Modifier.padding(8.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "SafeHaven",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            Text(
                text = "Your intelligent travel safety\ncompanion",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = Color.Gray,
                lineHeight = 20.sp
            )

            Spacer(modifier = Modifier.height(40.dp))

            Text(
                text = "Required Permissions",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.align(Alignment.Start)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Permission Items
            PermissionItem(
                title = "Location",
                description = "For real-time tracking and SOS routing",
                icon = Icons.Default.LocationOn,
                iconTint = Color(0xFF4DD0E1),
                checked = locationGranted,
                onCheckedChange = {
                    permissionsLauncher.launch(requiredPermissions.toTypedArray())
                }
            )

            Spacer(modifier = Modifier.height(12.dp))

            PermissionItem(
                title = "SMS Services",
                description = "To send automated alerts without internet",
                icon = Icons.Default.ChatBubble,
                iconTint = Color.White,
                checked = smsGranted,
                onCheckedChange = {
                    permissionsLauncher.launch(requiredPermissions.toTypedArray())
                }
            )

            Spacer(modifier = Modifier.height(12.dp))

            PermissionItem(
                title = "Contacts",
                description = "To select trusted emergency contacts",
                icon = Icons.Default.ContactPage,
                iconTint = Color(0xFFFFB74D),
                checked = contactsGranted,
                onCheckedChange = {
                    permissionsLauncher.launch(requiredPermissions.toTypedArray())
                }
            )

            Spacer(modifier = Modifier.height(12.dp))

            PermissionItem(
                title = "Notifications",
                description = "Critical alerts and status updates",
                icon = Icons.Default.Notifications,
                iconTint = Color(0xFF64B5F6),
                checked = notificationsGranted,
                onCheckedChange = {
                    permissionsLauncher.launch(requiredPermissions.toTypedArray())
                }
            )

            Spacer(modifier = Modifier.weight(1f))

            Button(
                onClick = onComplete,
                enabled = canContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFF5252)
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = "Get started",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            if (!canContinue) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Grant the required permissions to continue.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFB0B0B0),
                    textAlign = TextAlign.Center
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun PermissionItem(
    title: String,
    description: String,
    icon: ImageVector,
    iconTint: Color,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF1A1A1A)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(40.dp),
                shape = CircleShape,
                color = Color(0xFF252525)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
            }

            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = Color(0xFF424242),
                    uncheckedThumbColor = Color.Gray,
                    uncheckedTrackColor = Color(0xFF333333),
                    uncheckedBorderColor = Color.Transparent
                )
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun OnboardingPreview() {
    SafeHavenTheme {
        OnboardingScreen(onComplete = {})
    }
}
