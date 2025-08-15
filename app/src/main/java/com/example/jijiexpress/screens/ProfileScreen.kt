package com.example.jijiexpress.screens

import android.content.Intent
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.navigation.NavController
import com.example.jijiexpress.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.auth.EmailAuthProvider
import kotlinx.coroutines.launch

data class UserProfile(
    val firstName: String = "",
    val lastName: String = "",
    val email: String = "",
    val phone: String? = null,
    val location: String = "",
    val birthday: String = "",
    val sex: String = ""
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen( navController: NavController,
                   modifier: Modifier = Modifier  ) {
    val auth = FirebaseAuth.getInstance()
    val database = FirebaseDatabase.getInstance()
    val userId = auth.currentUser?.uid ?: ""
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var profile by remember { mutableStateOf(UserProfile()) }
    var isLoading by remember { mutableStateOf(true) }
    val sheetState = rememberModalBottomSheetState()
    var showSettings by remember { mutableStateOf(false) }

    // Load user profile data
    LaunchedEffect(userId) {
        if (userId.isNotEmpty()) {
            database.reference.child("users").child(userId)
                .get()
                .addOnSuccessListener { snapshot ->
                    val userData = snapshot.getValue(UserProfile::class.java)
                    profile = userData ?: UserProfile(email = auth.currentUser?.email ?: "")
                    isLoading = false
                }
                .addOnFailureListener { exception ->
                    Log.e("ProfileScreen", "Failed to fetch profile: ${exception.message}")
                    profile = UserProfile(email = auth.currentUser?.email ?: "")
                    isLoading = false
                }
        } else {
            isLoading = false
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = if (profile.firstName.isNotEmpty() && profile.lastName.isNotEmpty()) {
                            "${profile.firstName} ${profile.lastName}"
                        } else {
                            "Your Profile"
                        }
                    )
                },
                actions = {
                    IconButton(onClick = { showSettings = true }) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                }
            )
        }
    ) { paddingValues ->
        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Profile Avatar
                Image(
                    painter = painterResource(id = R.drawable.avatar),
                    contentDescription = "Profile Picture",
                    modifier = Modifier
                        .size(120.dp)
                        .background(Color.Gray.copy(alpha = 0.3f), shape = CircleShape)
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Profile Info
                ProfileInfoCard(profile = profile)

                Spacer(modifier = Modifier.height(16.dp))

                // User Activity Stats
                UserActivityCard()

                Spacer(modifier = Modifier.height(24.dp))

                // Logout Button
                Button(
                    onClick = {
                        auth.signOut()
                        navController.navigate("login") {
                            popUpTo(navController.graph.startDestinationId) {
                                inclusive = true
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Logout")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Logout")
                }
            }
        }

        // Settings Bottom Sheet
        if (showSettings) {
            ModalBottomSheet(
                onDismissRequest = { showSettings = false },
                sheetState = sheetState
            ) {
                SettingsMenu(
                    profile = profile,
                    navController = navController,
                    onUpdate = { updatedProfile ->
                        scope.launch {
                            database.reference.child("users").child(userId).setValue(updatedProfile)
                                .addOnSuccessListener {
                                    profile = updatedProfile
                                    Log.d("ProfileScreen", "Profile updated successfully")
                                }
                                .addOnFailureListener { exception ->
                                    Log.e("ProfileScreen", "Failed to update profile: ${exception.message}")
                                }
                        }
                    },
                    onDeleteAccount = { reason ->
                        scope.launch {
                            // Store deletion reason before deleting account
                            database.reference.child("deleted_accounts").child(userId).setValue(reason)
                                .addOnSuccessListener {
                                    auth.currentUser?.delete()?.addOnCompleteListener { task ->
                                        if (task.isSuccessful) {
                                            navController.navigate("login") {
                                                popUpTo(navController.graph.startDestinationId) {
                                                    inclusive = true
                                                }
                                            }
                                        } else {
                                            Log.e("ProfileScreen", "Account deletion failed: ${task.exception?.message}")
                                        }
                                    }
                                }
                                .addOnFailureListener { exception ->
                                    Log.e("ProfileScreen", "Failed to store deletion reason: ${exception.message}")
                                }
                        }
                    },
                    onToggleDarkMode = {
                        // TODO: Implement dark mode toggle logic
                        Log.d("ProfileScreen", "Dark mode toggle requested")
                    },
                    onRateUs = {
                        val intent = Intent(Intent.ACTION_VIEW, "market://details?id=com.example.jijiexpress".toUri())
                        try {
                            context.startActivity(intent)
                        } catch (exception: Exception) {
                            // Fallback to web version if Play Store app is not available
                            val webIntent = Intent(Intent.ACTION_VIEW, "https://play.google.com/store/apps/details?id=com.example.jijiexpress".toUri())
                            try {
                                context.startActivity(webIntent)
                            } catch (webException: Exception) {
                                Log.e("ProfileScreen", "Failed to open Play Store: ${webException.message}")
                            }
                        }
                    },
                    onChangeEmail = { newEmail ->
                        scope.launch {
                            val currentUser = auth.currentUser
                            currentUser?.verifyBeforeUpdateEmail(newEmail)
                                ?.addOnCompleteListener { task ->
                                    if (task.isSuccessful) {
                                        profile = profile.copy(email = newEmail)
                                        // Update profile in database
                                        database.reference.child("users").child(userId).setValue(profile)
                                        Log.d("ProfileScreen", "Email verification sent successfully")
                                    } else {
                                        Log.e("ProfileScreen", "Email update failed: ${task.exception?.message}")
                                    }
                                }
                        }
                    },
                    onContactUs = {
                        val intent = Intent(Intent.ACTION_SENDTO, "mailto:support@jijiexpress.com".toUri())
                        intent.putExtra(Intent.EXTRA_SUBJECT, "JijiExpress Support")
                        try {
                            context.startActivity(intent)
                        } catch (exception: Exception) {
                            Log.e("ProfileScreen", "Failed to open email client: ${exception.message}")
                        }
                    }
                )
            }
        }
    }
}

