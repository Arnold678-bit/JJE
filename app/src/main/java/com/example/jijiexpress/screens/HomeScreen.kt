package com.example.jijiexpress.screens

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.jijiexpress.data.model.Product
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
navController: NavController,
modifier: Modifier = Modifier  ) {
    val auth = FirebaseAuth.getInstance()
    val currentUserId = auth.currentUser?.uid ?: ""
    val database = FirebaseDatabase.getInstance()
    val products = remember { mutableStateListOf<Product>() }
    val savedItems = remember { mutableStateListOf<String>() }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    val coroutineScope = rememberCoroutineScope()

    // Check authentication status
    LaunchedEffect(Unit) {
        val currentUser = auth.currentUser
        if (currentUser != null) {
            Log.d("HomeScreen", "User authenticated: ${currentUser.uid}")
        } else {
            Log.d("HomeScreen", "No user authenticated")
            errorMessage = "Please log in to access all features"
        }
    }

    // Load products
    LaunchedEffect(Unit) {
        database.reference
            .child("products")
            .addValueEventListener(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    products.clear()
                    snapshot.children.forEach { data ->
                        val product = data.getValue(Product::class.java)?.copy(id = data.key ?: "")
                        product?.let { if (!it.isSold) products.add(it) }
                    }
                    isLoading = false
                }

                override fun onCancelled(error: DatabaseError) {
                    errorMessage = error.message
                    isLoading = false
                }
            })
    }

    // Load saved items - Updated path to match Firebase rules
    LaunchedEffect(currentUserId) {
        if (currentUserId.isNotEmpty()) {
            database.reference
                .child("savedItems")  // Changed from "users/.../saved" to "savedItems"
                .child(currentUserId)
                .addValueEventListener(object : ValueEventListener {
                    override fun onDataChange(snapshot: DataSnapshot) {
                        savedItems.clear()
                        snapshot.children.forEach { savedItems.add(it.key ?: "") }
                    }

                    override fun onCancelled(error: DatabaseError) {
                        Log.e("HomeScreen", "Failed to load saved items: ${error.message}")
                        errorMessage = "Failed to load saved items: ${error.message}"
                    }
                })
        }
    }

    // Function to toggle save status - Updated with better error handling
    fun toggleSave(product: Product) {
        coroutineScope.launch {
            if (currentUserId.isEmpty()) {
                errorMessage = "Please log in to save items"
                return@launch
            }

            try {
                // Updated path to match Firebase rules
                val savedRef = database.reference
                    .child("savedItems")  // Changed from "users/.../saved" to "savedItems"
                    .child(currentUserId)
                    .child(product.id)

                if (savedItems.contains(product.id)) {
                    savedRef.removeValue()
                        .addOnSuccessListener {
                            Log.d("HomeScreen", "Item removed from saved successfully")
                        }
                        .addOnFailureListener { exception ->
                            Log.e("HomeScreen", "Failed to remove saved item", exception)
                            errorMessage = "Failed to remove item: ${exception.message}"
                        }
                } else {
                    // Store just the product ID as per your rules validation
                    savedRef.setValue(product.id)
                        .addOnSuccessListener {
                            Log.d("HomeScreen", "Item saved successfully")
                        }
                        .addOnFailureListener { exception ->
                            Log.e("HomeScreen", "Failed to save item", exception)
                            errorMessage = "Failed to save item: ${exception.message}"
                        }
                }
            } catch (e: Exception) {
                Log.e("HomeScreen", "Error in toggleSave", e)
                errorMessage = "Error: ${e.message}"
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("JijiExpress", fontWeight = FontWeight.Bold) }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp)
        ) {
            when {
                isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
                errorMessage != null -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Error: $errorMessage",
                                color = MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(onClick = {
                                isLoading = true
                                errorMessage = null
                            }) {
                                Text("Retry")
                            }
                        }
                    }
                }
                products.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Card(
                            modifier = Modifier.padding(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "No products available",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Be the first to sell something!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.Gray
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(onClick = { navController.navigate("sell") }) {
                                    Text("Sell a Product")
                                }
                            }
                        }
                    }
                }
                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(products, key = { it.id }) { product ->
                            ProductItem(
                                product = product,
                                isSaved = savedItems.contains(product.id),
                                onSaveClick = { toggleSave(product) },
                                onClick = {
                                    if (currentUserId.isNotEmpty()) {
                                        navController.navigate(
                                            "messages/${product.id}/$currentUserId/${product.sellerId}/${product.sellerName}"
                                        )
                                    } else {
                                        errorMessage = "Please log in to message the seller"
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProductItem(
    product: Product,
    isSaved: Boolean,
    onSaveClick: () -> Unit,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Text(
                text = product.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "KSh ${String.format("%.2f", product.price)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = product.description,
                style = MaterialTheme.typography.bodySmall,
                color = Color.Gray,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = product.sellerName,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
                IconButton(onClick = onSaveClick) {
                    Icon(
                        imageVector = if (isSaved) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = if (isSaved) "Unsave" else "Save",
                        tint = if (isSaved) Color.Red else Color.Gray
                    )
                }
            }
        }
    }
}