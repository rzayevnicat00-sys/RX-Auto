package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.data.AdminRole
import com.example.data.AuditLogEntry
import com.example.data.Order
import com.example.data.Product
import com.example.data.ServiceBooking
import com.example.data.UserProfile
import com.example.ui.components.RxEmptyState
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatAzn
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusBlue
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusRose
import com.example.viewmodel.AdminSection
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AdminDashboardTab(
    role: AdminRole,
    ordersState: UiState<List<Order>>,
    productsState: UiState<List<Product>>,
    bookingsState: UiState<List<ServiceBooking>>,
    customersState: UiState<List<UserProfile>>,
    auditLogsState: UiState<List<AuditLogEntry>>,
    isBusy: Boolean,
    onInitCatalog: () -> Unit,
    onNavigateSection: (AdminSection) -> Unit
) {
    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    val products = (productsState as? UiState.Success)?.data.orEmpty()
    val bookings = (bookingsState as? UiState.Success)?.data.orEmpty()
    val customers = (customersState as? UiState.Success)?.data.orEmpty()
    val auditLogs = (auditLogsState as? UiState.Success)?.data.orEmpty()

    val todayKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val fmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }

    val validOrders = remember(orders) { orders.filter { it.status !in listOf("CANCELLED", "REFUNDED") } }
    val totalSales = remember(validOrders) { validOrders.sumOf { it.totalAzn } }
    val todaySales = remember(validOrders, todayKey) {
        validOrders.filter { o ->
            o.createdAt?.toDate()?.let { fmt.format(it) == todayKey } == true
        }.sumOf { it.totalAzn }
    }
    val pendingCount = remember(orders) { orders.count { it.status == "PENDING" } }
    val confirmedCount = remember(orders) { orders.count { it.status == "CONFIRMED" } }
    val preparingCount = remember(orders) { orders.count { it.status in listOf("PREPARING", "READY_FOR_PICKUP", "DELIVERING") } }
    val completedCount = remember(orders) { orders.count { it.status in listOf("COMPLETED", "COLLECTED") } }
    val cancelledCount = remember(orders) { orders.count { it.status in listOf("CANCELLED", "REFUNDED") } }
    val activeProductsCount = remember(products) { products.count { it.activeProduct } }
    val lowStockCount = remember(products) { products.count { it.stockQty <= it.lowStockThreshold } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_dashboard_tab"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (products.isEmpty() && role.canManageProducts) {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Kataloq boşdur", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Bakı əsas filialını və başlanğıc RX Auto məhsul kataloqunu Firestore-a yazmaq üçün aşağıdakı düyməyə toxunun.", style = MaterialTheme.typography.bodySmall)
                        Button(
                            onClick = onInitCatalog,
                            enabled = !isBusy,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("admin_init_catalog_button")
                        ) {
                            Text("Filial və Kataloqu Başlat")
                        }
                    }
                }
            }
        }

        if (role.canManageOrders) {
            item { SectionHeader("Satış və Sifariş Göstəriciləri") }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiCard(
                        title = "Ümumi dövriyyə",
                        value = formatAzn(totalSales),
                        icon = Icons.Filled.TrendingUp,
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "Bugünkü satış",
                        value = formatAzn(todaySales),
                        icon = Icons.Filled.ReceiptLong,
                        accent = StatusEmerald,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    SmallStatCard("Ümumi sifariş", "${orders.size}", StatusBlue, Modifier.weight(1f)) { onNavigateSection(AdminSection.ORDERS) }
                    SmallStatCard("Gözləyən", "$pendingCount", StatusAmber, Modifier.weight(1f)) { onNavigateSection(AdminSection.ORDERS) }
                    SmallStatCard("Təsdiqlənmiş", "$confirmedCount", StatusBlue, Modifier.weight(1f)) { onNavigateSection(AdminSection.ORDERS) }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    SmallStatCard("Hazırlanan", "$preparingCount", StatusAmber, Modifier.weight(1f)) { onNavigateSection(AdminSection.ORDERS) }
                    SmallStatCard("Tamamlanan", "$completedCount", StatusEmerald, Modifier.weight(1f)) { onNavigateSection(AdminSection.ORDERS) }
                    SmallStatCard("Ləğv edilən", "$cancelledCount", StatusRose, Modifier.weight(1f)) { onNavigateSection(AdminSection.ORDERS) }
                }
            }
        }

        item { SectionHeader("Əməliyyat İcmalı") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                if (role.canManageCustomers) {
                    KpiCard(
                        title = "Müştərilər",
                        value = "${customers.size}",
                        icon = Icons.Filled.People,
                        accent = StatusBlue,
                        modifier = Modifier.weight(1f)
                    )
                }
                KpiCard(
                    title = "Aktiv məhsul",
                    value = "$activeProductsCount",
                    icon = Icons.Filled.Inventory2,
                    accent = StatusEmerald,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                KpiCard(
                    title = "Az qalan stok",
                    value = "$lowStockCount",
                    icon = Icons.Filled.Warning,
                    accent = if (lowStockCount > 0) StatusRose else StatusEmerald,
                    modifier = Modifier.weight(1f)
                )
                if (role.canManageService) {
                    KpiCard(
                        title = "Servis rezerv.",
                        value = "${bookings.size}",
                        icon = Icons.Filled.Build,
                        accent = StatusAmber,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (role.canViewAudit) {
            item {
                SectionHeader(
                    title = "Son fəaliyyətlər",
                    actionLabel = "Hamısı",
                    onAction = { onNavigateSection(AdminSection.AUDIT) }
                )
            }
            if (auditLogs.isEmpty()) {
                item {
                    RxEmptyState(
                        icon = Icons.Filled.History,
                        title = "Hələ fəaliyyət qeydi yoxdur",
                        description = "Admin əməliyyatları real vaxt rejimində burada görünəcək."
                    )
                }
            } else {
                items(auditLogs.take(6), key = { it.id }) { entry ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(entry.summary, style = MaterialTheme.typography.bodyMedium)
                                Text("${entry.actorEmail} • ${entry.actorRole}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            StatusPill(entry.action.take(14), MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(18.dp))
                Text(title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun SmallStatCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = accent)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}
