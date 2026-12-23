package com.adam.android

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun AdamIntro() {
    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(150)
        revealed = true
    }
    val appear by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(700),
        label = "introAppear"
    )
    val pulse by rememberInfiniteTransition(label = "introPulse").animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val rotation by rememberInfiniteTransition(label = "introRotation").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(24000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AdamBackground)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Gold.copy(alpha = 0.55f),
                        Gold.copy(alpha = 0.18f),
                        Color.Transparent
                    ),
                    center = Offset(size.width / 2f, size.height * 0.34f),
                    radius = size.width * 0.95f
                )
            )
            for (i in 1..4) {
                drawCircle(
                    color = Gold.copy(alpha = 0.06f),
                    radius = size.width * (0.14f + 0.09f * i),
                    center = Offset(size.width / 2f, size.height * 0.34f),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(contentAlignment = Alignment.Center) {
                Canvas(
                    modifier = Modifier
                        .graphicsLayer {
                            alpha = appear
                            scaleX = pulse
                            scaleY = pulse
                        }
                        .width(220.dp)
                        .height(220.dp)
                ) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val side = size.minDimension * 0.58f
                    val topLeft = Offset(cx - side / 2f, cy - side / 2f)

                    rotate(rotation, pivot = Offset(cx, cy)) {
                        drawRect(
                            color = Gold.copy(alpha = 0.85f),
                            topLeft = topLeft,
                            size = Size(side, side),
                            style = Stroke(width = 2.5f)
                        )
                    }
                    rotate(rotation + 45f, pivot = Offset(cx, cy)) {
                        drawRect(
                            color = Gold.copy(alpha = 0.85f),
                            topLeft = topLeft,
                            size = Size(side, side),
                            style = Stroke(width = 2.5f)
                        )
                    }

                    val r = size.minDimension * 0.20f
                    val outer = Path().apply {
                        addOval(Rect(cx - r, cy - r, cx + r, cy + r))
                    }
                    val cut = Path().apply {
                        addOval(
                            Rect(
                                cx - r * 0.44f,
                                cy - r * 0.94f,
                                cx + r * 1.20f,
                                cy + r * 0.70f
                            )
                        )
                    }
                    val crescent = Path().apply {
                        op(outer, cut, PathOperation.Difference)
                    }
                    drawPath(crescent, Gold)

                    val star = Path()
                    val sc = Offset(cx + r * 0.65f, cy - r * 0.55f)
                    val sr = r * 0.20f
                    for (i in 0 until 16) {
                        val rr = if (i % 2 == 0) sr else sr * 0.36f
                        val a = -Math.PI / 2 + i * Math.PI / 8
                        val x = sc.x + (Math.cos(a) * rr).toFloat()
                        val y = sc.y + (Math.sin(a) * rr).toFloat()
                        if (i == 0) star.moveTo(x, y) else star.lineTo(x, y)
                    }
                    star.close()
                    drawPath(star, Gold)
                }
            }

            Spacer(Modifier.height(12.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer { alpha = appear }
            ) {
                Text(
                    text = "АДАМ",
                    color = Gold,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 10.sp
                )
                Spacer(Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Gold.copy(alpha = 0.12f))
                        .padding(horizontal = 16.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = "ИИ-ПОМОЩНИК",
                        color = Gold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 2.sp
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "намаз · хадисы · тасбих",
                    color = AdamText.copy(alpha = 0.6f),
                    fontSize = 14.sp,
                    letterSpacing = 0.5.sp
                )
            }
        }
    }
}
