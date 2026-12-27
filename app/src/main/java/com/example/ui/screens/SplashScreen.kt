package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.RxRed
import com.example.ui.theme.RxRedBright
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.SplashBottomSoft
import com.example.ui.theme.SplashPremiumWhite
import com.example.ui.theme.SplashSubtitleInk
import com.example.ui.theme.SplashTitleInk
import com.example.ui.theme.SplashTopHighlight
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun PremiumSplashScreen(
    onFinished: () -> Unit
) {
    val logoAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.96f) }
    val lineProgress = remember { Animatable(0f) }
    val textAlpha = remember { Animatable(0f) }
    val textOffsetY = remember { Animatable(10f) }

    LaunchedEffect(Unit) {
        // Stage 1: Soft fade-in + subtle micro-settle for the original RX AUTO emblem
        launch {
            logoAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
            )
        }
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing)
            )
        }
        // Stage 2: Precision thin orange hairline unfolds gracefully from center
        delay(200L)
        launch {
            lineProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
            )
        }
        // Stage 3: Brand wordmark and tagline fade into place with subtle lift
        delay(150L)
        launch {
            textAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 460, easing = FastOutSlowInEasing)
            )
        }
        launch {
            textOffsetY.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
            )
        }
        // Brief settle so the reveal feels intentional without artificial waiting
        delay(720L)
        onFinished()
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        SplashTopHighlight,
                        SplashPremiumWhite,
                        SplashBottomSoft
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        val isWide = maxWidth >= 600.dp
        val logoSize = if (isWide) 204.dp else 158.dp
        val lineMaxWidth = if (isWide) 108.dp else 86.dp

        Column(
            modifier = Modifier.padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Original untouched RX AUTO logo asset
            Image(
                painter = painterResource(id = R.drawable.rx_auto_logo),
                contentDescription = stringResource(id = R.string.splash_logo_cd),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(logoSize)
                    .graphicsLayer {
                        alpha = logoAlpha.value
                        scaleX = logoScale.value
                        scaleY = logoScale.value
                    }
                    .testTag("splash_logo")
            )

            Spacer(modifier = Modifier.height(if (isWide) 32.dp else 26.dp))

            // Thin orange precision accent hairline expanding from center outward
            Box(
                modifier = Modifier
                    .width(lineMaxWidth * lineProgress.value)
                    .height(2.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                RxRed.copy(alpha = 0.72f),
                                RxRed,
                                RxRedBright,
                                RxRed,
                                RxRed.copy(alpha = 0.72f)
                            )
                        )
                    )
                    .testTag("splash_accent_line")
            )

            Spacer(modifier = Modifier.height(if (isWide) 24.dp else 20.dp))

            // Brand wordmark & refined slogan
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.graphicsLayer {
                    alpha = textAlpha.value
                    translationY = textOffsetY.value * density
                }
            ) {
                Text(
                    text = stringResource(id = R.string.splash_brand_title),
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = if (isWide) 30.sp else 26.sp,
                    letterSpacing = 5.sp,
                    color = SplashTitleInk,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("splash_brand_title")
                )
                Text(
                    text = stringResource(id = R.string.splash_tagline),
                    fontFamily = InterFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = if (isWide) 15.sp else 13.5.sp,
                    letterSpacing = 0.4.sp,
                    color = SplashSubtitleInk,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("splash_tagline")
                )
            }
        }
    }
}
