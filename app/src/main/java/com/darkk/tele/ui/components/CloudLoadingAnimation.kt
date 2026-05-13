package com.darkk.tele.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import com.darkk.tele.ui.theme.Blue

@Composable
fun CloudLoadingAnimation() {
    val transition = rememberInfiniteTransition(label = "cloud")
    
    // Cloud gentle pulse
    val cloudScale by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cloudScale"
    )
    
    val cloudAlpha by transition.animateFloat(
        initialValue = 0.7f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cloudAlpha"
    )

    // Paper plane flies diagonally up-right and fades out, like Telegram's send animation.
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "progress"
    )

    // Fly up and right (from center to +X, -Y)
    val distance = progress * 250f
    val planeX = distance * kotlin.math.cos(Math.toRadians(-45.0)).toFloat()
    val planeY = distance * kotlin.math.sin(Math.toRadians(-45.0)).toFloat()
    
    // Fade out as it flies away
    val planeIconAlpha = if (progress > 0.5f) 1f - ((progress - 0.5f) / 0.5f) else 1f

    // Fixed tilt exactly like Telegram icon
    val planeRotation = -45f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(180.dp)
            ) {
                // Cloud icon with pulse
                Icon(
                    Icons.Rounded.Cloud,
                    contentDescription = "Loading",
                    tint = Blue.copy(alpha = cloudAlpha),
                    modifier = Modifier
                        .size(150.dp)
                        .scale(cloudScale)
                )
                // White circle stays centered on the cloud
                Box(
                    modifier = Modifier
                        .size(55.dp)
                        .background(Color.White, shape = androidx.compose.foundation.shape.CircleShape),
                    contentAlignment = Alignment.Center
                ) {}
                // Paper plane flies around in orbit, always returns to center
                Icon(
                    Icons.Rounded.Send,
                    contentDescription = null,
                    tint = Blue,
                    modifier = Modifier
                        .size(30.dp)
                        .graphicsLayer(
                            translationX = planeX,
                            translationY = planeY,
                            rotationZ = planeRotation,
                            alpha = planeIconAlpha
                        )
                )
            }
            Spacer(Modifier.height(28.dp))
            Text(
                "Loading your cloud...",
                color = Blue,
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}
