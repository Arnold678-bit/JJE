package com.example.jijiexpress.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SellScreen(
    navController: NavController,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val auth = FirebaseAuth.getInstance()
    val currentUser = auth.currentUser
    val database = FirebaseDatabase.getInstance()
    val storage = FirebaseStorage.getInstance()
    val coroutineScope = rememberCoroutineScope()

    // Form state
    var productName by remember { mutableStateOf("") }
    var productPrice by remember { mutableStateOf("") }
    var productDescription by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("") }
    var productSize by remember { mutableStateOf("") }
    var productCondition by remember { mutableStateOf("") }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }

    // UI state
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showCategoryDropdown by remember { mutableStateOf(false) }
    var showConditionDropdown by remember { mutableStateOf(false) }
    var showSizeDropdown by remember { mutableStateOf(false) }
    var uploadSuccess by remember { mutableStateOf(false) }

    // Permission state
    var hasStoragePermission by remember { mutableStateOf(false) }

    // Categories
    val categories = listOf(
        "Electronics", "Fashion", "Home & Garden", "Sports", "Books",
        "Automotive", "Health & Beauty", "Toys", "Music", "Other"
    )

    // Conditions
    val conditions = listOf("New", "Like New", "Good", "Fair", "Poor")

    // Sizes (for applicable items)
    val sizes = listOf("XS", "S", "M", "L", "XL", "XXL", "One Size", "Not Applicable")

    // Check permission on start
    LaunchedEffect(Unit) {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

        hasStoragePermission = ContextCompat.checkSelfPermission(
            context, permission
        ) == PackageManager.PERMISSION_GRANTED
    }

    // Auto-dismiss success message
    LaunchedEffect(uploadSuccess) {
        if (uploadSuccess) {
            delay(2000)
            navController.popBackStack()
        }
    }

    // Image picker launcher
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        selectedImageUri = uri
        if (uri != null) {
            errorMessage = null
            Log.d("SellScreen", "Image selected: $uri")
        }
    }

    // Permission launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasStoragePermission = isGranted
        if (isGranted) {
            imagePickerLauncher.launch("image/*")
        } else {
            Toast.makeText(context, "Permission is required to select images", Toast.LENGTH_LONG).show()
            errorMessage = "Permission denied. Please enable storage permission in settings to upload images."
        }
    }

    // Multiple permissions launcher for Android 13+
    val multiplePermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions.values.any { it }
        hasStoragePermission = granted
        if (granted) {
            imagePickerLauncher.launch("image/*")
        } else {
            Toast.makeText(context, "Permission is required to select images", Toast.LENGTH_LONG).show()
            errorMessage = "Permission denied. Please enable storage permission in settings to upload images."
        }
    }

    // Function to request appropriate permissions
    fun requestImagePermission() {
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> {
                multiplePermissionsLauncher.launch(
                    arrayOf(
                        Manifest.permission.READ_MEDIA_IMAGES,
                        Manifest.permission.READ_MEDIA_VIDEO
                    )
                )
            }
            else -> {
                permissionLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
        }
    }

    // Upload product function with improved error handling
    suspend fun uploadProduct() {
        try {
            if (currentUser == null) {
                errorMessage = "Please log in to sell products"
                return
            }

            Log.d("SellScreen", "Starting product upload")

            // Validate required fields
            when {
                productName.isBlank() -> {
                    errorMessage = "Product name is required"
                    return
                }
                productPrice.isBlank() -> {
                    errorMessage = "Price is required"
                    return
                }
                selectedCategory.isBlank() -> {
                    errorMessage = "Category is required"
                    return
                }
                selectedImageUri == null -> {
                    errorMessage = "Please select an image"
                    return
                }
            }

            val price = productPrice.toDoubleOrNull()
            if (price == null || price <= 0) {
                errorMessage = "Please enter a valid price greater than 0"
                return
            }

            isLoading = true
            errorMessage = null

            Log.d("SellScreen", "Validation passed, starting upload")

            // Create unique filename for image
            val timestamp = System.currentTimeMillis()
            val imageFileName = "product_${currentUser.uid}_${timestamp}.jpg"
            val imageRef = storage.reference.child("products/$imageFileName")

            Log.d("SellScreen", "Uploading image: $imageFileName")

            // Upload image
            val uploadTask = imageRef.putFile(selectedImageUri!!)
            val uploadResult = uploadTask.await()

            Log.d("SellScreen", "Image uploaded successfully")

            val downloadUrl = uploadResult.storage.downloadUrl.await()

            Log.d("SellScreen", "Got download URL: $downloadUrl")

            // Create product data
            val productId = database.reference.child("products").push().key ?: UUID.randomUUID().toString()
            val productData = hashMapOf(
                "id" to productId,
                "name" to productName.trim(),
                "price" to price,
                "description" to if (productDescription.isBlank()) "No description provided" else productDescription.trim(),
                "category" to selectedCategory,
                "size" to if (productSize.isBlank()) "Not specified" else productSize,
                "condition" to if (productCondition.isBlank()) "Not specified" else productCondition,
                "imageUrl" to downloadUrl.toString(),
                "sellerId" to currentUser.uid,
                "sellerName" to (currentUser.displayName ?: currentUser.email ?: "Unknown"),
                "sellerEmail" to (currentUser.email ?: ""),
                "isSold" to false,
                "isActive" to true,
                "dateAdded" to timestamp,
                "dateModified" to timestamp
            )

            Log.d("SellScreen", "Saving product data to database")

            // Save to database with better error handling
            try {
                database.reference.child("products").child(productId).setValue(productData).await()

                // Also add to user's products list for easier management
                database.reference
                    .child("users")
                    .child(currentUser.uid)
                    .child("products")
                    .child(productId)
                    .setValue(true)
                    .await()

                Log.d("SellScreen", "Product saved successfully")

                uploadSuccess = true
                Toast.makeText(context, "Product listed successfully!", Toast.LENGTH_LONG).show()

            } catch (dbException: Exception) {
                Log.e("SellScreen", "Database error", dbException)
                // Try to delete the uploaded image if database save fails
                try {
                    imageRef.delete().await()
                } catch (deleteException: Exception) {
                    Log.e("SellScreen", "Failed to cleanup image", deleteException)
                }
                throw dbException
            }

        } catch (e: Exception) {
            Log.e("SellScreen", "Error uploading product", e)
            errorMessage = when {
                e.message?.contains("network", ignoreCase = true) == true ->
                    "Network error. Please check your internet connection and try again."
                e.message?.contains("permission", ignoreCase = true) == true ->
                    "Permission error. Please check app permissions."
                e.message?.contains("storage", ignoreCase = true) == true ->
                    "Storage error. Please check your device storage."
                else -> "Failed to upload product: ${e.message ?: "Unknown error"}"
            }
        } finally {
            isLoading = false
        }
    }

    // Reset form function
    fun resetForm() {
        productName = ""
        productPrice = ""
        productDescription = ""
        selectedCategory = ""
        productSize = ""
        productCondition = ""
        selectedImageUri = null
        errorMessage = null
        uploadSuccess = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Sell Your Product",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            // Success Message
            if (uploadSuccess) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = "Success",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            "Product uploaded successfully! Redirecting...",
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Image Upload Section
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Product Image *",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(
                                2.dp,
                                if (selectedImageUri != null)
                                    MaterialTheme.colorScheme.primary
                                else
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                                RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                if (hasStoragePermission) {
                                    imagePickerLauncher.launch("image/*")
                                } else {
                                    requestImagePermission()
                                }
                            }
                            .background(MaterialTheme.colorScheme.surface),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selectedImageUri != null) {
                            AsyncImage(
                                model = selectedImageUri,
                                contentDescription = "Selected product image",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    Icons.Default.CameraAlt,
                                    contentDescription = "Upload image",
                                    modifier = Modifier.size(48.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    "Tap to upload image",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            // Product Details Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        "Product Details",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    // Product Name (Required)
                    OutlinedTextField(
                        value = productName,
                        onValueChange = {
                            productName = it
                            if (errorMessage?.contains("name", ignoreCase = true) == true) {
                                errorMessage = null
                            }
                        },
                        label = { Text("Product Name *") },
                        modifier = Modifier.fillMaxWidth(),
                        isError = productName.isBlank() && errorMessage != null,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                        )
                    )

                    // Price (Required)
                    OutlinedTextField(
                        value = productPrice,
                        onValueChange = {
                            productPrice = it
                            if (errorMessage?.contains("price", ignoreCase = true) == true) {
                                errorMessage = null
                            }
                        },
                        label = { Text("Price (KSh) *") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        isError = (productPrice.isBlank() || productPrice.toDoubleOrNull() == null) && errorMessage != null,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                        )
                    )

                    // Category Dropdown (Required)
                    ExposedDropdownMenuBox(
                        expanded = showCategoryDropdown,
                        onExpandedChange = { showCategoryDropdown = !showCategoryDropdown }
                    ) {
                        OutlinedTextField(
                            value = selectedCategory,
                            onValueChange = { },
                            readOnly = true,
                            label = { Text("Category *") },
                            trailingIcon = {
                                Icon(Icons.Default.ArrowDropDown, "Expand")
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(),
                            isError = selectedCategory.isBlank() && errorMessage != null,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        ExposedDropdownMenu(
                            expanded = showCategoryDropdown,
                            onDismissRequest = { showCategoryDropdown = false }
                        ) {
                            categories.forEach { category ->
                                DropdownMenuItem(
                                    text = { Text(category) },
                                    onClick = {
                                        selectedCategory = category
                                        showCategoryDropdown = false
                                        if (errorMessage?.contains("category", ignoreCase = true) == true) {
                                            errorMessage = null
                                        }
                                    }
                                )
                            }
                        }
                    }

                    // Condition Dropdown (Optional)
                    ExposedDropdownMenuBox(
                        expanded = showConditionDropdown,
                        onExpandedChange = { showConditionDropdown = !showConditionDropdown }
                    ) {
                        OutlinedTextField(
                            value = productCondition,
                            onValueChange = { },
                            readOnly = true,
                            label = { Text("Condition (Optional)") },
                            trailingIcon = {
                                Icon(Icons.Default.ArrowDropDown, "Expand")
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        ExposedDropdownMenu(
                            expanded = showConditionDropdown,
                            onDismissRequest = { showConditionDropdown = false }
                        ) {
                            conditions.forEach { condition ->
                                DropdownMenuItem(
                                    text = { Text(condition) },
                                    onClick = {
                                        productCondition = condition
                                        showConditionDropdown = false
                                    }
                                )
                            }
                        }
                    }

                    // Size Dropdown (Optional)
                    ExposedDropdownMenuBox(
                        expanded = showSizeDropdown,
                        onExpandedChange = { showSizeDropdown = !showSizeDropdown }
                    ) {
                        OutlinedTextField(
                            value = productSize,
                            onValueChange = { },
                            readOnly = true,
                            label = { Text("Size (Optional)") },
                            trailingIcon = {
                                Icon(Icons.Default.ArrowDropDown, "Expand")
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        ExposedDropdownMenu(
                            expanded = showSizeDropdown,
                            onDismissRequest = { showSizeDropdown = false }
                        ) {
                            sizes.forEach { size ->
                                DropdownMenuItem(
                                    text = { Text(size) },
                                    onClick = {
                                        productSize = size
                                        showSizeDropdown = false
                                    }
                                )
                            }
                        }
                    }

                    // Description (Optional)
                    OutlinedTextField(
                        value = productDescription,
                        onValueChange = { productDescription = it },
                        label = { Text("Description (Optional)") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        maxLines = 5,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                        )
                    )
                }
            }

            // Error Message
            errorMessage?.let { error ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = error,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { errorMessage = null }) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Close",
                                tint = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Reset Button
                OutlinedButton(
                    onClick = { resetForm() },
                    modifier = Modifier.weight(1f),
                    enabled = !isLoading
                ) {
                    Text("Reset")
                }

                // List Product Button
                Button(
                    onClick = {
                        coroutineScope.launch {
                            uploadProduct()
                        }
                    },
                    modifier = Modifier.weight(2f),
                    enabled = !isLoading && !uploadSuccess,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Uploading...")
                    } else {
                        Text(
                            "List Product",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Required fields note
            Text(
                "* Required fields",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}