data class SettingsItem(
    val title: String,
    val keywords: String,
    val category: String
)

@Composable
fun CollapsibleSettingsCard(
    title: String,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggle() },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Icon(
                    imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (isExpanded) "Collapse" else "Expand"
                )
            }

            if (isExpanded) {
                Spacer(modifier = Modifier.height(8.dp))
                content()
            }
        }
    }
}

@Composable
fun ProfileInfoCard(profile: UserProfile) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "Profile Information",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(12.dp))

            ProfileInfoRow(label = "Email", value = profile.email)
            ProfileInfoRow(label = "Phone", value = profile.phone ?: "Not set")
            ProfileInfoRow(label = "Location", value = profile.location.ifEmpty { "Not set" })
            ProfileInfoRow(label = "Birthday", value = profile.birthday.ifEmpty { "Not set" })
            ProfileInfoRow(label = "Gender", value = profile.sex.ifEmpty { "Not set" })
        }
    }
}

@Composable
fun ProfileInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "$label:",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun UserActivityCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "Your Activity",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(12.dp))

            ActivityInfoRow(label = "Listings Posted", value = "12")
            ActivityInfoRow(label = "Messages Sent", value = "45")
            ActivityInfoRow(label = "Last Active", value = "Today")
        }
    }
}

@Composable
fun ActivityInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsMenu(
    profile: UserProfile,
    navController: NavController,
    onUpdate: (UserProfile) -> Unit,
    onDeleteAccount: (String) -> Unit,
    onToggleDarkMode: () -> Unit,
    onRateUs: () -> Unit,
    onChangeEmail: (String) -> Unit,
    onContactUs: () -> Unit
) {
    val context = LocalContext.current
    val auth = FirebaseAuth.getInstance()
    val database = FirebaseDatabase.getInstance()
    val userId = auth.currentUser?.uid ?: ""

    var firstName by remember { mutableStateOf(profile.firstName) }
    var lastName by remember { mutableStateOf(profile.lastName) }
    var location by remember { mutableStateOf(profile.location) }
    var birthday by remember { mutableStateOf(profile.birthday) }
    var sex by remember { mutableStateOf(profile.sex) }
    var phone by remember { mutableStateOf(profile.phone ?: "") }
    var newEmail by remember { mutableStateOf("") }
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var deleteReason by remember { mutableStateOf("") }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    // Collapsible sections state
    var showPersonalInfo by remember { mutableStateOf(false) }
    var showPhoneSection by remember { mutableStateOf(false) }
    var showEmailSection by remember { mutableStateOf(false) }
    var showPasswordSection by remember { mutableStateOf(false) }
    var showAppSettings by remember { mutableStateOf(false) }
    var showAboutSection by remember { mutableStateOf(false) }
    var showDangerZone by remember { mutableStateOf(false) }
    var showAccountSection by remember { mutableStateOf(false) }

    // Settings items for search
    val settingsItems = listOf(
        SettingsItem("Personal Information", "first name, last name, location, birthday, gender", "personal"),
        SettingsItem("Phone Number", "phone, mobile, contact", "phone"),
        SettingsItem("Change Email", "email, mail, address", "email"),
        SettingsItem("Change Password", "password, security, authentication", "password"),
        SettingsItem("App Settings", "dark mode, theme, preferences", "app"),
        SettingsItem("About JijiExpress", "contact, terms, privacy, safety, rate, version", "about"),
        SettingsItem("Delete Account", "delete, remove, close account", "danger"),
        SettingsItem("Logout", "sign out, exit, logout", "account")
    )

    // Filter settings based on search query
    val filteredSettings = if (searchQuery.isBlank()) {
        settingsItems
    } else {
        settingsItems.filter { item ->
            item.title.contains(searchQuery, ignoreCase = true) ||
                    item.keywords.contains(searchQuery, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = "Settings",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text("Search Settings") },
            modifier = Modifier.fillMaxWidth(),
            leadingIcon = {
                Icon(Icons.Default.Search, contentDescription = "Search")
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear")
                    }
                }
            }
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Personal Information Section
        if (filteredSettings.any { it.category == "personal" }) {
            CollapsibleSettingsCard(
                title = "Personal Information",
                isExpanded = showPersonalInfo,
                onToggle = { showPersonalInfo = !showPersonalInfo }
            ) {
                OutlinedTextField(
                    value = firstName,
                    onValueChange = { firstName = it },
                    label = { Text("First Name") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = lastName,
                    onValueChange = { lastName = it },
                    label = { Text("Last Name") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("Location") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = birthday,
                    onValueChange = { birthday = it },
                    label = { Text("Birthday (DD/MM/YYYY)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = sex,
                    onValueChange = { sex = it },
                    label = { Text("Gender") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        onUpdate(
                            profile.copy(
                                firstName = firstName,
                                lastName = lastName,
                                location = location,
                                birthday = birthday,
                                sex = sex
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save Changes")
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Phone Number Section
        if (filteredSettings.any { it.category == "phone" }) {
            CollapsibleSettingsCard(
                title = "Phone Number",
                isExpanded = showPhoneSection,
                onToggle = { showPhoneSection = !showPhoneSection }
            ) {
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone Number") },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        onUpdate(profile.copy(phone = phone))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save Phone Number")
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Change Email Section
        if (filteredSettings.any { it.category == "email" }) {
            CollapsibleSettingsCard(
                title = "Change Email",
                isExpanded = showEmailSection,
                onToggle = { showEmailSection = !showEmailSection }
            ) {
                OutlinedTextField(
                    value = newEmail,
                    onValueChange = { newEmail = it },
                    label = { Text("New Email") },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { onChangeEmail(newEmail) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = newEmail.isNotBlank()
                ) {
                    Text("Update Email")
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Change Password Section
        if (filteredSettings.any { it.category == "password" }) {
            CollapsibleSettingsCard(
                title = "Change Password",
                isExpanded = showPasswordSection,
                onToggle = { showPasswordSection = !showPasswordSection }
            ) {
                OutlinedTextField(
                    value = currentPassword,
                    onValueChange = { currentPassword = it },
                    label = { Text("Current Password") },
                    modifier = Modifier.fillMaxWidth(),
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it },
                    label = { Text("New Password") },
                    modifier = Modifier.fillMaxWidth(),
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    supportingText = {
                        Text("Password must be at least 6 characters")
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    label = { Text("Confirm New Password") },
                    modifier = Modifier.fillMaxWidth(),
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    isError = newPassword.isNotEmpty() && confirmPassword.isNotEmpty() && newPassword != confirmPassword,
                    supportingText = {
                        if (newPassword.isNotEmpty() && confirmPassword.isNotEmpty() && newPassword != confirmPassword) {
                            Text("Passwords do not match", color = MaterialTheme.colorScheme.error)
                        }
                    }
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        if (newPassword == confirmPassword && newPassword.length >= 6) {
                            // Re-authenticate user before password change
                            val user = auth.currentUser
                            if (user != null) {
                                val credential = EmailAuthProvider.getCredential(user.email!!, currentPassword)
                                user.reauthenticate(credential).addOnCompleteListener { reauthTask ->
                                    if (reauthTask.isSuccessful) {
                                        // Update password
                                        user.updatePassword(newPassword).addOnCompleteListener { updateTask ->
                                            if (updateTask.isSuccessful) {
                                                Log.d("ProfileScreen", "Password updated successfully")
                                                // Clear password fields
                                                currentPassword = ""
                                                newPassword = ""
                                                confirmPassword = ""
                                                // Update user profile in database with timestamp
                                                database.reference.child("users").child(userId).child("lastPasswordChange").setValue(System.currentTimeMillis())
                                            } else {
                                                Log.e("ProfileScreen", "Password update failed: ${updateTask.exception?.message}")
                                            }
                                        }
                                    } else {
                                        Log.e("ProfileScreen", "Re-authentication failed: ${reauthTask.exception?.message}")
                                    }
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = currentPassword.isNotEmpty() && newPassword.length >= 6 && newPassword == confirmPassword
                ) {
                    Text("Update Password")
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // App Settings Section
        if (filteredSettings.any { it.category == "app" }) {
            CollapsibleSettingsCard(
                title = "App Settings",
                isExpanded = showAppSettings,
                onToggle = { showAppSettings = !showAppSettings }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "Dark Mode", style = MaterialTheme.typography.bodyLarge)
                    Switch(
                        checked = false, // TODO: Replace with actual dark mode state
                        onCheckedChange = { onToggleDarkMode() }
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // About Section
        if (filteredSettings.any { it.category == "about" }) {
            CollapsibleSettingsCard(
                title = "About JijiExpress",
                isExpanded = showAboutSection,
                onToggle = { showAboutSection = !showAboutSection }
            ) {
                TextButton(
                    onClick = { onContactUs() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Contact Us")
                }
                TextButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, "https://jijiexpress.com/terms".toUri())
                        try {
                            context.startActivity(intent)
                        } catch (exception: Exception) {
                            Log.e("ProfileScreen", "Failed to open terms: ${exception.message}")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Terms and Conditions")
                }
                TextButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, "https://jijiexpress.com/privacy".toUri())
                        try {
                            context.startActivity(intent)
                        } catch (exception: Exception) {
                            Log.e("ProfileScreen", "Failed to open privacy policy: ${exception.message}")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Privacy Policy")
                }
                TextButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, "https://jijiexpress.com/safety".toUri())
                        try {
                            context.startActivity(intent)
                        } catch (exception: Exception) {
                            Log.e("ProfileScreen", "Failed to open safety tips: ${exception.message}")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Safety Tips")
                }
                TextButton(
                    onClick = { onRateUs() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Rate Us")
                }
                Text(
                    text = "App Version: 1.0.0",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Danger Zone Section
        if (filteredSettings.any { it.category == "danger" }) {
            CollapsibleSettingsCard(
                title = "Danger Zone",
                isExpanded = showDangerZone,
                onToggle = { showDangerZone = !showDangerZone }
            ) {
                TextButton(
                    onClick = { showDeleteDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Delete My Account")
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Logout Section
        if (filteredSettings.any { it.category == "account" }) {
            CollapsibleSettingsCard(
                title = "Account",
                isExpanded = showAccountSection,
                onToggle = { showAccountSection = !showAccountSection }
            ) {
                TextButton(
                    onClick = {
                        auth.signOut()
                        navController.navigate("login") {
                            popUpTo(navController.graph.startDestinationId) {
                                inclusive = true
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Logout")
                }
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
    }


        // Delete Account Dialog
        if (showDeleteDialog) {
            AlertDialog(
                onDismissRequest = { showDeleteDialog = false },
                title = { Text("Delete Account") },
                text = {
                    Column {
                        Text("Are you sure you want to delete your account? This action cannot be undone.")
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Please select a reason:")
                        Spacer(modifier = Modifier.height(8.dp))

                        var expanded by remember { mutableStateOf(false) }
                        Box {
                            OutlinedTextField(
                                value = deleteReason,
                                onValueChange = { deleteReason = it },
                                label = { Text("Reason") },
                                modifier = Modifier.fillMaxWidth(),
                                readOnly = true,
                                trailingIcon = {
                                    IconButton(onClick = { expanded = !expanded }) {
                                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                                    }
                                }
                            )
                            DropdownMenu(
                                expanded = expanded,
                                onDismissRequest = { expanded = false }
                            ) {
                                listOf(
                                    "No longer using the app",
                                    "Privacy concerns",
                                    "Switching to another platform",
                                    "Found a better alternative",
                                    "Technical issues",
                                    "Other"
                                ).forEach { reason ->
                                    DropdownMenuItem(
                                        text = { Text(reason) },
                                        onClick = {
                                            deleteReason = reason
                                            expanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            onDeleteAccount(deleteReason)
                            showDeleteDialog = false
                        },
                        enabled = deleteReason.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text("Delete Account")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }

        Spacer(modifier = Modifier.height(32.dp))
    }


@Composable
fun SettingsCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            content()
        }
    }
}