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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.ShoppingCartCheckout
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.UiState
import com.example.data.AuditLogEntry
import com.example.data.AuthenticityRecord
import com.example.data.Branch
import com.example.data.BranchTransfer
import com.example.data.GoodsReceipt
import com.example.data.Order
import com.example.data.Product
import com.example.data.ProductCost
import com.example.data.PurchaseOrder
import com.example.data.ServiceBooking
import com.example.data.Supplier
import com.example.data.WarrantyClaim
import com.example.ui.components.RxEmptyState
import com.example.ui.components.RxErrorCard
import com.example.ui.components.RxLoadingBox
import com.example.ui.components.StatusPill
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusBlue
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusRose

@Composable
fun AdminSuppliersTab(
    suppliersState: UiState<List<Supplier>>,
    isBusy: Boolean,
    onSaveSupplier: (Supplier, () -> Unit) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var contact by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var brands by remember { mutableStateOf("") }
    var terms by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Yeni təchizatçı", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(name, { name = it }, label = { Text("Şirkət adı") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(contact, { contact = it }, label = { Text("Əlaqədar şəxs") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(phone, { phone = it }, label = { Text("Telefon") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(email, { email = it }, label = { Text("E-poçt") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(brands, { brands = it }, label = { Text("Brendlər (məs: Castrol, Mobil)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(terms, { terms = it }, label = { Text("Ödəniş şərtləri") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            onSaveSupplier(
                                Supplier(
                                    name = name,
                                    contactPerson = contact,
                                    phone = phone,
                                    email = email,
                                    brandsSupplied = brands,
                                    paymentTerms = terms,
                                    activeSupplier = true
                                )
                            ) {
                                name = ""; contact = ""; phone = ""; email = ""; brands = ""; terms = ""
                            }
                        },
                        enabled = !isBusy && name.trim().length >= 2,
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.size(6.dp))
                        Text("Təchizatçını əlavə et")
                    }
                }
            }
        }
        when (suppliersState) {
            is UiState.Loading -> item { RxLoadingBox() }
            is UiState.Error -> item { RxErrorCard(suppliersState.message) }
            is UiState.Success -> {
                if (suppliersState.data.isEmpty()) {
                    item { RxEmptyState(Icons.Filled.LocalShipping, "Təchizatçı yoxdur", "İlk rəsmi təchizatçını yuxarıdan əlavə edin.") }
                } else {
                    items(suppliersState.data, key = { it.id }) { s ->
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(s.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    StatusPill(if (s.activeSupplier) "Aktiv" else "Deaktiv", if (s.activeSupplier) StatusEmerald.copy(0.16f) else StatusRose.copy(0.16f), if (s.activeSupplier) StatusEmerald else StatusRose)
                                }
                                Text("${s.contactPerson} • ${s.phone} • ${s.email}", style = MaterialTheme.typography.bodySmall)
                                if (s.brandsSupplied.isNotBlank()) Text("Brendlər: ${s.brandsSupplied}", style = MaterialTheme.typography.labelSmall)
                                if (s.paymentTerms.isNotBlank()) Text("Şərtlər: ${s.paymentTerms}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminGoodsReceiptsTab(
    receiptsState: UiState<List<GoodsReceipt>>,
    suppliersState: UiState<List<Supplier>>,
    branchesState: UiState<List<Branch>>,
    productsState: UiState<List<Product>>,
    isBusy: Boolean,
    onCreateReceipt: (Supplier, Branch, Product, Long, Double, String, String, Boolean, () -> Unit) -> Unit
) {
    val suppliers = (suppliersState as? UiState.Success)?.data.orEmpty()
    val branches = (branchesState as? UiState.Success)?.data.orEmpty()
    val products = (productsState as? UiState.Success)?.data.orEmpty()

    var selectedSupplier by remember(suppliers) { mutableStateOf(suppliers.firstOrNull()) }
    var selectedBranch by remember(branches) { mutableStateOf(branches.firstOrNull()) }
    var selectedProduct by remember(products) { mutableStateOf(products.firstOrNull()) }
    var qtyText by remember { mutableStateOf("10") }
    var unitCostText by remember { mutableStateOf("") }
    var invoiceRef by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var updateCost by remember { mutableStateOf(true) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Atomik mal qəbulu (Stok + Alış qiyməti)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Təchizatçı", style = MaterialTheme.typography.labelSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(suppliers, key = { it.id }) { s ->
                            FilterChip(selected = selectedSupplier?.id == s.id, onClick = { selectedSupplier = s }, label = { Text(s.name, maxLines = 1) })
                        }
                    }
                    Text("Filial", style = MaterialTheme.typography.labelSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(branches, key = { it.id }) { b ->
                            FilterChip(selected = selectedBranch?.id == b.id, onClick = { selectedBranch = b }, label = { Text(b.name, maxLines = 1) })
                        }
                    }
                    Text("Məhsul", style = MaterialTheme.typography.labelSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(products.take(25), key = { it.id }) { p ->
                            FilterChip(selected = selectedProduct?.id == p.id, onClick = { selectedProduct = p }, label = { Text(p.sku.ifBlank { p.name }, maxLines = 1) })
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(qtyText, { qtyText = it.filter(Char::isDigit) }, label = { Text("Miqdar") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(unitCostText, { unitCostText = it }, label = { Text("Vahid alış (AZN)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(invoiceRef, { invoiceRef = it }, label = { Text("Qaimə / Faktura №") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(note, { note = it }, label = { Text("Qeyd") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = updateCost, onCheckedChange = { updateCost = it })
                        Text("Məhsulun maya dəyərini (productCosts) yenilə", style = MaterialTheme.typography.bodySmall)
                    }
                    Button(
                        onClick = {
                            val s = selectedSupplier ?: return@Button
                            val b = selectedBranch ?: return@Button
                            val p = selectedProduct ?: return@Button
                            onCreateReceipt(
                                s, b, p,
                                qtyText.toLongOrNull() ?: 0L,
                                unitCostText.replace(",", ".").toDoubleOrNull() ?: 0.0,
                                invoiceRef, note, updateCost
                            ) {
                                invoiceRef = ""; note = ""; qtyText = "10"; unitCostText = ""
                            }
                        },
                        enabled = !isBusy && selectedSupplier != null && selectedBranch != null && selectedProduct != null && (qtyText.toLongOrNull() ?: 0L) > 0L,
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Qəbulu təsdiqlə (Stoka əlavə et)")
                    }
                }
            }
        }
        when (receiptsState) {
            is UiState.Loading -> item { RxLoadingBox() }
            is UiState.Error -> item { RxErrorCard(receiptsState.message) }
            is UiState.Success -> {
                if (receiptsState.data.isEmpty()) {
                    item { RxEmptyState(Icons.Filled.Inventory, "Mal qəbulu yoxdur", "Təchizatçıdan daxil olan mallar burada görünəcək.") }
                } else {
                    items(receiptsState.data, key = { it.id }) { g ->
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${g.receiptNumber} • ${g.productName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    StatusPill("+${g.quantity}", StatusEmerald.copy(0.16f), StatusEmerald)
                                }
                                Text("${g.supplierName} → ${g.branchName}", style = MaterialTheme.typography.bodySmall)
                                Text("Maya: ${"%.2f".format(g.unitCostAzn)} AZN • Cəm: ${"%.2f".format(g.totalCostAzn)} AZN", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminPurchaseOrdersTab(
    poState: UiState<List<PurchaseOrder>>,
    suppliersState: UiState<List<Supplier>>,
    branchesState: UiState<List<Branch>>,
    isBusy: Boolean,
    onSavePo: (PurchaseOrder, () -> Unit) -> Unit,
    onUpdatePoStatus: (String, String) -> Unit
) {
    val suppliers = (suppliersState as? UiState.Success)?.data.orEmpty()
    val branches = (branchesState as? UiState.Success)?.data.orEmpty()
    var selectedSupplier by remember(suppliers) { mutableStateOf(suppliers.firstOrNull()) }
    var selectedBranch by remember(branches) { mutableStateOf(branches.firstOrNull()) }
    var itemsSummary by remember { mutableStateOf("") }
    var totalCost by remember { mutableStateOf("") }
    var expectedDate by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Yeni alış sifarişi (PO)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(suppliers, key = { it.id }) { s ->
                            FilterChip(selected = selectedSupplier?.id == s.id, onClick = { selectedSupplier = s }, label = { Text(s.name, maxLines = 1) })
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(branches, key = { it.id }) { b ->
                            FilterChip(selected = selectedBranch?.id == b.id, onClick = { selectedBranch = b }, label = { Text(b.name, maxLines = 1) })
                        }
                    }
                    OutlinedTextField(itemsSummary, { itemsSummary = it }, label = { Text("Sifariş siyahısı (məs: 20x Castrol 5W-30)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(totalCost, { totalCost = it }, label = { Text("Məbləğ (AZN)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(expectedDate, { expectedDate = it }, label = { Text("Gözlənilən tarix") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Button(
                        onClick = {
                            onSavePo(
                                PurchaseOrder(
                                    supplierId = selectedSupplier?.id.orEmpty(),
                                    supplierName = selectedSupplier?.name.orEmpty(),
                                    branchId = selectedBranch?.id.orEmpty(),
                                    branchName = selectedBranch?.name.orEmpty(),
                                    itemsSummary = itemsSummary,
                                    totalCostAzn = totalCost.replace(",", ".").toDoubleOrNull() ?: 0.0,
                                    expectedDate = expectedDate,
                                    status = "DRAFT"
                                )
                            ) {
                                itemsSummary = ""; totalCost = ""; expectedDate = ""
                            }
                        },
                        enabled = !isBusy && selectedSupplier != null && itemsSummary.trim().length >= 2,
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("PO yarat") }
                }
            }
        }
        when (poState) {
            is UiState.Loading -> item { RxLoadingBox() }
            is UiState.Error -> item { RxErrorCard(poState.message) }
            is UiState.Success -> {
                if (poState.data.isEmpty()) {
                    item { RxEmptyState(Icons.Filled.ShoppingCartCheckout, "Alış sifarişi yoxdur", "Təchizatçı sifarişləri burada görünəcək.") }
                } else {
                    items(poState.data, key = { it.id }) { po ->
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${po.poNumber} • ${po.supplierName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    StatusPill(po.status, StatusBlue.copy(0.16f), StatusBlue)
                                }
                                Text(po.itemsSummary, style = MaterialTheme.typography.bodySmall)
                                Text("Məbləğ: ${"%.2f".format(po.totalCostAzn)} AZN • Tarix: ${po.expectedDate.ifBlank { "-" }}", style = MaterialTheme.typography.labelSmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (po.status == "DRAFT") {
                                        OutlinedButton(onClick = { onUpdatePoStatus(po.id, "ORDERED") }) { Text("Sifariş edildi") }
                                    }
                                    if (po.status != "RECEIVED" && po.status != "CANCELLED") {
                                        OutlinedButton(onClick = { onUpdatePoStatus(po.id, "RECEIVED") }) { Text("Qəbul edildi") }
                                        OutlinedButton(onClick = { onUpdatePoStatus(po.id, "CANCELLED") }) { Text("Ləğv") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminBranchTransfersTab(
    transfersState: UiState<List<BranchTransfer>>,
    branchesState: UiState<List<Branch>>,
    productsState: UiState<List<Product>>,
    isBusy: Boolean,
    onCreateTransfer: (Product, Branch, Branch, Long, String, () -> Unit) -> Unit
) {
    val branches = (branchesState as? UiState.Success)?.data.orEmpty()
    val products = (productsState as? UiState.Success)?.data.orEmpty()
    var selectedProduct by remember(products) { mutableStateOf(products.firstOrNull()) }
    var fromBranch by remember(branches) { mutableStateOf(branches.firstOrNull()) }
    var toBranch by remember(branches) { mutableStateOf(branches.getOrNull(1)) }
    var qtyText by remember { mutableStateOf("1") }
    var note by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Filiallararası stok transferi", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (branches.size < 2) {
                        Text("Transfer üçün ən azı 2 filial qeydiyyatda olmalıdır.", style = MaterialTheme.typography.bodySmall, color = StatusAmber)
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(products.take(25), key = { it.id }) { p ->
                            FilterChip(selected = selectedProduct?.id == p.id, onClick = { selectedProduct = p }, label = { Text("${p.sku} (${p.stockQty})", maxLines = 1) })
                        }
                    }
                    Text("Mənbə filial", style = MaterialTheme.typography.labelSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(branches, key = { it.id }) { b ->
                            FilterChip(selected = fromBranch?.id == b.id, onClick = { fromBranch = b }, label = { Text(b.name) })
                        }
                    }
                    Text("Hədəf filial", style = MaterialTheme.typography.labelSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(branches, key = { it.id }) { b ->
                            FilterChip(selected = toBranch?.id == b.id, onClick = { toBranch = b }, label = { Text(b.name) })
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(qtyText, { qtyText = it.filter(Char::isDigit) }, label = { Text("Miqdar") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(note, { note = it }, label = { Text("Qeyd") }, singleLine = true, modifier = Modifier.weight(2f))
                    }
                    Button(
                        onClick = {
                            val p = selectedProduct ?: return@Button
                            val f = fromBranch ?: return@Button
                            val t = toBranch ?: return@Button
                            onCreateTransfer(p, f, t, qtyText.toLongOrNull() ?: 0L, note) {
                                qtyText = "1"; note = ""
                            }
                        },
                        enabled = !isBusy && selectedProduct != null && fromBranch != null && toBranch != null && fromBranch?.id != toBranch?.id && (qtyText.toLongOrNull() ?: 0L) > 0L,
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Transferi icra et") }
                }
            }
        }
        when (transfersState) {
            is UiState.Loading -> item { RxLoadingBox() }
            is UiState.Error -> item { RxErrorCard(transfersState.message) }
            is UiState.Success -> {
                if (transfersState.data.isEmpty()) {
                    item { RxEmptyState(Icons.Filled.SwapHoriz, "Transfer tarixçəsi boşdur", "Filiallararası stok köçürmələri burada görünəcək.") }
                } else {
                    items(transfersState.data, key = { it.id }) { tr ->
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${tr.transferNumber} • ${tr.productName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    StatusPill("${tr.quantity} ədəd", StatusBlue.copy(0.16f), StatusBlue)
                                }
                                Text("${tr.fromBranchName} → ${tr.toBranchName}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminWarrantyClaimsTab(
    claimsState: UiState<List<WarrantyClaim>>,
    onUpdateStatus: (String, String, String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        when (claimsState) {
            is UiState.Loading -> item { RxLoadingBox() }
            is UiState.Error -> item { RxErrorCard(claimsState.message) }
            is UiState.Success -> {
                if (claimsState.data.isEmpty()) {
                    item { RxEmptyState(Icons.Filled.VerifiedUser, "Zəmanət müraciəti yoxdur", "Müştərilərin qaytarılma və zəmanət sorğuları burada görünəcək.") }
                } else {
                    items(claimsState.data, key = { it.id }) { c ->
                        var note by remember(c.id, c.resolutionNote) { mutableStateOf(c.resolutionNote) }
                        val col = when (c.status) {
                            "APPROVED", "RESOLVED" -> StatusEmerald
                            "REJECTED" -> StatusRose
                            "UNDER_REVIEW" -> StatusAmber
                            else -> StatusBlue
                        }
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${c.claimNumber} • ${c.claimType}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    StatusPill(c.status, col.copy(0.16f), col)
                                }
                                Text("${c.productName} (Sifariş: ${c.orderNumber.ifBlank { "-" }})", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                Text(c.description, style = MaterialTheme.typography.bodySmall)
                                Text("Müştəri: ${c.userEmail}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                OutlinedTextField(note, { note = it }, label = { Text("Qərar / Cavab qeydi") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(listOf("UNDER_REVIEW", "APPROVED", "RESOLVED", "REJECTED")) { st ->
                                        OutlinedButton(onClick = { onUpdateStatus(c.id, st, note) }) { Text(st) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminAuthenticityTab(
    recordsState: UiState<List<AuthenticityRecord>>,
    isBusy: Boolean,
    onSaveRecord: (AuthenticityRecord, () -> Unit) -> Unit
) {
    var serialCode by remember { mutableStateOf("") }
    var sku by remember { mutableStateOf("") }
    var productName by remember { mutableStateOf("") }
    var brand by remember { mutableStateOf("") }
    var supplierName by remember { mutableStateOf("") }
    var batchNumber by remember { mutableStateOf("") }
    var mfgDate by remember { mutableStateOf("") }
    var originCountry by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Rəsmi QR / Seriya qeydi əlavə et", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Müştərilər yalnız burada qeydiyyatda olan rəsmi təchizatçı kodlarını təsdiqləyə bilər.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(serialCode, { serialCode = it.uppercase() }, label = { Text("Seriya / QR kodu") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(productName, { productName = it }, label = { Text("Məhsul adı") }, singleLine = true, modifier = Modifier.weight(1.4f))
                        OutlinedTextField(sku, { sku = it.uppercase() }, label = { Text("SKU") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(brand, { brand = it }, label = { Text("Brend") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(supplierName, { supplierName = it }, label = { Text("Rəsmi təchizatçı") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(batchNumber, { batchNumber = it }, label = { Text("Partiya №") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(mfgDate, { mfgDate = it }, label = { Text("Tarix") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(originCountry, { originCountry = it }, label = { Text("Ölkə") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Button(
                        onClick = {
                            onSaveRecord(
                                AuthenticityRecord(
                                    serialCode = serialCode,
                                    productSku = sku,
                                    productName = productName,
                                    brand = brand,
                                    supplierName = supplierName,
                                    batchNumber = batchNumber,
                                    manufactureDate = mfgDate,
                                    originCountry = originCountry,
                                    verifiedAuthentic = true
                                )
                            ) {
                                serialCode = ""; sku = ""; productName = ""; batchNumber = ""
                            }
                        },
                        enabled = !isBusy && serialCode.trim().length >= 4 && productName.trim().length >= 2 && supplierName.trim().length >= 2,
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) { Text("Reyestrə əlavə et") }
                }
            }
        }
        when (recordsState) {
            is UiState.Loading -> item { RxLoadingBox() }
            is UiState.Error -> item { RxErrorCard(recordsState.message) }
            is UiState.Success -> {
                if (recordsState.data.isEmpty()) {
                    item { RxEmptyState(Icons.Filled.QrCode2, "Orijinallıq bazası boşdur", "Rəsmi təchizatçı seriya kodlarını əlavə edin.") }
                } else {
                    items(recordsState.data, key = { it.id }) { rec ->
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(rec.serialCode, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    StatusPill("Yoxlanılıb: ${rec.verificationCount} dəfə", StatusEmerald.copy(0.16f), StatusEmerald)
                                }
                                Text("${rec.productName} • ${rec.brand}", style = MaterialTheme.typography.bodySmall)
                                Text("Təchizatçı: ${rec.supplierName} • Partiya: ${rec.batchNumber.ifBlank { "-" }}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminAnalyticsAndStaffTab(
    ordersState: UiState<List<Order>>,
    productCostsState: UiState<Map<String, ProductCost>>,
    bookingsState: UiState<List<ServiceBooking>>,
    auditState: UiState<List<AuditLogEntry>>
) {
    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
        .filter { it.status !in listOf("CANCELLED", "REFUNDED") }
    val costs = (productCostsState as? UiState.Success)?.data.orEmpty()
    val bookings = (bookingsState as? UiState.Success)?.data.orEmpty()
    val audits = (auditState as? UiState.Success)?.data.orEmpty()

    val revenue = orders.sumOf { it.totalAzn }
    var knownCostTotal = 0.0
    var itemsMissingCost = 0
    orders.forEach { o ->
        o.items.forEach { line ->
            val unitCost = costs[line.productId]?.costPriceAzn
            if (unitCost != null && unitCost > 0.0) {
                knownCostTotal += unitCost * line.quantity
            } else {
                itemsMissingCost++
            }
        }
    }
    val grossProfit = revenue - knownCostTotal
    val marginPct = if (revenue > 0.0) (grossProfit / revenue) * 100.0 else 0.0

    val staffBookingStats = bookings
        .filter { it.assignedStaffName.isNotBlank() }
        .groupBy { it.assignedStaffName }
        .map { (name, list) ->
            Triple(name, list.size, list.count { it.status == "COMPLETED" })
        }
        .sortedByDescending { it.second }

    val staffAuditStats = audits
        .filter { it.actorEmail.isNotBlank() }
        .groupBy { it.actorEmail }
        .mapValues { it.value.size }
        .entries
        .sortedByDescending { it.value }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Analytics, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Real satış və mənfəət analitikası", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatMiniBox("Dövriyyə", "${"%.2f".format(revenue)} ₼", StatusBlue, Modifier.weight(1f))
                        StatMiniBox("Maya dəyəri", "${"%.2f".format(knownCostTotal)} ₼", StatusAmber, Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatMiniBox("Ümumi mənfəət", "${"%.2f".format(grossProfit)} ₼", StatusEmerald, Modifier.weight(1f))
                        StatMiniBox("Marja", "${"%.1f".format(marginPct)}%", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                    }
                    if (itemsMissingCost > 0) {
                        Text(
                            "Qeyd: $itemsMissingCost sifariş sətrində maya dəyəri (productCosts) qeyd edilməyib; Mal qəbulu bölməsindən daxil edildikdə dəqiq mənfəət hesablanacaq.",
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusAmber
                        )
                    }
                    Text("Aktiv sifariş sayı: ${orders.size}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        item { HorizontalDivider() }

        item {
            Text("İşçi performansı (Servis qeydləri)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        if (staffBookingStats.isEmpty()) {
            item { Text("Hələ təyin olunmuş servis işi yoxdur.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(staffBookingStats) { (name, total, completed) ->
                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Cəmi təyin olunmuş: $total iş", style = MaterialTheme.typography.bodySmall)
                        }
                        StatusPill("Tamamlanan: $completed", StatusEmerald.copy(0.16f), StatusEmerald)
                    }
                }
            }
        }

        item {
            Text("Admin aktivliyi (Audit jurnalı)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        if (staffAuditStats.isEmpty()) {
            item { Text("Audit qeydi yoxdur.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(staffAuditStats.take(10)) { (email, count) ->
                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(email, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        StatusPill("$count əməliyyat", StatusBlue.copy(0.16f), StatusBlue)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatMiniBox(label: String, value: String, color: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
        }
    }
}
