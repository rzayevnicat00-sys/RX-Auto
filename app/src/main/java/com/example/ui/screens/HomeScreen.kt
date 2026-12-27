package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.OilBarrel
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.AppLanguage
import com.example.core.RxStrings
import com.example.core.UiState
import com.example.data.BookingStatus
import com.example.data.Branch
import com.example.data.Campaign
import com.example.data.MaintenanceReminder
import com.example.data.OilCompatibilityEngine
import com.example.data.Order
import com.example.data.OrderStatus
import com.example.data.Product
import com.example.data.ServiceBooking
import com.example.data.UserProfile
import com.example.data.Vehicle
import com.example.ui.components.ProductCard
import com.example.ui.components.RxEmptyState
import com.example.ui.components.RxErrorCard
import com.example.ui.components.RxLoadingBox
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.GlassPillBorder
import com.example.ui.theme.GlassPillFill
import com.example.ui.theme.HeroTerracottaEnd
import com.example.ui.theme.HeroTerracottaMid
import com.example.ui.theme.HeroTerracottaStart
import com.example.ui.theme.OfferCardEnd
import com.example.ui.theme.OfferCardStart
import com.example.ui.theme.QuickCircleEnd
import com.example.ui.theme.QuickCircleStart
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusBlue
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusRose

@Composable
fun HomeScreen(
    language: AppLanguage,
    strings: RxStrings,
    profile: UserProfile?,
    vehiclesState: UiState<List<Vehicle>>,
    productsState: UiState<List<Product>>,
    branchesState: UiState<List<Branch>>,
    bookingsState: UiState<List<ServiceBooking>>,
    ordersState: UiState<List<Order>>,
    reminders: List<MaintenanceReminder> = emptyList(),
    campaigns: List<Campaign> = emptyList(),
    notificationCount: Int = 0,
    announcementText: String = "",
    maintenanceMode: Boolean = false,
    favorites: Set<String>,
    onNavigateStore: () -> Unit,
    onNavigateGarage: () -> Unit,
    onNavigateService: () -> Unit,
    onNavigateProfile: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAi: () -> Unit,
    onOpenAiPhoto: () -> Unit,
    onOpenAuthenticity: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenWarranty: () -> Unit,
    onAddToCart: (Product) -> Unit,
    onToggleFavorite: (String) -> Unit
) {
    val primaryVehicle = (vehiclesState as? UiState.Success)?.data?.firstOrNull { it.primaryVehicle }
        ?: (vehiclesState as? UiState.Success)?.data?.firstOrNull()
    val activeBranch = (branchesState as? UiState.Success)?.data?.firstOrNull { it.activeBranch }
        ?: (branchesState as? UiState.Success)?.data?.firstOrNull()
    val activeOrders = (ordersState as? UiState.Success)?.data
        ?.filter { it.status !in listOf("COLLECTED", "COMPLETED", "CANCELLED", "REFUNDED") }
        .orEmpty()
    val primaryReminder = reminders.firstOrNull { primaryVehicle != null && it.vehicleId == primaryVehicle.id }
        ?: reminders.firstOrNull()
    val displayName = profile?.fullName?.trim()?.takeIf { it.isNotBlank() }?.substringBefore(" ")
        ?: "Sürücü"

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. Greeting Header + circular Profile / Notification buttons (matching reference)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Xoş gəldiniz, $displayName",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "ETİBARLA SÜR. HƏR QƏRARINA GÜVƏN.",
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 0.8.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    HeaderCircleButton(
                        icon = Icons.Filled.Person,
                        contentDescription = strings.navProfile,
                        testTag = "home_header_profile_button",
                        onClick = onNavigateProfile
                    )
                    Box {
                        HeaderCircleButton(
                            icon = Icons.Filled.Notifications,
                            contentDescription = strings.notifications,
                            testTag = "home_header_notifications_button",
                            onClick = onOpenNotifications
                        )
                        if (notificationCount > 0) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .align(Alignment.TopEnd)
                                    .offset(x = (-4).dp, y = 4.dp)
                                    .clip(CircleShape)
                                    .background(StatusAmber)
                            )
                        }
                    }
                }
            }
        }

        if (maintenanceMode || announcementText.isNotBlank()) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = StatusAmber.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, StatusAmber.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.LocalOffer, contentDescription = null, tint = StatusAmber, modifier = Modifier.size(20.dp))
                        Text(
                            text = if (maintenanceMode) {
                                "Texniki xidmət işləri aparılır. Tezliklə bərpa olunacaq."
                            } else {
                                announcementText
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // 2. Warm Terracotta-to-Amber RX AI Hero Card (matching reference screenshot)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(HeroTerracottaStart, HeroTerracottaMid, HeroTerracottaEnd)
                        )
                    )
                    .clickable(onClick = onOpenAi)
                    .padding(20.dp)
                    .testTag("home_ai_hero_card")
            ) {
                // Decorative translucent glow circle top-right
                Box(
                    modifier = Modifier
                        .size(140.dp)
                        .align(Alignment.TopEnd)
                        .offset(x = 42.dp, y = (-42).dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f))
                )
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HeroTagPill("AI-dəstəkli")
                        HeroTagPill("Texniki cavab")
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "RX AI KÖMƏKÇİ",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontStyle = FontStyle.Italic,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.6.sp
                            ),
                            color = Color.White
                        )
                        Text(
                            text = "YAĞ ETİKETİNİ VƏ YA XƏTA KODUNU ÇƏK, AVTOMOBİLİN ÜÇÜN DƏQİQ TEXNİKİ MƏSLƏHƏT AL.",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.5.sp),
                            color = Color.White.copy(alpha = 0.9f),
                            maxLines = 2
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Left ambient sparkle icon badge
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.14f))
                                .border(1.dp, Color.White.copy(alpha = 0.30f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = "RX AI Köməkçi",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }

                        // Right concentric glowing camera ring + dual action pills
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalAlignment = Alignment.End
                            ) {
                                HeroActionPill(
                                    label = "ŞƏKİLLƏ YOXLA",
                                    testTag = "home_ai_photo_button",
                                    onClick = onOpenAiPhoto
                                )
                                HeroActionPill(
                                    label = "RX AI İLƏ SÖHBƏT",
                                    testTag = "home_ai_chat_button",
                                    onClick = onOpenAi
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.16f))
                                    .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                                    .clickable(onClick = onOpenAiPhoto)
                                    .testTag("home_ai_camera_ring"),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.22f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CameraAlt,
                                        contentDescription = "Şəkil yüklə",
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Four Circular Gradient Quick-Action Buttons (matching reference)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                CircularGradientAction(
                    icon = Icons.Filled.Build,
                    label = "Servislər",
                    testTag = "home_quick_services",
                    onClick = onNavigateService,
                    modifier = Modifier.weight(1f)
                )
                CircularGradientAction(
                    icon = Icons.Filled.QrCodeScanner,
                    label = "Orijinallıq",
                    testTag = "home_quick_authenticity",
                    onClick = onOpenAuthenticity,
                    modifier = Modifier.weight(1f)
                )
                CircularGradientAction(
                    icon = Icons.Filled.LocalOffer,
                    label = "Təkliflər",
                    testTag = "home_quick_offers",
                    onClick = onNavigateStore,
                    modifier = Modifier.weight(1f)
                )
                CircularGradientAction(
                    icon = Icons.Filled.OilBarrel,
                    label = "Yağ vaxtı",
                    testTag = "home_quick_reminders",
                    onClick = onOpenReminders,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 4. Section Header: "Yaxın Filial və Avtomobilim" + "Hamısına bax"
        item {
            SectionHeader(
                title = activeBranch?.name ?: "Yaxın Filial və Avtomobilim",
                actionLabel = "Hamısına bax",
                onAction = onNavigateGarage
            )
            Spacer(Modifier.height(8.dp))
            if (primaryVehicle != null) {
                Surface(
                    onClick = onNavigateGarage,
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Filled.DirectionsCar,
                                    contentDescription = strings.primaryVehicle,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(primaryVehicle.displayName(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = listOfNotNull(
                                        primaryVehicle.engineType.takeIf { it.isNotBlank() },
                                        primaryVehicle.requiredViscosity.takeIf { it.isNotBlank() },
                                        activeBranch?.workingHours?.takeIf { it.isNotBlank() }
                                    ).joinToString(" • ").ifBlank { "${primaryVehicle.lastMileageKm} km" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            StatusPill(
                                text = if (primaryVehicle.requiredApproval.isNotBlank()) "OEM" else "MANUAL",
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        if (primaryReminder != null) {
                            val rColor = when {
                                primaryReminder.isOverdue() -> StatusRose
                                primaryReminder.isDueSoon() -> StatusAmber
                                else -> StatusEmerald
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Növbəti yağ dəyişimi", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        text = if (primaryReminder.isOverdue()) "Vaxtı keçib" else "${primaryReminder.remainingKm()} km qalıb",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = rColor,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { primaryReminder.progressFraction() },
                                    color = rColor,
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp))
                                )
                            }
                        }
                    }
                }
            } else {
                RxEmptyState(
                    icon = Icons.Filled.DirectionsCar,
                    title = strings.noVehicleTitle,
                    description = strings.noVehicleDesc,
                    actionLabel = strings.addVehicle,
                    onAction = onNavigateGarage
                )
            }
        }

        // 5. Warm Gradient "Şəxsi Təkliflər / Surprise" Card (matching reference screenshot)
        item {
            val topCampaign = campaigns.firstOrNull()
            val bonusPts = profile?.bonusBalance ?: 0.0
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(OfferCardStart, OfferCardEnd)))
                    .padding(18.dp)
                    .testTag("home_surprise_offer_card")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = topCampaign?.title ?: "Şəxsi Təkliflər",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = topCampaign?.bannerText?.ifBlank { topCampaign.description }
                                    ?: if (bonusPts > 0) "RX Auto Bonus balansınız: ${"%.0f".format(bonusPts)} xal. Mağazada və servisdə yararlanın."
                                    else "Avtomobilinizə uyğun yağlar və servis paketləri üçün aktiv kampaniyalara baxın.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.9f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f))
                                .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.CardGiftcard,
                                contentDescription = "Hədiyyə təklif",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            onClick = onOpenWarranty,
                            shape = RoundedCornerShape(14.dp),
                            color = GlassPillFill,
                            border = BorderStroke(1.dp, GlassPillBorder),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    "ZƏMANƏT",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                        Surface(
                            onClick = onNavigateStore,
                            shape = RoundedCornerShape(14.dp),
                            color = GlassPillFill,
                            border = BorderStroke(1.dp, GlassPillBorder),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    "MAĞAZAYA KEÇ",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }

        // 6. Live Order Tracking Stepper (if user has active orders)
        if (activeOrders.isNotEmpty()) {
            item {
                val order = activeOrders.first()
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(title = "Canlı sifariş izləmə", actionLabel = "Hamısı", onAction = onNavigateProfile)
                    LiveOrderTrackingCard(order = order, language = language, onClick = onNavigateProfile)
                }
            }
        }

        // 7. Active Service Bookings
        val activeBookings = (bookingsState as? UiState.Success)?.data
            ?.filter { it.status !in listOf("COMPLETED", "CANCELLED") }
            .orEmpty()
        if (activeBookings.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(title = strings.activeBookings, actionLabel = strings.tabMyServices, onAction = onNavigateService)
                    activeBookings.take(2).forEach { b ->
                        val st = BookingStatus.safeFrom(b.status)
                        val color = when (st) {
                            BookingStatus.IN_SERVICE -> StatusAmber
                            BookingStatus.CONFIRMED -> StatusEmerald
                            else -> StatusBlue
                        }
                        Card(
                            onClick = onNavigateService,
                            shape = MaterialTheme.shapes.medium,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(b.serviceName, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                    Text("${b.vehicleLabel} • ${b.appointmentDate} ${b.appointmentTime}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                StatusPill(st.label(language), color.copy(alpha = 0.16f), color)
                            }
                        }
                    }
                }
            }
        }

        // 8. Featured / Compatible Products
        item {
            SectionHeader(title = strings.featuredProducts, actionLabel = strings.shopCatalog, onAction = onNavigateStore)
        }
        when (productsState) {
            is UiState.Loading -> item { RxLoadingBox() }
            is UiState.Error -> item { RxErrorCard(productsState.message) }
            is UiState.Success -> {
                val visibleProducts = productsState.data.filter { it.isVisibleToCustomer() }
                if (visibleProducts.isEmpty()) {
                    item {
                        RxEmptyState(
                            icon = Icons.Filled.ShoppingBag,
                            title = strings.emptyCatalogTitle,
                            description = strings.emptyCatalogDesc
                        )
                    }
                } else {
                    item {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(end = 8.dp)
                        ) {
                            items(visibleProducts.take(6), key = { it.id }) { prod ->
                                ProductCard(
                                    product = prod,
                                    strings = strings,
                                    isFavorite = prod.id in favorites,
                                    compatibility = OilCompatibilityEngine.evaluate(primaryVehicle, prod),
                                    onClick = onNavigateStore,
                                    onToggleFavorite = { onToggleFavorite(prod.id) },
                                    onAddToCart = { onAddToCart(prod) },
                                    modifier = Modifier.width(210.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderCircleButton(
    icon: ImageVector,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(QuickCircleStart, QuickCircleEnd)))
            .testTag(testTag)
    ) {
        Icon(icon, contentDescription = contentDescription, tint = Color.White, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun HeroTagPill(text: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = GlassPillFill,
        border = BorderStroke(1.dp, GlassPillBorder)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun HeroActionPill(
    label: String,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = GlassPillFill,
        border = BorderStroke(1.dp, GlassPillBorder),
        modifier = Modifier.testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
        )
    }
}

@Composable
private fun CircularGradientAction(
    icon: ImageVector,
    label: String,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(62.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(QuickCircleStart, QuickCircleEnd)))
                .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(26.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun LiveOrderTrackingCard(
    order: Order,
    language: AppLanguage,
    onClick: () -> Unit
) {
    val st = OrderStatus.safeFrom(order.status)
    val steps = listOf(
        "Qəbul" to 0,
        "Hazırlanır" to 1,
        "Hazırdır" to 2,
        "Təhvil" to 3
    )
    val activeStep = when (st) {
        OrderStatus.PENDING -> 0
        OrderStatus.CONFIRMED, OrderStatus.PREPARING -> 1
        OrderStatus.READY_FOR_PICKUP, OrderStatus.DELIVERING -> 2
        OrderStatus.COMPLETED, OrderStatus.COLLECTED -> 3
        else -> 0
    }

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Sifariş #${order.orderNumber}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                StatusPill(st.label(language), MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                steps.forEach { (label, idx) ->
                    val reached = idx <= activeStep
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = label,
                            tint = if (reached) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (reached) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
