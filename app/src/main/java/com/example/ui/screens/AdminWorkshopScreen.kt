package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.RxStrings
import com.example.core.UiState
import com.example.data.BookingStatus
import com.example.data.Order
import com.example.data.OrderStatus
import com.example.data.Product
import com.example.data.RequestStatus
import com.example.data.ServiceBooking
import com.example.data.ServiceRequest
import com.example.data.SupportTicket
import com.example.data.TicketStatus
import com.example.ui.components.StatusPill
import com.example.ui.components.formatAzn
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusRose

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminWorkshopScreen(
    language: AppLanguage,
    strings: RxStrings,
    productsState: UiState<List<Product>>,
    ordersState: UiState<List<Order>>,
    bookingsState: UiState<List<ServiceBooking>>,
    requestsState: UiState<List<ServiceRequest>>,
    ticketsState: UiState<List<SupportTicket>>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onInitCatalog: () -> Unit,
    onUpdateOrderStatus: (String, OrderStatus) -> Unit,
    onUpdateRequestStatus: (String, RequestStatus, String) -> Unit,
    onCompleteBooking: (ServiceBooking, BookingStatus, Long, String, String, Double, String, String, Boolean, () -> Unit) -> Unit,
    onReplyTicket: (String, String, TicketStatus) -> Unit,
    onUpdateStock: (String, Long) -> Unit,
    onCreateCoupon: (String, Double, Double, () -> Unit) -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedTab by remember { mutableIntStateOf(0) }
    var activeBookingForEdit by remember { mutableStateOf<ServiceBooking?>(null) }

    val products = (productsState as? UiState.Success)?.data.orEmpty()
    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    val bookings = (bookingsState as? UiState.Success)?.data.orEmpty()
    val requests = (requestsState as? UiState.Success)?.data.orEmpty()
    val tickets = (ticketsState as? UiState.Success)?.data.orEmpty()

    Column(
        Modifier
            .fillMaxSize()
            .testTag("admin_workshop_screen")
    ) {
        TopAppBar(
            title = { Text(strings.adminWorkshopTitle) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.close)
                }
            }
        )

        ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text(strings.tabAnalytics) })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text(strings.tabWorkshop) })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text(strings.tabOrdersAdmin) })
            Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text(strings.tabCatalogAdmin) })
            Tab(selected = selectedTab == 4, onClick = { selectedTab = 4 }, text = { Text(strings.tabTicketsAdmin) })
        }

        when (selectedTab) {
            // 1. Real Firestore Analytics (zero fabricated metrics)
            0 -> {
                val activeOrders = orders.filter { it.status !in listOf("CANCELLED", "REFUNDED") }
                val totalSales = activeOrders.sumOf { it.totalAzn }
                val avgOrder = if (activeOrders.isEmpty()) 0.0 else totalSales / activeOrders.size
                val lowStock = products.count { it.stockQty <= 5L }
                val completedSrv = bookings.count { it.status == "COMPLETED" }
                val cancelledOrd = orders.count { it.status == "CANCELLED" }

                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            MetricTile(strings.totalSales, formatAzn(totalSales, strings.currency), Modifier.weight(1f))
                            MetricTile(strings.avgOrderValue, formatAzn(avgOrder, strings.currency), Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            MetricTile(strings.ordersCount, "${orders.size}", Modifier.weight(1f))
                            MetricTile(strings.cancelledOrders, "$cancelledOrd", Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            MetricTile(strings.bookingsCount, "${bookings.size}", Modifier.weight(1f))
                            MetricTile(strings.completedServices, "$completedSrv", Modifier.weight(1f))
                        }
                    }
                    item {
                        MetricTile(strings.lowStockCount, "$lowStock / ${products.size}", Modifier.fillMaxWidth())
                    }
                    if (products.isEmpty()) {
                        item {
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(strings.initCatalogDesc, style = MaterialTheme.typography.bodyMedium)
                                    Button(
                                        onClick = onInitCatalog,
                                        enabled = !isBusy,
                                        modifier = Modifier.fillMaxWidth().testTag("init_catalog_button")
                                    ) { Text(strings.initCatalogBtn) }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Workshop Dashboard (Bookings & Service Requests)
            1 -> LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(bookings, key = { it.id }) { b ->
                    val st = BookingStatus.safeFrom(b.status)
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(b.vehicleLabel, style = MaterialTheme.typography.titleMedium)
                                StatusPill(st.label(language), MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                            Text("${b.serviceName} • ${b.appointmentDate} ${b.appointmentTime}", style = MaterialTheme.typography.bodySmall)
                            if (st != BookingStatus.COMPLETED && st != BookingStatus.CANCELLED) {
                                Button(onClick = { activeBookingForEdit = b }, modifier = Modifier.fillMaxWidth()) {
                                    Text(strings.completeServiceIssueReceipt)
                                }
                            }
                        }
                    }
                }
                items(requests, key = { it.id }) { req ->
                    var note by remember { mutableStateOf(req.staffNote) }
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("${req.serviceType} — ${req.vehicleLabel}", style = MaterialTheme.typography.titleMedium)
                            Text("${req.contactPhone} • ${req.preferredDate} ${req.preferredTime}", style = MaterialTheme.typography.bodySmall)
                            Text(req.description, style = MaterialTheme.typography.bodySmall)
                            OutlinedTextField(note, { note = it }, label = { Text(strings.technicianNotes) }, modifier = Modifier.fillMaxWidth())
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { onUpdateRequestStatus(req.id, RequestStatus.APPROVED, note) }, modifier = Modifier.weight(1f)) {
                                    Text(RequestStatus.APPROVED.label(language))
                                }
                                OutlinedButton(onClick = { onUpdateRequestStatus(req.id, RequestStatus.REJECTED, note) }, modifier = Modifier.weight(1f)) {
                                    Text(RequestStatus.REJECTED.label(language))
                                }
                            }
                        }
                    }
                }
            }

            // 3. Orders Admin
            2 -> LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(orders, key = { it.id }) { o ->
                    val st = OrderStatus.safeFrom(o.status)
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(o.orderNumber, style = MaterialTheme.typography.titleMedium)
                                StatusPill(st.label(language), StatusAmber.copy(alpha = 0.16f), StatusAmber)
                            }
                            Text(o.itemsSummary, style = MaterialTheme.typography.bodySmall)
                            Text("${formatAzn(o.totalAzn, strings.currency)} • ${o.pickupWindow}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(listOf(OrderStatus.CONFIRMED, OrderStatus.PREPARING, OrderStatus.READY_FOR_PICKUP, OrderStatus.COLLECTED, OrderStatus.CANCELLED)) { next ->
                                    FilterChip(
                                        selected = st == next,
                                        onClick = { onUpdateOrderStatus(o.id, next) },
                                        label = { Text(next.label(language)) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Catalog & Stock & Coupons
            3 -> {
                var cpnCode by remember { mutableStateOf("") }
                var cpnPercent by remember { mutableStateOf("10") }
                var cpnMin by remember { mutableStateOf("50") }
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        Button(onClick = onInitCatalog, enabled = !isBusy, modifier = Modifier.fillMaxWidth()) {
                            Text(strings.initCatalogBtn)
                        }
                    }
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(strings.addCoupon, style = MaterialTheme.typography.titleMedium)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(cpnCode, { cpnCode = it.uppercase() }, placeholder = { Text("RX10") }, singleLine = true, modifier = Modifier.weight(1.4f))
                                    OutlinedTextField(cpnPercent, { cpnPercent = it }, placeholder = { Text("%") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(0.8f))
                                    OutlinedTextField(cpnMin, { cpnMin = it }, placeholder = { Text("Min") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(0.8f))
                                }
                                OutlinedButton(
                                    onClick = {
                                        onCreateCoupon(cpnCode, cpnPercent.toDoubleOrNull() ?: 10.0, cpnMin.toDoubleOrNull() ?: 0.0) { cpnCode = "" }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text(strings.save) }
                            }
                        }
                    }
                    items(products, key = { it.id }) { prod ->
                        var stockText by remember(prod.stockQty) { mutableStateOf(prod.stockQty.toString()) }
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, if (prod.stockQty <= 5) StatusRose else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Column(Modifier.weight(1f)) {
                                    Text(prod.name, style = MaterialTheme.typography.titleSmall)
                                    Text("${prod.sku} • ${formatAzn(prod.finalPrice(), strings.currency)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                OutlinedTextField(
                                    value = stockText,
                                    onValueChange = { stockText = it },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.height(52.dp).padding(end = 2.dp).weight(0.45f)
                                )
                                Button(onClick = { onUpdateStock(prod.id, stockText.toLongOrNull() ?: prod.stockQty) }) {
                                    Text(strings.save)
                                }
                            }
                        }
                    }
                }
            }

            // 5. Support Ticket Management
            4 -> LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(tickets, key = { it.id }) { t ->
                    var reply by remember { mutableStateOf(t.staffReply) }
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("${t.subject} (${t.userEmail})", style = MaterialTheme.typography.titleSmall)
                            Text(t.message, style = MaterialTheme.typography.bodySmall)
                            OutlinedTextField(reply, { reply = it }, label = { Text(strings.staffReply) }, modifier = Modifier.fillMaxWidth())
                            Button(
                                onClick = { onReplyTicket(t.id, reply, TicketStatus.RESOLVED) },
                                enabled = reply.isNotBlank(),
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(strings.sendReply) }
                        }
                    }
                }
            }
        }
    }

    val booking = activeBookingForEdit
    if (booking != null) {
        var mileage by remember { mutableStateOf(booking.mileageKm.toString()) }
        var oil by remember { mutableStateOf(booking.replacedOil) }
        var visc by remember { mutableStateOf(booking.oilViscosity) }
        var qty by remember { mutableStateOf(booking.oilQuantityLiters.toString()) }
        var filters by remember { mutableStateOf(booking.replacedFilters) }
        var notes by remember { mutableStateOf(booking.technicianNotes) }

        ModalBottomSheet(onDismissRequest = { activeBookingForEdit = null }) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(strings.completeServiceIssueReceipt, style = MaterialTheme.typography.headlineMedium)
                Text("${booking.vehicleLabel} • ${booking.serviceName}", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(mileage, { mileage = it }, label = { Text(strings.mileageKm) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(oil, { oil = it }, label = { Text(strings.replacedOilLabel) }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(visc, { visc = it.uppercase() }, label = { Text(strings.viscosity) }, modifier = Modifier.weight(1f))
                    OutlinedTextField(qty, { qty = it }, label = { Text(strings.oilQtyLiters) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                }
                OutlinedTextField(filters, { filters = it }, label = { Text(strings.filtersLabel) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(notes, { notes = it }, label = { Text(strings.technicianNotes) }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = {
                        onCompleteBooking(
                            booking,
                            BookingStatus.COMPLETED,
                            mileage.toLongOrNull() ?: booking.mileageKm,
                            oil,
                            visc,
                            qty.toDoubleOrNull() ?: 0.0,
                            filters,
                            notes,
                            true
                        ) { activeBookingForEdit = null }
                    },
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) { Text(strings.completeServiceIssueReceipt) }
            }
        }
    }
}

@Composable
private fun MetricTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = StatusEmerald)
        }
    }
}
