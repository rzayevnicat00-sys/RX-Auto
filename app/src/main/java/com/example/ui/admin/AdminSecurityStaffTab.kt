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
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.UiState
import com.example.data.AdminAccessLog
import com.example.data.AdminAccount
import com.example.data.AdminPermissions
import com.example.data.AdminRole
import com.example.data.AuditLogEntry
import com.example.ui.components.RxEmptyState
import com.example.ui.components.RxErrorCard
import com.example.ui.components.RxLoadingBox
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusRose

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminStaffTab(
    staffState: UiState<List<AdminAccount>>,
    isBusy: Boolean,
    onSaveStaff: (String, String, String, AdminRole, Boolean, String, AdminPermissions, Boolean, () -> Unit) -> Unit
) {
    val accounts = (staffState as? UiState.Success)?.data.orEmpty()
    var query by remember { mutableStateOf("") }
    var filterRole by remember { mutableStateOf<AdminRole?>(null) }
    var editingAccount by remember { mutableStateOf<AdminAccount?>(null) }
    var isEditingExisting by remember { mutableStateOf(false) }

    val filtered = remember(accounts, query, filterRole) {
        val q = query.trim().lowercase()
        accounts.filter { acc ->
            val matchQ = q.isEmpty() || acc.fullName.lowercase().contains(q) || acc.email.lowercase().contains(q) || acc.userId.lowercase().contains(q)
            val matchRole = filterRole == null || acc.role == filterRole?.name
            matchQ && matchRole
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_staff_tab"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Button(
                onClick = {
                    isEditingExisting = false
                    editingAccount = AdminAccount()
                },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text("Yeni admin / heyət əlavə et")
            }
        }
        item {
            Text(
                "Qeyd: Müştərilər özlərinə admin rolu verə bilməz. İcazələr yalnız Super Admin tərəfindən verilir və Firestore qaydaları ilə server tərəfində yoxlanılır.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Ad, e-poçt və ya UID axtar...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = filterRole == null,
                        onClick = { filterRole = null },
                        label = { Text("Hamısı (${accounts.size})") }
                    )
                }
                items(AdminRole.assignableRoles) { r ->
                    FilterChip(
                        selected = filterRole == r,
                        onClick = { filterRole = if (filterRole == r) null else r },
                        label = { Text(r.az) }
                    )
                }
            }
        }
        item { SectionHeader("Heyət hesabları (${filtered.size})") }
        when (staffState) {
            is UiState.Loading -> item { RxLoadingBox() }
            is UiState.Error -> item { RxErrorCard(staffState.message) }
            is UiState.Success -> if (filtered.isEmpty()) {
                item { RxEmptyState(Icons.Filled.AdminPanelSettings, "Heyət hesabı tapılmadı", "Yeni rol təyin etmək üçün Firebase UID əlavə edin.") }
            } else {
                items(filtered, key = { it.id }) { acc ->
                    val r = AdminRole.safeFrom(acc.role)
                    Surface(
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
                                Text(acc.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(acc.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${r.label(AppLanguage.AZ)} • UID: ${acc.userId.take(12)}…", style = MaterialTheme.typography.labelSmall)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                StatusPill(
                                    text = if (acc.activeAdmin) "Aktiv" else "Deaktiv",
                                    containerColor = if (acc.activeAdmin) StatusEmerald.copy(alpha = 0.16f) else StatusRose.copy(alpha = 0.16f),
                                    contentColor = if (acc.activeAdmin) StatusEmerald else StatusRose
                                )
                                IconButton(onClick = {
                                    isEditingExisting = true
                                    editingAccount = acc
                                }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Düzəliş")
                                }
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    val target = editingAccount
    if (target != null) {
        var uid by remember { mutableStateOf(target.userId) }
        var email by remember { mutableStateOf(target.email) }
        var fullName by remember { mutableStateOf(target.fullName) }
        var selectedRole by remember { mutableStateOf(AdminRole.safeFrom(target.role).takeIf { it.isStaff } ?: AdminRole.ADMIN) }
        var active by remember { mutableStateOf(target.activeAdmin) }
        var note by remember { mutableStateOf(target.permissionsNote) }
        var perms by remember {
            mutableStateOf(
                if (isEditingExisting) target.resolvedPermissions()
                else AdminPermissions.forRole(selectedRole)
            )
        }
        val isBootstrapProtected = email.trim().equals(com.example.data.RxAutoRepository.BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)

        ModalBottomSheet(onDismissRequest = { editingAccount = null }) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(if (isEditingExisting) "Heyət hesabı və icazələr" else "Yeni admin / heyət hesabı", style = MaterialTheme.typography.headlineSmall)
                if (isBootstrapProtected) {
                    Text(
                        "Əsas Super Admin hesabı qorunur — deaktiv edilə və ya rol endirilə bilməz.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusAmber
                    )
                }
                OutlinedTextField(uid, { uid = it }, enabled = !isEditingExisting, label = { Text("Firebase UID") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(fullName, { fullName = it }, label = { Text("Ad və soyad") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(email, { email = it }, label = { Text("Google e-poçt") }, modifier = Modifier.fillMaxWidth())
                Text("Səviyyə / Rol seçimi", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AdminRole.assignableRoles) { r ->
                        FilterChip(
                            selected = selectedRole == r,
                            onClick = {
                                selectedRole = r
                                perms = AdminPermissions.forRole(r)
                            },
                            label = { Text(r.az) }
                        )
                    }
                }
                Text("Fərdi icazələr (Super Admin nəzarəti)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                val isSuper = selectedRole == AdminRole.SUPER_ADMIN
                if (isSuper) {
                    Text("Super Admin bütün bölmələrə və admin idarəetməsinə tam səlahiyyətlidir.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                } else {
                    PermToggleRow("Məhsul əlavə etmək", perms.canAddProducts) { perms = perms.copy(canAddProducts = it) }
                    PermToggleRow("Məhsul redaktə etmək", perms.canEditProducts) { perms = perms.copy(canEditProducts = it) }
                    PermToggleRow("Stok dəyişmək (Anbar)", perms.canAdjustStock) { perms = perms.copy(canAdjustStock = it) }
                    PermToggleRow("Maya dəyərini görmək", perms.canViewCostPrice) { perms = perms.copy(canViewCostPrice = it) }
                    PermToggleRow("Sifarişləri idarə etmək", perms.canManageOrders) { perms = perms.copy(canManageOrders = it) }
                    PermToggleRow("Müştərilərə baxmaq", perms.canViewCustomers) { perms = perms.copy(canViewCustomers = it) }
                    PermToggleRow("Hesabatlara baxmaq", perms.canViewReports) { perms = perms.copy(canViewReports = it) }
                    PermToggleRow("Filialları idarə etmək", perms.canManageBranches) { perms = perms.copy(canManageBranches = it) }
                    PermToggleRow("Kampaniya və kuponlar", perms.canManageCampaigns) { perms = perms.copy(canManageCampaigns = it) }
                    PermToggleRow("Servis idarəetməsi", perms.canManageService) { perms = perms.copy(canManageService = it) }
                    PermToggleRow("Dəstək müraciətləri", perms.canManageTickets) { perms = perms.copy(canManageTickets = it) }
                    PermToggleRow("Sistem parametrləri", perms.canManageSettings) { perms = perms.copy(canManageSettings = it) }
                }
                OutlinedTextField(note, { note = it }, label = { Text("İcazə qeydi (ixtiyari)") }, modifier = Modifier.fillMaxWidth())
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Admin girişi aktivdir", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = active, enabled = !isBootstrapProtected, onCheckedChange = { active = it })
                }
                Button(
                    onClick = {
                        onSaveStaff(uid, email, fullName, selectedRole, active, note, perms, isEditingExisting) { editingAccount = null }
                    },
                    enabled = !isBusy && uid.trim().length >= 4 && email.trim().length >= 3 && fullName.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) { Text("Yadda saxla") }
            }
        }
    }
}

@Composable
private fun PermToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
fun AdminAuditTab(
    auditState: UiState<List<AuditLogEntry>>,
    accessState: UiState<List<AdminAccessLog>>
) {
    val auditLogs = (auditState as? UiState.Success)?.data.orEmpty()
    val accessLogs = (accessState as? UiState.Success)?.data.orEmpty()
    var query by remember { mutableStateOf("") }

    val filteredAccess = remember(accessLogs, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) accessLogs else accessLogs.filter {
            it.email.lowercase().contains(q) || it.role.lowercase().contains(q) || it.outcome.lowercase().contains(q)
        }
    }
    val filteredAudit = remember(auditLogs, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) auditLogs else auditLogs.filter {
            it.actorEmail.lowercase().contains(q) || it.action.lowercase().contains(q) || it.summary.lowercase().contains(q) || it.targetCollection.lowercase().contains(q)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_audit_tab"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("E-poçt, əməliyyat və ya kolleksiya axtar...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item { SectionHeader("Giriş və icazəsiz cəhd jurnalı (${filteredAccess.size})") }
        when (accessState) {
            is UiState.Loading -> item { RxLoadingBox() }
            is UiState.Error -> item { RxErrorCard(accessState.message) }
            is UiState.Success -> if (filteredAccess.isEmpty()) {
                item { RxEmptyState(Icons.Filled.Security, "Giriş qeydi yoxdur", "Admin girişləri və icazəsiz cəhdlər burada izlənir.") }
            } else {
                items(filteredAccess.take(25), key = { it.id }) { a ->
                    val color = when (a.outcome) {
                        "AUTHORIZED" -> StatusEmerald
                        "SESSION_TIMEOUT" -> StatusAmber
                        else -> StatusRose
                    }
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, if (a.outcome == "DENIED_UNAUTHORIZED") StatusRose.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("${a.email} (${a.role})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(a.deviceInfo.ifBlank { a.userId.take(16) }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            StatusPill(a.outcome, color.copy(alpha = 0.16f), color)
                        }
                    }
                }
            }
        }

        item { SectionHeader("Dəyişməz Audit Jurnalı (${filteredAudit.size})") }
        when (auditState) {
            is UiState.Loading -> item { RxLoadingBox() }
            is UiState.Error -> item { RxErrorCard(auditState.message) }
            is UiState.Success -> if (filteredAudit.isEmpty()) {
                item { RxEmptyState(Icons.Filled.History, "Audit qeydi yoxdur", "Bütün dəyişikliklər burada qeydə alınır.") }
            } else {
                items(filteredAudit.take(50), key = { it.id }) { e ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(e.action, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                Text(e.actorRole, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(e.summary, style = MaterialTheme.typography.bodyMedium)
                            Text("${e.actorEmail} • ${e.targetCollection}/${e.targetId.take(12)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}
