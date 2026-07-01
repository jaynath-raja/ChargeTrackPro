package com.example.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onSplashFinished: () -> Unit) {
    val scaleAnim = remember { Animatable(0.3f) }
    val alphaAnim = remember { Animatable(0.0f) }

    LaunchedEffect(Unit) {
        // Parallel launch for entrance scale & alpha slide-in
        scaleAnim.animateTo(
            targetValue = 1.0f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow
            )
        )
    }

    LaunchedEffect(Unit) {
        alphaAnim.animateTo(
            targetValue = 1.0f,
            animationSpec = tween(1200)
        )
        delay(1800) // Beautiful delay
        onSplashFinished()
    }

    // Modern Red/White dynamic gradient backdrop
    val bgModifier = Modifier
        .fillMaxSize()
        .background(
            Brush.verticalGradient(
                colors = listOf(
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                    MaterialTheme.colorScheme.background
                )
            )
        )
        .testTag("splash_screen_root")

    Box(
        modifier = bgModifier,
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Drawn custom charger symbol
            val animatedPulse = rememberInfiniteTransition(label = "pulse")
            val pulsingScale = animatedPulse.animateFloat(
                initialValue = 0.9f,
                targetValue = 1.15f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1000, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "scale"
            )

            Box(
                modifier = Modifier
                    .size(160.dp)
                    .testTag("splash_logo"),
                contentAlignment = Alignment.Center
            ) {
                // Circle backdrop path
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val radius = size.minDimension / 2.5f * pulsingScale.value
                    drawCircle(
                        color = Color(0xFFD32F2F).copy(alpha = 0.12f),
                        radius = radius * 1.3f
                    )
                    drawCircle(
                        color = Color(0xFFD32F2F),
                        radius = radius,
                        style = Stroke(width = 6.dp.toPx())
                    )

                    // Draw lightning bolt
                    val boltPath = Path().apply {
                        moveTo(size.width * 0.52f, size.height * 0.28f)
                        lineTo(size.width * 0.35f, size.height * 0.52f)
                        lineTo(size.width * 0.48f, size.height * 0.52f)
                        lineTo(size.width * 0.44f, size.height * 0.72f)
                        lineTo(size.width * 0.65f, size.height * 0.48f)
                        lineTo(size.width * 0.52f, size.height * 0.48f)
                        close()
                    }
                    drawPath(
                        path = boltPath,
                        color = Color(0xFFD32F2F)
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            Text(
                text = "ChargeTrack Pro",
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFFD32F2F),
                letterSpacing = 1.5.sp,
                fontFamily = FontFamily.SansSerif,
                modifier = Modifier.testTag("splash_app_title")
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "PERSISTENT CHARGING ANALYTICS",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                letterSpacing = 2.sp
            )
        }

        // Subtext bottom branding
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 36.dp)
        ) {
            Text(
                text = "SECURE LOCAL ENGINE • NO DATA SHARING",
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f),
                letterSpacing = 1.sp
            )
        }
    }
}
