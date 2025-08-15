package com.example.jijiexpress.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    modifier: Modifier = Modifier,
    navController: NavController,
    currentRoute: String,
    productId: String? = null
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val showBottomBar = currentRoute in listOf("home", "saved", "sell", "products", "profile")
    var errorState by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomNavItems.forEach { item ->
                        NavigationBarItem(
                            icon = { Icon(item.icon, contentDescription = item.label) },
                            label = { Text(item.label) },
                            selected = currentDestination?.route == item.route,
                            onClick = {
                                try {
                                    navController.navigate(item.route) {
                                        popUpTo(navController.graph.startDestinationId) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                } catch (_: Exception) {
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Navigation failed. Please try again.")
                                    }
                                }
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        },
        modifier = modifier
    ) { innerPadding ->
        if (errorState) {
            ErrorScreen(
                modifier = Modifier.padding(innerPadding),
                navController = navController,
                onRetry = {
                    try {
                        navController.navigate("home") {
                            popUpTo(0) { inclusive = true }
                        }
                        errorState = false
                    } catch (_: Exception) {
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar("Retry failed. Please try again.")
                        }
                    }
                }
            )
        } else {
            when (currentRoute) {
                "home" -> HomeScreen(navController, modifier = Modifier.padding(innerPadding))
                "saved" -> SavedScreen(navController, modifier = Modifier.padding(innerPadding))
                "sell" -> SellScreen(navController, modifier = Modifier.padding(innerPadding))
                "products" -> ProductListScreen(navController, modifier = Modifier.padding(innerPadding))
                "profile" -> ProfileScreen(navController, modifier = Modifier.padding(innerPadding))
                "payment" -> {
                    if (!productId.isNullOrEmpty()) {
                        PaymentScreen(navController, productId = productId, modifier = Modifier.padding(innerPadding))
                    } else {
                        ProductListScreen(navController, modifier = Modifier.padding(innerPadding))
                        LaunchedEffect(Unit) {
                            snackbarHostState.showSnackbar("Invalid product ID. Showing products.")
                        }
                    }
                }
                "forgotPassword" -> ForgotPasswordScreen(navController, modifier = Modifier.padding(innerPadding))
                else -> {
                    HomeScreen(navController, modifier = Modifier.padding(innerPadding))
                    LaunchedEffect(Unit) {
                        snackbarHostState.showSnackbar("Unknown route. Showing home.")
                    }
                }
            }
        }
    }
}

@Composable
private fun ErrorScreen(
    modifier: Modifier = Modifier,
    navController: NavController,
    onRetry: () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Something went wrong. Please try again.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.error
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onRetry) {
            Text("Try Again")
        }
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(
            onClick = {
                try {
                    navController.navigate("login") {
                        popUpTo(0) { inclusive = true }
                    }
                } catch (_: Exception) {
                    // Suppress error to prevent crash
                }
            }
        ) {
            Text("Back to Login")
        }
    }
}

data class BottomNavItem(
    val route: String,
    val icon: ImageVector,
    val label: String
)

val bottomNavItems = listOf(
    BottomNavItem("home", Icons.Default.Home, "Home"),
    BottomNavItem("saved", Icons.Default.Favorite, "Saved"),
    BottomNavItem("sell", Icons.Default.Add, "Sell"),
    BottomNavItem("products", Icons.Default.List, "Products"),
    BottomNavItem("message", Icons.Default.Message, "Message"),
    BottomNavItem("profile", Icons.Default.Person, "Profile")
)