// ✅ PaymentScreen.kt with Firebase update to mark product as sold
package com.example.jijiexpress.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.jijiexpress.data.services.FirebaseService
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.launch

@Composable
fun PaymentScreen( navController: NavController,
                   modifier: Modifier = Modifier  , productId: String) {
    val database = FirebaseDatabase.getInstance()
    val coroutineScope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF00A300))
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Confirm Payment for Product ID: $productId", color = Color.White)
        if (error != null) Text(error!!, color = Color.Red)

        Button(
            onClick = {
                isLoading = true
                coroutineScope.launch {
                    val productRef = database.reference.child("products").child(productId)

                    // ✅ Mark product as sold
                    productRef.child("isSold").setValue(true)

                    // ✅ Log sale
                    val sale = mapOf(
                        "productId" to productId,
                        "buyerId" to FirebaseService.getCurrentUserId(),
                        "timestamp" to System.currentTimeMillis()
                    )
                    database.reference.child("sales").push().setValue(sale)

                    isLoading = false
                    navController.navigate("main") {
                        popUpTo("main") { inclusive = true }
                    }
                }
            },
            enabled = !isLoading,
            modifier = Modifier.padding(top = 16.dp)
        ) {
            if (isLoading) Text("Processing...")
            else Text("Confirm Purchase", color = Color.White)
        }
    }
}
