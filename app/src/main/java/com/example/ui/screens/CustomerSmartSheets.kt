package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.OilBarrel
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AuthenticityRecord
import com.example.data.MaintenanceReminder
import com.example.data.Order
import com.example.data.Vehicle
import com.example.data.WarrantyClaim
import com.example.ui.components.RxEmptyState
import com.example.ui.components.StatusPill
import com.example.ui.theme.QuickCircleEnd
import com.example.ui.theme.QuickCircleStart
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusRose
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickActionsSheet(
    onDismiss: () -> Unit,
    onOpenAi: () -> Unit,
    onOpenAiPhoto: () -> Unit,
    onOpenAuthenticity: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenWarranty: () -> Unit,
    onOpenService: () -> Unit,
    onOpenStore: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Sürətli panel", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                "Bütün ağıllı RX Auto alətlərinə bir toxunuşla keçid.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            QuickSheetRow(Icons.Filled.AutoAwesome, "RX AI Köməkçi", "Yağ, filtr və texniki məsləhət") {
                onDismiss(); onOpenAi()
            }
            QuickSheetRow(Icons.Filled.AutoAwesome, "Şəkillə yoxla (RX AI)", "Etiket və ya xəta kodu şəkli yüklə") {
                onDismiss(); onOpenAiPhoto()
            }
            QuickSheetRow(Icons.Filled.QrCodeScanner, "Məhsulun orijinallığı", "QR və ya seriya nömrəsi ilə yoxlama") {
                onDismiss(); onOpenAuthenticity()
            }
            QuickSheetRow(Icons.Filled.OilBarrel, "Yağ dəyişmə xatırlatması", "Yürüş və interval izləmə") {
                onDismiss(); onOpenReminders()
            }
            QuickSheetRow(Icons.Filled.VerifiedUser, "Zəmanət və qaytarılma", "Müraciət göndər və statusu izlə") {
                onDismiss(); onOpenWarranty()
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { onDismiss(); onOpenService() },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Filled.Build, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Onlayn servis")
                }
                Button(
                    onClick = { onDismiss(); onOpenStore() },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Filled.LocalOffer, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Mağaza")
                }
            }
        }
    }
}

