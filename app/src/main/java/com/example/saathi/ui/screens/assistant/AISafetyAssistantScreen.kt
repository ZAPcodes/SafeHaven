package com.example.saathi.ui.screens.assistant

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.saathi.ai.GeminiConfig
import com.example.saathi.ui.viewmodel.SafetyViewModel
import com.google.ai.client.generativeai.GenerativeModel
import kotlinx.coroutines.launch

@Composable
fun AISafetyAssistantScreen(viewModel: SafetyViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    var messageText by remember { mutableStateOf("") }
    val messages = remember { mutableStateListOf(
        ChatMessage("Hello! I'm SafeHaven, your AI safety assistant. How can I help you stay safe today?", false)
    ) }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    // Initialize Gemini Model
    val generativeModel = remember {
        GenerativeModel(
            modelName = GeminiConfig.MODEL_NAME,
            apiKey = GeminiConfig.API_KEY
        )
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(Color(0xFF0F0F0F))) {
        // Header
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFF1A1A1A),
            shadowElevation = 4.dp
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "AI Safety Assistant",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "Powered by Gemini 2.5 Flash",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
            }
        }

        // Chat History
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(messages) { message ->
                ChatBubble(message)
            }
        }

        // Input Area
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFF1A1A1A),
            shadowElevation = 8.dp
        ) {
            Row(
                modifier = Modifier
                    .padding(16.dp)
                    .navigationBarsPadding()
                    .imePadding(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = messageText,
                    onValueChange = { messageText = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Ask anything...") },
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFFFF5252),
                        unfocusedBorderColor = Color.DarkGray
                    )
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        if (messageText.isNotBlank()) {
                            val userMsg = messageText
                            messages.add(ChatMessage(userMsg, true))
                            messageText = ""
                            
                            scope.launch {
                                try {
                                    val locationContext = "User's current location is ${uiState.locationName}, ${uiState.countryName}. "
                                        val systemPrompt = "You are SafeHaven, a helpful AI safety assistant. " +
                                            "Always provide safety advice and information specific to the user's location if relevant. " +
                                            "If the user asks for emergency numbers, give the ones for their current location. " +
                                            locationContext
                                    
                                    val response = generativeModel.generateContent(systemPrompt + userMsg)
                                    messages.add(ChatMessage(response.text ?: "I'm sorry, I couldn't process that.", false))
                                } catch (e: Exception) {
                                    val errorMsg = if (e.message?.contains("quota", ignoreCase = true) == true) {
                                        "I've reached my daily message limit. Please try again tomorrow!"
                                    } else {
                                        "Error: ${e.localizedMessage}"
                                    }
                                    messages.add(ChatMessage(errorMsg, false))
                                }
                            }
                        }
                    },
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = Color(0xFFFF5252),
                        contentColor = Color.White
                    )
                ) {
                    Icon(Icons.Default.Send, contentDescription = "Send")
                }
            }
        }
    }
}

@Composable
fun ChatBubble(message: ChatMessage) {
    val alignment = if (message.isUser) Alignment.End else Alignment.Start
    val containerColor = if (message.isUser) Color(0xFFFF5252) else Color(0xFF2D2F36)
    val textColor = Color.White
    val shape = if (message.isUser) {
        RoundedCornerShape(16.dp, 16.dp, 0.dp, 16.dp)
    } else {
        RoundedCornerShape(16.dp, 16.dp, 16.dp, 0.dp)
    }

    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = alignment) {
        Surface(
            color = containerColor,
            shape = shape
        ) {
            Text(
                text = message.text,
                modifier = Modifier.padding(12.dp),
                color = textColor,
                style = MaterialTheme.typography.bodyLarge
            )
        }
        if (!message.isUser) {
            Text(
                text = "SafeHaven AI",
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(top = 4.dp, start = 4.dp),
                color = Color.Gray
            )
        }
    }
}

data class ChatMessage(val text: String, val isUser: Boolean)
