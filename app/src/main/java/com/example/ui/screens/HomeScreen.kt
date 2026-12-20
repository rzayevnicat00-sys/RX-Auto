package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AppLanguage
import com.example.core.RxStrings
import com.example.core.UiState
import com.example.data.BookingStatus
import com.example.data.Branch
import com.example.data.Campaign
import com.example.data.OilCompatibilityEngine
import com.example.data.Product
import com.example.data.ServiceBooking
import com.example.data.Vehicle
import com.example.ui.components.BranchPickupStrip
import com.example.ui.components.ProductCard
import com.example.ui.components.RxEmptyState
import com.example.ui.components.RxErrorCard
import com.example.ui.components.RxLoadingBox
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusBlue
import com.example.ui.theme.StatusEmerald

@Composable
fun HomeScreen(
    language: AppLanguage,
    strings: RxStrings,
    vehiclesState: UiState<List<Vehicle>>,
    productsState: UiState<List<Product>>,
    branchesState: UiState<List<Branch>>,
    bookingsState: UiState<List<ServiceBooking>>,
    campaigns: List<Campaign> = emptyList(),
    announcementText: String = "",
    maintenanceMode: Boolean = false,
    favorites: Set<String>,
    onNavigateStore: () -> Unit,
    onNavigateGarage: () -> Unit,
    onNavigateService: () -> Unit,
    onNavigateSupport: () -> Unit,
    onAddToCart: (Product) -> Unit,
    onToggleFavorite: (String) -> Unit
) {
    val primaryVehicle = (vehiclesState as? UiState.Success)?.data?.firstOrNull { it.primaryVehicle }
        ?: (vehiclesState as? UiState.Success)?.data?.firstOrNull()
    val activeBranch = (branchesState as? UiState.Success)?.data?.firstOrNull { it.activeBranch }
        ?: (branchesState as? UiState.Success)?.data?.firstOrNull()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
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
        // 1. Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(216.dp)
                    .clip(MaterialTheme.shapes.extraLarge)
            ) {
                Image(
                    painter = painterResource(R.drawable.img_hero_banner),
                    contentDescription = strings.heroTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.86f),
                                    Color.Black.copy(alpha = 0.45f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Text(
                            text = "RX AUTO • BAKU",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = strings.heroTitle,
                            style = MaterialTheme.typography.headlineLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.heroSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.82f),
                            maxLines = 2
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onNavigateStore,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier.testTag("home_cta_store")
                        ) {
                            Text(strings.shopCatalog, style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = onNavigateService,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.6f)),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("home_cta_service")
                        ) {
                            Text(strings.bookService, color = Color.White, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // 2. Branch Pickup Only strip
        item {
            BranchPickupStrip(
                strings = strings,
                branchName = activeBranch?.let { "${it.name} • ${it.workingHours}" }
            )
        }

        // 2b. Active Admin Campaigns (real Firestore data only)
        if (campaigns.isNotEmpty()) {
            item {
                val camp = campaigns.first()
                Card(
                    onClick = onNavigateStore,
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalOffer,
                            contentDescription = camp.title,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(camp.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            Text(camp.bannerText.ifBlank { camp.description }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        if (camp.discountPercent > 0) {
                            StatusPill("-${camp.discountPercent.toInt()}%", MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                }
            }
        }

        // 3. Primary Vehicle Card
        item {
            if (primaryVehicle != null) {
                Surface(
                    onClick = onNavigateGarage,
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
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
                            Text(strings.primaryVehicle.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text(primaryVehicle.displayName(), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                text = listOfNotNull(
                                    primaryVehicle.engineType.takeIf { it.isNotBlank() },
                                    primaryVehicle.requiredViscosity.takeIf { it.isNotBlank() },
                                    "${primaryVehicle.lastMileageKm} km"
                                ).joinToString(" • "),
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

        // 4. Quick Action Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = strings.quickActions)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(Icons.Filled.ShoppingBag, strings.navStore, onNavigateStore, Modifier.weight(1f))
                    QuickActionTile(Icons.Filled.VerifiedUser, strings.smartOilMatch, onNavigateGarage, Modifier.weight(1f))
                    QuickActionTile(Icons.Filled.Build, strings.navService, onNavigateService, Modifier.weight(1f))
                    QuickActionTile(Icons.Filled.SupportAgent, strings.supportTitle, onNavigateSupport, Modifier.weight(1f))
                }
            }
        }

        // 5. Active Service Bookings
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

        // 6. Featured Products
        item {
            SectionHeader(title = strings.featuredProducts, actionLabel = strings.shopCatalog, onAction = onNavigateStore)
        }
        when (productsState) {
            is UiState.Loading -> item { RxLoadingBox() }
            is UiState.Error -> item { RxErrorCard(productsState.message) }
            is UiState.Success -> {
                val activeProducts = productsState.data.filter { it.activeProduct }
                if (activeProducts.isEmpty()) {
                    item {
                        RxEmptyState(
                            icon = Icons.Filled.LocalOffer,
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
                            items(activeProducts.take(6), key = { it.id }) { prod ->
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
        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(84.dp),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
