package com.example.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.RxBlueBright
import com.example.ui.theme.RxNavyCardStart
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

private data class OnboardingSlide(
    @DrawableRes val imageRes: Int,
    val badge: String,
    val title: String,
    val description: String
)

@Composable
fun OnboardingScreen(
    onFinish: () -> Unit
) {
    val slides = remember {
        listOf(
            OnboardingSlide(
                imageRes = R.drawable.img_onboarding_oil_1798370779405,
                badge = "ORİJİNAL MƏHSULLAR",
                title = "Dəqiq seçilmiş mühərrik yağları və filtrlər",
                description = "Orijinallığı təsdiqlənən mühərrik yağları, transmissiya mayeləri və filtrləri bir toxunuşla sifariş edin."
            ),
            OnboardingSlide(
                imageRes = R.drawable.img_onboarding_garage_1798370779994,
                badge = "AĞILLI QARAJ",
                title = "Avtomobilinizə tam uyğun seçimlər",
                description = "Avtomobilinizi qaraja əlavə edin — uyğun yağları, özlülüyü və növbəti yağ dəyişimi vaxtını rahat izləyin."
            ),
            OnboardingSlide(
                imageRes = R.drawable.img_onboarding_service_1798370780628,
                badge = "SERVİS VƏ RX BONUS",
                title = "Növbəsiz servis və hər alışda bonus",
                description = "Filiallarımızda rahat vaxt rezerv edin, sifarişlərinizi canlı izləyin və alışlardan RX Bonus qazanın."
            )
        )
    }

    val pagerState = rememberPagerState(pageCount = { slides.size })
    val scope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage == slides.lastIndex
    val isInspection = LocalInspectionMode.current
    var isFinishing by remember { mutableStateOf(false) }

    val triggerFinish = {
        if (!isFinishing) {
            isFinishing = true
            onFinish()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(RxNavyCardStart)
            .testTag("onboarding_screen")
    ) {
        val bottomScrimHeight = (maxHeight * 0.54f).coerceIn(300.dp, 440.dp)
        val topScrimHeight = (maxHeight * 0.22f).coerceIn(130.dp, 190.dp)
        val titleSize = if (maxWidth < 360.dp) 23.sp else if (maxWidth >= 600.dp) 32.sp else 27.sp
        val titleLineHeight = if (maxWidth < 360.dp) 28.sp else if (maxWidth >= 600.dp) 38.sp else 32.sp
        // Full-screen swipeable images
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("onboarding_pager")
        ) { page ->
            val slide = slides[page]
            val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).absoluteValue
            val zoom = 1f + (pageOffset.coerceIn(0f, 1f) * 0.05f)
            val previewPainter = if (isInspection) painterResource(slide.imageRes) else null

            Box(modifier = Modifier.fillMaxSize()) {
                AsyncImage(
                    model = slide.imageRes,
                    contentDescription = slide.title,
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = zoom
                            scaleY = zoom
                        }
                )

                // Subtle top scrim so status bar icons, logo, and "Keç" remain crisp on bright images
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(topScrimHeight)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.58f),
                                    Color.Black.copy(alpha = 0.22f),
                                    Color.Transparent
                                )
                            )
                        )
                )

                // Deep navy bottom scrim for crisp typography & controls
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(bottomScrimHeight)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    RxNavyCardStart.copy(alpha = 0.72f),
                                    RxNavyCardStart.copy(alpha = 0.94f),
                                    RxNavyCardStart
                                )
                            )
                        )
                )
            }
        }

        // Top Bar: RX Auto logo on left, "Keç" button on top-right
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.rx_auto_logo),
                    contentDescription = "RX Auto loqosu",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(32.dp)
                )
                Text(
                    text = "RX AUTO",
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    letterSpacing = 0.8.sp,
                    color = Color.White
                )
            }

            Surface(
                onClick = triggerFinish,
                enabled = !isFinishing,
                shape = RoundedCornerShape(50),
                color = Color.Black.copy(alpha = 0.34f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.32f)),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("onboarding_skip_button")
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Keç",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }
        }

        // Bottom Content: slide copy, animated dots, primary action button
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 24.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            AnimatedContent(
                targetState = slides[pagerState.currentPage],
                transitionSpec = {
                    fadeIn(tween(260)) togetherWith fadeOut(tween(180))
                },
                label = "onboarding_text_transition"
            ) { activeSlide ->
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = RxBlueBright.copy(alpha = 0.28f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                    ) {
                        Text(
                            text = activeSlide.badge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.9.sp,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                    Text(
                        text = activeSlide.title,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = titleSize,
                        lineHeight = titleLineHeight,
                        color = Color.White
                    )
                    Text(
                        text = activeSlide.description,
                        style = MaterialTheme.typography.bodyLarge,
                        lineHeight = 23.sp,
                        color = Color.White.copy(alpha = 0.84f)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Page indicator dots
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    repeat(slides.size) { index ->
                        val selected = pagerState.currentPage == index
                        val dotWidth by animateDpAsState(
                            targetValue = if (selected) 26.dp else 8.dp,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "onboarding_dot_width"
                        )
                        val dotColor by animateColorAsState(
                            targetValue = if (selected) RxBlueBright else Color.White.copy(alpha = 0.38f),
                            label = "onboarding_dot_color"
                        )
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(dotWidth)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    }
                }

                Button(
                    onClick = {
                        if (isLastPage) {
                            triggerFinish()
                        } else {
                            scope.launch {
                                pagerState.animateScrollToPage(
                                    page = pagerState.currentPage + 1,
                                    animationSpec = tween(durationMillis = 360)
                                )
                            }
                        }
                    },
                    enabled = !isFinishing,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RxBlueBright,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .height(52.dp)
                        .testTag(if (isLastPage) "onboarding_start_button" else "onboarding_next_button")
                ) {
                    Text(
                        text = if (isLastPage) "Başla" else "Növbəti",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
