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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import com.example.core.UiState
import com.example.data.AdminRole
import com.example.data.Branch
import com.example.data.Brand
import com.example.data.CustomCategory
import com.example.data.Product
import com.example.ui.components.ConfirmDeleteDialog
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
fun AdminCategoriesTab(
    role: AdminRole,
    categoriesState: UiState<List<CustomCategory>>,
    isBusy: Boolean,
    onSaveCategory: (String, String, String, String, String, Boolean, String, () -> Unit) -> Unit,
    onDeleteCategory: (CustomCategory) -> Unit
) {
    var editing by remember { mutableStateOf<CustomCategory?>(null) }
    var deleting by remember { mutableStateOf<CustomCategory?>(null) }
    var query by remember { mutableStateOf("") }

    when (categoriesState) {
        is UiState.Loading -> RxLoadingBox()
        is UiState.Error -> Column(Modifier.padding(16.dp)) { RxErrorCard(categoriesState.message) }
        is UiState.Success -> {
            val allList = categoriesState.data
            val list = remember(allList, query) {
                val q = query.trim().lowercase()
                if (q.isEmpty()) allList else allList.filter {
                    it.nameAz.lowercase().contains(q) || it.code.lowercase().contains(q) || it.parentCode.lowercase().contains(q)
                }
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize().testTag("admin_categories_tab"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Button(
                        onClick = { editing = CustomCategory() },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Yeni kateqoriya / alt kateqoriya")
                    }
                }
                item {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Kateqoriya axtar...") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item { SectionHeader("Kateqoriyalar (${list.size})") }
                if (list.isEmpty()) {
                    item { RxEmptyState(Icons.Filled.Category, "Kateqoriya tapılmadı", "Müştəri mağazasında göstərmək üçün kateqoriya yaradın.") }
                } else {
                    items(list, key = { it.id }) { cat ->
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
                                Column(Modifier.weight(1f)) {
                                    Text(cat.nameAz, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("${cat.code} • ${cat.nameEn} / ${cat.nameRu}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (cat.parentCode.isNotBlank()) {
                                        Text("Üst kateqoriya: ${cat.parentCode}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    StatusPill(
                                        text = if (cat.activeCategory) "Aktiv" else "Gizli",
                                        containerColor = if (cat.activeCategory) StatusEmerald.copy(alpha = 0.16f) else StatusAmber.copy(alpha = 0.16f),
                                        contentColor = if (cat.activeCategory) StatusEmerald else StatusAmber
                                    )
                                    IconButton(onClick = { editing = cat }) { Icon(Icons.Filled.Edit, contentDescription = "Düzəliş") }
                                    if (role.canViewAudit) {
                                        IconButton(onClick = { deleting = cat }) { Icon(Icons.Filled.Delete, contentDescription = "Sil", tint = StatusRose) }
                                    }
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }

    val pendingDelete = deleting
    if (pendingDelete != null) {
        ConfirmDeleteDialog(
            title = "Kateqoriyanı sil?",
            message = "\"${pendingDelete.nameAz}\" (${pendingDelete.code}) kateqoriyasını silmək istədiyinizə əminsiniz?",
            onConfirm = {
                onDeleteCategory(pendingDelete)
                deleting = null
            },
            onDismiss = { deleting = null }
        )
    }

    val target = editing
    if (target != null) {
        var code by remember { mutableStateOf(target.code) }
        var nameAz by remember { mutableStateOf(target.nameAz) }
        var nameEn by remember { mutableStateOf(target.nameEn) }
        var nameRu by remember { mutableStateOf(target.nameRu) }
        var parentCode by remember { mutableStateOf(target.parentCode) }
        var active by remember { mutableStateOf(target.activeCategory) }

        ModalBottomSheet(onDismissRequest = { editing = null }) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(if (target.id.isBlank()) "Yeni kateqoriya" else "Kateqoriyaya düzəliş", style = MaterialTheme.typography.headlineSmall)
                OutlinedTextField(code, { code = it.uppercase() }, enabled = target.id.isBlank(), label = { Text("Kod (məs. ENGINE_OIL)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(nameAz, { nameAz = it }, label = { Text("Ad (AZ)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(nameEn, { nameEn = it }, label = { Text("Ad (EN)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(nameRu, { nameRu = it }, label = { Text("Ad (RU)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(parentCode, { parentCode = it.uppercase() }, label = { Text("Üst kateqoriya kodu (alt kateqoriya üçün)") }, modifier = Modifier.fillMaxWidth())
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Mağazada aktivdir", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = active, onCheckedChange = { active = it })
                }
                Button(
                    onClick = {
                        onSaveCategory(code, nameAz, nameEn, nameRu, target.id, active, parentCode) { editing = null }
                    },
                    enabled = !isBusy && code.trim().length >= 2 && nameAz.trim().length >= 2,
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) { Text("Yadda saxla") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminBrandsTab(
    role: AdminRole,
    brandsState: UiState<List<Brand>>,
    isBusy: Boolean,
    onSaveBrand: (Brand, () -> Unit) -> Unit,
    onDeleteBrand: (Brand) -> Unit
) {
    var editing by remember { mutableStateOf<Brand?>(null) }
    var deleting by remember { mutableStateOf<Brand?>(null) }
    var query by remember { mutableStateOf("") }

    when (brandsState) {
        is UiState.Loading -> RxLoadingBox()
        is UiState.Error -> Column(Modifier.padding(16.dp)) { RxErrorCard(brandsState.message) }
        is UiState.Success -> {
            val allList = brandsState.data
            val list = remember(allList, query) {
                val q = query.trim().lowercase()
                if (q.isEmpty()) allList else allList.filter {
                    it.name.lowercase().contains(q) || it.country.lowercase().contains(q)
                }
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize().testTag("admin_brands_tab"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Button(
                        onClick = { editing = Brand() },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Yeni brend")
                    }
                }
                item {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Brend axtar...") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item { SectionHeader("Brendlər (${list.size})") }
                if (list.isEmpty()) {
                    item { RxEmptyState(Icons.Filled.Label, "Brend tapılmadı", "Məhsul brendlərini əlavə edin (məs. Mobil 1, Castrol, Shell).") }
                } else {
                    items(list, key = { it.id }) { brd ->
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
                                Column(Modifier.weight(1f)) {
                                    Text(brd.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(brd.country.ifBlank { "Ölkə qeyd olunmayıb" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    StatusPill(
                                        text = if (brd.activeBrand) "Aktiv" else "Gizli",
                                        containerColor = if (brd.activeBrand) StatusEmerald.copy(alpha = 0.16f) else StatusAmber.copy(alpha = 0.16f),
                                        contentColor = if (brd.activeBrand) StatusEmerald else StatusAmber
                                    )
                                    IconButton(onClick = { editing = brd }) { Icon(Icons.Filled.Edit, contentDescription = "Düzəliş") }
                                    if (role.canViewAudit) {
                                        IconButton(onClick = { deleting = brd }) { Icon(Icons.Filled.Delete, contentDescription = "Sil", tint = StatusRose) }
                                    }
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }

    val pendingDelete = deleting
    if (pendingDelete != null) {
        ConfirmDeleteDialog(
            title = "Brendi sil?",
            message = "\"${pendingDelete.name}\" brendini silmək istədiyinizə əminsiniz?",
            onConfirm = {
                onDeleteBrand(pendingDelete)
                deleting = null
            },
            onDismiss = { deleting = null }
        )
    }

    val target = editing
    if (target != null) {
        var name by remember { mutableStateOf(target.name) }
        var country by remember { mutableStateOf(target.country) }
        var logoUrl by remember { mutableStateOf(target.logoUrl) }
        var active by remember { mutableStateOf(target.activeBrand) }
        val urlInvalid = logoUrl.isNotBlank() && !logoUrl.trim().startsWith("https://")

        ModalBottomSheet(onDismissRequest = { editing = null }) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(if (target.id.isBlank()) "Yeni brend" else "Brendə düzəliş", style = MaterialTheme.typography.headlineSmall)
                OutlinedTextField(name, { name = it }, label = { Text("Brend adı") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(country, { country = it }, label = { Text("İstehsal ölkəsi") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = logoUrl,
                    onValueChange = { logoUrl = it },
                    label = { Text("Loqo HTTPS URL (ixtiyari, Base64 yox)") },
                    isError = urlInvalid,
                    supportingText = if (urlInvalid) { { Text("Yalnız https:// linki qəbul edilir") } } else null,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Aktiv brend", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = active, onCheckedChange = { active = it })
                }
                Button(
                    onClick = {
                        onSaveBrand(
                            target.copy(name = name.trim(), country = country.trim(), logoUrl = logoUrl.trim(), activeBrand = active)
                        ) { editing = null }
                    },
                    enabled = !isBusy && name.trim().isNotEmpty() && !urlInvalid,
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) { Text("Yadda saxla") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminBranchesTab(
    role: AdminRole,
    branchesState: UiState<List<Branch>>,
    productsState: UiState<List<Product>>,
    isBusy: Boolean,
    onSaveBranch: (Branch, () -> Unit) -> Unit,
    onDeleteBranch: (Branch) -> Unit
) {
    val allProducts = (productsState as? UiState.Success)?.data.orEmpty()
    var editing by remember { mutableStateOf<Branch?>(null) }
    var deleting by remember { mutableStateOf<Branch?>(null) }

    when (branchesState) {
        is UiState.Loading -> RxLoadingBox()
        is UiState.Error -> Column(Modifier.padding(16.dp)) { RxErrorCard(branchesState.message) }
        is UiState.Success -> {
            val list = branchesState.data
            LazyColumn(
                modifier = Modifier.fillMaxSize().testTag("admin_branches_tab"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Button(
                        onClick = { editing = Branch() },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Yeni filial əlavə et")
                    }
                }
                item {
                    Text(
                        "Hazırda 1 əsas filial aktivdir; arxitektura gələcəkdə çoxfiliallı genişlənmə üçün hazırdır.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                item { SectionHeader("Filiallar (${list.size})") }
                if (list.isEmpty()) {
                    item { RxEmptyState(Icons.Filled.Storefront, "Filial yoxdur", "Sifariş təhvili və servis üçün filial yaradın.") }
                } else {
                    items(list, key = { it.id }) { br ->
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(br.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    StatusPill(
                                        text = if (br.activeBranch) "Aktiv" else "Deaktiv",
                                        containerColor = if (br.activeBranch) StatusEmerald.copy(alpha = 0.16f) else StatusAmber.copy(alpha = 0.16f),
                                        contentColor = if (br.activeBranch) StatusEmerald else StatusAmber
                                    )
                                }
                                Text("${br.city} • ${br.address}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${br.phone} • ${br.workingHours} • ${br.serviceBayCount} boksa", style = MaterialTheme.typography.bodySmall)
                                val branchProds = allProducts.filter { it.branchId == br.id || it.branchStocks.containsKey(br.id) }
                                val branchUnits = allProducts.sumOf { p ->
                                    when {
                                        p.branchStocks.containsKey(br.id) -> p.branchStocks[br.id] ?: 0L
                                        p.branchId == br.id -> p.stockQty
                                        else -> 0L
                                    }
                                }
                                Text(
                                    "Filial stoku: ${branchProds.size} məhsul növü • $branchUnits ədəd",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                    IconButton(onClick = { editing = br }) { Icon(Icons.Filled.Edit, contentDescription = "Düzəliş") }
                                    if (role.isSuperAdmin) {
                                        IconButton(onClick = { deleting = br }) { Icon(Icons.Filled.Delete, contentDescription = "Sil", tint = StatusRose) }
                                    }
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }

    val pendingDelete = deleting
    if (pendingDelete != null) {
        ConfirmDeleteDialog(
            title = "Filialı sil?",
            message = "\"${pendingDelete.name}\" filialını silmək istədiyinizə əminsiniz?",
            onConfirm = {
                onDeleteBranch(pendingDelete)
                deleting = null
            },
            onDismiss = { deleting = null }
        )
    }

    val target = editing
    if (target != null) {
        var name by remember { mutableStateOf(target.name) }
        var city by remember { mutableStateOf(target.city.ifBlank { "Bakı" }) }
        var address by remember { mutableStateOf(target.address) }
        var phone by remember { mutableStateOf(target.phone) }
        var whatsapp by remember { mutableStateOf(target.whatsapp) }
        var hours by remember { mutableStateOf(target.workingHours.ifBlank { "09:00 – 20:00" }) }
        var pickup by remember { mutableStateOf(target.pickupInstructions) }
        var bays by remember { mutableStateOf(target.serviceBayCount.toString()) }
        var active by remember { mutableStateOf(target.activeBranch) }

        ModalBottomSheet(
            onDismissRequest = { editing = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(if (target.id.isBlank()) "Yeni filial" else "Filiala düzəliş", style = MaterialTheme.typography.headlineSmall)
                OutlinedTextField(name, { name = it }, label = { Text("Filial adı") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(city, { city = it }, label = { Text("Şəhər") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(bays, { bays = it }, label = { Text("Servis boksu") }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(address, { address = it }, label = { Text("Ünvan") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(phone, { phone = it }, label = { Text("Telefon") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(whatsapp, { whatsapp = it }, label = { Text("WhatsApp") }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(hours, { hours = it }, label = { Text("İş saatları") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(pickup, { pickup = it }, label = { Text("Təhvil təlimatı") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Filial aktivdir", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = active, onCheckedChange = { active = it })
                }
                Button(
                    onClick = {
                        onSaveBranch(
                            target.copy(
                                name = name.trim(),
                                city = city.trim(),
                                address = address.trim(),
                                phone = phone.trim(),
                                whatsapp = whatsapp.trim(),
                                workingHours = hours.trim(),
                                pickupInstructions = pickup.trim(),
                                serviceBayCount = bays.toLongOrNull() ?: 3L,
                                activeBranch = active
                            )
                        ) { editing = null }
                    },
                    enabled = !isBusy && name.trim().length >= 2 && address.trim().length >= 4 && phone.trim().length >= 5,
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) { Text("Yadda saxla") }
            }
        }
    }
}
