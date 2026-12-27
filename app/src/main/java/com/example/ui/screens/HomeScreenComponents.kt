package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.OilBarrel
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.AppLanguage
import com.example.core.RxStrings
import com.example.data.BookingStatus
import com.example.data.Branch
import com.example.data.Campaign
import com.example.data.CompatibilityLevel
import com.example.data.MaintenanceReminder
import com.example.data.Order
import com.example.data.OrderStatus
import com.example.data.Product
import com.example.data.ProductStatus
import com.example.data.ServiceBooking
import com.example.data.UserProfile
import com.example.data.Vehicle
import com.example.ui.components.formatAzn
import com.example.ui.theme.RxAmberInk
import com.example.ui.theme.RxAmberSoft
import com.example.ui.theme.RxBlueAccent
import com.example.ui.theme.RxBlueBorder
import com.example.ui.theme.RxBlueBright
import com.example.ui.theme.RxBlueSoft
import com.example.ui.theme.RxBorderHairline
import com.example.ui.theme.RxCardSubtle
import com.example.ui.theme.RxCardWhite
import com.example.ui.theme.RxGreenInk
import com.example.ui.theme.RxGreenSoft
import com.example.ui.theme.RxImageFrameLight
import com.example.ui.theme.RxNavyCardEnd
import com.example.ui.theme.RxNavyCardMid
import com.example.ui.theme.RxNavyCardStart
import com.example.ui.theme.RxNavyMuted
import com.example.ui.theme.RxNavyPrimary
import com.example.ui.theme.RxNavySecondary
import com.example.ui.theme.RxRoseInk
import com.example.ui.theme.RxRoseSoft
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.absoluteValue

@Composable
internal fun PremiumHomeHeader(
    notificationCount: Int,
    cartCount: Int,
    onOpenNotifications: () -> Unit,
    onOpenCart: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = RxCardWhite,
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.rx_auto_logo),
                        contentDescription = "RX Auto loqosu",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(36.dp)
                    )
                    Column {
                        Text(
                            text = "RX AUTO",
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            letterSpacing = 0.6.sp,
                            color = RxNavyPrimary,
                            maxLines = 1
                        )
                        Text(
                            text = "Mühərrik üçün dəqiq mühəndislik",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            letterSpacing = 0.2.sp,
                            color = RxNavyMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    HeaderIconAction(
                        icon = Icons.Filled.Notifications,
                        contentDescription = "Bildirişlər",
                        badgeCount = notificationCount,
                        testTag = "home_header_notifications_button",
                        onClick = onOpenNotifications
                    )
                    HeaderIconAction(
                        icon = Icons.Filled.ShoppingCart,
                        contentDescription = "Səbət",
                        badgeCount = cartCount,
                        testTag = "home_header_cart_button",
                        onClick = onOpenCart
                    )
                }
            }
            HorizontalDivider(thickness = 1.dp, color = RxBorderHairline)
        }
    }
}

