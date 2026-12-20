package com.example.ui.screens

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.RxStrings
import com.example.core.UiState
import com.example.data.CompatibilityLevel
import com.example.data.FuelType
import com.example.data.OilCompatibilityEngine
import com.example.data.Product
import com.example.data.ServiceHistoryRecord
import com.example.data.Vehicle
import com.example.ui.components.CompatibilityBadge
import com.example.ui.components.RxEmptyState
import com.example.ui.components.RxErrorCard
import com.example.ui.components.RxLoadingBox
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatAzn
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusEmerald

@Composable
fun GarageScreen(
    language: AppLanguage,
    strings: RxStrings,
    vehiclesState: UiState<List<Vehicle>>,
    productsState: UiState<List<Product>>,
    historyState: UiState<List<ServiceHistoryRecord>>,
    isBusy: Boolean,
    onSaveVehicle: (Vehicle, () -> Unit) -> Unit,
    onSetPrimary: (String, List<Vehicle>) -> Unit,
    onDeleteVehicle: (String) -> Unit,
    onAddToCart: (Product) -> Unit
) {
    var editingVehicle by remember { mutableStateOf<Vehicle?>(null) }
    var showVehicleSheet by remember { mutableStateOf(false) }

    val vehicles = (vehiclesState as? UiState.Success)?.data.orEmpty()
    val primaryVehicle = vehicles.firstOrNull { it.primaryVehicle } ?: vehicles.firstOrNull()
    val products = (productsState as? UiState.Success)?.data.orEmpty()
    val history = (historyState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("garage_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionHeader(
                title = strings.garageTitle,
                actionLabel = "+ ${strings.addVehicle}",
                onAction = {
                    editingVehicle = null
                    showVehicleSheet = true
                }
            )
        }

        when (vehiclesState) {
            is UiState.Loading -> item { RxLoadingBox() }
            is UiState.Error -> item { RxErrorCard(vehiclesState.message) }
            is UiState.Success -> {
                if (vehicles.isEmpty()) {
                    item {
                        RxEmptyState(
                            icon = Icons.Filled.DirectionsCar,
                            title = strings.noVehicleTitle,
                            description = strings.noVehicleDesc,
                            actionLabel = strings.addVehicle,
                            onAction = { editingVehicle = null; showVehicleSheet = true }
                        )
                    }
                } else {
                    items(vehicles, key = { it.id }) { v ->
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (v.primaryVehicle) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(v.displayName(), style = MaterialTheme.typography.titleLarge)
                                        Text(
                                            "${v.engineType} • ${FuelType.safeFrom(v.fuelType).label(language)} • ${v.engineCapacityLiters}L",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (v.primaryVehicle) {
                                        StatusPill(strings.primaryBadge, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (v.requiredViscosity.isNotBlank()) {
                                        StatusPill(v.requiredViscosity, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                                    }
                                    StatusPill("${v.lastMileageKm} km", MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.onSurface)
                                    if (v.plateNumber.isNotBlank()) {
                                        StatusPill(v.plateNumber, MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.onSurface)
                                    }
                                }
                                if (v.requiredApproval.isNotBlank()) {
                                    Text("${strings.approvals}: ${v.requiredApproval}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (!v.primaryVehicle) {
                                        OutlinedButton(onClick = { onSetPrimary(v.id, vehicles) }) {
                                            Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.size(4.dp))
                                            Text(strings.setPrimary)
                                        }
                                    }
                                    IconButton(onClick = { editingVehicle = v; showVehicleSheet = true }) {
                                        Icon(Icons.Filled.Edit, contentDescription = strings.editVehicle)
                                    }
                                    IconButton(onClick = { onDeleteVehicle(v.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = strings.deleteVehicle, tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Smart Oil Compatibility Section
        if (primaryVehicle != null && products.isNotEmpty()) {
            item { SectionHeader(title = "${strings.compatibleOils} — ${primaryVehicle.make} ${primaryVehicle.model}") }
            val evaluated = products
                .map { it to OilCompatibilityEngine.evaluate(primaryVehicle, it) }
                .filter { it.second != CompatibilityLevel.MANUAL_CONFIRMATION_REQUIRED }
            if (evaluated.isEmpty()) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = StatusAmber.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(strings.compatManualConfirm, style = MaterialTheme.typography.titleMedium, color = StatusAmber)
                            Text(strings.vinNotice, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            } else {
                items(evaluated, key = { it.first.id }) { (prod, level) ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${prod.brand} ${prod.name}", style = MaterialTheme.typography.titleMedium)
                                    Text("${prod.viscosity} • ${prod.packageSize} • ${prod.oemApprovals}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(formatAzn(prod.finalPrice(), strings.currency), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            CompatibilityBadge(level, strings, Modifier.fillMaxWidth())
                            OutlinedButton(
                                onClick = { onAddToCart(prod) },
                                enabled = prod.stockQty > 0,
                                modifier = Modifier.align(Alignment.End)
                            ) { Text(strings.addToCart) }
                        }
                    }
                }
            }
        }

        // Maintenance Reminders (strictly honest — based on recorded history only)
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(strings.maintenanceReminders, style = MaterialTheme.typography.titleMedium)
                    }
                    val lastRecord = history.firstOrNull { primaryVehicle == null || it.vehicleId == primaryVehicle.id }
                    if (lastRecord != null) {
                        Text(
                            text = "${lastRecord.vehicleLabel} • ${lastRecord.serviceDate} • ${lastRecord.mileageKm} km",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${lastRecord.oilBrand} ${lastRecord.oilViscosity} (${lastRecord.oilQuantityLiters}L)",
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusEmerald
                        )
                    }
                    Text(
                        text = strings.reminderNotice,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Immutable Digital Service History Receipts
        item { SectionHeader(title = strings.serviceHistoryTitle) }
        if (history.isEmpty()) {
            item {
                RxEmptyState(
                    icon = Icons.Filled.History,
                    title = strings.serviceHistoryTitle,
                    description = strings.noHistoryYet
                )
            }
        } else {
            items(history, key = { it.id }) { rec ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${strings.receiptNumber} ${rec.receiptNumber}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text(rec.serviceDate, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(rec.vehicleLabel, style = MaterialTheme.typography.titleMedium)
                        Text("${rec.mileageKm} km • ${rec.oilBrand} ${rec.oilViscosity} (${rec.oilQuantityLiters}L)", style = MaterialTheme.typography.bodySmall)
                        if (rec.filtersReplaced.isNotBlank()) {
                            Text("${strings.filtersLabel}: ${rec.filtersReplaced}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("${strings.total}: ${formatAzn(rec.totalCostAzn, strings.currency)}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showVehicleSheet) {
        VehicleEditorSheet(
            language = language,
            strings = strings,
            initial = editingVehicle,
            isFirst = vehicles.isEmpty(),
            isBusy = isBusy,
            onDismiss = { showVehicleSheet = false },
            onSave = { v -> onSaveVehicle(v) { showVehicleSheet = false } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VehicleEditorSheet(
    language: AppLanguage,
    strings: RxStrings,
    initial: Vehicle?,
    isFirst: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (Vehicle) -> Unit
) {
    var make by remember { mutableStateOf(initial?.make ?: "") }
    var model by remember { mutableStateOf(initial?.model ?: "") }
    var year by remember { mutableStateOf(initial?.year?.toString() ?: "2020") }
    var engineType by remember { mutableStateOf(initial?.engineType ?: "") }
    var fuelType by remember { mutableStateOf(FuelType.safeFrom(initial?.fuelType)) }
    var capacity by remember { mutableStateOf(initial?.engineCapacityLiters?.toString() ?: "2.0") }
    var vin by remember { mutableStateOf(initial?.vin ?: "") }
    var plate by remember { mutableStateOf(initial?.plateNumber ?: "") }
    var reqVisc by remember { mutableStateOf(initial?.requiredViscosity ?: "") }
    var reqApproval by remember { mutableStateOf(initial?.requiredApproval ?: "") }
    var mileage by remember { mutableStateOf(initial?.lastMileageKm?.toString() ?: "0") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(if (initial == null) strings.addVehicle else strings.editVehicle, style = MaterialTheme.typography.headlineMedium)
            Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceContainer) {
                Text(strings.vinNotice, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(10.dp))
            }
            OutlinedTextField(make, { make = it }, label = { Text(strings.make) }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("vehicle_make_input"))
            OutlinedTextField(model, { model = it }, label = { Text(strings.model) }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("vehicle_model_input"))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(year, { year = it }, label = { Text(strings.year) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(capacity, { capacity = it }, label = { Text(strings.capacityLiters) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
            }
            OutlinedTextField(engineType, { engineType = it }, label = { Text(strings.engineType) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Text(strings.fuelType, style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(FuelType.entries) { f ->
                    FilterChip(selected = fuelType == f, onClick = { fuelType = f }, label = { Text(f.label(language)) })
                }
            }
            OutlinedTextField(reqVisc, { reqVisc = it.uppercase() }, label = { Text(strings.requiredViscosity) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(reqApproval, { reqApproval = it }, label = { Text(strings.requiredApproval) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(mileage, { mileage = it }, label = { Text(strings.mileageKm) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(vin, { vin = it.uppercase() }, label = { Text(strings.vinOptional) }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(plate, { plate = it.uppercase() }, label = { Text(strings.plateOptional) }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = {
                    onSave(
                        Vehicle(
                            id = initial?.id ?: "",
                            make = make.trim(),
                            model = model.trim(),
                            year = year.toLongOrNull() ?: 2020L,
                            engineType = engineType.trim().ifEmpty { "Standard" },
                            fuelType = fuelType.name,
                            engineCapacityLiters = capacity.toDoubleOrNull() ?: 2.0,
                            vin = vin.trim(),
                            plateNumber = plate.trim(),
                            requiredViscosity = reqVisc.trim(),
                            requiredApproval = reqApproval.trim(),
                            lastMileageKm = mileage.toLongOrNull() ?: 0L,
                            primaryVehicle = initial?.primaryVehicle ?: isFirst
                        )
                    )
                },
                enabled = !isBusy && make.isNotBlank() && model.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_vehicle_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text(strings.save)
            }
        }
    }
}
