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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import com.example.core.UiState
import com.example.data.AdminAccount
import com.example.data.BookingStatus
import com.example.data.EditableServiceOffering
import com.example.data.Order
import com.example.data.OrderStatus
import com.example.data.RequestStatus
import com.example.data.ServiceBooking
import com.example.data.ServiceRequest
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.RxEmptyState
import com.example.ui.components.RxErrorCard
import com.example.ui.components.RxLoadingBox
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatAzn
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusBlue
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusRose

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminOrdersTab(
    ordersState: UiState<List<Order>>,
    onUpdateOrderStatus: (Order, OrderStatus, Boolean) -> Unit,
    onUpdatePaymentStatus: (Order, String) -> Unit
) {
    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    var filterStatus by remember { mutableStateOf<OrderStatus?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var detailOrder by remember { mutableStateOf<Order?>(null) }

    val workflowStatuses = remember {
        listOf(
            OrderStatus.PENDING,
            OrderStatus.CONFIRMED,
            OrderStatus.PREPARING,
            OrderStatus.READY_FOR_PICKUP,
            OrderStatus.DELIVERING,
            OrderStatus.COMPLETED,
            OrderStatus.CANCELLED
        )
    }

    val filtered = remember(orders, filterStatus, searchQuery) {
        orders.filter { o ->
            val q = searchQuery.trim().lowercase()
            val matchQ = q.isEmpty() || o.orderNumber.lowercase().contains(q) || o.itemsSummary.lowercase().contains(q)
            val matchSt = filterStatus == null || o.status == filterStatus?.name
            matchQ && matchSt
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_orders_tab"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Sifariş nömrəsi və ya məhsul...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = filterStatus == null,
                        onClick = { filterStatus = null },
                        label = { Text("Hamısı (${orders.size})") }
                    )
                }
                items(workflowStatuses) { st ->
                    FilterChip(
                        selected = filterStatus == st,
                        onClick = { filterStatus = if (filterStatus == st) null else st },
                        label = { Text(st.az) }
                    )
                }
            }
        }
        when (ordersState) {
            is UiState.Loading -> item { RxLoadingBox() }
            is UiState.Error -> item { RxErrorCard(ordersState.message) }
            is UiState.Success -> if (filtered.isEmpty()) {
                item {
                    RxEmptyState(
                        icon = Icons.Filled.ReceiptLong,
                        title = "Sifariş tapılmadı",
                        description = "Seçilmiş filtr üzrə sifariş yoxdur."
                    )
                }
            } else {
                items(filtered, key = { it.id }) { o ->
                    val st = OrderStatus.safeFrom(o.status)
                    val color = when (st) {
                        OrderStatus.COMPLETED, OrderStatus.COLLECTED, OrderStatus.READY_FOR_PICKUP -> StatusEmerald
                        OrderStatus.CANCELLED, OrderStatus.REFUNDED -> StatusRose
                        OrderStatus.PREPARING, OrderStatus.CONFIRMED, OrderStatus.DELIVERING -> StatusBlue
                        else -> StatusAmber
                    }
                    Surface(
                        onClick = { detailOrder = o },
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(o.orderNumber, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                StatusPill(st.label(AppLanguage.AZ), color.copy(alpha = 0.16f), color)
                            }
                            Text(o.itemsSummary, style = MaterialTheme.typography.bodyMedium)
                            Text("${o.branchName} • ${o.pickupWindow} • ${o.paymentMethod}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(formatAzn(o.totalAzn), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("Statusu dəyiş →", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    val target = detailOrder
    if (target != null) {
        var notifyCustomer by remember { mutableStateOf(true) }
        ModalBottomSheet(
            onDismissRequest = { detailOrder = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Sifariş ${target.orderNumber}", style = MaterialTheme.typography.headlineSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(
                        text = OrderStatus.safeFrom(target.status).az,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    StatusPill(
                        text = if (target.stockDeducted) "Stok çıxılıb ✓" else "Stok çıxılmayıb",
                        containerColor = if (target.stockDeducted) StatusEmerald.copy(alpha = 0.16f) else StatusAmber.copy(alpha = 0.16f),
                        contentColor = if (target.stockDeducted) StatusEmerald else StatusAmber
                    )
                }
                Text("Müştəri ID: ${target.userId.take(12)}… • Filial: ${target.branchName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (target.items.isNotEmpty()) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Sifariş tərkibi (${target.itemCount} ədəd)", style = MaterialTheme.typography.labelLarge)
                            target.items.forEach { li ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${li.quantity}× ${li.name} (${li.sku})", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                    Text(formatAzn(li.unitPriceAzn * li.quantity), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                } else {
                    Text(target.itemsSummary, style = MaterialTheme.typography.bodyMedium)
                }
                Text("Ödəniş: ${target.paymentMethod} (${target.paymentStatus})", style = MaterialTheme.typography.bodySmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("PENDING_AT_BRANCH" to "Gözləyir", "PAID_VERIFIED" to "Təsdiqləndi", "REFUNDED" to "Geri ödənildi")) { (code, label) ->
                        FilterChip(
                            selected = target.paymentStatus == code,
                            onClick = {
                                onUpdatePaymentStatus(target, code)
                                detailOrder = target.copy(paymentStatus = code)
                            },
                            label = { Text(label) }
                        )
                    }
                }
                Text("Cəmi: ${formatAzn(target.totalAzn)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (target.note.isNotBlank()) Text("Qeyd: ${target.note}", style = MaterialTheme.typography.bodySmall)

                if (target.statusHistory.isNotEmpty()) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Status tarixçəsi", style = MaterialTheme.typography.labelLarge)
                            target.statusHistory.asReversed().forEach { h ->
                                Text("• $h", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Müştəriyə bildiriş göndər", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = notifyCustomer, onCheckedChange = { notifyCustomer = it })
                }

                Text("Yeni status seçin", style = MaterialTheme.typography.labelMedium)
                workflowStatuses.forEach { st ->
                    OutlinedButton(
                        onClick = {
                            onUpdateOrderStatus(target, st, notifyCustomer)
                            detailOrder = null
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text(st.az)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminServiceTab(
    bookingsState: UiState<List<ServiceBooking>>,
    requestsState: UiState<List<ServiceRequest>>,
    offeringsState: UiState<List<EditableServiceOffering>>,
    staffState: UiState<List<AdminAccount>>,
    isBusy: Boolean,
    onUpdateBooking: (ServiceBooking, BookingStatus, Long, String, String, Double, String, String, Boolean, String, String, () -> Unit) -> Unit,
    onUpdateRequest: (ServiceRequest, RequestStatus, String, String, String) -> Unit,
    onSaveOffering: (EditableServiceOffering, () -> Unit) -> Unit,
    onDeleteOffering: (EditableServiceOffering) -> Unit
) {
    val bookings = (bookingsState as? UiState.Success)?.data.orEmpty()
    val requests = (requestsState as? UiState.Success)?.data.orEmpty()
    val offerings = (offeringsState as? UiState.Success)?.data.orEmpty()
    val staffList = (staffState as? UiState.Success)?.data.orEmpty().filter { it.activeAdmin }

    var editingBooking by remember { mutableStateOf<ServiceBooking?>(null) }
    var editingRequest by remember { mutableStateOf<ServiceRequest?>(null) }
    var editingOffering by remember { mutableStateOf<EditableServiceOffering?>(null) }
    var deletingOffering by remember { mutableStateOf<EditableServiceOffering?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_service_tab"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        when (bookingsState) {
            is UiState.Loading -> item { RxLoadingBox() }
            is UiState.Error -> item { RxErrorCard(bookingsState.message) }
            is UiState.Success -> Unit
        }
        when (requestsState) {
            is UiState.Error -> item { RxErrorCard(requestsState.message) }
            else -> Unit
        }
        when (offeringsState) {
            is UiState.Error -> item { RxErrorCard(offeringsState.message) }
            else -> Unit
        }
        item { SectionHeader("Servis rezervasiyaları (${bookings.size})") }
        if (bookingsState is UiState.Success && bookings.isEmpty()) {
            item { RxEmptyState(Icons.Filled.Build, "Rezervasiya yoxdur", "Müştərilərin servis sifarişləri burada görünəcək.") }
        } else {
            items(bookings, key = { it.id }) { b ->
                val st = BookingStatus.safeFrom(b.status)
                Surface(
                    onClick = { editingBooking = b },
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(b.serviceName, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            StatusPill(st.az, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                        Text("${b.vehicleLabel} • ${b.appointmentDate} ${b.appointmentTime}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (b.assignedStaffName.isNotBlank()) {
                            Text("Təyin edilmiş usta: ${b.assignedStaffName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Text(formatAzn(b.priceAzn), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item { SectionHeader("Servis sorğuları (${requests.size})") }
        items(requests, key = { it.id }) { req ->
            val st = RequestStatus.safeFrom(req.status)
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(req.serviceType, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        StatusPill(st.az, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    Text("${req.vehicleLabel} • ${req.contactPhone} • ${req.preferredDate} ${req.preferredTime}", style = MaterialTheme.typography.bodySmall)
                    Text(req.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (req.assignedStaffName.isNotBlank()) {
                        Text("Təyin edilmiş əməkdaş: ${req.assignedStaffName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onUpdateRequest(req, RequestStatus.APPROVED, "Təsdiq olundu", req.assignedStaffUid, req.assignedStaffName) }, modifier = Modifier.height(48.dp)) { Text("Təsdiqlə") }
                        OutlinedButton(onClick = { editingRequest = req }, modifier = Modifier.height(48.dp)) { Text("Təyin et") }
                        OutlinedButton(onClick = { onUpdateRequest(req, RequestStatus.REJECTED, "Uyğun vaxt yoxdur", req.assignedStaffUid, req.assignedStaffName) }, modifier = Modifier.height(48.dp)) { Text("Rədd et") }
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = "Xidmət növləri və qiymətlər",
                actionLabel = "+ Yeni",
                onAction = { editingOffering = EditableServiceOffering() }
            )
        }
        items(offerings, key = { it.id }) { off ->
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(off.titleAz, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${off.durationMinutes} dəq • ${formatAzn(off.priceAzn)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row {
                        IconButton(onClick = { editingOffering = off }) { Icon(Icons.Filled.Edit, contentDescription = "Düzəliş") }
                        IconButton(onClick = { deletingOffering = off }) { Icon(Icons.Filled.Delete, contentDescription = "Sil", tint = StatusRose) }
                    }
                }
            }
        }
        item {
            OutlinedButton(
                onClick = { editingOffering = EditableServiceOffering() },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text("Yeni xidmət əlavə et")
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    val bk = editingBooking
    if (bk != null) {
        var status by remember { mutableStateOf(BookingStatus.safeFrom(bk.status)) }
        var km by remember { mutableStateOf(bk.mileageKm.toString()) }
        var oil by remember { mutableStateOf(bk.replacedOil) }
        var visc by remember { mutableStateOf(bk.oilViscosity) }
        var qty by remember { mutableStateOf(if (bk.oilQuantityLiters > 0) bk.oilQuantityLiters.toString() else "4.0") }
        var filters by remember { mutableStateOf(bk.replacedFilters) }
        var notes by remember { mutableStateOf(bk.technicianNotes) }
        var assignedUid by remember { mutableStateOf(bk.assignedStaffUid) }
        var assignedName by remember { mutableStateOf(bk.assignedStaffName) }
        var issueReceipt by remember { mutableStateOf(true) }

        ModalBottomSheet(
            onDismissRequest = { editingBooking = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("${bk.serviceName} — ${bk.vehicleLabel}", style = MaterialTheme.typography.titleLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(BookingStatus.entries) { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st.az) })
                    }
                }
                OutlinedTextField(assignedName, { assignedName = it }, label = { Text("Təyin edilmiş usta / əməkdaş") }, modifier = Modifier.fillMaxWidth())
                if (staffList.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(staffList, key = { it.userId }) { stf ->
                            FilterChip(
                                selected = assignedUid == stf.userId,
                                onClick = {
                                    assignedUid = stf.userId
                                    assignedName = stf.fullName
                                },
                                label = { Text(stf.fullName) }
                            )
                        }
                    }
                }
                OutlinedTextField(km, { km = it }, label = { Text("Yürüş (km)") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(oil, { oil = it }, label = { Text("Dəyişilən yağ") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(visc, { visc = it }, label = { Text("Viskozluq") }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(qty, { qty = it }, label = { Text("Yağ həcmi (L)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(filters, { filters = it }, label = { Text("Dəyişilən filtrlər") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(notes, { notes = it }, label = { Text("Usta qeydi") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                if (status == BookingStatus.COMPLETED) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Rəqəmsal servis çeki yarat", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = issueReceipt, onCheckedChange = { issueReceipt = it })
                    }
                }
                Button(
                    onClick = {
                        onUpdateBooking(
                            bk, status, km.toLongOrNull() ?: bk.mileageKm, oil, visc,
                            qty.toDoubleOrNull() ?: 0.0, filters, notes, issueReceipt,
                            assignedUid.trim(), assignedName.trim()
                        ) { editingBooking = null }
                    },
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) { Text("Yadda saxla") }
            }
        }
    }

    val rq = editingRequest
    if (rq != null) {
        var reqStatus by remember { mutableStateOf(RequestStatus.safeFrom(rq.status)) }
        var staffNote by remember { mutableStateOf(rq.staffNote) }
        var assignedUid by remember { mutableStateOf(rq.assignedStaffUid) }
        var assignedName by remember { mutableStateOf(rq.assignedStaffName) }
        ModalBottomSheet(
            onDismissRequest = { editingRequest = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Sorğunu təsdiqlə və təyin et", style = MaterialTheme.typography.headlineSmall)
                Text("${rq.serviceType} • ${rq.vehicleLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(RequestStatus.entries) { st ->
                        FilterChip(selected = reqStatus == st, onClick = { reqStatus = st }, label = { Text(st.az) })
                    }
                }
                OutlinedTextField(assignedName, { assignedName = it }, label = { Text("Təyin edilmiş usta / əməkdaş") }, modifier = Modifier.fillMaxWidth())
                if (staffList.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(staffList, key = { it.userId }) { stf ->
                            FilterChip(
                                selected = assignedUid == stf.userId,
                                onClick = {
                                    assignedUid = stf.userId
                                    assignedName = stf.fullName
                                },
                                label = { Text(stf.fullName) }
                            )
                        }
                    }
                }
                OutlinedTextField(staffNote, { staffNote = it }, label = { Text("Qeyd / cavab") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        onUpdateRequest(rq, reqStatus, staffNote.trim(), assignedUid.trim(), assignedName.trim())
                        editingRequest = null
                    },
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) { Text("Yadda saxla") }
            }
        }
    }

    val pendingDeleteOff = deletingOffering
    if (pendingDeleteOff != null) {
        ConfirmDeleteDialog(
            title = "Xidməti sil?",
            message = "\"${pendingDeleteOff.titleAz}\" xidmətini siyahıdan silmək istədiyinizə əminsiniz?",
            onConfirm = {
                onDeleteOffering(pendingDeleteOff)
                deletingOffering = null
            },
            onDismiss = { deletingOffering = null }
        )
    }

    val off = editingOffering
    if (off != null) {
        var titleAz by remember { mutableStateOf(off.titleAz) }
        var category by remember { mutableStateOf(off.category) }
        var duration by remember { mutableStateOf(off.durationMinutes.toString()) }
        var price by remember { mutableStateOf(if (off.priceAzn > 0) off.priceAzn.toString() else "") }
        ModalBottomSheet(onDismissRequest = { editingOffering = null }) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(if (off.id.isBlank()) "Yeni xidmət" else "Xidmətə düzəliş", style = MaterialTheme.typography.headlineSmall)
                OutlinedTextField(titleAz, { titleAz = it }, label = { Text("Xidmət adı") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(category, { category = it.uppercase() }, label = { Text("Kateqoriya") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(duration, { duration = it }, label = { Text("Müddət (dəq)") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(price, { price = it }, label = { Text("Qiymət (AZN)") }, modifier = Modifier.weight(1f))
                }
                Button(
                    onClick = {
                        onSaveOffering(
                            off.copy(
                                titleAz = titleAz.trim(),
                                category = category.trim().ifEmpty { "OIL_CHANGE" },
                                durationMinutes = duration.toLongOrNull() ?: 45L,
                                priceAzn = price.toDoubleOrNull() ?: 0.0
                            )
                        ) { editingOffering = null }
                    },
                    enabled = !isBusy && titleAz.trim().length >= 2,
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) { Text("Yadda saxla") }
            }
        }
    }
}
