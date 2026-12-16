package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.Navy800
import com.example.ui.theme.Navy900
import com.example.ui.theme.Navy950
import com.example.ui.theme.Turquoise400
import com.example.ui.theme.Turquoise500
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SplashIntroScreen(
    autoAdvanceOnFirstLaunch: Boolean,
    onContinue: () -> Unit
) {
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        appeared = true
        if (autoAdvanceOnFirstLaunch) {
            delay(3200)
            onContinue()
        }
    }

    val logoScale by animateFloatAsState(
        targetValue = if (appeared) 1f else 0.78f,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "logoScale"
    )
    val logoAlpha by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(durationMillis = 700),
        label = "logoAlpha"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "clockHands")
    val minuteSweep by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "minuteHand"
    )
    val hourSweep by infiniteTransition.animateFloat(
        initialValue = 300f,
        targetValue = 660f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 36000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "hourHand"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Navy950, Navy900, Navy800)
                )
            )
            .safeDrawingPadding()
            .padding(24.dp)
            .testTag("splash_intro_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .scale(logoScale)
                    .alpha(logoAlpha),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(32.dp),
                    color = Color.White.copy(alpha = 0.08f),
                    modifier = Modifier.size(124.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(14.dp)) {
                        Image(
                            painter = painterResource(id = R.drawable.karban_launcher_icon_1797406709268),
                            contentDescription = "لوگوی کاربان",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(22.dp))
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Animated Analog Clock
            Canvas(
                modifier = Modifier
                    .size(88.dp)
                    .alpha(logoAlpha)
            ) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = size.minDimension / 2f - 4.dp.toPx()

                drawCircle(
                    color = Turquoise500.copy(alpha = 0.16f),
                    radius = radius,
                    center = center
                )
                drawCircle(
                    color = Turquoise400,
                    radius = radius,
                    center = center,
                    style = Stroke(width = 2.5.dp.toPx())
                )

                // 12 dial hour ticks
                for (i in 0 until 12) {
                    val angleRad = Math.toRadians((i * 30 - 90).toDouble())
                    val outer = radius - 4.dp.toPx()
                    val inner = radius - if (i % 3 == 0) 10.dp.toPx() else 7.dp.toPx()
                    drawLine(
                        color = Color.White.copy(alpha = if (i % 3 == 0) 0.9f else 0.45f),
                        start = Offset(
                            center.x + (cos(angleRad) * inner).toFloat(),
                            center.y + (sin(angleRad) * inner).toFloat()
                        ),
                        end = Offset(
                            center.x + (cos(angleRad) * outer).toFloat(),
                            center.y + (sin(angleRad) * outer).toFloat()
                        ),
                        strokeWidth = if (i % 3 == 0) 2.dp.toPx() else 1.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Hour hand
                val hourRad = Math.toRadians((hourSweep - 90f).toDouble())
                drawLine(
                    color = Color.White,
                    start = center,
                    end = Offset(
                        center.x + (cos(hourRad) * radius * 0.48f).toFloat(),
                        center.y + (sin(hourRad) * radius * 0.48f).toFloat()
                    ),
                    strokeWidth = 3.5.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Minute hand
                val minRad = Math.toRadians((minuteSweep - 90f).toDouble())
                drawLine(
                    color = Turquoise400,
                    start = center,
                    end = Offset(
                        center.x + (cos(minRad) * radius * 0.72f).toFloat(),
                        center.y + (sin(minRad) * radius * 0.72f).toFloat()
                    ),
                    strokeWidth = 2.5.dp.toPx(),
                    cap = StrokeCap.Round
                )

                drawCircle(color = Color.White, radius = 3.5.dp.toPx(), center = center)
            }

            Spacer(modifier = Modifier.height(24.dp))

            AnimatedVisibility(
                visible = appeared,
                enter = fadeIn(tween(700, delayMillis = 200)) + slideInVertically(
                    animationSpec = tween(700, delayMillis = 200),
                    initialOffsetY = { it / 3 }
                )
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "کاربان",
                        style = MaterialTheme.typography.displayLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "دستیار شخصی مدیریت حضور، ساعات کاری، تقویم شمسی و اوقات شرعی",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = Color.White.copy(alpha = 0.1f),
                        shape = CircleShape
                    ) {
                        Text(
                            text = "کاملاً آفلاین و خصوصی روی دستگاه شما",
                            style = MaterialTheme.typography.labelMedium,
                            color = Turquoise400,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "سازنده: جابر وجدانی",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.78f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("splash_developer_credit")
                    )
                    Spacer(modifier = Modifier.height(28.dp))
                    Button(
                        onClick = onContinue,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Turquoise500,
                            contentColor = Navy950
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("splash_enter_button")
                    ) {
                        Text(
                            text = "ورود به کاربان",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
