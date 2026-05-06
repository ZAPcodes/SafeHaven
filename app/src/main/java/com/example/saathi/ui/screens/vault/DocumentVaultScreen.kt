package com.example.saathi.ui.screens.vault

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.saathi.data.ProfileRepository
import kotlinx.coroutines.launch

@Composable
fun DocumentVaultScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val profileRepo = remember { ProfileRepository(context) }
    var isAuthenticated by remember { mutableStateOf(false) }
    var documents by remember { mutableStateOf<List<com.example.saathi.data.DocumentEntity>>(emptyList()) }
    var showAddDialog by remember { mutableStateOf(false) }
    var docName by remember { mutableStateOf("") }
    var selectedUri by remember { mutableStateOf<String?>(null) }

    fun openDocument(uriString: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(Uri.parse(uriString), context.contentResolver.getType(Uri.parse(uriString)) ?: "*/*")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            // Toast or error message if no app can handle the file
        }
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            selectedUri = it.toString()
        }
    }

    LaunchedEffect(isAuthenticated) {
        if (isAuthenticated) {
            documents = profileRepo.getDocuments()
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add Document", color = Color.White) },
            containerColor = Color(0xFF1A1C22),
            text = {
                Column {
                    OutlinedTextField(
                        value = docName,
                        onValueChange = { docName = it },
                        label = { Text("Document Name") },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { 
                            launcher.launch("*/*")
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2D2F36))
                    ) {
                        Text(if (selectedUri == null) "Select File" else "File Selected")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (docName.isNotBlank() && selectedUri != null) {
                        scope.launch {
                            profileRepo.addDocument(docName, selectedUri!!)
                            documents = profileRepo.getDocuments()
                            showAddDialog = false
                            docName = ""
                            selectedUri = null
                        }
                    }
                }) {
                    Text("Save", color = Color(0xFFFF5252))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Cancel", color = Color.Gray)
                }
            }
        )
    }

    if (!isAuthenticated) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(80.dp), tint = Color(0xFFFF5252))
            Spacer(modifier = Modifier.height(24.dp))
            Text("Biometric Authentication Required", fontWeight = FontWeight.Bold, color = Color.White)
            Spacer(modifier = Modifier.height(32.dp))
            Button(
                onClick = { isAuthenticated = true },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF5252))
            ) {
                Text("Unlock Vault")
            }
        }
    } else {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Document Vault",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { showAddDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Add", tint = Color.White)
                }
            }
            Text(
                text = "AES-256 Encrypted Storage",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFFF5252)
            )

            Spacer(modifier = Modifier.height(24.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(documents) { doc ->
                    var showMenu by remember { mutableStateOf(false) }
                    Box {
                        Card(
                            modifier = Modifier.fillMaxWidth().height(120.dp),
                            onClick = { showMenu = true },
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1C22))
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Default.Description, contentDescription = null, tint = Color.White)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(doc.name, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                            }
                        }
                        IconButton(
                            onClick = { showMenu = true },
                            modifier = Modifier.align(Alignment.TopEnd)
                        ) {
                            Icon(Icons.Default.MoreVert, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.Gray)
                        }
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            modifier = Modifier.background(Color(0xFF2D2F36))
                        ) {
                            DropdownMenuItem(
                                text = { Text("Open", color = Color.White) },
                                onClick = {
                                    openDocument(doc.uri)
                                    showMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Delete", color = Color(0xFFFF5252)) },
                                onClick = {
                                    scope.launch {
                                        profileRepo.deleteDocument(doc)
                                        documents = profileRepo.getDocuments()
                                    }
                                    showMenu = false
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}