@Composable
private fun QuickSheetRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(QuickCircleStart, QuickCircleEnd))),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = Color.White, modifier = Modifier.size(22.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthenticityCheckSheet(
    onVerifyCode: suspend (String) -> Result<AuthenticityRecord?>,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var serialInput by remember { mutableStateOf("") }
    var isChecking by remember { mutableStateOf(false) }
    var hasChecked by remember { mutableStateOf(false) }
    var resultRecord by remember { mutableStateOf<AuthenticityRecord?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Filled.QrCodeScanner, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Məhsulun orijinallıq yoxlanışı", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            Text(
                "Qablaşdırmadakı seriya nömrəsini və ya QR kod mətnini daxil edin. Nəticə yalnız RX Auto-nun rəsmi təchizatçı bazasından gəlir.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = serialInput,
                onValueChange = { serialInput = it; hasChecked = false; errorMsg = null },
                label = { Text("QR / Seriya kodu") },
                placeholder = { Text("Məs: RX-2026-004821") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("authenticity_code_input")
            )
            Button(
                onClick = {
                    val code = serialInput.trim()
                    if (code.length < 4) {
                        errorMsg = "Ən azı 4 simvol daxil edin."
                        return@Button
                    }
                    scope.launch {
                        isChecking = true
                        errorMsg = null
                        val res = onVerifyCode(code)
                        isChecking = false
                        hasChecked = true
                        if (res.isSuccess) {
                            resultRecord = res.getOrNull()
                        } else {
                            resultRecord = null
                            errorMsg = res.exceptionOrNull()?.localizedMessage ?: "Yoxlama zamanı xəta baş verdi."
                        }
                    }
                },
                enabled = !isChecking,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("authenticity_verify_button")
            ) {
                if (isChecking) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Text("Yoxla")
                }
            }

            if (errorMsg != null) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = StatusRose.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, StatusRose.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(errorMsg.orEmpty(), modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodySmall, color = StatusRose)
                }
            }

            if (hasChecked && errorMsg == null) {
                val rec = resultRecord
                if (rec != null && rec.verifiedAuthentic) {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = StatusEmerald.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, StatusEmerald.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.Verified, contentDescription = null, tint = StatusEmerald)
                                Text("Rəsmi bazada təsdiqləndi", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = StatusEmerald)
                            }
                            Text("Məhsul: ${rec.productName}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            if (rec.brand.isNotBlank()) Text("Brend: ${rec.brand}", style = MaterialTheme.typography.bodySmall)
                            if (rec.productSku.isNotBlank()) Text("SKU: ${rec.productSku}", style = MaterialTheme.typography.bodySmall)
                            Text("Rəsmi təchizatçı: ${rec.supplierName}", style = MaterialTheme.typography.bodySmall)
                            if (rec.batchNumber.isNotBlank()) Text("Partiya: ${rec.batchNumber}", style = MaterialTheme.typography.bodySmall)
                            if (rec.manufactureDate.isNotBlank()) Text("İstehsal tarixi: ${rec.manufactureDate}", style = MaterialTheme.typography.bodySmall)
                            if (rec.originCountry.isNotBlank()) Text("Mənşə: ${rec.originCountry}", style = MaterialTheme.typography.bodySmall)
                            StatusPill("Yoxlanılma sayı: ${rec.verificationCount}", StatusEmerald.copy(alpha = 0.2f), StatusEmerald)
                            if (rec.verificationCount > 5L) {
                                Text(
                                    "Diqqət: bu kod çox sayda yoxlanılıb. Qablaşdırmanın bütövlüyünü RX Auto filialında da təsdiqləyin.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StatusAmber
                                )
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = StatusAmber.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, StatusAmber.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.Warning, contentDescription = null, tint = StatusAmber)
                                Text("Rəsmi bazada tapılmadı", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = StatusAmber)
                            }
                            Text(
                                "Bu seriya nömrəsi hazırda RX Auto-nun rəsmi təchizatçı reyestrində qeydiyyatda deyil. Kodun düzgün yazıldığını yoxlayın və ya filial əməkdaşımızla əlaqə saxlayın.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OilRemindersSheet(
    vehicles: List<Vehicle>,
    reminders: List<MaintenanceReminder>,
    isBusy: Boolean,
    onSaveReminder: (MaintenanceReminder, () -> Unit) -> Unit,
    onDeleteReminder: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedVehicle by remember(vehicles) { mutableStateOf(vehicles.firstOrNull { it.primaryVehicle } ?: vehicles.firstOrNull()) }
    var lastDate by remember { mutableStateOf("") }
    var lastKm by remember(selectedVehicle) { mutableStateOf(selectedVehicle?.lastMileageKm?.toString().orEmpty()) }
    var currentKm by remember(selectedVehicle) { mutableStateOf(selectedVehicle?.lastMileageKm?.toString().orEmpty()) }
    var intervalKm by remember { mutableStateOf("8000") }
    var oilSpec by remember(selectedVehicle) { mutableStateOf(selectedVehicle?.requiredViscosity.orEmpty()) }
    var notes by remember { mutableStateOf("") }
    var editingId by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Yağ dəyişmə xatırlatması", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            if (reminders.isEmpty()) {
                RxEmptyState(
                    icon = Icons.Filled.OilBarrel,
                    title = "Xatırlatma yoxdur",
                    description = "Son yağ dəyişmə tarixini və yürüşü daxil edin."
                )
            } else {
                reminders.forEach { r ->
                    val statusColor = when {
                        r.isOverdue() -> StatusRose
                        r.isDueSoon() -> StatusAmber
                        else -> StatusEmerald
                    }
                    val statusText = when {
                        r.isOverdue() -> "Vaxtı keçib (${r.remainingKm()} km)"
                        r.isDueSoon() -> "Yaxınlaşır (${r.remainingKm()} km qalıb)"
                        else -> "${r.remainingKm()} km qalıb"
                    }
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(r.vehicleLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                StatusPill(statusText, statusColor.copy(alpha = 0.16f), statusColor)
                            }
                            LinearProgressIndicator(
                                progress = { r.progressFraction() },
                                color = statusColor,
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp))
                            )
                            Text(
                                "Son dəyişim: ${r.lastOilChangeDate.ifBlank { "-" }} (${r.lastOilChangeMileageKm} km) • Hədəf: ${r.nextDueMileageKm()} km",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = {
                                    editingId = r.id
                                    lastDate = r.lastOilChangeDate
                                    lastKm = r.lastOilChangeMileageKm.toString()
                                    currentKm = r.currentMileageKm.toString()
                                    intervalKm = r.intervalKm.toString()
                                    oilSpec = r.oilSpecUsed
                                    notes = r.notes
                                    selectedVehicle = vehicles.firstOrNull { it.id == r.vehicleId } ?: selectedVehicle
                                }) { Text("Yenilə") }
                                IconButton(onClick = { onDeleteReminder(r.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Sil", tint = StatusRose)
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider()
            Text(if (editingId.isBlank()) "Yeni xatırlatma əlavə et" else "Xatırlatmanı yenilə", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (vehicles.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    vehicles.take(3).forEach { v ->
                        FilterChip(
                            selected = selectedVehicle?.id == v.id,
                            onClick = {
                                selectedVehicle = v
                                lastKm = v.lastMileageKm.toString()
                                currentKm = v.lastMileageKm.toString()
                                oilSpec = v.requiredViscosity
                            },
                            label = { Text(v.model.ifBlank { v.make }, maxLines = 1) }
                        )
                    }
                }
            }
            OutlinedTextField(
                value = lastDate,
                onValueChange = { lastDate = it },
                label = { Text("Son yağ dəyişmə tarixi (YYYY-MM-DD)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = lastKm,
                    onValueChange = { lastKm = it.filter(Char::isDigit) },
                    label = { Text("Son yürüş (km)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = currentKm,
                    onValueChange = { currentKm = it.filter(Char::isDigit) },
                    label = { Text("Cari yürüş (km)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = intervalKm,
                    onValueChange = { intervalKm = it.filter(Char::isDigit) },
                    label = { Text("İnterval (km)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = oilSpec,
                    onValueChange = { oilSpec = it },
                    label = { Text("Yağ özlülüyü") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Qeyd (opsional)") },
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    val vLabel = selectedVehicle?.displayName() ?: "Avtomobilim"
                    onSaveReminder(
                        MaintenanceReminder(
                            id = editingId,
                            vehicleId = selectedVehicle?.id.orEmpty(),
                            vehicleLabel = vLabel,
                            lastOilChangeDate = lastDate.trim(),
                            lastOilChangeMileageKm = lastKm.toLongOrNull() ?: 0L,
                            intervalKm = (intervalKm.toLongOrNull() ?: 8000L).coerceIn(1000L, 50000L),
                            currentMileageKm = currentKm.toLongOrNull() ?: 0L,
                            oilSpecUsed = oilSpec.trim(),
                            notes = notes.trim(),
                            reminderEnabled = true
                        )
                    ) {
                        editingId = ""
                        notes = ""
                    }
                },
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null)
                Spacer(Modifier.size(6.dp))
                Text("Yadda saxla")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WarrantyClaimSheet(
    orders: List<Order>,
    claims: List<WarrantyClaim>,
    isBusy: Boolean,
    onSubmitClaim: (orderNo: String, sku: String, productName: String, type: String, desc: String, onDone: () -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    var orderNo by remember { mutableStateOf(orders.firstOrNull()?.orderNumber.orEmpty()) }
    var sku by remember { mutableStateOf("") }
    var productName by remember { mutableStateOf("") }
    var claimType by remember { mutableStateOf("WARRANTY") }
    var description by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Zəmanət və qaytarılma", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("WARRANTY" to "Zəmanət", "RETURN" to "Qaytarılma", "DEFECT" to "Qüsur").forEach { (code, label) ->
                    FilterChip(
                        selected = claimType == code,
                        onClick = { claimType = code },
                        label = { Text(label) }
                    )
                }
            }
            OutlinedTextField(
                value = orderNo,
                onValueChange = { orderNo = it },
                label = { Text("Sifariş nömrəsi") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = productName,
                onValueChange = { productName = it },
                label = { Text("Məhsul adı") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = sku,
                onValueChange = { sku = it },
                label = { Text("SKU / Seriya (opsional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Problemin təsviri") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    onSubmitClaim(orderNo, sku, productName, claimType, description) {
                        description = ""
                        sku = ""
                        productName = ""
                    }
                },
                enabled = !isBusy && description.trim().length >= 5,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Müraciəti göndər")
            }

            if (claims.isNotEmpty()) {
                HorizontalDivider()
                Text("Müraciətlərim (${claims.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                claims.forEach { c ->
                    val col = when (c.status) {
                        "APPROVED", "RESOLVED" -> StatusEmerald
                        "REJECTED" -> StatusRose
                        "UNDER_REVIEW" -> StatusAmber
                        else -> MaterialTheme.colorScheme.primary
                    }
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${c.claimNumber} • ${c.productName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                StatusPill(c.status, col.copy(alpha = 0.16f), col)
                            }
                            Text(c.description, style = MaterialTheme.typography.bodySmall)
                            if (c.resolutionNote.isNotBlank()) {
                                Text("Cavab: ${c.resolutionNote}", style = MaterialTheme.typography.labelSmall, color = StatusEmerald)
                            }
                        }
                    }
                }
            }
        }
    }
}
