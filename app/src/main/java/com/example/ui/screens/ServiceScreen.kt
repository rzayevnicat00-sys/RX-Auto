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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AppLanguage
import com.example.core.RxStrings
import com.example.core.UiState
import com.example.data.BookingStatus
import com.example.data.Branch
import com.example.data.RequestStatus
import com.example.data.ServiceBooking
import com.example.data.ServiceOffering
import com.example.data.ServiceRequest
import com.example.data.Vehicle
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
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun ServiceScreen(
    language: AppLanguage,
    strings: RxStrings,
    vehiclesState: UiState<List<Vehicle>>,
    branchesState: UiState<List<Branch>>,
    bookingsState: UiState<List<ServiceBooking>>,
    requestsState: UiState<List<ServiceRequest>>,
    liveOfferings: List<ServiceOffering> = emptyList(),
    isBusy: Boolean,
    onCreateBooking: (Vehicle, Branch, ServiceOffering, String, String, () -> Unit) -> Unit,
    onCancelBooking: (String) -> Unit,
    onCreateRequest: (String, String, String, String, String, String, String, () -> Unit) -> Unit,
    onNavigateGarage: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val vehicles = (vehiclesState as? UiState.Success)?.data.orEmpty()
    val branch = (branchesState as? UiState.Success)?.data?.firstOrNull { it.activeBranch }
    val bookings = (bookingsState as? UiState.Success)?.data.orEmpty()
    val requests = (requestsState as? UiState.Success)?.data.orEmpty()
    val offerings = liveOfferings

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("service_screen")
    ) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text(strings.tabBook) })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text(strings.tabRequest) })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text(strings.tabMyServices) })
        }

        when (selectedTab) {
            0 -> {
                when (branchesState) {
                    is UiState.Loading -> RxLoadingBox()
                    is UiState.Error -> RxErrorCard(branchesState.message)
                    is UiState.Success -> BookAppointmentTab(
                        language = language,
                        strings = strings,
                        vehicles = vehicles,
                        branch = branch,
                        offerings = offerings,
                        existingBookings = bookings,
                        isBusy = isBusy,
                        onCreateBooking = { v, b, o, d, t ->
                            onCreateBooking(v, b, o, d, t) { selectedTab = 2 }
                        },
                        onNavigateGarage = onNavigateGarage
                    )
                }
            }
            1 -> ServiceRequestTab(
                language = language,
                strings = strings,
                vehicles = vehicles,
                offerings = offerings,
                isBusy = isBusy,
                onSubmit = { vId, vLbl, phone, srv, desc, date, time ->
                    onCreateRequest(vId, vLbl, phone, srv, desc, date, time) { selectedTab = 2 }
                }
            )
            2 -> MyServicesTab(
                language = language,
                strings = strings,
                bookings = bookings,
                requests = requests,
                onCancelBooking = onCancelBooking
            )
        }
    }
}

