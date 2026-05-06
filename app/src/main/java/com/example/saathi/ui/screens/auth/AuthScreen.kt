package com.example.saathi.ui.screens.auth

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.example.saathi.R
import com.example.saathi.data.SaathiDatabase
import com.example.saathi.data.UserEntity
import com.example.saathi.data.UserProfile
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(onAuthSuccess: (String, String) -> Unit) {
    var isSignUp by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var nationality by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val db = remember { SaathiDatabase.getDatabase(context) }
    // BiometricPrompt still requires FragmentActivity in some versions.
    // If we use ComponentActivity, we might need to handle this differently.
    val activity = context as? androidx.fragment.app.FragmentActivity

    fun showBiometricPrompt() {
        if (activity == null) {
            // If the activity is not a FragmentActivity, biometrics won't work with this specific API.
            // For now, we'll just skip it or show a message.
            return
        }
        
        val executor = ContextCompat.getMainExecutor(activity)
        val biometricPrompt = BiometricPrompt(activity, executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onAuthSuccess("User", "biometric@safehaven.com")
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    if (errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON && errorCode != BiometricPrompt.ERROR_USER_CANCELED) {
                        errorMessage = errString.toString()
                    }
                }
            })

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Biometric Authentication")
            .setSubtitle("Log in using your biometric credential")
            .setNegativeButtonText("Use account password")
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL)
            .build()

        biometricPrompt.authenticate(promptInfo)
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color(0xFF0F0F0F)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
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
                text = if (isSignUp) "Create Account" else "Welcome Back",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            Text(
                text = if (isSignUp) "Join SafeHaven for enhanced safety" else "Sign in to continue",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.Gray
            )

            Spacer(modifier = Modifier.height(40.dp))

            if (isSignUp) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { 
                        name = it
                        errorMessage = null 
                    },
                    label = { Text("Full Name") },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFFFF5252),
                        unfocusedBorderColor = Color.DarkGray
                    ),
                    isError = errorMessage != null && name.isEmpty() && isSignUp
                )
                Spacer(modifier = Modifier.height(16.dp))

                // Nationality Dropdown
                var expanded by remember { mutableStateOf(false) }
                val nationalities = listOf(
                    "Afghan", "American", "Australian", "British", "Canadian", "Chinese", 
                    "Dutch", "Egyptian", "French", "German", "Indian", "Indonesian", 
                    "Italian", "Japanese", "Mexican", "Russian", "Spanish", "Swiss"
                )
                
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = nationality,
                        onValueChange = { },
                        readOnly = true,
                        label = { Text("Nationality") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { expanded = true }) {
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFFFF5252),
                            unfocusedBorderColor = Color.DarkGray
                        ),
                        isError = errorMessage != null && nationality.isEmpty() && isSignUp
                    )
                    
                    // Transparent layer to make the whole field clickable
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable { expanded = true }
                    )

                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .background(Color(0xFF1A1A1A))
                    ) {
                        nationalities.forEach { nation ->
                            DropdownMenuItem(
                                text = { Text(nation, color = Color.White) },
                                onClick = {
                                    nationality = nation
                                    expanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }

            OutlinedTextField(
                value = email,
                onValueChange = { 
                    email = it
                    errorMessage = null
                },
                label = { Text("Email Address") },
                leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = Color(0xFFFF5252),
                    unfocusedBorderColor = Color.DarkGray
                ),
                isError = errorMessage != null && email.isEmpty()
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = password,
                onValueChange = { 
                    password = it
                    errorMessage = null
                },
                label = { Text("Password") },
                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = Color(0xFFFF5252),
                    unfocusedBorderColor = Color.DarkGray
                ),
                isError = errorMessage != null && password.isEmpty()
            )

            if (errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            if (!isSignUp) {
                IconButton(
                    onClick = { showBiometricPrompt() },
                    modifier = Modifier
                        .size(64.dp)
                        .padding(bottom = 16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Fingerprint,
                        contentDescription = "Biometric Login",
                        tint = Color(0xFFFF5252),
                        modifier = Modifier.size(48.dp)
                    )
                }
            }

            Button(
                onClick = { 
                    val emailPattern = "[a-zA-Z0-9._-]+@[a-z]+\\.+[a-z]+"
                    
                    when {
                        isSignUp && name.trim().isEmpty() -> {
                            errorMessage = "Please enter your full name"
                        }
                        isSignUp && nationality.trim().isEmpty() -> {
                            errorMessage = "Please enter your nationality"
                        }
                        email.trim().isEmpty() -> {
                            errorMessage = "Please enter your email"
                        }
                        !email.matches(emailPattern.toRegex()) -> {
                            errorMessage = "Please enter a valid email address"
                        }
                        password.length < 6 -> {
                            errorMessage = "Password must be at least 6 characters"
                        }
                        else -> {
                            scope.launch {
                                if (isSignUp) {
                                    val existingUser = db.userDao().getUserByEmail(email.trim())
                                    if (existingUser != null) {
                                        errorMessage = "Email already registered"
                                    } else {
                                        db.userDao().insertUser(UserEntity(
                                            email = email.trim(), 
                                            name = name.trim(), 
                                            password = password,
                                            nationality = nationality.trim()
                                        ))
                                        onAuthSuccess(name.trim(), email.trim())
                                    }
                                } else {
                                    val user = db.userDao().getUserByEmail(email.trim())
                                    if (user == null) {
                                        errorMessage = "User not found"
                                    } else if (user.password != password) {
                                        errorMessage = "Incorrect password"
                                    } else {
                                        onAuthSuccess(user.name, user.email)
                                    }
                                }
                            }
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF5252)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = if (isSignUp) "Sign Up" else "Sign In",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            TextButton(onClick = { isSignUp = !isSignUp }) {
                Text(
                    text = if (isSignUp) "Already have an account? Sign In" else "Don't have an account? Sign Up",
                    color = Color.Gray
                )
            }
        }
    }
}
