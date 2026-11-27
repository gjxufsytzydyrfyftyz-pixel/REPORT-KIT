package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.StaticSplashStyle
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpaceGroteskFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@Composable
fun ReportKitSplashScreen(
    animationEnabled: Boolean,
    staticStyle: StaticSplashStyle,
    onSplashFinished: () -> Unit
) {
    if (animationEnabled) {
        AnimatedSplashContent(onSplashFinished = onSplashFinished)
    } else {
        StaticSplashContent(
            style = staticStyle,
            onSplashFinished = onSplashFinished
        )
    }
}

@Composable
private fun AnimatedSplashContent(onSplashFinished: () -> Unit) {
    var showLogoPhase by remember { mutableStateOf(false) }
    val preRevealAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.72f) }
    val logoAlpha = remember { Animatable(0f) }
    val titleAlpha = remember { Animatable(0f) }
    val exitAlpha = remember { Animatable(1f) }

    val pulseTransition = rememberInfiniteTransition(label = "cyan_glow")
    val glowAlpha by pulseTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_alpha"
    )

    LaunchedEffect(Unit) {
        // Phase 1: "REPORT KIT" sleek fade-in on pure #000000 (0.0s - 0.9s)
        preRevealAlpha.animateTo(0.85f, tween(450))
        delay(350)
        preRevealAlpha.animateTo(0f, tween(200))

        // Phase 2: Monkey Group logo spring + ReportKit branding (0.9s - 2.7s)
        showLogoPhase = true
        logoAlpha.animateTo(1f, tween(280))
        logoScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessLow
            )
        )
        titleAlpha.animateTo(1f, tween(350))
        delay(1250)

        // Phase 3: Clean fade-out into Vault (~3.0s total)
        exitAlpha.animateTo(0f, tween(260))
        onSplashFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AmoledBlack)
            .alpha(exitAlpha.value)
            .systemBarsPadding()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { if (showLogoPhase) onSplashFinished() }
            )
            .testTag("splash_screen_animated"),
        contentAlignment = Alignment.Center
    ) {
        if (!showLogoPhase) {
            Text(
                text = "REPORT KIT",
                fontFamily = SpaceGroteskFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 26.sp,
                letterSpacing = 7.sp,
                color = TextSecondary.copy(alpha = preRevealAlpha.value)
            )
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(168.dp)
                            .scale(logoScale.value)
                            .background(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        CyanAccent.copy(alpha = glowAlpha * 0.45f),
                                        Color.Transparent
                                    )
                                ),
                                shape = CircleShape
                            )
                    )
                    Image(
                        painter = painterResource(id = R.drawable.monkey_logo),
                        contentDescription = "Monkey Group ReportKit Logo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(134.dp)
                            .scale(logoScale.value)
                            .alpha(logoAlpha.value)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "ReportKit",
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 32.sp,
                    letterSpacing = (-0.5).sp,
                    color = TextPrimary.copy(alpha = titleAlpha.value)
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "by Monkey Group",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    letterSpacing = 0.8.sp,
                    color = TextSecondary.copy(alpha = titleAlpha.value)
                )
            }
        }

        Text(
            text = "100% OFFLINE SANDBOX",
            fontFamily = JetBrainsMonoFamily,
            fontSize = 10.sp,
            letterSpacing = 1.6.sp,
            color = TextMuted.copy(alpha = 0.7f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 28.dp)
        )
    }
}

@Composable
private fun StaticSplashContent(
    style: StaticSplashStyle,
    onSplashFinished: () -> Unit
) {
    LaunchedEffect(style) {
        delay(950)
        onSplashFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AmoledBlack)
            .systemBarsPadding()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onSplashFinished
            )
            .testTag("splash_screen_static"),
        contentAlignment = Alignment.Center
    ) {
        when (style) {
            StaticSplashStyle.MONKEY_LOGO -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.monkey_logo),
                        contentDescription = "Monkey Group Logo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(136.dp)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Monkey Group",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextSecondary
                    )
                }
            }

            StaticSplashStyle.MADE_BY_MONKEY -> {
                Text(
                    text = "Made by Monkey",
                    fontFamily = SpaceGroteskFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 24.sp,
                    letterSpacing = 0.8.sp,
                    color = TextPrimary,
                    modifier = Modifier.testTag("made_by_monkey_text")
                )
            }
        }
    }
}
