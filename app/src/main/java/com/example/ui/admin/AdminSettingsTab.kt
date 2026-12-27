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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import com.example.BuildConfig
import com.example.core.UiState
import com.example.data.AdminRole
import com.example.data.SystemSettings
import com.example.ui.components.RxErrorCard
import com.example.ui.components.RxLoadingBox
import com.example.ui.components.SectionHeader
import com.example.ui.theme.StatusAmber

@Composable
fun AdminSettingsTab(
    role: AdminRole,
    settingsState: UiState<SystemSettings?>,
    isBusy: Boolean,
    onSaveSettings: (SystemSettings) -> Unit
) {
    when (settingsState) {
        is UiState.Loading -> RxLoadingBox()
        is UiState.Error -> Column(Modifier.padding(16.dp)) { RxErrorCard(settingsState.message) }
        is UiState.Success -> {
            val current = settingsState.data ?: SystemSettings()
            var businessName by remember(current.updatedAt, current.businessName) { mutableStateOf(current.businessName) }
            var supportEmail by remember(current.updatedAt, current.supportEmail) { mutableStateOf(current.supportEmail) }
            var supportPhone by remember(current.updatedAt, current.supportPhone) { mutableStateOf(current.supportPhone) }
            var whatsappNumber by remember(current.updatedAt, current.whatsappNumber) { mutableStateOf(current.whatsappNumber) }
            var currencyLabel by remember(current.updatedAt, current.currencyLabel) { mutableStateOf(current.currencyLabel) }
            var bonusEarnPercent by remember(current.updatedAt, current.bonusEarnPercent) { mutableStateOf(current.bonusEarnPercent.toString()) }
            var minOrderForBonus by remember(current.updatedAt, current.minOrderForBonusAzn) { mutableStateOf(current.minOrderForBonusAzn.toString()) }
            var branchPickupNotice by remember(current.updatedAt, current.branchPickupNotice) { mutableStateOf(current.branchPickupNotice) }
            var announcementBanner by remember(current.updatedAt, current.announcementBannerText) { mutableStateOf(current.announcementBannerText) }
            var maintenanceMode by remember(current.updatedAt, current.maintenanceMode) { mutableStateOf(current.maintenanceMode) }
            var latestVersionCode by remember(current.updatedAt, current.latestVersionCode) {
                mutableStateOf(if (current.latestVersionCode > 0L) current.latestVersionCode.toString() else "")
            }
            var latestVersionName by remember(current.updatedAt, current.latestVersionName) { mutableStateOf(current.latestVersionName) }
            var updateUrl by remember(current.updatedAt, current.updateUrl) { mutableStateOf(current.updateUrl) }
            var updateNotes by remember(current.updatedAt, current.updateNotes) { mutableStateOf(current.updateNotes) }
            var forceUpdate by remember(current.updatedAt, current.forceUpdate) { mutableStateOf(current.forceUpdate) }

            val canEdit = role.canManageSettings

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("admin_settings_tab"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { SectionHeader("Biznes və əlaqə parametrləri") }
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = businessName,
                                onValueChange = { businessName = it },
                                label = { Text("Şirkət / brend adı") },
                                enabled = canEdit,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = supportEmail,
                                onValueChange = { supportEmail = it },
                                label = { Text("Dəstək e-poçtu") },
                                enabled = canEdit,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = supportPhone,
                                    onValueChange = { supportPhone = it },
                                    label = { Text("Əlaqə telefonu") },
                                    enabled = canEdit,
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = whatsappNumber,
                                    onValueChange = { whatsappNumber = it },
                                    label = { Text("WhatsApp nömrəsi") },
                                    enabled = canEdit,
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            OutlinedTextField(
                                value = currencyLabel,
                                onValueChange = { currencyLabel = it.uppercase() },
                                label = { Text("Valyuta (məs. AZN)") },
                                enabled = canEdit,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                item { SectionHeader("Bonus və təhvil siyasəti") }
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = bonusEarnPercent,
                                    onValueChange = { bonusEarnPercent = it },
                                    label = { Text("Bonus (%)") },
                                    enabled = canEdit,
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = minOrderForBonus,
                                    onValueChange = { minOrderForBonus = it },
                                    label = { Text("Min. sifariş (AZN)") },
                                    enabled = canEdit,
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            OutlinedTextField(
                                value = branchPickupNotice,
                                onValueChange = { branchPickupNotice = it },
                                label = { Text("Filialdan təhvil bildirişi") },
                                enabled = canEdit,
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = announcementBanner,
                                onValueChange = { announcementBanner = it },
                                label = { Text("Ana səhifə elan banneri (boş = gizli)") },
                                enabled = canEdit,
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("Texniki iş rejimi", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text("Aktivləşdirildikdə tətbiqdə texniki xidmət elanı göstərilir.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(
                                    checked = maintenanceMode,
                                    onCheckedChange = { maintenanceMode = it },
                                    enabled = canEdit
                                )
                            }
                        }
                    }
                }

                item { SectionHeader("Tətbiq versiyası və yeniləmə") }
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Cari tətbiq versiyası: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Yeni versiya yayımlandıqda rəsmi https:// linkini (Google Play və ya təhlükəsiz APK səhifəsi) burada daxil edin. İstifadəçilərin tətbiqində real yeniləmə bildirişi görünəcək.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = latestVersionCode,
                                    onValueChange = { latestVersionCode = it.filter(Char::isDigit) },
                                    label = { Text("Son Build (code)") },
                                    enabled = canEdit,
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = latestVersionName,
                                    onValueChange = { latestVersionName = it },
                                    label = { Text("Son versiya (məs. 2.5)") },
                                    enabled = canEdit,
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            OutlinedTextField(
                                value = updateUrl,
                                onValueChange = { updateUrl = it },
                                label = { Text("Yeniləmə linki (https://...)") },
                                enabled = canEdit,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = updateNotes,
                                onValueChange = { updateNotes = it },
                                label = { Text("Yeniləmə qeydləri") },
                                enabled = canEdit,
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("Məcburi yeniləmə", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Text("Aktiv olduqda yeniləmə pəncərəsi bağlana bilməz.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(
                                    checked = forceUpdate,
                                    onCheckedChange = { forceUpdate = it },
                                    enabled = canEdit
                                )
                            }
                        }
                    }
                }

                item { SectionHeader("Onlayn ödəniş şlüzü statusu") }
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = StatusAmber.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, StatusAmber.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Filled.Warning, contentDescription = "Onlayn ödəniş xəbərdarlığı", tint = StatusAmber)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Onlayn ödəniş deaktivdir (Konfiqurasiya tələb olunur)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "Nağd və filialda POS terminal vasitəsilə kartla ödənişlər tam aktivdir. Real onlayn kart ödənişləri (Kapital/ABB/Stripe) üçün server tərəfində webhook və merchant açarlarının qurulması tələb olunur — saxta təsdiq edilmir.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (current.updatedByEmail.isNotBlank()) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                            Text(
                                "Son yeniləmə: ${current.updatedByEmail}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                item {
                    Button(
                        onClick = {
                            onSaveSettings(
                                current.copy(
                                    id = "global",
                                    businessName = businessName.trim().ifEmpty { "RX Auto" },
                                    supportEmail = supportEmail.trim(),
                                    supportPhone = supportPhone.trim(),
                                    whatsappNumber = whatsappNumber.trim(),
                                    currencyLabel = currencyLabel.trim().ifEmpty { "AZN" },
                                    bonusEarnPercent = (bonusEarnPercent.toDoubleOrNull() ?: 3.0).coerceIn(0.0, 50.0),
                                    minOrderForBonusAzn = (minOrderForBonus.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                                    branchPickupNotice = branchPickupNotice.trim(),
                                    announcementBannerText = announcementBanner.trim(),
                                    maintenanceMode = maintenanceMode,
                                    paymentOnlineEnabled = false,
                                    latestVersionCode = latestVersionCode.toLongOrNull() ?: 0L,
                                    latestVersionName = latestVersionName.trim(),
                                    updateUrl = updateUrl.trim(),
                                    updateNotes = updateNotes.trim(),
                                    forceUpdate = forceUpdate
                                )
                            )
                        },
                        enabled = canEdit && !isBusy && businessName.trim().length >= 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("save_system_settings_button")
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text("Parametrləri yadda saxla")
                    }
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}
