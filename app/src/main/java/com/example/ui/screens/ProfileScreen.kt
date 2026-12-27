package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.SystemUpdate
import com.example.BuildConfig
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.RxStrings
import com.example.core.ThemeMode
import com.example.core.UiState
import com.example.data.BonusTransaction
import com.example.data.Branch
import com.example.data.Order
import com.example.data.OrderStatus
import com.example.data.SupportTicket
import com.example.data.SystemSettings
import com.example.data.TicketStatus
import com.example.data.UserProfile
import com.example.ui.components.RxEmptyState
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatAzn
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusBlue
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusRose
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    language: AppLanguage,
    themeMode: ThemeMode,
    strings: RxStrings,
    isAdmin: Boolean,
    profileState: UiState<UserProfile?>,
    bonusState: UiState<List<BonusTransaction>>,
    ordersState: UiState<List<Order>>,
    ticketsState: UiState<List<SupportTicket>>,
    branch: Branch?,
    systemSettings: SystemSettings? = null,
    onLanguageSelected: (AppLanguage) -> Unit,
    onThemeSelected: (ThemeMode) -> Unit,
    onUpdateProfile: (String, String, String, Boolean) -> Unit,
    onCancelOrder: (String) -> Unit,
    onCreateTicket: (String, String, String, () -> Unit) -> Unit,
    onOpenAdminWorkshop: () -> Unit,
    onReplayOnboarding: () -> Unit = {},
    onUpdateCheckFeedback: (String) -> Unit = {},
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val profile = (profileState as? UiState.Success)?.data
    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    val bonusTx = (bonusState as? UiState.Success)?.data.orEmpty()
    val tickets = (ticketsState as? UiState.Success)?.data.orEmpty()

    var showEditProfile by remember { mutableStateOf(false) }
    var showTicketSheet by remember { mutableStateOf(false) }
    var expandedFaq by remember { mutableStateOf<Int?>(null) }

    val faqs = listOf(
        when (language) {
            AppLanguage.AZ -> "Evə çatdırılma varmı?" to "Xeyr, RX Auto məhsulları yalnız Bakı filialından təhvil verilir. Sifariş hazır olduqda bildiriş göndərilir."
            AppLanguage.EN -> "Do you offer home delivery?" to "No, RX Auto offers branch pickup only from our Baku location."
            AppLanguage.RU -> "Есть ли доставка на дом?" to "Нет, RX Auto работает только в формате самовывоза из филиала в Баку."
        },
        when (language) {
            AppLanguage.AZ -> "Ödəniş üsulları hansılardır?" to "Filialda nağd və POS terminal vasitəsilə kartla ödəniş aktivdir. Onlayn ödəniş şlüzü backend konfiqurasiyası tələb edir."
            AppLanguage.EN -> "Which payment methods are supported?" to "Cash and POS card payment at branch are active. Online gateway requires server-side configuration."
            AppLanguage.RU -> "Какие способы оплаты доступны?" to "Доступны наличные и оплата картой через POS в филиале. Онлайн-оплата требует настройки шлюза."
        }
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("profile_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Profile Card
        item {
            Card(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = (profile?.fullName?.firstOrNull() ?: 'R').uppercase(),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(Modifier.weight(1f)) {
                            Text(profile?.fullName ?: "RX Auto", style = MaterialTheme.typography.titleLarge)
                            Text(profile?.email ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(4.dp))
                            val isVerified = Firebase.auth.currentUser?.isEmailVerified == true
                            var verifyFeedback by remember { mutableStateOf<String?>(null) }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(
                                    text = profile?.membershipTier ?: "STANDARD",
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                StatusPill(
                                    text = if (isVerified) "Təsdiqlənmiş" else "Yoxlanılmamış",
                                    containerColor = if (isVerified) StatusEmerald.copy(alpha = 0.16f) else StatusAmber.copy(alpha = 0.16f),
                                    contentColor = if (isVerified) StatusEmerald else StatusAmber
                                )
                            }
                            if (!isVerified) {
                                TextButton(
                                    onClick = {
                                        Firebase.auth.currentUser?.sendEmailVerification()
                                            ?.addOnSuccessListener { verifyFeedback = "Təsdiq məktubu göndərildi." }
                                            ?.addOnFailureListener { e -> verifyFeedback = e.localizedMessage ?: "Göndərilə bilmədi." }
                                    },
                                    modifier = Modifier.testTag("resend_verification_button")
                                ) {
                                    Text("Təsdiq məktubunu yenidən göndər", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            if (verifyFeedback != null) {
                                Text(
                                    text = verifyFeedback ?: "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (profile?.termsAccepted == true) {
                                Text(
                                    text = "İstifadə şərtləri qəbul edilib",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(onClick = { showEditProfile = true }) {
                            Icon(Icons.Filled.Edit, contentDescription = strings.editProfile)
                        }
                    }

                    // RX Auto Bonus Balance
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.Stars, contentDescription = null, tint = StatusAmber)
                                Text(strings.bonusBalance, style = MaterialTheme.typography.titleMedium)
                            }
                            Text(
                                text = "${profile?.bonusBalance?.toInt() ?: 0} ${strings.points}",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = StatusAmber
                            )
                        }
                    }

                    if (isAdmin) {
                        Button(
                            onClick = onOpenAdminWorkshop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("open_admin_panel_button")
                        ) {
                            Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text(strings.adminWorkshopTitle)
                        }
                    }
                }
            }
        }

        // Settings: Language & Theme
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.language, style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = language == lang,
                                onClick = { onLanguageSelected(lang) },
                                label = { Text(lang.label) }
                            )
                        }
                    }
                    Text(strings.themeMode, style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = themeMode == ThemeMode.DARK, onClick = { onThemeSelected(ThemeMode.DARK) }, label = { Text(strings.dark) })
                        FilterChip(selected = themeMode == ThemeMode.LIGHT, onClick = { onThemeSelected(ThemeMode.LIGHT) }, label = { Text(strings.light) })
                        FilterChip(selected = themeMode == ThemeMode.SYSTEM, onClick = { onThemeSelected(ThemeMode.SYSTEM) }, label = { Text(strings.system) })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.notifications, style = MaterialTheme.typography.titleMedium)
                        Switch(
                            checked = profile?.notificationsEnabled ?: true,
                            onCheckedChange = { enabled ->
                                if (profile != null) {
                                    onUpdateProfile(profile.fullName, profile.phone, language.code, enabled)
                                }
                            }
                        )
                    }
                }
            }
        }

        // Orders History
        item { SectionHeader(strings.ordersHistory) }
        if (orders.isEmpty()) {
            item { RxEmptyState(Icons.Filled.ReceiptLong, strings.ordersHistory, strings.noOrdersYet) }
        } else {
            items(orders.take(5), key = { it.id }) { order ->
                val st = OrderStatus.safeFrom(order.status)
                val color = when (st) {
                    OrderStatus.COLLECTED, OrderStatus.READY_FOR_PICKUP -> StatusEmerald
                    OrderStatus.CANCELLED, OrderStatus.REFUNDED -> StatusRose
                    OrderStatus.PREPARING, OrderStatus.CONFIRMED -> StatusBlue
                    else -> StatusAmber
                }
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(order.orderNumber, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            StatusPill(st.label(language), color.copy(alpha = 0.16f), color)
                        }
                        Text(order.itemsSummary, style = MaterialTheme.typography.bodyMedium)
                        Text("${order.branchName} • ${order.pickupWindow}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(formatAzn(order.totalAzn, strings.currency), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            if (st == OrderStatus.PENDING) {
                                OutlinedButton(onClick = { onCancelOrder(order.id) }) { Text(strings.cancel) }
                            }
                        }
                    }
                }
            }
        }

        // Bonus Ledger
        item { SectionHeader(strings.bonusLedger) }
        if (bonusTx.isEmpty()) {
            item { RxEmptyState(Icons.Filled.Stars, strings.bonusLedger, strings.noBonusTx) }
        } else {
            items(bonusTx.take(5), key = { it.id }) { tx ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(tx.description, style = MaterialTheme.typography.bodyMedium)
                            Text(tx.referenceCode, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            text = "${if (tx.pointsDelta >= 0) "+" else ""}${tx.pointsDelta.toInt()} ${strings.points}",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (tx.pointsDelta >= 0) StatusEmerald else StatusRose
                        )
                    }
                }
            }
        }

        // Support Center (Phone, WhatsApp, Tickets, FAQ)
        item {
            SectionHeader(
                title = strings.supportCenter,
                actionLabel = "+ ${strings.newTicket}",
                onAction = { showTicketSheet = true }
            )
        }
        item {
            val phone = branch?.phone?.trim().orEmpty()
            val wa = branch?.whatsapp?.replace(Regex("[^0-9]"), "").orEmpty()
            if (phone.isNotBlank() || wa.isNotBlank()) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    if (phone.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Call, contentDescription = strings.callBranch, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(strings.callBranch)
                        }
                    }
                    if (wa.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$wa")))
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Chat, contentDescription = strings.whatsappSupport, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(strings.whatsappSupport)
                        }
                    }
                }
            }
        }

        if (tickets.isEmpty()) {
            item { RxEmptyState(Icons.Filled.SupportAgent, strings.myTickets, strings.noTicketsYet) }
        } else {
            items(tickets.take(5), key = { it.id }) { t ->
                val st = TicketStatus.safeFrom(t.status)
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(t.subject, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            StatusPill(st.label(language), MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                        Text(t.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (t.staffReply.isNotBlank()) {
                            Text("RX Auto: ${t.staffReply}", style = MaterialTheme.typography.bodySmall, color = StatusEmerald)
                        }
                    }
                }
            }
        }

        // FAQ Accordion
        item { SectionHeader(strings.faqTitle) }
        items(faqs.indices.toList()) { idx ->
            val (q, a) = faqs[idx]
            val open = expandedFaq == idx
            Surface(
                onClick = { expandedFaq = if (open) null else idx },
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(q, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        Icon(if (open) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, contentDescription = null)
                    }
                    if (open) {
                        Spacer(Modifier.height(6.dp))
                        Text(a, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // App Version & In-App Update Check (real BuildConfig + Firestore systemSettings)
        item {
            val remoteCode = systemSettings?.latestVersionCode ?: 0L
            val remoteName = systemSettings?.latestVersionName?.takeIf { it.isNotBlank() } ?: "v$remoteCode"
            val remoteUrl = systemSettings?.updateUrl?.trim().orEmpty()
            val hasSafeUrl = remoteUrl.startsWith("https://")
            val hasUpdate = remoteCode > BuildConfig.VERSION_CODE.toLong() && hasSafeUrl

            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_app_version_card")
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SystemUpdate,
                            contentDescription = "Tətbiq versiyası",
                            tint = if (hasUpdate) StatusBlue else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "RX Auto • Versiya ${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Build ${BuildConfig.VERSION_CODE}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(
                            text = if (hasUpdate) "Yeni: $remoteName" else "Ən son versiya",
                            containerColor = (if (hasUpdate) StatusBlue else StatusEmerald).copy(alpha = 0.16f),
                            contentColor = if (hasUpdate) StatusBlue else StatusEmerald
                        )
                    }

                    if (hasUpdate && !systemSettings?.updateNotes.isNullOrBlank()) {
                        Text(
                            text = systemSettings?.updateNotes.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (hasUpdate) {
                        Button(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(remoteUrl)))
                                }.onFailure {
                                    onUpdateCheckFeedback("Yeniləmə linki açıla bilmədi.")
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("profile_update_now_button")
                        ) {
                            Icon(Icons.Filled.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text("Yenilə ($remoteName)")
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                val msg = when {
                                    remoteCode > BuildConfig.VERSION_CODE.toLong() && !hasSafeUrl ->
                                        "Yeni versiya ($remoteName) qeyd olunub, lakin rəsmi https:// yükləmə linki hələ təyin edilməyib."
                                    else ->
                                        "Ən son versiyadan istifadə edirsiniz: v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})."
                                }
                                onUpdateCheckFeedback(msg)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("profile_check_update_button")
                        ) {
                            Icon(Icons.Filled.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.size(8.dp))
                            Text("Yeniləməni yoxla")
                        }
                    }
                }
            }
        }

        // Developer-only safe test trigger (hidden automatically in release builds)
        if (BuildConfig.DEBUG) {
            item {
                OutlinedButton(
                    onClick = onReplayOnboarding,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("dev_replay_onboarding_button")
                ) {
                    Icon(Icons.Filled.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text("Onboarding-i yenidən göstər (Test)")
                }
            }
        }

        // Sign Out
        item {
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text(strings.signOut)
            }
            Spacer(Modifier.height(20.dp))
        }
    }

    if (showEditProfile && profile != null) {
        var name by remember { mutableStateOf(profile.fullName) }
        var phone by remember { mutableStateOf(profile.phone) }
        ModalBottomSheet(onDismissRequest = { showEditProfile = false }) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(strings.editProfile, style = MaterialTheme.typography.headlineMedium)
                OutlinedTextField(name, { name = it }, label = { Text(strings.fullName) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(phone, { phone = it }, label = { Text(strings.contactPhone) }, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        onUpdateProfile(name, phone, language.code, profile.notificationsEnabled)
                        showEditProfile = false
                    },
                    enabled = name.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) { Text(strings.save) }
            }
        }
    }

    if (showTicketSheet) {
        var subject by remember { mutableStateOf("") }
        var ref by remember { mutableStateOf("") }
        var msg by remember { mutableStateOf("") }
        ModalBottomSheet(onDismissRequest = { showTicketSheet = false }) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(strings.newTicket, style = MaterialTheme.typography.headlineMedium)
                OutlinedTextField(subject, { subject = it }, label = { Text(strings.ticketSubject) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(ref, { ref = it }, label = { Text(strings.refCodeOptional) }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(msg, { msg = it }, label = { Text(strings.ticketMessage) }, minLines = 3, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = { onCreateTicket(subject, ref, msg) { showTicketSheet = false } },
                    enabled = subject.trim().length >= 2 && msg.trim().length >= 4,
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) { Text(strings.sendTicket) }
            }
        }
    }
}
