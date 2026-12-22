package com.example.ui.admin

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SupportAgent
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.UiState
import com.example.data.AppNotification
import com.example.data.Campaign
import com.example.data.Coupon
import com.example.data.Order
import com.example.data.Product
import com.example.data.ServiceBooking
import com.example.data.SupportTicket
import com.example.data.TicketStatus
import com.example.data.UserProfile
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.RxEmptyState
import com.example.ui.components.RxErrorCard
import com.example.ui.components.RxLoadingBox
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatAzn
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusRose
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminCustomersTab(
    customersState: UiState<List<UserProfile>>,
    ordersState: UiState<List<Order>>,
    isBusy: Boolean,
    onSetCustomerActive: (UserProfile, Boolean) -> Unit,
    onSendDirectNotification: (String, String, String, String, String, () -> Unit) -> Unit
) {
    val customers = (customersState as? UiState.Success)?.data.orEmpty()
    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    var query by remember { mutableStateOf("") }
    var selectedCustomer by remember { mutableStateOf<UserProfile?>(null) }

    val filtered = remember(customers, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) customers else customers.filter {
            it.fullName.lowercase().contains(q) || it.email.lowercase().contains(q) || it.phone.lowercase().contains(q)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_customers_tab"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Ad, e-poçt və ya telefon axtar...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item { SectionHeader("Müştərilər (${filtered.size})") }
        when (customersState) {
            is UiState.Loading -> item { RxLoadingBox() }
            is UiState.Error -> item { RxErrorCard(customersState.message) }
            is UiState.Success -> if (filtered.isEmpty()) {
                item { RxEmptyState(Icons.Filled.People, "Müştəri tapılmadı", "Qeydiyyatdan keçən müştərilər burada görünəcək.") }
            } else {
                items(filtered, key = { it.id }) { c ->
                    val orderCount = orders.count { it.userId == c.id }
                    Surface(
                        onClick = { selectedCustomer = c },
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(c.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(c.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${c.phone.ifBlank { "Telefon yoxdur" }} • Sifariş: $orderCount", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            StatusPill(
                                text = if (c.accountActive) "Aktiv" else "Deaktiv",
                                containerColor = if (c.accountActive) StatusEmerald.copy(alpha = 0.16f) else StatusRose.copy(alpha = 0.16f),
                                contentColor = if (c.accountActive) StatusEmerald else StatusRose
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    val target = selectedCustomer
    if (target != null) {
        var notifTitle by remember { mutableStateOf("") }
        var notifBody by remember { mutableStateOf("") }
        val userOrders = orders.filter { it.userId == target.id }
        ModalBottomSheet(onDismissRequest = { selectedCustomer = null }) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val dateFmt = remember { java.text.SimpleDateFormat("dd.MM.yyyy HH:mm", java.util.Locale.US) }
                Text(target.fullName, style = MaterialTheme.typography.headlineSmall)
                Text("${target.email} • ${target.phone.ifBlank { "Telefon yoxdur" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                target.createdAt?.toDate()?.let { d ->
                    Text("Qeydiyyat tarixi: ${dateFmt.format(d)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text("Üzv səviyyəsi: ${target.membershipTier} • Bonus: ${target.bonusBalance.toInt()}", style = MaterialTheme.typography.bodyMedium)
                Text("Sifariş sayı: ${userOrders.size} • Ümumi: ${formatAzn(userOrders.sumOf { it.totalAzn })}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text("Şərtlər razılığı: ${if (target.termsAccepted) "Qəbul edilib" else "Qeyd olunmayıb"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("UID: ${target.id}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Hesab aktivdir", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = target.accountActive,
                        onCheckedChange = { active ->
                            onSetCustomerActive(target, active)
                            selectedCustomer = target.copy(accountActive = active)
                        }
                    )
                }

                if (userOrders.isNotEmpty()) {
                    Text("Sifariş tarixçəsi (${userOrders.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    userOrders.take(10).forEach { ord ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("${ord.orderNumber} • ${formatAzn(ord.totalAzn)}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text(ord.itemsSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                }
                                StatusPill(
                                    text = com.example.data.OrderStatus.safeFrom(ord.status).az,
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                } else {
                    Text("Bu müştərinin hələ sifarişi yoxdur.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                Text("Müştəriyə mesaj / bildiriş göndər", style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(notifTitle, { notifTitle = it }, label = { Text("Başlıq") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(notifBody, { notifBody = it }, label = { Text("Mesaj mətni") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        onSendDirectNotification("USER", target.id, notifTitle, notifBody, "SYSTEM") {
                            notifTitle = ""
                            notifBody = ""
                            selectedCustomer = null
                        }
                    },
                    enabled = !isBusy && notifTitle.trim().length >= 2 && notifBody.trim().length >= 2,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) { Text("Bildiriş göndər") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminCampaignsTab(
    campaignsState: UiState<List<Campaign>>,
    couponsState: UiState<List<Coupon>>,
    isBusy: Boolean,
    onUploadBannerImage: (Uri, String, (String) -> Unit) -> Unit,
    onSaveCampaign: (Campaign, () -> Unit) -> Unit,
    onToggleCampaign: (Campaign, Boolean) -> Unit,
    onDeleteCampaign: (Campaign) -> Unit,
    onCreateCoupon: (String, Double, Double, Long, String, () -> Unit) -> Unit,
    onToggleCoupon: (Coupon, Boolean) -> Unit,
    onDeleteCoupon: (Coupon) -> Unit
) {
    val campaigns = (campaignsState as? UiState.Success)?.data.orEmpty()
    val coupons = (couponsState as? UiState.Success)?.data.orEmpty()
    var editingCampaign by remember { mutableStateOf<Campaign?>(null) }
    var deletingCampaign by remember { mutableStateOf<Campaign?>(null) }
    var deletingCoupon by remember { mutableStateOf<Coupon?>(null) }
    var showCouponSheet by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_campaigns_tab"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = { editingCampaign = Campaign() }, modifier = Modifier.weight(1f).height(48.dp)) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Kampaniya")
                }
                OutlinedButton(onClick = { showCouponSheet = true }, modifier = Modifier.weight(1f).height(48.dp)) {
                    Text("+ Kupon")
                }
            }
        }

        item { SectionHeader("Kampaniyalar (${campaigns.size})") }
        when (campaignsState) {
            is UiState.Loading -> item { RxLoadingBox() }
            is UiState.Error -> item { RxErrorCard(campaignsState.message) }
            is UiState.Success -> if (campaigns.isEmpty()) {
                item { RxEmptyState(Icons.Filled.Campaign, "Aktiv kampaniya yoxdur", "Ana səhifədə görünəcək endirim kampaniyası yaradın.") }
            } else {
                items(campaigns, key = { it.id }) { c ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (c.imageUrl.startsWith("https://")) {
                                AsyncImage(
                                    model = c.imageUrl,
                                    contentDescription = c.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxWidth().height(110.dp).clip(MaterialTheme.shapes.small)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("${c.title} (${c.discountPercent.toInt()}%)", style = MaterialTheme.typography.titleMedium)
                                    Text("${c.startDate} → ${c.endDate}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (c.bannerText.isNotBlank()) Text(c.bannerText, style = MaterialTheme.typography.bodySmall)
                                }
                                Switch(checked = c.activeCampaign, onCheckedChange = { onToggleCampaign(c, it) })
                            }
                            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                IconButton(onClick = { editingCampaign = c }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Düzəliş")
                                }
                                IconButton(onClick = { deletingCampaign = c }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Sil", tint = StatusRose)
                                }
                            }
                        }
                    }
                }
            }
        }

        item { SectionHeader("Endirim kuponları (${coupons.size})") }
        when (couponsState) {
            is UiState.Loading -> item { RxLoadingBox() }
            is UiState.Error -> item { RxErrorCard(couponsState.message) }
            is UiState.Success -> items(coupons, key = { it.id }) { cp ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("${cp.code} — ${cp.discountPercent.toInt()}%", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("Min: ${formatAzn(cp.minOrderAzn)} • Limit: ${if (cp.usageLimit > 0) cp.usageLimit else "∞"} ${if (cp.expiresAt.isNotBlank()) "• Bitmə: ${cp.expiresAt}" else ""}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(checked = cp.activeCoupon, onCheckedChange = { onToggleCoupon(cp, it) })
                            IconButton(onClick = { deletingCoupon = cp }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Kuponu sil", tint = StatusRose)
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    val pendingCmpDelete = deletingCampaign
    if (pendingCmpDelete != null) {
        ConfirmDeleteDialog(
            title = "Kampaniyanı sil?",
            message = "\"${pendingCmpDelete.title}\" kampaniyasını silmək istədiyinizə əminsiniz?",
            onConfirm = {
                onDeleteCampaign(pendingCmpDelete)
                deletingCampaign = null
            },
            onDismiss = { deletingCampaign = null }
        )
    }

    val pendingCouponDelete = deletingCoupon
    if (pendingCouponDelete != null) {
        ConfirmDeleteDialog(
            title = "Kuponu sil?",
            message = "\"${pendingCouponDelete.code}\" kuponunu silmək istədiyinizə əminsiniz?",
            onConfirm = {
                onDeleteCoupon(pendingCouponDelete)
                deletingCoupon = null
            },
            onDismiss = { deletingCoupon = null }
        )
    }

    val cmp = editingCampaign
    if (cmp != null) {
        var title by remember { mutableStateOf(cmp.title) }
        var desc by remember { mutableStateOf(cmp.description) }
        var percent by remember { mutableStateOf(if (cmp.discountPercent > 0) cmp.discountPercent.toString() else "10") }
        var start by remember { mutableStateOf(cmp.startDate.ifBlank { "2026-12-20" }) }
        var end by remember { mutableStateOf(cmp.endDate.ifBlank { "2027-01-20" }) }
        var banner by remember { mutableStateOf(cmp.bannerText) }
        var imageUrl by remember { mutableStateOf(cmp.imageUrl) }

        val bannerPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null) {
                onUploadBannerImage(uri, title.ifBlank { "CAMPAIGN" }) { url -> imageUrl = url }
            }
        }
        val urlInvalid = imageUrl.isNotBlank() && !imageUrl.trim().startsWith("https://")

        ModalBottomSheet(onDismissRequest = { editingCampaign = null }) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(if (cmp.id.isBlank()) "Kampaniya yarat" else "Kampaniyaya düzəliş", style = MaterialTheme.typography.headlineSmall)
                OutlinedTextField(title, { title = it }, label = { Text("Başlıq") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(desc, { desc = it }, label = { Text("Təsvir") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(banner, { banner = it }, label = { Text("Banner mətni") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(percent, { percent = it }, label = { Text("Endirim (%)") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(start, { start = it }, label = { Text("Başlama") }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(end, { end = it }, label = { Text("Bitmə tarixi") }, modifier = Modifier.fillMaxWidth())
                if (imageUrl.startsWith("https://")) {
                    AsyncImage(
                        model = imageUrl,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(130.dp).clip(MaterialTheme.shapes.medium)
                    )
                }
                OutlinedButton(
                    onClick = {
                        bannerPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Banner şəkli yüklə (Firebase Storage)")
                }
                OutlinedTextField(
                    value = imageUrl,
                    onValueChange = { imageUrl = it },
                    label = { Text("Banner HTTPS URL (ixtiyari, Base64 yox)") },
                    isError = urlInvalid,
                    supportingText = if (urlInvalid) { { Text("Yalnız https:// linki qəbul edilir") } } else null,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        onSaveCampaign(
                            cmp.copy(
                                title = title.trim(),
                                description = desc.trim(),
                                discountPercent = percent.toDoubleOrNull() ?: 10.0,
                                startDate = start.trim(),
                                endDate = end.trim(),
                                bannerText = banner.trim(),
                                imageUrl = imageUrl.trim(),
                                activeCampaign = if (cmp.id.isBlank()) true else cmp.activeCampaign
                            )
                        ) { editingCampaign = null }
                    },
                    enabled = !isBusy && !urlInvalid && title.trim().length >= 2,
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) { Text("Yadda saxla") }
            }
        }
    }

    if (showCouponSheet) {
        var code by remember { mutableStateOf("") }
        var percent by remember { mutableStateOf("10") }
        var minOrder by remember { mutableStateOf("50") }
        var limit by remember { mutableStateOf("100") }
        var expiry by remember { mutableStateOf("2027-01-31") }
        ModalBottomSheet(onDismissRequest = { showCouponSheet = false }) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Yeni kupon", style = MaterialTheme.typography.headlineSmall)
                OutlinedTextField(code, { code = it.uppercase() }, label = { Text("Kod (məs. RX10)") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(percent, { percent = it }, label = { Text("Endirim %") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(minOrder, { minOrder = it }, label = { Text("Min. məbləğ") }, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(limit, { limit = it }, label = { Text("İstifadə limiti") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(expiry, { expiry = it }, label = { Text("Bitmə tarixi") }, modifier = Modifier.weight(1f))
                }
                Button(
                    onClick = {
                        onCreateCoupon(
                            code,
                            percent.toDoubleOrNull() ?: 10.0,
                            minOrder.toDoubleOrNull() ?: 0.0,
                            limit.toLongOrNull() ?: 0L,
                            expiry
                        ) { showCouponSheet = false }
                    },
                    enabled = !isBusy && code.trim().length >= 3,
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) { Text("Kupon yarat") }
            }
        }
    }
}

@Composable
fun AdminNotificationsTab(
    notificationsState: UiState<List<AppNotification>>,
    isBusy: Boolean,
    onSendNotification: (String, String, String, String, String, () -> Unit) -> Unit
) {
    val history = (notificationsState as? UiState.Success)?.data.orEmpty()
    var scope by remember { mutableStateOf("ALL") }
    var targetUid by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("CAMPAIGN") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_notifications_tab"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { SectionHeader("Yeni bildiriş göndər") }
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = scope == "ALL", onClick = { scope = "ALL" }, label = { Text("Bütün müştərilər") })
                        FilterChip(selected = scope == "USER", onClick = { scope = "USER" }, label = { Text("Seçilmiş UID") })
                    }
                    if (scope == "USER") {
                        OutlinedTextField(targetUid, { targetUid = it }, label = { Text("Müştəri UID") }, modifier = Modifier.fillMaxWidth())
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("CAMPAIGN", "ORDER", "SERVICE", "SYSTEM").forEach { cat ->
                            FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
                        }
                    }
                    OutlinedTextField(title, { title = it }, label = { Text("Başlıq") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(body, { body = it }, label = { Text("Mesaj mətni") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            onSendNotification(scope, targetUid, title, body, category) {
                                title = ""
                                body = ""
                                targetUid = ""
                            }
                        },
                        enabled = !isBusy && title.trim().length >= 2 && body.trim().length >= 2 && (scope == "ALL" || targetUid.isNotBlank()),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) { Text("Göndər") }
                }
            }
        }

        item { SectionHeader("Göndərilmiş bildirişlər (${history.size})") }
        if (history.isEmpty()) {
            item { RxEmptyState(Icons.Filled.Notifications, "Tarixçə boşdur", "Göndərdiyiniz bildirişlər burada saxlanılacaq.") }
        } else {
            items(history.take(30), key = { it.id }) { n ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(n.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            StatusPill("${n.targetScope}/${n.category}", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                        Text(n.body, style = MaterialTheme.typography.bodySmall)
                        Text(n.sentByEmail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
fun AdminReportsTab(
    ordersState: UiState<List<Order>>,
    productsState: UiState<List<Product>>,
    bookingsState: UiState<List<ServiceBooking>>,
    onExportCsv: () -> Unit,
    onExportPdf: () -> Unit
) {
    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    val products = (productsState as? UiState.Success)?.data.orEmpty()
    val bookings = (bookingsState as? UiState.Success)?.data.orEmpty()

    val nowMs = remember { System.currentTimeMillis() }
    val validOrders = remember(orders) { orders.filter { it.status !in listOf("CANCELLED", "REFUNDED") } }
    val daily = remember(validOrders, nowMs) {
        validOrders.filter { it.createdAt?.toDate()?.time?.let { t -> nowMs - t <= TimeUnit.DAYS.toMillis(1) } == true }.sumOf { it.totalAzn }
    }
    val weekly = remember(validOrders, nowMs) {
        validOrders.filter { it.createdAt?.toDate()?.time?.let { t -> nowMs - t <= TimeUnit.DAYS.toMillis(7) } == true }.sumOf { it.totalAzn }
    }
    val monthly = remember(validOrders, nowMs) {
        validOrders.filter { it.createdAt?.toDate()?.time?.let { t -> nowMs - t <= TimeUnit.DAYS.toMillis(30) } == true }.sumOf { it.totalAzn }
    }
    val serviceRevenue = remember(bookings) { bookings.filter { it.status == "COMPLETED" }.sumOf { it.priceAzn } }
    val categoryBreakdown = remember(products) { products.groupBy { it.category }.mapValues { it.value.size } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_reports_tab"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { SectionHeader("Real Satış Analitikası") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                ReportMetricCard("24 saat", formatAzn(daily), Modifier.weight(1f))
                ReportMetricCard("7 gün", formatAzn(weekly), Modifier.weight(1f))
                ReportMetricCard("30 gün", formatAzn(monthly), Modifier.weight(1f))
            }
        }
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Servis gəliri (tamamlanmış)", style = MaterialTheme.typography.titleSmall)
                    Text(formatAzn(serviceRevenue), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = StatusEmerald)
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onExportCsv,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("export_csv_button")
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("CSV İxrac")
                }
                OutlinedButton(
                    onClick = onExportPdf,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("export_pdf_button")
                ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("PDF İxrac")
                }
            }
        }

        item { SectionHeader("Kateqoriya üzrə məhsul sayı") }
        items(categoryBreakdown.entries.toList()) { (cat, count) ->
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(cat, style = MaterialTheme.typography.bodyMedium)
                    Text("$count məhsul", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun ReportMetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminTicketsTab(
    ticketsState: UiState<List<SupportTicket>>,
    onReplyTicket: (SupportTicket, String, TicketStatus) -> Unit
) {
    val tickets = (ticketsState as? UiState.Success)?.data.orEmpty()
    var replyingTicket by remember { mutableStateOf<SupportTicket?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_tickets_tab"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { SectionHeader("Dəstək müraciətləri (${tickets.size})") }
        if (tickets.isEmpty()) {
            item { RxEmptyState(Icons.Filled.SupportAgent, "Müraciət yoxdur", "Müştəri sorğuları burada görünəcək.") }
        } else {
            items(tickets, key = { it.id }) { t ->
                val st = TicketStatus.safeFrom(t.status)
                Surface(
                    onClick = { replyingTicket = t },
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(t.subject, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            StatusPill(st.az, StatusAmber.copy(alpha = 0.16f), StatusAmber)
                        }
                        Text("${t.userEmail}: ${t.message}", style = MaterialTheme.typography.bodySmall)
                        if (t.staffReply.isNotBlank()) Text("Cavab: ${t.staffReply}", style = MaterialTheme.typography.bodySmall, color = StatusEmerald)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    val target = replyingTicket
    if (target != null) {
        var reply by remember { mutableStateOf(target.staffReply) }
        var st by remember { mutableStateOf(TicketStatus.RESOLVED) }
        ModalBottomSheet(onDismissRequest = { replyingTicket = null }) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(target.subject, style = MaterialTheme.typography.titleLarge)
                Text(target.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TicketStatus.entries.forEach { s ->
                        FilterChip(selected = st == s, onClick = { st = s }, label = { Text(s.az) })
                    }
                }
                OutlinedTextField(reply, { reply = it }, label = { Text("Cavab mətni") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        onReplyTicket(target, reply, st)
                        replyingTicket = null
                    },
                    enabled = reply.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) { Text("Cavabı göndər") }
            }
        }
    }
}
