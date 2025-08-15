package com.example.jijiexpress.navigation

import android.graphics.drawable.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List

import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ProductionQuantityLimits
import androidx.compose.ui.graphics.vector.ImageVector

sealed class BottomNavItem(val route: String, val label: String, val icon: ImageVector) {
    object Home : BottomNavItem("home", "Home", Icons.Default.Home)
    object Saved : BottomNavItem("saved", "Saved", Icons.Default.Favorite)
    object Sell : BottomNavItem("sell", "Sell", Icons.Default.AddCircle)
    object Messages : BottomNavItem("messages", "Messages", Icons.Default.Message)
    object Profile : BottomNavItem("profile", "Profile", Icons.Default.Person)
    object Products : BottomNavItem("products", "Products", Icons.Default.ProductionQuantityLimits) // Added
}