@Composable
private fun BookAppointmentTab(
    language: AppLanguage,
    strings: RxStrings,
    vehicles: List<Vehicle>,
    branch: Branch?,
    offerings: List<ServiceOffering>,
    existingBookings: List<ServiceBooking>,
    isBusy: Boolean,
    onCreateBooking: (Vehicle, Branch, ServiceOffering, String, String) -> Unit,
    onNavigateGarage: () -> Unit
) {
    if (branch == null) {
        RxEmptyState(
            icon = Icons.Filled.Build,
            title = strings.serviceTitle,
            description = "Aktiv filial hələ konfiqurasiya edilməyib. Admin Paneldən filial əlavə edin."
        )
        return
    }
    if (offerings.isEmpty()) {
        RxEmptyState(
            icon = Icons.Filled.Build,
            title = strings.serviceTitle,
            description = "Aktiv servis xidməti tapılmadı. Admin Paneldən xidmət növlərini əlavə edin."
        )
        return
    }
    var selectedVehicleId by remember(vehicles) { mutableStateOf(vehicles.firstOrNull { it.primaryVehicle }?.id ?: vehicles.firstOrNull()?.id) }
    var selectedOfferingId by remember(offerings) { mutableStateOf(offerings.first().id) }
    val selectedOffering = offerings.firstOrNull { it.id == selectedOfferingId } ?: offerings.first()
    val nextDays = remember {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        (0..6).map {
            val d = fmt.format(cal.time)
            cal.add(Calendar.DAY_OF_YEAR, 1)
            d
        }
    }
    val timeSlots = remember { listOf("09:30", "10:30", "11:30", "13:00", "14:30", "16:00", "17:30") }
    var selectedDate by remember { mutableStateOf(nextDays.first()) }
    var selectedTime by remember { mutableStateOf(timeSlots.first()) }

    val selectedVehicle = vehicles.firstOrNull { it.id == selectedVehicleId }
    val slotCount = existingBookings.count {
        it.appointmentDate == selectedDate &&
            it.appointmentTime == selectedTime &&
            it.status != "CANCELLED"
    }
    val slotFull = slotCount >= branch.serviceBayCount.toInt().coerceAtLeast(1)

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(MaterialTheme.shapes.large)
            ) {
                Image(
                    painter = painterResource(R.drawable.img_workshop_service),
                    contentDescription = strings.serviceTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f))))
                )
                Column(
                    Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Text(strings.serviceTitle, style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.Bold)
                    Text("${branch.name} • ${branch.serviceBayCount} bays", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.82f))
                }
            }
        }

        if (vehicles.isEmpty()) {
            item {
                RxEmptyState(
                    icon = Icons.Filled.DirectionsCar,
                    title = strings.noVehicleTitle,
                    description = strings.noVehicleDesc,
                    actionLabel = strings.addVehicle,
                    onAction = onNavigateGarage
                )
            }
        } else {
            item {
                Text("1. ${strings.selectVehicle}", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(vehicles, key = { it.id }) { v ->
                        FilterChip(
                            selected = v.id == selectedVehicleId,
                            onClick = { selectedVehicleId = v.id },
                            label = { Text(v.displayName()) }
                        )
                    }
                }
            }

            item { Text("2. ${strings.selectService}", style = MaterialTheme.typography.titleMedium) }
            items(offerings, key = { it.id }) { srv ->
                val isSelected = srv.id == selectedOffering.id
                Surface(
                    onClick = { selectedOfferingId = srv.id },
                    shape = MaterialTheme.shapes.medium,
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(srv.title(language), style = MaterialTheme.typography.titleMedium)
                            Text("${srv.durationMinutes} min", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(formatAzn(srv.priceAzn, strings.currency), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            item {
                Text("3. ${strings.selectDate}", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(nextDays) { d ->
                        FilterChip(selected = selectedDate == d, onClick = { selectedDate = d }, label = { Text(d.takeLast(5)) })
                    }
                }
            }

            item {
                Text("4. ${strings.selectTime}", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(timeSlots) { t ->
                        FilterChip(selected = selectedTime == t, onClick = { selectedTime = t }, label = { Text(t) })
                    }
                }
                if (slotFull) {
                    Spacer(Modifier.height(6.dp))
                    Text(strings.slotFullWarning, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }

            item {
                Button(
                    onClick = {
                        if (selectedVehicle != null) {
                            onCreateBooking(selectedVehicle, branch, selectedOffering, selectedDate, selectedTime)
                        }
                    },
                    enabled = !isBusy && selectedVehicle != null && !slotFull,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("confirm_booking_button")
                ) {
                    Text("${strings.confirmBooking} • ${formatAzn(selectedOffering.priceAzn, strings.currency)}")
                }
            }
        }
    }
}

@Composable
private fun ServiceRequestTab(
    language: AppLanguage,
    strings: RxStrings,
    vehicles: List<Vehicle>,
    offerings: List<ServiceOffering>,
    isBusy: Boolean,
    onSubmit: (String, String, String, String, String, String, String) -> Unit
) {
    var vehicleLabel by remember(vehicles) { mutableStateOf(vehicles.firstOrNull()?.displayName() ?: "") }
    val vehicleId = vehicles.firstOrNull { it.displayName() == vehicleLabel }?.id ?: ""
    var phone by remember { mutableStateOf("+994 ") }
    var serviceType by remember(offerings) { mutableStateOf(offerings.firstOrNull()?.title(language) ?: "") }
    var desc by remember { mutableStateOf("") }
    var prefDate by remember { mutableStateOf("") }
    var prefTime by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedTextField(vehicleLabel, { vehicleLabel = it }, label = { Text(strings.selectVehicle) }, modifier = Modifier.fillMaxWidth())
        }
        item {
            OutlinedTextField(phone, { phone = it }, label = { Text(strings.contactPhone) }, modifier = Modifier.fillMaxWidth())
        }
        item {
            OutlinedTextField(serviceType, { serviceType = it }, label = { Text(strings.selectService) }, modifier = Modifier.fillMaxWidth())
        }
        item {
            OutlinedTextField(desc, { desc = it }, label = { Text(strings.serviceReqDesc) }, minLines = 3, modifier = Modifier.fillMaxWidth())
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(prefDate, { prefDate = it }, label = { Text(strings.preferredDate) }, modifier = Modifier.weight(1f))
                OutlinedTextField(prefTime, { prefTime = it }, label = { Text(strings.preferredTime) }, modifier = Modifier.weight(1f))
            }
        }
        item {
            Button(
                onClick = { onSubmit(vehicleId, vehicleLabel, phone, serviceType, desc, prefDate, prefTime) },
                enabled = !isBusy && vehicleLabel.isNotBlank() && phone.trim().length >= 5 && desc.trim().length >= 4,
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("submit_request_button")
            ) {
                Text(strings.submitRequest)
            }
        }
    }
}

@Composable
private fun MyServicesTab(
    language: AppLanguage,
    strings: RxStrings,
    bookings: List<ServiceBooking>,
    requests: List<ServiceRequest>,
    onCancelBooking: (String) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { SectionHeader(strings.myBookings) }
        if (bookings.isEmpty()) {
            item { RxEmptyState(Icons.Filled.EventAvailable, strings.myBookings, strings.noBookingsYet) }
        } else {
            items(bookings, key = { it.id }) { b ->
                val st = BookingStatus.safeFrom(b.status)
                val color = when (st) {
                    BookingStatus.COMPLETED -> StatusEmerald
                    BookingStatus.IN_SERVICE, BookingStatus.WAITING_PARTS -> StatusAmber
                    BookingStatus.CANCELLED -> StatusRose
                    else -> StatusBlue
                }
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(b.serviceName, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            StatusPill(st.label(language), color.copy(alpha = 0.16f), color)
                        }
                        Text("${b.vehicleLabel} • ${b.appointmentDate} ${b.appointmentTime}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (b.replacedOil.isNotBlank()) {
                            Text("${strings.replacedOilLabel}: ${b.replacedOil} ${b.oilViscosity} (${b.oilQuantityLiters}L)", style = MaterialTheme.typography.bodySmall, color = StatusEmerald)
                        }
                        if (b.technicianNotes.isNotBlank()) {
                            Text("${strings.technicianNotes}: ${b.technicianNotes}", style = MaterialTheme.typography.bodySmall)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(formatAzn(b.priceAzn, strings.currency), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            if (st == BookingStatus.BOOKED || st == BookingStatus.CONFIRMED) {
                                OutlinedButton(onClick = { onCancelBooking(b.id) }) { Text(strings.cancel) }
                            }
                        }
                    }
                }
            }
        }

        item { SectionHeader(strings.myRequests) }
        if (requests.isEmpty()) {
            item { RxEmptyState(Icons.Filled.Build, strings.myRequests, strings.noRequestsYet) }
        } else {
            items(requests, key = { it.id }) { req ->
                val st = RequestStatus.safeFrom(req.status)
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(req.serviceType, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            StatusPill(st.label(language), MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                        Text("${req.vehicleLabel} • ${req.preferredDate} ${req.preferredTime}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(req.description, style = MaterialTheme.typography.bodySmall)
                        if (req.staffNote.isNotBlank()) {
                            Text(req.staffNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}