@Composable
private fun HeaderIconAction(
    icon: ImageVector,
    contentDescription: String,
    badgeCount: Int,
    testTag: String,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(RxCardSubtle)
                .border(1.dp, RxBorderHairline, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            BadgedBox(
                badge = {
                    if (badgeCount > 0) {
                        Badge(
                            containerColor = RxBlueAccent,
                            contentColor = Color.White
                        ) {
                            Text(
                                text = "${badgeCount.coerceAtMost(99)}",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = RxNavyPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
internal fun HomeSectionHeader(
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                color = RxNavyPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = RxNavyMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            TextButton(
                onClick = onAction,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontSize = 13.sp,
                    color = RxBlueAccent
                )
                Spacer(Modifier.width(2.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = RxBlueAccent,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
internal fun LightVehicleCard(
    vehicle: Vehicle?,
    reminder: MaintenanceReminder?,
    onAddOrOpenGarage: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onAddOrOpenGarage,
        shape = RoundedCornerShape(22.dp),
        color = RxCardWhite,
        border = BorderStroke(1.dp, if (vehicle == null) RxBlueBorder else RxBorderHairline),
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("home_vehicle_card")
    ) {
        if (vehicle == null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(RxBlueSoft, RxCardWhite)
                        )
                    )
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(RxBlueAccent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.DirectionsCar,
                        contentDescription = "Avtomobilini əlavə et",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "Avtomobilini əlavə et",
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = RxNavyPrimary
                    )
                    Text(
                        text = "Mühərrikinə dəqiq uyğun yağ və filtrləri dərhal gör",
                        style = MaterialTheme.typography.bodySmall,
                        color = RxNavySecondary,
                        maxLines = 2
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(RxBlueSoft)
                        .border(1.dp, RxBlueBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Əlavə et",
                        tint = RxBlueAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(RxBlueSoft)
                            .border(1.dp, RxBlueBorder, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DirectionsCar,
                            contentDescription = "Əsas avtomobil",
                            tint = RxBlueAccent,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = vehicle.displayName(),
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = RxNavyPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = listOfNotNull(
                                vehicle.engineType.takeIf { it.isNotBlank() },
                                vehicle.requiredViscosity.takeIf { it.isNotBlank() },
                                vehicle.plateNumber.takeIf { it.isNotBlank() }
                            ).joinToString(" • ").ifBlank {
                                if (vehicle.lastMileageKm > 0L) "${vehicle.lastMileageKm} km" else "Qarajda qeydiyyatlı"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = RxNavyMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = RxBlueSoft,
                        border = BorderStroke(1.dp, RxBlueBorder)
                    ) {
                        Text(
                            text = "Dəyiş",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = RxBlueAccent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                if (reminder != null) {
                    val overdue = reminder.isOverdue()
                    val soon = reminder.isDueSoon()
                    val barColor = when {
                        overdue -> RxRoseInk
                        soon -> RxAmberInk
                        else -> RxBlueAccent
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Növbəti yağ dəyişimi",
                                style = MaterialTheme.typography.bodySmall,
                                color = RxNavySecondary
                            )
                            Text(
                                text = if (overdue) "Vaxtı keçib" else "${reminder.remainingKm()} km qalıb",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = barColor
                            )
                        }
                        LinearProgressIndicator(
                            progress = { reminder.progressFraction().coerceIn(0f, 1f) },
                            color = barColor,
                            trackColor = RxImageFrameLight,
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun QuickUtilityChipRow(
    onOpenAi: () -> Unit,
    onOpenAuthenticity: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenWarranty: () -> Unit,
    modifier: Modifier = Modifier
) {
    val items = listOf(
        Triple("RX AI", Icons.Filled.AutoAwesome, onOpenAi),
        Triple("Orijinallıq", Icons.Filled.QrCodeScanner, onOpenAuthenticity),
        Triple("Yağ vaxtı", Icons.Filled.OilBarrel, onOpenReminders),
        Triple("Zəmanət", Icons.Filled.Shield, onOpenWarranty)
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { (label, icon, action) ->
            Surface(
                onClick = action,
                shape = RoundedCornerShape(14.dp),
                color = RxCardWhite,
                border = BorderStroke(1.dp, RxBorderHairline),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("home_utility_${label.lowercase().replace(" ", "_")}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = RxBlueAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = RxNavyPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
internal fun DynamicCampaignCarousel(
    campaigns: List<Campaign>,
    onCampaignClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (campaigns.isEmpty()) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("home_campaigns_empty"),
            shape = RoundedCornerShape(22.dp),
            color = RxCardWhite,
            border = BorderStroke(1.dp, RxBorderHairline)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(RxBlueSoft, RxCardWhite)))
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(RxCardWhite)
                        .border(1.dp, RxBlueBorder, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocalOffer,
                        contentDescription = "Kampaniyalar",
                        tint = RxBlueAccent,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Aktiv kampaniya yoxdur",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = RxNavyPrimary
                    )
                    Text(
                        text = "Yeni kampaniya və endirimlər Admin Panelindən əlavə olunduqda burada görünəcək.",
                        style = MaterialTheme.typography.bodySmall,
                        color = RxNavyMuted
                    )
                }
            }
        }
        return
    }

    val pagerState = rememberPagerState(pageCount = { campaigns.size })

    LaunchedEffect(campaigns.size, pagerState.isScrollInProgress) {
        if (campaigns.size > 1 && !pagerState.isScrollInProgress) {
            while (true) {
                delay(5200L)
                if (!pagerState.isScrollInProgress) {
                    val next = (pagerState.currentPage + 1) % campaigns.size
                    pagerState.animateScrollToPage(
                        page = next,
                        animationSpec = tween(durationMillis = 520)
                    )
                }
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            pageSpacing = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_campaign_pager")
        ) { page ->
            val campaign = campaigns[page]
            val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).absoluteValue
            val scale = 1f - (pageOffset.coerceIn(0f, 1f) * 0.03f)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(RxNavyCardStart, RxNavyCardMid, RxNavyCardEnd)
                        )
                    )
                    .clickable(onClick = onCampaignClick)
            ) {
                if (campaign.imageUrl.startsWith("https://")) {
                    AsyncImage(
                        model = campaign.imageUrl,
                        contentDescription = campaign.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        RxNavyPrimary.copy(alpha = 0.90f),
                                        RxNavyPrimary.copy(alpha = 0.55f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                } else {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            color = RxBlueBright.copy(alpha = 0.25f),
                            radius = size.minDimension * 0.72f,
                            center = Offset(size.width * 0.92f, size.height * 0.18f)
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.06f),
                            radius = size.minDimension * 0.45f,
                            center = Offset(size.width * 0.76f, size.height * 0.96f)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (campaign.discountPercent > 0.0) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = RxBlueBright
                            ) {
                                Text(
                                    text = "-${"%.0f".format(Locale.US, campaign.discountPercent)}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "KAMPANİYA",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        if (campaign.endDate.isNotBlank()) {
                            Text(
                                text = "Bitir: ${campaign.endDate}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = campaign.title.ifBlank { "RX Auto Kampaniyası" },
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            lineHeight = 24.sp,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        val desc = campaign.bannerText.ifBlank { campaign.description }
                        if (desc.isNotBlank()) {
                            Text(
                                text = desc,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.86f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        if (campaigns.size > 1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(campaigns.size) { index ->
                    val selected = pagerState.currentPage == index
                    val width by animateDpAsState(
                        targetValue = if (selected) 20.dp else 6.dp,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "campaign_dot_width"
                    )
                    val color by animateColorAsState(
                        targetValue = if (selected) RxBlueAccent else RxBorderHairline,
                        label = "campaign_dot_color"
                    )
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .height(6.dp)
                            .width(width)
                            .clip(CircleShape)
                            .background(color)
                    )
                }
            }
        }
    }
}

@Composable
internal fun PremiumLightProductCard(
    product: Product,
    strings: RxStrings,
    isFavorite: Boolean,
    compatibility: CompatibilityLevel?,
    highlightLabel: String? = null,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToCart: () -> Unit,
    modifier: Modifier = Modifier
) {
    val imageRes = if (product.imageKey == "filter") R.drawable.img_oil_filter else R.drawable.img_oil_synthetic
    val effectiveStatus = product.effectiveStatus()
    val canOrder = product.isOrderable()
    val (stockBg, stockFg, stockText) = when (effectiveStatus) {
        ProductStatus.ON_SALE -> Triple(RxGreenSoft, RxGreenInk, "Stokda (${product.stockQty})")
        ProductStatus.LOW_STOCK -> Triple(RxAmberSoft, RxAmberInk, "Az qalıb (${product.stockQty})")
        ProductStatus.OUT_OF_STOCK -> Triple(RxRoseSoft, RxRoseInk, strings.outOfStock)
        ProductStatus.PAUSED, ProductStatus.ARCHIVED -> Triple(RxRoseSoft, RxRoseInk, effectiveStatus.label(AppLanguage.AZ))
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = RxCardWhite,
        border = BorderStroke(1.dp, RxBorderHairline),
        shadowElevation = 1.dp,
        modifier = modifier
            .width(198.dp)
            .testTag("home_product_card_${product.sku}")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(128.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(RxImageFrameLight)
            ) {
                if (product.imageUrl.startsWith("https://")) {
                    AsyncImage(
                        model = product.imageUrl,
                        contentDescription = product.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Image(
                        painter = painterResource(imageRes),
                        contentDescription = product.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                val topBadge = product.viscosity.takeIf { it.isNotBlank() } ?: highlightLabel
                if (!topBadge.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = RxCardWhite.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, RxBorderHairline),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = topBadge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = RxNavyPrimary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(RxCardWhite.copy(alpha = 0.92f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Sevimlilər",
                            tint = if (isFavorite) RxRoseInk else RxNavyMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = product.brand.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = RxBlueAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = RxNavyPrimary,
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = stockBg
                    ) {
                        Text(
                            text = stockText,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            color = stockFg,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    if (product.packageSize.isNotBlank()) {
                        Text(
                            text = product.packageSize,
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 11.sp,
                            color = RxNavyMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (compatibility == CompatibilityLevel.EXACT_OEM_AND_VISCOSITY) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.VerifiedUser,
                        contentDescription = "OEM uyğun",
                        tint = RxGreenInk,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "OEM UYĞUN",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = RxGreenInk
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    if (product.discountAzn > 0.0) {
                        Text(
                            text = formatAzn(product.priceAzn, strings.currency),
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 11.sp,
                            color = RxNavyMuted,
                            textDecoration = TextDecoration.LineThrough
                        )
                    }
                    Text(
                        text = formatAzn(product.finalPrice(), strings.currency),
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = RxNavyPrimary
                    )
                }
                Surface(
                    onClick = onAddToCart,
                    enabled = canOrder,
                    shape = RoundedCornerShape(12.dp),
                    color = if (canOrder) RxBlueAccent else RxImageFrameLight,
                    modifier = Modifier.testTag("home_add_cart_${product.sku}")
                ) {
                    Box(
                        modifier = Modifier.size(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddShoppingCart,
                            contentDescription = strings.addToCart,
                            tint = if (canOrder) Color.White else RxNavyMuted,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun HomeCategoryEmptyCard(
    message: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(18.dp),
        color = RxCardWhite,
        border = BorderStroke(1.dp, RxBorderHairline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(RxCardSubtle),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.ShoppingBag,
                    contentDescription = null,
                    tint = RxNavyMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = RxNavyMuted,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onAction) {
                Text(actionLabel, color = RxBlueAccent, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
internal fun ServiceReservationSectionCard(
    activeBookings: List<ServiceBooking>,
    language: AppLanguage,
    onOpenService: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = RxCardWhite,
        border = BorderStroke(1.dp, RxBorderHairline),
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("home_service_reservation_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(RxBlueSoft)
                        .border(1.dp, RxBlueBorder, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Build,
                        contentDescription = "Servis rezervasiyası",
                        tint = RxBlueAccent,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Servis rezervasiyası",
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = RxNavyPrimary
                    )
                    Text(
                        text = "Yağ, filtr və texniki baxış üçün növbəsiz vaxt seçin",
                        style = MaterialTheme.typography.bodySmall,
                        color = RxNavyMuted
                    )
                }
            }

            if (activeBookings.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    activeBookings.take(2).forEach { booking ->
                        val st = BookingStatus.safeFrom(booking.status)
                        val (bg, fg) = when (st) {
                            BookingStatus.CONFIRMED -> RxGreenSoft to RxGreenInk
                            BookingStatus.IN_SERVICE -> RxAmberSoft to RxAmberInk
                            else -> RxBlueSoft to RxBlueAccent
                        }
                        Surface(
                            onClick = onOpenService,
                            shape = RoundedCornerShape(14.dp),
                            color = RxCardSubtle,
                            border = BorderStroke(1.dp, RxBorderHairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = booking.serviceName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = RxNavyPrimary
                                    )
                                    Text(
                                        text = "${booking.vehicleLabel} • ${booking.appointmentDate} ${booking.appointmentTime}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = RxNavyMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Surface(shape = RoundedCornerShape(8.dp), color = bg) {
                                    Text(
                                        text = st.label(language),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = fg,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = onOpenService,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = RxBlueAccent,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("home_book_service_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.CalendarMonth,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (activeBookings.isNotEmpty()) "Yeni rezervasiya et" else "Vaxt rezerv et",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
internal fun RxBonusCard(
    profile: UserProfile?,
    bonusEarnPercent: Double,
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val balance = profile?.bonusBalance ?: 0.0
    val tier = profile?.membershipTier?.takeIf { it.isNotBlank() } ?: "STANDARD"

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(RxNavyCardStart, RxNavyCardMid, RxNavyCardEnd)
                )
            )
            .clickable(onClick = onOpenProfile)
            .testTag("home_rx_bonus_card")
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                color = RxBlueBright.copy(alpha = 0.24f),
                radius = size.height * 0.9f,
                center = Offset(size.width * 0.94f, size.height * 0.2f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.06f),
                radius = size.height * 0.6f,
                center = Offset(size.width * 0.72f, size.height * 1.05f)
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Stars,
                            contentDescription = "RX Bonus",
                            tint = Color(0xFF93C5FD),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "RX Bonus",
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = Color.White
                        )
                        Text(
                            text = "Səviyyə: $tier",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.74f)
                        )
                    }
                }
                if (bonusEarnPercent > 0.0) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = RxBlueBright.copy(alpha = 0.35f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                    ) {
                        Text(
                            text = "+${"%.0f".format(Locale.US, bonusEarnPercent)}% keşbek",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Cari balans",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.74f)
                    )
                    Text(
                        text = "${"%.2f".format(Locale.US, balance)} xal",
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 28.sp,
                        color = Color.White
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                ) {
                    Text(
                        text = "Tarixçə",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun BranchesAndContactSection(
    branches: List<Branch>,
    supportPhone: String,
    whatsappNumber: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (branches.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = RxCardWhite,
                border = BorderStroke(1.dp, RxBorderHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Filled.LocationOn, contentDescription = null, tint = RxNavyMuted)
                    Text(
                        text = "Filiallar barədə məlumat hazırda yüklənməyib.",
                        style = MaterialTheme.typography.bodySmall,
                        color = RxNavyMuted
                    )
                }
            }
        } else {
            branches.forEach { branch ->
                val phoneToUse = branch.phone.ifBlank { supportPhone }
                val waToUse = branch.whatsapp.ifBlank { whatsappNumber }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = RxCardWhite,
                    border = BorderStroke(1.dp, RxBorderHairline),
                    shadowElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_branch_card_${branch.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(RxBlueSoft)
                                    .border(1.dp, RxBlueBorder, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocationOn,
                                    contentDescription = branch.name,
                                    tint = RxBlueAccent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = branch.name.ifBlank { "RX Auto Filialı" },
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = RxNavyPrimary
                                )
                                val addr = listOf(branch.city, branch.address)
                                    .filter { it.isNotBlank() }
                                    .joinToString(", ")
                                if (addr.isNotBlank()) {
                                    Text(
                                        text = addr,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = RxNavySecondary
                                    )
                                }
                                if (branch.workingHours.isNotBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Schedule,
                                            contentDescription = null,
                                            tint = RxNavyMuted,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = branch.workingHours,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = RxNavyMuted
                                        )
                                    }
                                }
                            }
                        }

                        if (phoneToUse.isNotBlank() || waToUse.isNotBlank()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (phoneToUse.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phoneToUse"))
                                                )
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, RxBlueBorder),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Call,
                                            contentDescription = "Zəng et",
                                            tint = RxBlueAccent,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("Zəng et", color = RxBlueAccent, maxLines = 1)
                                    }
                                }
                                if (waToUse.isNotBlank()) {
                                    val digits = waToUse.filter(Char::isDigit)
                                    OutlinedButton(
                                        onClick = {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$digits"))
                                                )
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, RxBorderHairline),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Chat,
                                            contentDescription = "WhatsApp",
                                            tint = RxNavyPrimary,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("WhatsApp", color = RxNavyPrimary, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun LightLiveOrderTrackingCard(
    order: Order,
    language: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val st = OrderStatus.safeFrom(order.status)
    val steps = listOf("Qəbul" to 0, "Hazırlanır" to 1, "Hazırdır" to 2, "Təhvil" to 3)
    val activeStep = when (st) {
        OrderStatus.PENDING -> 0
        OrderStatus.CONFIRMED, OrderStatus.PREPARING -> 1
        OrderStatus.READY_FOR_PICKUP, OrderStatus.DELIVERING -> 2
        OrderStatus.COMPLETED, OrderStatus.COLLECTED -> 3
        else -> 0
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = RxCardWhite,
        border = BorderStroke(1.dp, RxBlueBorder),
        shadowElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Sifariş #${order.orderNumber}",
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = RxNavyPrimary
                )
                Surface(shape = RoundedCornerShape(8.dp), color = RxBlueSoft) {
                    Text(
                        text = st.label(language),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = RxBlueAccent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                steps.forEach { (label, idx) ->
                    val reached = idx <= activeStep
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = label,
                            tint = if (reached) RxBlueAccent else RxBorderHairline,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (reached) RxNavyPrimary else RxNavyMuted
                        )
                    }
                }
            }
        }
    }
}
