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
import com.example.data.AdminPermissions
import com.example.data.AdminRole
import com.example.data.Branch
import com.example.data.Brand
import com.example.data.CustomCategory
import com.example.data.Product
import com.example.data.ProductCategory
import com.example.data.ProductCost
import com.example.data.ProductStatus
import com.example.data.StockMovement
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
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminProductsTab(
    role: AdminRole,
    permissions: AdminPermissions,
    productsState: UiState<List<Product>>,
    productCostsState: UiState<Map<String, ProductCost>>,
    categoriesState: UiState<List<CustomCategory>>,
    brandsState: UiState<List<Brand>>,
    branchesState: UiState<List<Branch>>,
    isBusy: Boolean,
    onUploadImage: (Uri, String, (String) -> Unit) -> Unit,
    onSaveProduct: (Product, Double?, () -> Unit) -> Unit,
    onSetActive: (Product, Boolean) -> Unit,
    onDeleteProduct: (Product) -> Unit,
    onSaveCategory: (String, String, String, String, String, () -> Unit) -> Unit
) {
    val products = (productsState as? UiState.Success)?.data.orEmpty()
    val costMap = (productCostsState as? UiState.Success)?.data.orEmpty()
    val customCats = (categoriesState as? UiState.Success)?.data.orEmpty()
    val brandList = (brandsState as? UiState.Success)?.data.orEmpty()
    val branches = (branchesState as? UiState.Success)?.data.orEmpty()
    val canViewCost = role.isSuperAdmin || permissions.canViewCostPrice
    val canAdd = role.isSuperAdmin || permissions.canAddProducts
    val canEdit = role.isSuperAdmin || permissions.canEditProducts

    var query by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf<ProductStatus?>(null) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var deletingProduct by remember { mutableStateOf<Product?>(null) }
    var showCategorySheet by remember { mutableStateOf(false) }

    val filtered = remember(products, query, statusFilter) {
        products.filter { p ->
            val q = query.trim().lowercase()
            val matchQ = q.isEmpty() ||
                p.name.lowercase().contains(q) ||
                p.brand.lowercase().contains(q) ||
                p.sku.lowercase().contains(q) ||
                p.barcode.lowercase().contains(q) ||
                p.oemNumber.lowercase().contains(q) ||
                p.viscosity.lowercase().contains(q) ||
                p.compatibleVehicles.lowercase().contains(q)
            val matchStatus = statusFilter == null || p.effectiveStatus() == statusFilter
            matchQ && matchStatus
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
                    enabled = canAdd,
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
                    enabled = canAdd || canEdit,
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
                placeholder = { Text("Ad, marka, SKU, OEM, barkod axtar...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = statusFilter == null,
                        onClick = { statusFilter = null },
                        label = { Text("Hamısı (${products.size})") }
                    )
                }
                items(ProductStatus.entries) { st ->
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = if (statusFilter == st) null else st },
                        label = { Text(st.az) }
                    )
                }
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
                val effStatus = prod.effectiveStatus()
                val low = prod.stockQty <= prod.lowStockThreshold
                val statusColor = when (effStatus) {
                    ProductStatus.ON_SALE -> StatusEmerald
                    ProductStatus.LOW_STOCK -> StatusAmber
                    ProductStatus.OUT_OF_STOCK -> StatusRose
                    ProductStatus.PAUSED -> StatusBlue
                    ProductStatus.ARCHIVED -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                val costPrice = if (canViewCost) costMap[prod.id]?.costPriceAzn else null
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
                                Text(
                                    "SKU: ${prod.sku} • ${prod.packageSize}${if (prod.viscosity.isNotBlank()) " • ${prod.viscosity}" else ""}${if (prod.oemNumber.isNotBlank()) " • OEM: ${prod.oemNumber}" else ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(
                                text = effStatus.az,
                                containerColor = statusColor.copy(alpha = 0.16f),
                                contentColor = statusColor
                            )
                        }
                        if (prod.branchName.isNotBlank()) {
                            Text("Filial: ${prod.branchName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (prod.apiSpec.isNotBlank() || prod.aceaSpec.isNotBlank()) {
                            Text("API: ${prod.apiSpec.ifBlank { "—" }} • ACEA: ${prod.aceaSpec.ifBlank { "—" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text(
                                    "${formatAzn(prod.finalPrice())} • Stok: ${prod.stockQty}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (low) StatusRose else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                                if (costPrice != null && costPrice > 0.0) {
                                    Text(
                                        "Maya dəyəri: ${formatAzn(costPrice)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StatusBlue
                                    )
                                }
                            }
                            Row {
                                if (canEdit) {
                                    IconButton(onClick = { editingProduct = prod }) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Düzəliş et")
                                    }
                                    IconButton(onClick = { onSetActive(prod, !prod.activeProduct) }) {
                                        Icon(
                                            if (prod.activeProduct) Icons.Filled.Archive else Icons.Filled.Unarchive,
                                            contentDescription = if (prod.activeProduct) "Arxivləşdir" else "Aktivləşdir"
                                        )
                                    }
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
            initialCostPrice = if (canViewCost) costMap[target.id]?.costPriceAzn else null,
            canEditCostPrice = canViewCost,
            customCategories = customCats,
            brands = brandList,
            branches = branches,
            isBusy = isBusy,
            onUploadImage = onUploadImage,
            onDismiss = { editingProduct = null },
            onSave = { updated, costVal -> onSaveProduct(updated, costVal) { editingProduct = null } }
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
    initialCostPrice: Double?,
    canEditCostPrice: Boolean,
    customCategories: List<CustomCategory>,
    brands: List<Brand>,
    branches: List<Branch>,
    isBusy: Boolean,
    onUploadImage: (Uri, String, (String) -> Unit) -> Unit,
    onDismiss: () -> Unit,
    onSave: (Product, Double?) -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var brand by remember { mutableStateOf(initial.brand) }
    var sku by remember { mutableStateOf(initial.sku) }
    var barcode by remember { mutableStateOf(initial.barcode) }
    var oemNumber by remember { mutableStateOf(initial.oemNumber) }
    var category by remember { mutableStateOf(initial.category) }
    var viscosity by remember { mutableStateOf(initial.viscosity) }
    var pkgSize by remember { mutableStateOf(initial.packageSize.ifBlank { "4L" }) }
    var price by remember { mutableStateOf(if (initial.priceAzn > 0) initial.priceAzn.toString() else "") }
    var discount by remember { mutableStateOf(if (initial.discountAzn > 0) initial.discountAzn.toString() else "0") }
    var costPriceText by remember { mutableStateOf(initialCostPrice?.takeIf { it > 0.0 }?.toString().orEmpty()) }
    var stock by remember { mutableStateOf(initial.stockQty.toString()) }
    var threshold by remember { mutableStateOf(initial.lowStockThreshold.toString()) }
    var selectedBranchId by remember { mutableStateOf(initial.branchId.ifBlank { branches.firstOrNull { it.activeBranch }?.id.orEmpty() }) }
    var selectedStatus by remember { mutableStateOf(initial.effectiveStatus()) }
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
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(oemNumber, { oemNumber = it.uppercase() }, label = { Text("OEM nömrəsi") }, modifier = Modifier.weight(1f))
                OutlinedTextField(barcode, { barcode = it }, label = { Text("Barkod") }, modifier = Modifier.weight(1f))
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
                OutlinedTextField(price, { price = it }, label = { Text("Satış qiyməti (AZN)") }, modifier = Modifier.weight(1f))
                OutlinedTextField(discount, { discount = it }, label = { Text("Endirim (AZN)") }, modifier = Modifier.weight(1f))
            }
            if (canEditCostPrice) {
                OutlinedTextField(
                    value = costPriceText,
                    onValueChange = { costPriceText = it },
                    label = { Text("Maya dəyəri (AZN) — yalnız səlahiyyətli admin") },
                    supportingText = { Text("Ayrı təhlükəsiz productCosts kolleksiyasında saxlanılır (müştəri görmür).") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(stock, { stock = it }, label = { Text("Stok sayı") }, modifier = Modifier.weight(1f))
                OutlinedTextField(threshold, { threshold = it }, label = { Text("Min. hədd") }, modifier = Modifier.weight(1f))
            }
            if (branches.isNotEmpty()) {
                Text("Məhsulun yerləşdiyi filial", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(branches) { br ->
                        FilterChip(
                            selected = selectedBranchId == br.id,
                            onClick = { selectedBranchId = br.id },
                            label = { Text(br.name) }
                        )
                    }
                }
            }
            Text("Məhsul statusu", style = MaterialTheme.typography.labelMedium)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ProductStatus.entries) { st ->
                    FilterChip(
                        selected = selectedStatus == st,
                        onClick = {
                            selectedStatus = st
                            activeProduct = st != ProductStatus.ARCHIVED
                        },
                        label = { Text(st.az) }
                    )
                }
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
                Switch(checked = activeProduct, onCheckedChange = {
                    activeProduct = it
                    if (!it) selectedStatus = ProductStatus.ARCHIVED
                    else if (selectedStatus == ProductStatus.ARCHIVED) selectedStatus = ProductStatus.ON_SALE
                })
            }
            Button(
                onClick = {
                    val pVal = price.toDoubleOrNull() ?: 0.0
                    val dVal = discount.toDoubleOrNull() ?: 0.0
                    val stockVal = stock.toLongOrNull() ?: 0L
                    val chosenBranch = branches.firstOrNull { it.id == selectedBranchId }
                    val updatedBranchStocks = initial.branchStocks.toMutableMap()
                    if (selectedBranchId.isNotBlank()) updatedBranchStocks[selectedBranchId] = stockVal
                    onSave(
                        initial.copy(
                            name = name.trim(),
                            brand = brand.trim(),
                            sku = sku.trim().uppercase(),
                            barcode = barcode.trim(),
                            oemNumber = oemNumber.trim().uppercase(),
                            category = category,
                            viscosity = viscosity.trim().uppercase(),
                            packageSize = pkgSize.trim().ifEmpty { "4L" },
                            priceAzn = pVal,
                            discountAzn = dVal.coerceAtMost(pVal),
                            stockQty = stockVal,
                            lowStockThreshold = threshold.toLongOrNull() ?: 5L,
                            branchId = selectedBranchId,
                            branchName = chosenBranch?.name ?: initial.branchName,
                            branchStocks = updatedBranchStocks,
                            productStatus = selectedStatus.name,
                            apiSpec = apiSpec.trim(),
                            aceaSpec = aceaSpec.trim(),
                            oemApprovals = oem.trim(),
                            compatibleVehicles = compatibleVehicles.trim(),
                            warrantyInfo = warranty.trim(),
                            description = desc.trim(),
                            imageKey = imageKey,
                            imageUrl = imageUrl.trim(),
                            activeProduct = activeProduct
                        ),
                        if (canEditCostPrice) costPriceText.toDoubleOrNull() else null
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
    branchesState: UiState<List<Branch>>,
    isBusy: Boolean,
    onAdjustStock: (Product, String, Long, String, String, () -> Unit) -> Unit
) {
    val products = (productsState as? UiState.Success)?.data.orEmpty()
    val movements = (movementsState as? UiState.Success)?.data.orEmpty()
    val branches = (branchesState as? UiState.Success)?.data.orEmpty()
    val outOfStock = remember(products) { products.filter { it.stockQty <= 0L } }
    val lowStock = remember(products) { products.filter { it.stockQty in 1L..it.lowStockThreshold } }
    var filterMode by remember { mutableStateOf("ALL") } // ALL, ZERO, LOW
    var branchFilterId by remember { mutableStateOf<String?>(null) }
    var selectedProduct by remember { mutableStateOf<Product?>(null) }
    val dateFmt = remember { SimpleDateFormat("dd.MM HH:mm", Locale.US) }

    val displayedProducts = remember(products, filterMode, branchFilterId) {
        products.filter { p ->
            val modeOk = when (filterMode) {
                "ZERO" -> p.stockQty <= 0L
                "LOW" -> p.stockQty in 1L..p.lowStockThreshold
                else -> true
            }
            val branchOk = branchFilterId == null || p.branchId == branchFilterId || p.branchStocks.containsKey(branchFilterId)
            modeOk && branchOk
        }
    }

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
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = filterMode == "ALL",
                        onClick = { filterMode = "ALL" },
                        label = { Text("Hamısı (${products.size})") }
                    )
                }
                item {
                    FilterChip(
                        selected = filterMode == "ZERO",
                        onClick = { filterMode = "ZERO" },
                        label = { Text("Stokda yoxdur (${outOfStock.size})") }
                    )
                }
                item {
                    FilterChip(
                        selected = filterMode == "LOW",
                        onClick = { filterMode = "LOW" },
                        label = { Text("Az qalan (${lowStock.size})") }
                    )
                }
                items(branches, key = { "br_${it.id}" }) { br ->
                    FilterChip(
                        selected = branchFilterId == br.id,
                        onClick = { branchFilterId = if (branchFilterId == br.id) null else br.id },
                        label = { Text(br.name) }
                    )
                }
            }
        }

        item { SectionHeader("Anbar qalığı (${displayedProducts.size})") }
        if (productsState is UiState.Success && displayedProducts.isEmpty()) {
            item {
                RxEmptyState(
                    icon = Icons.Filled.Inventory2,
                    title = "Məhsul tapılmadı",
                    description = "Seçilmiş filtr üzrə məhsul yoxdur."
                )
            }
        } else {
            items(displayedProducts, key = { "inv_${it.id}" }) { p ->
                val isZero = p.stockQty <= 0L
                val isLow = p.stockQty in 1L..p.lowStockThreshold
                val borderTint = when {
                    isZero -> StatusRose.copy(alpha = 0.5f)
                    isLow -> StatusAmber.copy(alpha = 0.5f)
                    else -> MaterialTheme.colorScheme.outlineVariant
                }
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = if (isZero) StatusRose.copy(alpha = 0.06f) else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, borderTint),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (isZero || isLow) {
                                    Icon(Icons.Filled.Warning, contentDescription = null, tint = if (isZero) StatusRose else StatusAmber, modifier = Modifier.size(16.dp))
                                }
                                Text("${p.brand} ${p.name}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            }
                            Text(
                                "${p.sku} • Cəmi qalıq: ${p.stockQty} / Hədd: ${p.lowStockThreshold}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isZero) StatusRose else if (isLow) StatusAmber else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (p.branchStocks.isNotEmpty()) {
                                val brSummary = p.branchStocks.entries.joinToString(" • ") { (bId, q) ->
                                    val bName = branches.firstOrNull { it.id == bId }?.name ?: bId
                                    "$bName: $q"
                                }
                                Text(brSummary, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        OutlinedButton(onClick = { selectedProduct = p }, modifier = Modifier.height(48.dp)) {
                            Text("Düzəlt")
                        }
                    }
                }
            }
        }

        item { SectionHeader("Stok hərəkəti tarixçəsi (${movements.size})") }
        items(movements.take(40), key = { it.id }) { m ->
            val color = when (m.movementType) {
                "IN", "RETURN" -> StatusEmerald
                "OUT", "SALE" -> StatusRose
                else -> StatusAmber
            }
            val brLabel = m.branchId.takeIf { it.isNotBlank() }?.let { id ->
                " • " + (branches.firstOrNull { it.id == id }?.name ?: id)
            }.orEmpty()
            val dtLabel = m.createdAt?.toDate()?.let { dateFmt.format(it) + " • " }.orEmpty()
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
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("${m.productName} (${m.sku})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(
                            "$dtLabel${m.previousQty} → ${m.newQty}$brLabel",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "${m.note.ifBlank { "Səbəb qeyd olunmayıb" }} • ${m.actorEmail}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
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
        var chosenBranchId by remember { mutableStateOf(prod.branchId.ifBlank { branches.firstOrNull()?.id.orEmpty() }) }
        ModalBottomSheet(onDismissRequest = { selectedProduct = null }) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("${prod.name} — Atomik stok idarəsi", style = MaterialTheme.typography.titleLarge)
                Text("Cari ümumi qalıq: ${prod.stockQty} ədəd", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (branches.isNotEmpty()) {
                    Text("Filial seçimi", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(branches) { br ->
                            val bQty = prod.branchStocks[br.id] ?: if (prod.branchStocks.isEmpty()) prod.stockQty else 0L
                            FilterChip(
                                selected = chosenBranchId == br.id,
                                onClick = { chosenBranchId = br.id },
                                label = { Text("${br.name} ($bQty)") }
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = movType == "IN", onClick = { movType = "IN" }, label = { Text("Giriş (+)") })
                    FilterChip(selected = movType == "OUT", onClick = { movType = "OUT" }, label = { Text("Çıxış (-)") })
                    FilterChip(selected = movType == "ADJUST", onClick = { movType = "ADJUST" }, label = { Text("Dəqiq say") })
                }
                OutlinedTextField(qtyText, { qtyText = it }, label = { Text(if (movType == "ADJUST") "Yeni dəqiq say" else "Miqdar") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(note, { note = it }, label = { Text("Səbəb (məs. Təchizat qaiməsi #12)") }, modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        val qty = qtyText.toLongOrNull() ?: return@Button
                        onAdjustStock(prod, movType, qty, note, chosenBranchId) { selectedProduct = null }
                    },
                    enabled = !isBusy && qtyText.toLongOrNull() != null,
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) { Text("Stoku yenilə") }
            }
        }
    }
}
