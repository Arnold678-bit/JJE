package com.example.jijiexpress.screens.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun LoginLoadingAnimation(
    modifier: Modifier = Modifier,
    isVisible: Boolean = true,
    onAnimationComplete: () -> Unit = {}
) {
    var currentStep by remember { mutableIntStateOf(0) }
    var statusText by remember { mutableStateOf("Authenticating your account...") }

    val statusMessages = listOf(
        "Authenticating your account...",
        "Verifying credentials...",
        "Loading user data...",
        "Welcome back!"
    )

    // Animation for each circle
    val animationSpecs = (0..2).map {
        remember { Animatable(0f) }
    }

    // Scale animation for active circle
    val scaleAnimations = (0..2).map {
        remember { Animatable(1f) }
    }

    // Start animation sequence
    LaunchedEffect(isVisible) {
        if (isVisible) {
            currentStep = 0
            statusText = statusMessages[0]

            // Reset all animations
            animationSpecs.forEach { it.snapTo(0f) }
            scaleAnimations.forEach { it.snapTo(1f) }

            // Animate each circle in sequence
            for (step in 0..2) {
                currentStep = step
                statusText = statusMessages[step + 1]

                // Start the current circle animation
                launch {
                    animationSpecs[step].animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 800, easing = EaseInOutCubic)
                    )
                }

                // Scale effect for active circle
                launch {
                    scaleAnimations[step].animateTo(
                        targetValue = 1.3f,
                        animationSpec = tween(durationMillis = 400, easing = EaseInOutCubic)
                    )
                    delay(400)
                    scaleAnimations[step].animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 400, easing = EaseInOutCubic)
                    )
                }

                delay(1000) // Wait before next circle
            }

            // Complete animation
            delay(500)
            onAnimationComplete()
        }
    }

    if (isVisible) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = modifier
        ) {
            // Three circles
            Row(
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 16.dp)
            ) {
                repeat(3) { index ->
                    CircleIndicator(
                        progress = animationSpecs[index].value,
                        scale = scaleAnimations[index].value,
                        isActive = currentStep == index,
                        isCompleted = currentStep > index
                    )
                }
            }

            // Status text
            Text(
                text = statusText,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Normal,
                modifier = Modifier.padding(top = 16.dp)
            )
        }
    }
}

@Composable
private fun CircleIndicator(
    progress: Float,
    scale: Float,
    isActive: Boolean,
    isCompleted: Boolean
) {
    val color = when {
        isCompleted -> Color(0xFF2196F3) // Blue for completed
        isActive -> Color(0xFF4CAF50) // Green for active
        else -> Color.White.copy(alpha = 0.3f) // Transparent white for waiting
    }

    Canvas(
        modifier = Modifier.size(20.dp)
    ) {
        val radius = size.minDimension / 2 * scale
        val center = Offset(size.width / 2, size.height / 2)

        // Draw circle with glow effect for active/completed states
        if (isActive || isCompleted) {
            // Glow effect
            drawCircle(
                color = color.copy(alpha = 0.3f),
                radius = radius * 1.5f,
                center = center
            )
        }

        // Main circle
        drawCircle(
            color = color,
            radius = radius,
            center = center
        )
    }
}