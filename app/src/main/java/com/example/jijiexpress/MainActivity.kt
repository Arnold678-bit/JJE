package com.example.jijiexpress

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.jijiexpress.screens.*
import com.example.jijiexpress.ui.theme.JijiExpressTheme
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FirebaseApp.initializeApp(this)
        setContent {
            JijiExpressTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    var isLoading by remember { mutableStateOf(true) }

    // Initialize Firebase and check auth state
    LaunchedEffect(Unit) {
        try {
            delay(500) // Ensure Firebase is initialized
            val auth = FirebaseAuth.getInstance()
            auth.currentUser // Trigger auth state check
        } catch (_: Exception) {
            // Log error if needed, but proceed to login
        } finally {
            isLoading = false
        }
    }

    // Show loading screen during initialization
    if (isLoading) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    NavHost(
        navController = navController,
        startDestination = "login" // Always start at login
    ) {
        // Authentication screens
        composable("login") {
            LoginScreen(navController)
        }
        composable("signup") {
            SignUpScreen(navController, Modifier)
        }
        composable("forgotPassword") {
            ForgotPasswordScreen(navController, Modifier)
        }

        // Main app screens with bottom navigation
        composable("home") {
            MainScreen(Modifier, navController, "home")
        }
        composable("saved") {
            MainScreen(Modifier, navController, "saved")
        }
        composable("sell") {
            MainScreen(Modifier, navController, "sell")
        }
        composable("products") {
            MainScreen(Modifier, navController, "products")
        }
        composable("profile") {
            MainScreen(Modifier, navController, "profile")
        }

        // Messages screens
        composable("messages") {
            MessagesScreen(navController)
        }
        composable(
            route = "messages/{productId}/{currentUserId}/{otherUserId}/{otherUserName}",
            arguments = listOf(
                navArgument("productId") { type = NavType.StringType },
                navArgument("currentUserId") { type = NavType.StringType },
                navArgument("otherUserId") { type = NavType.StringType },
                navArgument("otherUserName") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val productId = backStackEntry.arguments?.getString("productId") ?: ""
            val currentUserId = backStackEntry.arguments?.getString("currentUserId") ?: ""
            val otherUserId = backStackEntry.arguments?.getString("otherUserId") ?: ""
            val otherUserName = backStackEntry.arguments?.getString("otherUserName") ?: "User"

            MessagesScreen(
                navController = navController,
                productId = productId,
                currentUserId = currentUserId,
                otherUserId = otherUserId,
                otherUserName = otherUserName
            )
        }

        // Payment screen
        composable(
            route = "payment/{productId}",
            arguments = listOf(navArgument("productId") { type = NavType.StringType })
        ) { backStackEntry ->
            val productId = backStackEntry.arguments?.getString("productId") ?: ""
            MainScreen(Modifier, navController, "payment", productId)
        }
    }
}