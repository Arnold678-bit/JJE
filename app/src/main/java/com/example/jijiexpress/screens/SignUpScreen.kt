package com.example.jijiexpress.screens

import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.jijiexpress.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SignUpScreen(
    navController: NavController,
    modifier: Modifier = Modifier
) {
    val auth = FirebaseAuth.getInstance()
    val database = FirebaseDatabase.getInstance()
    val coroutineScope = rememberCoroutineScope()

    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }
    var countryCode by remember { mutableStateOf("+254") }
    var phoneNumber by remember { mutableStateOf("") }
    var selectedGender by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var showCountryCodePicker by remember { mutableStateOf(false) }
    var termsAccepted by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }
    var showGenderPicker by remember { mutableStateOf(false) }

    val countryCodes = listOf("+254", "+256", "+1", "+44", "+234", "+91")
    val genders = listOf("Male", "Female")

    // Force light theme for visibility
    MaterialTheme(
        colorScheme = lightColorScheme()
    ) {
        Box(
            modifier = modifier.fillMaxSize()
        ) {
            // Background Image
            Image(
                painter = painterResource(id = R.drawable.signup),
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.3f),
                contentScale = ContentScale.Crop
            )

            // Semi-transparent overlay
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.1f)
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(32.dp))

                Text(
                    "Register",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Full Name") },
                    modifier = Modifier.fillMaxWidth(),
                    isError = fullName.isEmpty() && error.isNotEmpty(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White.copy(alpha = 0.9f),
                        unfocusedContainerColor = Color.White.copy(alpha = 0.8f)
                    )
                )

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth(),
                    isError = email.isEmpty() && error.isNotEmpty(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White.copy(alpha = 0.9f),
                        unfocusedContainerColor = Color.White.copy(alpha = 0.8f)
                    )
                )

                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("Username") },
                    modifier = Modifier.fillMaxWidth(),
                    isError = username.isEmpty() && error.isNotEmpty(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White.copy(alpha = 0.9f),
                        unfocusedContainerColor = Color.White.copy(alpha = 0.8f)
                    )
                )

                // Gender Picker
                ExposedDropdownMenuBox(
                    expanded = showGenderPicker,
                    onExpandedChange = { showGenderPicker = !showGenderPicker },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = selectedGender,
                        onValueChange = {},
                        label = { Text("Gender") },
                        readOnly = true,
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = showGenderPicker)
                        },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth(),
                        isError = selectedGender.isEmpty() && error.isNotEmpty(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White.copy(alpha = 0.9f),
                            unfocusedContainerColor = Color.White.copy(alpha = 0.8f)
                        )
                    )
                    ExposedDropdownMenu(
                        expanded = showGenderPicker,
                        onDismissRequest = { showGenderPicker = false }
                    ) {
                        genders.forEach { gender ->
                            DropdownMenuItem(
                                text = { Text(gender) },
                                onClick = {
                                    selectedGender = gender
                                    showGenderPicker = false
                                },
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                // Phone Number Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Country Code Picker
                    ExposedDropdownMenuBox(
                        expanded = showCountryCodePicker,
                        onExpandedChange = { showCountryCodePicker = !showCountryCodePicker },
                        modifier = Modifier.width(100.dp)
                    ) {
                        OutlinedTextField(
                            value = countryCode,
                            onValueChange = {},
                            label = { Text("Code") },
                            readOnly = true,
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = showCountryCodePicker)
                            },
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth(),
                            isError = phoneNumber.isNotEmpty() && error.isNotEmpty(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color.White.copy(alpha = 0.9f),
                                unfocusedContainerColor = Color.White.copy(alpha = 0.8f)
                            )
                        )
                        ExposedDropdownMenu(
                            expanded = showCountryCodePicker,
                            onDismissRequest = { showCountryCodePicker = false }
                        ) {
                            countryCodes.forEach { code ->
                                DropdownMenuItem(
                                    text = { Text(code) },
                                    onClick = {
                                        countryCode = code
                                        showCountryCodePicker = false
                                    },
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    // Phone Number Input
                    OutlinedTextField(
                        value = phoneNumber,
                        onValueChange = { newPhoneNumber -> phoneNumber = newPhoneNumber.filter { char -> char.isDigit() } },
                        label = { Text("Phone Number") },
                        placeholder = { Text("e.g., 0701776635") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.weight(1f),
                        isError = phoneNumber.isNotEmpty() && error.isNotEmpty(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White.copy(alpha = 0.9f),
                            unfocusedContainerColor = Color.White.copy(alpha = 0.8f)
                        )
                    )
                }

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = if (passwordVisible) "Hide password" else "Show password"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    isError = (password.isEmpty() || password.length < 6) && error.isNotEmpty(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White.copy(alpha = 0.9f),
                        unfocusedContainerColor = Color.White.copy(alpha = 0.8f)
                    )
                )

                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    label = { Text("Confirm Password") },
                    visualTransformation = if (confirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { confirmPasswordVisible = !confirmPasswordVisible }) {
                            Icon(
                                imageVector = if (confirmPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = if (confirmPasswordVisible) "Hide confirm password" else "Show confirm password"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    isError = (confirmPassword.isEmpty() || confirmPassword != password) && error.isNotEmpty(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White.copy(alpha = 0.9f),
                        unfocusedContainerColor = Color.White.copy(alpha = 0.8f)
                    )
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                ) {
                    Checkbox(
                        checked = termsAccepted,
                        onCheckedChange = { isChecked -> termsAccepted = isChecked }
                    )
                    Text(
                        text = "I agree to the ",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Terms and Conditions",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable { showTermsDialog = true }
                    )
                }

                if (error.isNotEmpty()) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = error,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }

                Button(
                    onClick = {
                        error = ""
                        if (!termsAccepted) {
                            error = "You must agree to the Terms and Conditions"
                            return@Button
                        }
                        if (selectedGender.isEmpty()) {
                            error = "Please select a gender"
                            return@Button
                        }
                        if (fullName.isEmpty() || email.isEmpty() || username.isEmpty() || password.isEmpty() || confirmPassword.isEmpty() || phoneNumber.isEmpty()) {
                            error = "Please fill all fields"
                            return@Button
                        }
                        if (!email.matches(Regex("^[\\w-.]+@[\\w-]+\\.[\\w-]{2,}$"))) {
                            error = "Invalid email format"
                            return@Button
                        }
                        if (username.length < 3) {
                            error = "Username must be at least 3 characters"
                            return@Button
                        }
                        if (password.length < 6) {
                            error = "Password must be at least 6 characters"
                            return@Button
                        }
                        if (password != confirmPassword) {
                            error = "Passwords do not match"
                            return@Button
                        }
                        val cleanPhoneNumber = phoneNumber.replace("\\s".toRegex(), "").replace("-", "")
                        when (countryCode) {
                            "+254" -> {
                                if (!cleanPhoneNumber.matches(Regex("^(7\\d{8}|11\\d{7}|1\\d{8})$"))) {
                                    error = "Invalid Kenyan number format (e.g., 0701776635 or 0116564310)"
                                    return@Button
                                }
                            }
                            "+256" -> {
                                if (!cleanPhoneNumber.matches(Regex("^(07[0-9]\\d{7})$"))) {
                                    error = "Invalid Ugandan number format (e.g., 0701234567)"
                                    return@Button
                                }
                            }
                            "+1" -> {
                                if (!cleanPhoneNumber.matches(Regex("^\\d{10}$"))) {
                                    error = "Invalid US/Canada number format (10 digits)"
                                    return@Button
                                }
                            }
                            "+44" -> {
                                if (!cleanPhoneNumber.matches(Regex("^\\d{10,11}$"))) {
                                    error = "Invalid UK number format"
                                    return@Button
                                }
                            }
                            "+234" -> {
                                if (!cleanPhoneNumber.matches(Regex("^[789]\\d{9}$"))) {
                                    error = "Invalid Nigerian number format"
                                    return@Button
                                }
                            }
                            "+91" -> {
                                if (!cleanPhoneNumber.matches(Regex("^[6-9]\\d{9}$"))) {
                                    error = "Invalid Indian number format"
                                    return@Button
                                }
                            }
                            else -> {
                                if (!cleanPhoneNumber.matches(Regex("^\\d{8,15}$"))) {
                                    error = "Invalid phone number format (8-15 digits)"
                                    return@Button
                                }
                            }
                        }

                        isLoading = true
                        val fullPhoneNumber = "$countryCode$cleanPhoneNumber"

                        coroutineScope.launch {
                            try {
                                Log.d("SignUpScreen", "Starting registration for: $email")
                                isLoading = true

                                // Create user with Firebase Auth
                                val authResult = auth.createUserWithEmailAndPassword(email, password).await()

                                val userId = authResult.user?.uid
                                if (userId != null) {
                                    Log.d("SignUpScreen", "User created successfully with ID: $userId")

                                    // Store user profile
                                    val userData = mapOf(
                                        "fullName" to fullName,
                                        "email" to email,
                                        "username" to username,
                                        "phoneNumber" to fullPhoneNumber,
                                        "avatarUrl" to "",
                                        "gender" to selectedGender,
                                        "termsAccepted" to termsAccepted,
                                        "appLockEnabled" to false,
                                        "createdAt" to System.currentTimeMillis()
                                    )

                                    // Store user data
                                    database.reference.child("users").child(userId).setValue(userData).await()
                                    Log.d("SignUpScreen", "User profile stored successfully")

                                    // Initialize wallet
                                    database.reference.child("wallets").child(userId).child("balance").setValue(0.0).await()
                                    Log.d("SignUpScreen", "Wallet initialized successfully")

                                    // Navigate to home screen
                                    Log.d("SignUpScreen", "Registration complete, navigating to home")
                                    navController.navigate("home") {
                                        popUpTo("signup") { inclusive = true }
                                        launchSingleTop = true
                                    }
                                } else {
                                    Log.e("SignUpScreen", "User ID is null after creation")
                                    error = "Registration failed: Unable to create user"
                                }
                            } catch (e: Exception) {
                                Log.e("SignUpScreen", "Registration failed: ${e.message}", e)
                                error = when {
                                    e.message?.contains("email") == true -> "Email already in use or invalid"
                                    e.message?.contains("password") == true -> "Password too weak"
                                    e.message?.contains("network") == true -> "Network error, please try again"
                                    else -> "Registration failed: ${e.message}"
                                }
                            } finally {
                                isLoading = false
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isLoading && termsAccepted && selectedGender.isNotEmpty()
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp))
                    } else {
                        Text("Register")
                    }
                }

                TextButton(onClick = { navController.navigate("login") }) {
                    Text(
                        "Already have an account? Login",
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showTermsDialog) {
        AlertDialog(
            onDismissRequest = { showTermsDialog = false },
            title = { Text("Terms and Conditions") },
            text = {
                Text(
                    """
                    Terms and Conditions for Jiji App
                    July 5, 2025
                    Terms and Conditions
                    Introduction
                    Welcoming users to the Jiji App, a platform facilitating the buying and selling of products.
                    These Terms and Conditions govern your use of the app, ensuring a secure and fair
                    marketplace. By accessing or using Jiji, you agree to comply with these terms.
                    User Responsibilities
                    Engaging in buying or selling on Jiji requires adhering to the following:
                    • Maintaining the confidentiality of your account credentials.
                    • Providing accurate information during registration and transactions.
                    • Ensuring all listed products comply with local laws and do not infringe on third-party
                    rights.
                    Transaction Guidelines
                    Ensuring safe transactions is paramount:
                    • Avoid pre-payments; prefer cash-on-delivery or secure payment methods provided by
                    Jiji.
                    • Meet in safe, public locations for in-person exchanges.
                    • Inspect items thoroughly before finalizing any purchase.
                    • Report any issues with sellers promptly for investigation.
                    Seller Obligations
                    Sellers must follow these practices to maintain trust:
                    • Upload clear, high-quality photos of products.
                    • Provide detailed and honest descriptions of items.
                    • Respond to buyer inquiries promptly.
                    • Ensure adverts pass moderation before going live.
                    Buyer Rights
                    Buyers are encouraged to:
                    • Leave reviews after transactions to assist the community.
                    • Report problematic sellers for review by Jiji support.
                    • Contact sellers directly to negotiate purchases.
                    Data Privacy
                    Jiji collects and processes personal data in accordance with its Privacy Policy, available on
                    the app. Usage data may be used to improve services, with user consent where required.
                    Service Availability
                    Jiji strives to provide uninterrupted service but does not guarantee constant availability
                    due to potential technical issues or maintenance.
                    Modifications
                    These terms may be updated periodically. Continued use of the app after changes signifies
                    acceptance of the new terms. Users will be notified of significant updates via the app or
                    email.
                    Dispute Resolution
                    Any disputes arising from app usage will be handled according to local laws in the ju-
                    risdiction of Jijis headquarters. Users agree to attempt resolution through Jiji support
                    before legal action.
                    Termination
                    Jiji reserves the right to suspend or terminate accounts that violate these terms, with
                    notice provided where feasible
                    """.trimIndent(),
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                TextButton(onClick = { showTermsDialog = false }) {
                    Text("Close")
                }
            }
        )
    }
}