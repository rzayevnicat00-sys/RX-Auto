package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.RxStrings
import com.example.core.UiState
import com.example.data.Branch
import com.example.data.Campaign
import com.example.data.CompatibilityLevel
import com.example.data.MaintenanceReminder
import com.example.data.OilCompatibilityEngine
import com.example.data.Order
import com.example.data.Product
import com.example.data.ProductCategory
import com.example.data.ServiceBooking
import com.example.data.UserProfile
import com.example.data.Vehicle
import com.example.ui.theme.RxAmberInk
import com.example.ui.theme.RxAmberSoft
import com.example.ui.theme.RxBlueAccent
import com.example.ui.theme.RxLightCanvas
import com.example.ui.theme.RxNavyMuted
import com.example.ui.theme.RxNavyPrimary
import com.example.ui.theme.RxRoseInk
import com.example.ui.theme.RxRoseSoft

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
    cartCount: Int = 0,
    announcementText: String = "",
    maintenanceMode: Boolean = false,
    supportPhone: String = "",
    whatsappNumber: String = "",
    bonusEarnPercent: Double = 0.0,
    favorites: Set<String>,
    showHeader: Boolean = true,
    onNavigateStore: (categoryCode: String?) -> Unit,
    onNavigateGarage: () -> Unit,
    onNavigateService: () -> Unit,
    onNavigateProfile: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenCart: () -> Unit,
    onOpenAi: () -> Unit,
    onOpenAuthenticity: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenWarranty: () -> Unit,
    onAddToCart: (Product) -> Unit,
    onToggleFavorite: (String) -> Unit
) {
    val vehicles = (vehiclesState as? UiState.Success)?.data.orEmpty()
    val primaryVehicle = vehicles.firstOrNull { it.primaryVehicle } ?: vehicles.firstOrNull()
    val branches = (branchesState as? UiState.Success)?.data.orEmpty()
    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    val activeOrders = orders.filter { it.status !in listOf("COLLECTED", "COMPLETED", "CANCELLED", "REFUNDED") }
    val activeBookings = (bookingsState as? UiState.Success)?.data
        ?.filter { it.status !in listOf("COMPLETED", "CANCELLED") }
        .orEmpty()
    val primaryReminder = reminders.firstOrNull { primaryVehicle != null && it.vehicleId == primaryVehicle.id }
        ?: reminders.firstOrNull()

    val visibleProducts = remember(productsState) {
        (productsState as? UiState.Success)?.data.orEmpty().filter { it.isVisibleToCustomer() }
    }

    val compatibleProducts = remember(visibleProducts, primaryVehicle) {
        if (primaryVehicle == null) {
            emptyList()
        } else {
            visibleProducts.filter { prod ->
                val compat = OilCompatibilityEngine.evaluate(primaryVehicle, prod)
                val byText = prod.compatibleVehicles.isNotBlank() &&
                    (prod.compatibleVehicles.contains(primaryVehicle.make, ignoreCase = true) ||
                        prod.compatibleVehicles.contains(primaryVehicle.model, ignoreCase = true))
                compat == CompatibilityLevel.EXACT_OEM_AND_VISCOSITY ||
                    compat == CompatibilityLevel.VISCOSITY_ONLY_VERIFY_OEM ||
                    byText
            }
        }
    }

    val engineOilProducts = remember(visibleProducts) {
        visibleProducts.filter { it.category == ProductCategory.ENGINE_OIL.name }
    }

    val transmissionOilProducts = remember(visibleProducts) {
        visibleProducts.filter {
            it.category in setOf(
                ProductCategory.TRANSMISSION_OIL.name,
                ProductCategory.ATF.name,
                ProductCategory.GEAR_OIL.name
            )
        }
    }

    val filterAndPartProducts = remember(visibleProducts) {
        visibleProducts.filter {
            it.category in setOf(
                ProductCategory.OIL_FILTER.name,
                ProductCategory.AIR_FILTER.name,
                ProductCategory.CABIN_FILTER.name,
                ProductCategory.FUEL_FILTER.name,
                ProductCategory.CONSUMABLES.name,
                ProductCategory.COOLANT.name,
                ProductCategory.BRAKE_FLUID.name,
                ProductCategory.POWER_STEERING.name
            )
        }
    }

    // Ranked honestly from real Firebase data only:
    // 1) products ordered in real accessible orders, 2) real discounted products, 3) in-stock items.
    val bestsellerProducts = remember(visibleProducts, orders) {
        val qtyByProductId = mutableMapOf<String, Long>()
        orders.forEach { order ->
            if (order.status !in listOf("CANCELLED", "REFUNDED")) {
                order.items.forEach { line ->
                    if (line.productId.isNotBlank()) {
                        qtyByProductId[line.productId] = (qtyByProductId[line.productId] ?: 0L) + line.quantity
                    }
                }
            }
        }
        visibleProducts.sortedWith(
            compareByDescending<Product> { qtyByProductId[it.id] ?: 0L }
                .thenByDescending { it.discountAzn > 0.0 }
                .thenByDescending { it.stockQty > 0L }
                .thenBy { it.name }
        ).take(8)
    }

    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RxLightCanvas)
            .testTag("home_screen")
    ) {
        // 1. Premium Header: RX Auto logo, notifications, cart
        if (showHeader) {
            PremiumHomeHeader(
                notificationCount = notificationCount,
                cartCount = cartCount,
                onOpenNotifications = onOpenNotifications,
                onOpenCart = onOpenCart
            )
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 960.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(top = 14.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            // Optional Admin System Announcement / Maintenance Notice
            if (maintenanceMode || announcementText.isNotBlank()) {
                item(key = "announcement") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = RxAmberSoft,
                        border = BorderStroke(1.dp, RxAmberInk.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Campaign,
                                contentDescription = null,
                                tint = RxAmberInk,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = if (maintenanceMode) {
                                    "Texniki xidmət işləri aparılır. Tezliklə bərpa olunacaq."
                                } else {
                                    announcementText
                                },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = RxNavyPrimary
                            )
                        }
                    }
                }
            }

            // 2. Avtomobilini əlavə et (+ compact utility strip preserving AI/Authenticity/Oil/Warranty)
            item(key = "vehicle_section") {
                AnimatedVisibility(
                    visible = appeared,
                    enter = fadeIn(tween(260)) + slideInVertically(tween(260)) { it / 6 }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        LightVehicleCard(
                            vehicle = primaryVehicle,
                            reminder = primaryReminder,
                            onAddOrOpenGarage = onNavigateGarage
                        )
                        QuickUtilityChipRow(
                            onOpenAi = onOpenAi,
                            onOpenAuthenticity = onOpenAuthenticity,
                            onOpenReminders = onOpenReminders,
                            onOpenWarranty = onOpenWarranty
                        )
                    }
                }
            }

            // 3. Dinamik kampaniya bannerləri (Admin Panel -> Firestore campaigns)
            item(key = "campaigns_section") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    HomeSectionHeader(
                        title = "Kampaniyalar",
                        subtitle = "Aktual təkliflər və endirimlər"
                    )
                    DynamicCampaignCarousel(
                        campaigns = campaigns,
                        onCampaignClick = { onNavigateStore(null) }
                    )
                }
            }

            // Active order live tracking (only when customer has an open order)
            if (activeOrders.isNotEmpty()) {
                item(key = "active_order") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        HomeSectionHeader(
                            title = "Aktiv sifariş",
                            actionLabel = "Profil",
                            onAction = onNavigateProfile
                        )
                        LightLiveOrderTrackingCard(
                            order = activeOrders.first(),
                            language = language,
                            onClick = onNavigateProfile
                        )
                    }
                }
            }

            // Loading / Error state for product catalog
            when (productsState) {
                is UiState.Loading -> {
                    item(key = "products_loading") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                color = RxBlueAccent,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
                is UiState.Error -> {
                    item(key = "products_error") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = RxRoseSoft,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = RxRoseInk)
                                Text(productsState.message, style = MaterialTheme.typography.bodySmall, color = RxRoseInk)
                            }
                        }
                    }
                }
                is UiState.Success -> {
                    // 4. Avtomobilə uyğun məhsullar
                    item(key = "compatible_section") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            HomeSectionHeader(
                                title = "Avtomobilə uyğun məhsullar",
                                subtitle = primaryVehicle?.displayName(),
                                actionLabel = if (primaryVehicle != null) "Hamısı" else "Qaraj",
                                onAction = {
                                    if (primaryVehicle != null) onNavigateStore(null) else onNavigateGarage()
                                }
                            )
                            when {
                                primaryVehicle == null -> HomeCategoryEmptyCard(
                                    message = "Uyğun məhsulları görmək üçün qarajınıza avtomobil əlavə edin.",
                                    actionLabel = "Əlavə et",
                                    onAction = onNavigateGarage
                                )
                                compatibleProducts.isEmpty() -> HomeCategoryEmptyCard(
                                    message = "${primaryVehicle.displayName()} üçün uyğunluq təsdiqlənmiş məhsul tapılmadı.",
                                    actionLabel = "Mağaza",
                                    onAction = { onNavigateStore(null) }
                                )
                                else -> ProductCarouselRow(
                                    products = compatibleProducts.take(8),
                                    strings = strings,
                                    primaryVehicle = primaryVehicle,
                                    favorites = favorites,
                                    onClickProduct = { onNavigateStore(null) },
                                    onToggleFavorite = onToggleFavorite,
                                    onAddToCart = onAddToCart
                                )
                            }
                        }
                    }

                    // 5. Mühərrik yağları
                    item(key = "engine_oils_section") {
                        CategoryProductsSection(
                            title = "Mühərrik yağları",
                            products = engineOilProducts,
                            emptyMessage = "Hazırda satışda mühərrik yağı yoxdur.",
                            strings = strings,
                            primaryVehicle = primaryVehicle,
                            favorites = favorites,
                            onSeeAll = { onNavigateStore(ProductCategory.ENGINE_OIL.name) },
                            onToggleFavorite = onToggleFavorite,
                            onAddToCart = onAddToCart
                        )
                    }

                    // 6. Transmissiya yağları
                    item(key = "transmission_oils_section") {
                        CategoryProductsSection(
                            title = "Transmissiya yağları",
                            products = transmissionOilProducts,
                            emptyMessage = "Hazırda satışda transmissiya / ATF yağı yoxdur.",
                            strings = strings,
                            primaryVehicle = primaryVehicle,
                            favorites = favorites,
                            onSeeAll = { onNavigateStore(ProductCategory.TRANSMISSION_OIL.name) },
                            onToggleFavorite = onToggleFavorite,
                            onAddToCart = onAddToCart
                        )
                    }

                    // 7. Filtrlər və ehtiyat hissələri
                    item(key = "filters_parts_section") {
                        CategoryProductsSection(
                            title = "Filtrlər və ehtiyat hissələri",
                            products = filterAndPartProducts,
                            emptyMessage = "Hazırda satışda filtr və ya ehtiyat hissəsi yoxdur.",
                            strings = strings,
                            primaryVehicle = primaryVehicle,
                            favorites = favorites,
                            onSeeAll = { onNavigateStore(ProductCategory.OIL_FILTER.name) },
                            onToggleFavorite = onToggleFavorite,
                            onAddToCart = onAddToCart
                        )
                    }

                    // 8. Bestseller məhsullar
                    item(key = "bestsellers_section") {
                        CategoryProductsSection(
                            title = "Bestseller məhsullar",
                            subtitle = "Seçilmiş və endirimli real kataloq məhsulları",
                            products = bestsellerProducts,
                            emptyMessage = "Kataloqda məhsul tapılmadı.",
                            strings = strings,
                            primaryVehicle = primaryVehicle,
                            favorites = favorites,
                            onSeeAll = { onNavigateStore(null) },
                            onToggleFavorite = onToggleFavorite,
                            onAddToCart = onAddToCart
                        )
                    }
                }
            }

            // 9. Servis rezervasiyası
            item(key = "service_reservation_section") {
                ServiceReservationSectionCard(
                    activeBookings = activeBookings,
                    language = language,
                    onOpenService = onNavigateService
                )
            }

            // 10. RX Bonus
            item(key = "rx_bonus_section") {
                RxBonusCard(
                    profile = profile,
                    bonusEarnPercent = bonusEarnPercent,
                    onOpenProfile = onNavigateProfile
                )
            }

            // 11. Filiallar və əlaqə
            item(key = "branches_section") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    HomeSectionHeader(
                        title = "Filiallar və əlaqə",
                        subtitle = if (branches.isNotEmpty()) "${branches.size} aktiv filial" else null
                    )
                    BranchesAndContactSection(
                        branches = branches,
                        supportPhone = supportPhone,
                        whatsappNumber = whatsappNumber
                    )
                }
            }

            item(key = "bottom_spacer") {
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun CategoryProductsSection(
    title: String,
    subtitle: String? = null,
    products: List<Product>,
    emptyMessage: String,
    strings: RxStrings,
    primaryVehicle: Vehicle?,
    favorites: Set<String>,
    onSeeAll: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onAddToCart: (Product) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HomeSectionHeader(
            title = title,
            subtitle = subtitle,
            actionLabel = "Hamısı",
            onAction = onSeeAll
        )
        if (products.isEmpty()) {
            HomeCategoryEmptyCard(
                message = emptyMessage,
                actionLabel = "Mağaza",
                onAction = onSeeAll
            )
        } else {
            ProductCarouselRow(
                products = products.take(8),
                strings = strings,
                primaryVehicle = primaryVehicle,
                favorites = favorites,
                onClickProduct = onSeeAll,
                onToggleFavorite = onToggleFavorite,
                onAddToCart = onAddToCart
            )
        }
    }
}

@Composable
private fun ProductCarouselRow(
    products: List<Product>,
    strings: RxStrings,
    primaryVehicle: Vehicle?,
    favorites: Set<String>,
    onClickProduct: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onAddToCart: (Product) -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(horizontal = 16.dp)
    ) {
        items(products, key = { it.id }) { prod ->
            PremiumLightProductCard(
                product = prod,
                strings = strings,
                isFavorite = prod.id in favorites,
                compatibility = if (primaryVehicle != null) OilCompatibilityEngine.evaluate(primaryVehicle, prod) else null,
                onClick = onClickProduct,
                onToggleFavorite = { onToggleFavorite(prod.id) },
                onAddToCart = { onAddToCart(prod) }
            )
        }
    }
}
