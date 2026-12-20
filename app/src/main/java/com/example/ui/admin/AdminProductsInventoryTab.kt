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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.UiState
import com.example.data.AdminRole
import com.example.data.Brand
import com.example.data.CustomCategory
import com.example.data.Product
import com.example.data.ProductCategory
import com.example.data.StockMovement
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminProductsTab(
    role: AdminRole,
    productsState: UiState<List<Product>>,
    categoriesState: UiState<List<CustomCategory>>,
    brandsState: UiState<List<Brand>>,
    isBusy: Boolean,
    onUploadImage: (Uri, String, (String) -> Unit) -> Unit,
    onSaveProduct: (Product, () -> Unit) -> Unit,
    onSetActive: (Product, Boolean) -> Unit,
    onDeleteProduct: (Product) -> Unit,
    onSaveCategory: (String, String, String, String, String, () -> Unit) -> Unit
) {
    val products = (productsState as? UiState.Success)?.data.orEmpty()
    val customCats = (categoriesState as? UiState.Success)?.data.orEmpty()
    val brandList = (brandsState as? UiState.Success)?.data.orEmpty()
    var query by remember { mutableStateOf("") }
    var showArchived by remember { mutableStateOf(true) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var deletingProduct by remember { mutableStateOf<Product?>(null) }
    var showCategorySheet by remember { mutableStateOf(false) }

    val filtered = remember(products, query, showArchived) {
        products.filter { p ->
            val q = query.trim().lowercase()
            val matchQ = q.isEmpty() || p.name.lowercase().contains(q) || p.brand.lowercase().contains(q) || p.sku.lowercase().contains(q) || p.viscosity.lowercase().contains(q) || p.compatibleVehicles.lowercase().contains(q)
            val matchActive = showArchived || p.activeProduct
            matchQ && matchActive
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_products_tab"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { editingProduct = Product() },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("admin_add_product_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Yeni məhsul")
                }
                OutlinedButton(
                    onClick = { showCategorySheet = true },
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Filled.Category, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Kateqoriya")
                }
            }
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Ad, marka, SKU və ya viskozluq axtar...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                FilterChip(
                    selected = showArchived,
                    onClick = { showArchived = !showArchived },
                    label = { Text(if (showArchived) "Hamısı (${products.size})" else "Yalnız aktiv") }
                )
            }
        }

        when (productsState) {
            is UiState.Loading -> item { RxLoadingBox() }
            is UiState.Error -> item { RxErrorCard(productsState.message) }
            is UiState.Success -> if (filtered.isEmpty()) {
                item {
                    RxEmptyState(
                        icon = Icons.Filled.Inventory2,
                        title = "Məhsul tapılmadı",
                        description = "Yeni məhsul əlavə edin və ya axtarış sözünü dəyişin."
                    )
                }
            } else {
                items(filtered, key = { it.id }) { prod ->
                val low = prod.stockQty <= prod.lowStockThreshold
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, if (low) StatusRose.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("${prod.brand} — ${prod.name}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text("SKU: ${prod.sku} • ${prod.packageSize} ${if (prod.viscosity.isNotBlank()) "• ${prod.viscosity}" else ""}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            StatusPill(
                                text = if (prod.activeProduct) "Aktiv" else "Arxiv",
                                containerColor = if (prod.activeProduct) StatusEmerald.copy(alpha = 0.16f) else StatusAmber.copy(alpha = 0.16f),
                                contentColor = if (prod.activeProduct) StatusEmerald else StatusAmber
                            )
                        }
                        if (prod.apiSpec.isNotBlank() || prod.aceaSpec.isNotBlank()) {
                            Text("API: ${prod.apiSpec.ifBlank { "—" }} • ACEA: ${prod.aceaSpec.ifBlank { "—" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${formatAzn(prod.finalPrice())} • Stok: ${prod.stockQty}",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (low) StatusRose else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Row {
                                IconButton(onClick = { editingProduct = prod }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Düzəliş et")
                                }
                                IconButton(onClick = { onSetActive(prod, !prod.activeProduct) }) {
                                    Icon(
                                        if (prod.activeProduct) Icons.Filled.Archive else Icons.Filled.Unarchive,
                                        contentDescription = if (prod.activeProduct) "Arxivləşdir" else "Aktivləşdir"
                                    )
                                }
                                if (role.canViewAudit) {
                                    IconButton(onClick = { deletingProduct = prod }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Sil", tint = StatusRose)
                                    }
                                }
                            }
                        }
                    }
                }
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    val target = editingProduct
    if (target != null) {
        ProductEditorSheet(
            initial = target,
            customCategories = customCats,
            brands = brandList,
            isBusy = isBusy,
            onUploadImage = onUploadImage,
            onDismiss = { editingProduct = null },
            onSave = { updated -> onSaveProduct(updated) { editingProduct = null } }
        )
    }

    val pendingDelete = deletingProduct
    if (pendingDelete != null) {
        ConfirmDeleteDialog(
            title = "Məhsulu sil?",
            message = "\"${pendingDelete.brand} ${pendingDelete.name}\" məhsulunu kataloqdan birdəfəlik silmək istədiyinizə əminsiniz?",
            onConfirm = {
                onDeleteProduct(pendingDelete)
                deletingProduct = null
            },
            onDismiss = { deletingProduct = null }
        )
    }

    if (showCategorySheet) {
        var code by remember { mutableStateOf("") }
        var nameAz by remember { mutableStateOf("") }
        var nameEn by remember { mutableStateOf("") }
        var nameRu by remember { mutableStateOf("") }
        var parentCode by remember { mutableStateOf("") }
        ModalBottomSheet(onDismissRequest = { showCategorySheet = false }) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Yeni kateqoriya", style = MaterialTheme.typography.headlineSmall)
                OutlinedTextField(code, { code = it.uppercase() }, label = { Text("Kod (məs. ADDITIVES)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(nameAz, { nameAz = it }, label = { Text("Ad (AZ)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(nameEn, { nameEn = it }, label = { Text("Ad (EN)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(nameRu, { nameRu = it }, label = { Text("Ad (RU)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(parentCode, { parentCode = it.uppercase() }, label = { Text("Üst kateqoriya kodu (alt kateqoriya üçün)") }, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = { onSaveCategory(code, nameAz, nameEn, nameRu, parentCode) { showCategorySheet = false } },
                    enabled = !isBusy && code.trim().length >= 2 && nameAz.trim().length >= 2,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) { Text("Yadda saxla") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductEditorSheet(
    initial: Product,
    customCategories: List<CustomCategory>,
    brands: List<Brand>,
    isBusy: Boolean,
    onUploadImage: (Uri, String, (String) -> Unit) -> Unit,
    onDismiss: () -> Unit,
    onSave: (Product) -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var brand by remember { mutableStateOf(initial.brand) }
    var sku by remember { mutableStateOf(initial.sku) }
    var category by remember { mutableStateOf(initial.category) }
    var viscosity by remember { mutableStateOf(initial.viscosity) }
    var pkgSize by remember { mutableStateOf(initial.packageSize.ifBlank { "4L" }) }
    var price by remember { mutableStateOf(if (initial.priceAzn > 0) initial.priceAzn.toString() else "") }
    var discount by remember { mutableStateOf(if (initial.discountAzn > 0) initial.discountAzn.toString() else "0") }
    var stock by remember { mutableStateOf(initial.stockQty.toString()) }
    var threshold by remember { mutableStateOf(initial.lowStockThreshold.toString()) }
    var apiSpec by remember { mutableStateOf(initial.apiSpec) }
    var aceaSpec by remember { mutableStateOf(initial.aceaSpec) }
    var oem by remember { mutableStateOf(initial.oemApprovals) }
    var compatibleVehicles by remember { mutableStateOf(initial.compatibleVehicles) }
    var desc by remember { mutableStateOf(initial.description) }
    var warranty by remember { mutableStateOf(initial.warrantyInfo) }
    var imageKey by remember { mutableStateOf(initial.imageKey) }
    var imageUrl by remember { mutableStateOf(initial.imageUrl) }
    var activeProduct by remember { mutableStateOf(initial.activeProduct) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onUploadImage(uri, sku.ifBlank { "PRODUCT" }) { url -> imageUrl = url }
        }
    }
    val urlInvalid = imageUrl.isNotBlank() && !imageUrl.trim().startsWith("https://")

    val allCategoryCodes = remember(customCategories) {
        (ProductCategory.entries.map { it.name to it.az } + customCategories.map { it.code to it.nameAz }).distinctBy { it.first }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
            Text(if (initial.id.isBlank()) "Yeni məhsul" else "Məhsula düzəliş", style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(name, { name = it }, label = { Text("Məhsul adı") }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(brand, { brand = it }, label = { Text("Marka") }, modifier = Modifier.weight(1f))
                OutlinedTextField(sku, { sku = it.uppercase() }, label = { Text("SKU") }, modifier = Modifier.weight(1f))
            }
            if (brands.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(brands.filter { it.activeBrand }) { b ->
                        FilterChip(selected = brand.equals(b.name, ignoreCase = true), onClick = { brand = b.name }, label = { Text(b.name) })
                    }
                }
            }
            Text("Kateqoriya", style = MaterialTheme.typography.labelMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(allCategoryCodes) { (code, label) ->
                    FilterChip(selected = category == code, onClick = { category = code }, label = { Text(label) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(viscosity, { viscosity = it.uppercase() }, label = { Text("Viskozluq (5W-30)") }, modifier = Modifier.weight(1f))
                OutlinedTextField(pkgSize, { pkgSize = it }, label = { Text("Həcm (4L / 5L)") }, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(price, { price = it }, label = { Text("Qiymət (AZN)") }, modifier = Modifier.weight(1f))
                OutlinedTextField(discount, { discount = it }, label = { Text("Endirim (AZN)") }, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(stock, { stock = it }, label = { Text("Stok sayı") }, modifier = Modifier.weight(1f))
                OutlinedTextField(threshold, { threshold = it }, label = { Text("Min. hədd") }, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(apiSpec, { apiSpec = it }, label = { Text("API standartı") }, modifier = Modifier.weight(1f))
                OutlinedTextField(aceaSpec, { aceaSpec = it }, label = { Text("ACEA standartı") }, modifier = Modifier.weight(1f))
            }
            OutlinedTextField(oem, { oem = it }, label = { Text("OEM təsdiqləri") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(
                value = compatibleVehicles,
                onValueChange = { compatibleVehicles = it },
                label = { Text("Uyğun avtomobillər (məs. Toyota Camry, BMW F30)") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(warranty, { warranty = it }, label = { Text("Zəmanət məlumatı") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(desc, { desc = it }, label = { Text("Təsvir") }, minLines = 2, modifier = Modifier.fillMaxWidth())

            // Secure Image Upload via Android Photo Picker -> Firebase Storage (NO Base64!)
            Text("Məhsul şəkli (Firebase Storage / HTTPS)", style = MaterialTheme.typography.labelMedium)
            if (imageUrl.startsWith("https://")) {
                AsyncImage(
                    model = imageUrl,
                    contentDescription = name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(150.dp).clip(MaterialTheme.shapes.medium)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    enabled = !isBusy,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Şəkil yüklə")
                }
                FilterChip(selected = imageKey == "oil", onClick = { imageKey = "oil" }, label = { Text("Yağ") })
                FilterChip(selected = imageKey == "filter", onClick = { imageKey = "filter" }, label = { Text("Filtr") })
            }
            OutlinedTextField(
                value = imageUrl,
                onValueChange = { imageUrl = it },
                label = { Text("Şəkil HTTPS URL (Base64 qadağandır)") },
                isError = urlInvalid,
                supportingText = if (urlInvalid) { { Text("Yalnız təhlükəsiz https:// ünvanı qəbul edilir") } } else null,
                modifier = Modifier.fillMaxWidth()
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Məhsul mağazada aktiv olsun", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = activeProduct, onCheckedChange = { activeProduct = it })
            }
            Button(
                onClick = {
                    val pVal = price.toDoubleOrNull() ?: 0.0
                    val dVal = discount.toDoubleOrNull() ?: 0.0
                    onSave(
                        initial.copy(
                            name = name.trim(),
                            brand = brand.trim(),
                            sku = sku.trim().uppercase(),
                            category = category,
                            viscosity = viscosity.trim().uppercase(),
                            packageSize = pkgSize.trim().ifEmpty { "4L" },
                            priceAzn = pVal,
                            discountAzn = dVal.coerceAtMost(pVal),
                            stockQty = stock.toLongOrNull() ?: 0L,
                            lowStockThreshold = threshold.toLongOrNull() ?: 5L,
                            apiSpec = apiSpec.trim(),
                            aceaSpec = aceaSpec.trim(),
                            oemApprovals = oem.trim(),
                            compatibleVehicles = compatibleVehicles.trim(),
                            warrantyInfo = warranty.trim(),
                            description = desc.trim(),
                            imageKey = imageKey,
                            imageUrl = imageUrl.trim(),
                            activeProduct = activeProduct
                        )
                    )
                },
                enabled = !isBusy && !urlInvalid && name.trim().length >= 2 && brand.isNotBlank() && sku.trim().length >= 2,
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) { Text("Yadda saxla") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminInventoryTab(
    productsState: UiState<List<Product>>,
    movementsState: UiState<List<StockMovement>>,
    isBusy: Boolean,
    onAdjustStock: (Product, String, Long, String, () -> Unit) -> Unit
) {
    val products = (productsState as? UiState.Success)?.data.orEmpty()
    val movements = (movementsState as? UiState.Success)?.data.orEmpty()
    val lowStock = remember(products) { products.filter { it.stockQty <= it.lowStockThreshold } }
    var selectedProduct by remember { mutableStateOf<Product?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_inventory_tab"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        when (productsState) {
            is UiState.Loading -> item { RxLoadingBox() }
            is UiState.Error -> item { RxErrorCard(productsState.message) }
            is UiState.Success -> Unit
        }
        when (movementsState) {
            is UiState.Error -> item { RxErrorCard(movementsState.message) }
            else -> Unit
        }
        item { SectionHeader("Az qalan ehtiyatlar (${lowStock.size})") }
        if (productsState is UiState.Success && lowStock.isEmpty()) {
            item {
                RxEmptyState(
                    icon = Icons.Filled.Inventory2,
                    title = "Bütün ehtiyatlar normadadır",
                    description = "Minimum həddən aşağı düşən məhsul yoxdur."
                )
            }
        } else {
            items(lowStock, key = { "low_${it.id}" }) { p ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = StatusRose.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, StatusRose.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.Warning, contentDescription = null, tint = StatusRose)
                            Column {
                                Text(p.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("Qalıq: ${p.stockQty} / Hədd: ${p.lowStockThreshold}", style = MaterialTheme.typography.bodySmall, color = StatusRose)
                            }
                        }
                        OutlinedButton(onClick = { selectedProduct = p }, modifier = Modifier.height(48.dp)) {
                            Text("Əlavə et")
                        }
                    }
                }
            }
        }

        item { SectionHeader("Anbar qalığı və hərəkət") }
        items(products, key = { "inv_${it.id}" }) { p ->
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
                        Text("${p.brand} ${p.name}", style = MaterialTheme.typography.titleSmall)
                        Text("${p.sku} • Qalıq: ${p.stockQty} ədəd", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedButton(onClick = { selectedProduct = p }, modifier = Modifier.height(48.dp)) {
                        Text("Düzəlt")
                    }
                }
            }
        }

        item { SectionHeader("Stok hərəkəti tarixçəsi") }
        items(movements.take(25), key = { it.id }) { m ->
            val color = when (m.movementType) {
                "IN" -> StatusEmerald
                "OUT" -> StatusRose
                else -> StatusAmber
            }
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("${m.productName} (${m.sku})", style = MaterialTheme.typography.bodyMedium)
                        Text("${m.previousQty} → ${m.newQty} • ${m.note.ifBlank { m.actorEmail }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    StatusPill(
                        text = "${if (m.deltaQty > 0) "+" else ""}${m.deltaQty} (${m.movementType})",
                        containerColor = color.copy(alpha = 0.16f),
                        contentColor = color
                    )
                }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    val prod = selectedProduct
    if (prod != null) {
        var movType by remember { mutableStateOf("IN") }
        var qtyText by remember { mutableStateOf("10") }
        var note by remember { mutableStateOf("") }
        ModalBottomSheet(onDismissRequest = { selectedProduct = null }) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("${prod.name} — Stok idarəsi", style = MaterialTheme.typography.titleLarge)
                Text("Cari qalıq: ${prod.stockQty} ədəd", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = movType == "IN", onClick = { movType = "IN" }, label = { Text("Giriş (+)") })
                    FilterChip(selected = movType == "OUT", onClick = { movType = "OUT" }, label = { Text("Çıxış (-)") })
                    FilterChip(selected = movType == "ADJUST", onClick = { movType = "ADJUST" }, label = { Text("Dəqiq say") })
                }
                OutlinedTextField(qtyText, { qtyText = it }, label = { Text(if (movType == "ADJUST") "Yeni dəqiq say" else "Miqdar") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(note, { note = it }, label = { Text("Qeyd (məs. Təchizat qaiməsi #12)") }, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        val qty = qtyText.toLongOrNull() ?: return@Button
                        onAdjustStock(prod, movType, qty, note) { selectedProduct = null }
                    },
                    enabled = !isBusy && qtyText.toLongOrNull() != null,
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) { Text("Stoku yenilə") }
            }
        }
    }
}
