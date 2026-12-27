package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.AppLanguage
import com.example.core.RxStrings
import com.example.core.UiState
import com.example.data.Branch
import com.example.data.Brand
import com.example.data.CartItem
import com.example.data.Coupon
import com.example.data.CustomCategory
import com.example.data.OilCompatibilityEngine
import com.example.data.PaymentMethod
import com.example.data.Product
import com.example.data.ProductCategory
import com.example.data.ProductStatus
import com.example.data.Vehicle
import com.example.ui.components.BranchPickupStrip
import com.example.ui.components.CompatibilityBadge
import com.example.ui.components.ProductCard
import com.example.ui.components.RxEmptyState
import com.example.ui.components.RxErrorCard
import com.example.ui.components.RxLoadingBox
import com.example.ui.components.StatusPill
import com.example.ui.components.formatAzn
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusRose

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoreScreen(
    language: AppLanguage,
    strings: RxStrings,
    productsState: UiState<List<Product>>,
    vehiclesState: UiState<List<Vehicle>>,
    liveCategories: List<CustomCategory> = emptyList(),
    liveBrands: List<Brand> = emptyList(),
    initialCategoryCode: String? = null,
    favorites: Set<String>,
    compareIds: List<String>,
    onToggleFavorite: (String) -> Unit,
    onToggleCompare: (String) -> Unit,
    onClearCompare: () -> Unit,
    onAddToCart: (Product) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryCode by remember(initialCategoryCode) { mutableStateOf(initialCategoryCode) }
    var selectedBrand by remember { mutableStateOf<String?>(null) }
    var favoritesOnly by remember { mutableStateOf(false) }
    var sortMode by remember { mutableIntStateOf(0) } // 0 default, 1 low, 2 high
    var detailProduct by remember { mutableStateOf<Product?>(null) }
    var showCompareSheet by remember { mutableStateOf(false) }

    val primaryVehicle = (vehiclesState as? UiState.Success)?.data?.firstOrNull { it.primaryVehicle }
        ?: (vehiclesState as? UiState.Success)?.data?.firstOrNull()

    val allProducts = (productsState as? UiState.Success)?.data.orEmpty().filter { it.isVisibleToCustomer() }
    val brands = remember(allProducts, liveBrands) {
        (liveBrands.filter { it.activeBrand }.map { it.name } + allProducts.map { it.brand }).distinct().sorted()
    }
    val categoryChips = remember(liveCategories, language) {
        if (liveCategories.isNotEmpty()) {
            liveCategories.map { cat ->
                val lbl = when (language) {
                    AppLanguage.AZ -> cat.nameAz
                    AppLanguage.EN -> cat.nameEn.ifBlank { cat.nameAz }
                    AppLanguage.RU -> cat.nameRu.ifBlank { cat.nameAz }
                }
                cat.code to lbl
            }
        } else {
            ProductCategory.entries.map { it.name to it.label(language) }
        }
    }
    val filtered = remember(allProducts, searchQuery, selectedCategoryCode, selectedBrand, favoritesOnly, sortMode, favorites) {
        allProducts.filter { prod ->
            val q = searchQuery.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                prod.name.lowercase().contains(q) ||
                prod.brand.lowercase().contains(q) ||
                prod.viscosity.lowercase().contains(q) ||
                prod.sku.lowercase().contains(q) ||
                prod.barcode.lowercase().contains(q) ||
                prod.oemNumber.lowercase().contains(q) ||
                prod.oemApprovals.lowercase().contains(q) ||
                prod.compatibleVehicles.lowercase().contains(q)
            val matchesCat = selectedCategoryCode == null || prod.category == selectedCategoryCode
            val matchesBrand = selectedBrand == null || prod.brand == selectedBrand
            val matchesFav = !favoritesOnly || prod.id in favorites
            matchesQuery && matchesCat && matchesBrand && matchesFav
        }.let { list ->
            when (sortMode) {
                1 -> list.sortedBy { it.finalPrice() }
                2 -> list.sortedByDescending { it.finalPrice() }
                else -> list
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("store_screen")
    ) {
        // Search & Filter controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(strings.searchProducts) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("store_search_input")
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategoryCode == null,
                        onClick = { selectedCategoryCode = null },
                        label = { Text(strings.allCategories) }
                    )
                }
                items(categoryChips, key = { it.first }) { (code, label) ->
                    FilterChip(
                        selected = selectedCategoryCode == code,
                        onClick = { selectedCategoryCode = if (selectedCategoryCode == code) null else code },
                        label = { Text(label) }
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = favoritesOnly,
                        onClick = { favoritesOnly = !favoritesOnly },
                        label = { Text(strings.favoritesOnly) },
                        leadingIcon = {
                            Icon(
                                if (favoritesOnly) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                }
                item {
                    FilterChip(
                        selected = sortMode != 0,
                        onClick = { sortMode = (sortMode + 1) % 3 },
                        label = {
                            Text(
                                when (sortMode) {
                                    1 -> strings.sortPriceLow
                                    2 -> strings.sortPriceHigh
                                    else -> strings.sortDefault
                                }
                            )
                        }
                    )
                }
                if (compareIds.isNotEmpty()) {
                    item {
                        FilterChip(
                            selected = true,
                            onClick = { showCompareSheet = true },
                            label = { Text("${strings.compare} (${compareIds.size}/2)") },
                            leadingIcon = { Icon(Icons.Filled.CompareArrows, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                    }
                }
                items(brands) { brand ->
                    FilterChip(
                        selected = selectedBrand == brand,
                        onClick = { selectedBrand = if (selectedBrand == brand) null else brand },
                        label = { Text(brand) }
                    )
                }
            }
        }

        when (productsState) {
            is UiState.Loading -> RxLoadingBox()
            is UiState.Error -> Box(Modifier.padding(16.dp)) { RxErrorCard(productsState.message) }
            is UiState.Success -> {
                if (filtered.isEmpty()) {
                    Box(Modifier.padding(16.dp)) {
                        RxEmptyState(
                            icon = Icons.Filled.Storefront,
                            title = strings.emptyCatalogTitle,
                            description = strings.emptyCatalogDesc
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val rows = filtered.chunked(2)
                        items(rows) { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                pair.forEach { prod ->
                                    ProductCard(
                                        product = prod,
                                        strings = strings,
                                        isFavorite = prod.id in favorites,
                                        compatibility = OilCompatibilityEngine.evaluate(primaryVehicle, prod),
                                        onClick = { detailProduct = prod },
                                        onToggleFavorite = { onToggleFavorite(prod.id) },
                                        onAddToCart = { onAddToCart(prod) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }

    // Product Detail Modal Sheet
    val prod = detailProduct
    if (prod != null) {
        val compat = OilCompatibilityEngine.evaluate(primaryVehicle, prod)
        val imageRes = if (prod.imageKey == "filter") R.drawable.img_oil_filter else R.drawable.img_oil_synthetic
        ModalBottomSheet(
            onDismissRequest = { detailProduct = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (prod.imageUrl.startsWith("https://")) {
                    AsyncImage(
                        model = prod.imageUrl,
                        contentDescription = prod.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .clip(MaterialTheme.shapes.large)
                    )
                } else {
                    Image(
                        painter = painterResource(imageRes),
                        contentDescription = prod.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .clip(MaterialTheme.shapes.large)
                    )
                }
                val effectiveStatus = prod.effectiveStatus()
                val statusTint = when (effectiveStatus) {
                    ProductStatus.ON_SALE -> StatusEmerald
                    ProductStatus.LOW_STOCK -> StatusAmber
                    ProductStatus.OUT_OF_STOCK, ProductStatus.PAUSED, ProductStatus.ARCHIVED -> StatusRose
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(prod.brand.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    StatusPill(
                        text = effectiveStatus.label(language),
                        containerColor = statusTint.copy(alpha = 0.16f),
                        contentColor = statusTint
                    )
                }
                Text("SKU: ${prod.sku}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(prod.name, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(formatAzn(prod.finalPrice(), strings.currency), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)

                CompatibilityBadge(compat, strings, Modifier.fillMaxWidth())

                Text(prod.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(strings.specifications, style = MaterialTheme.typography.titleMedium)
                        SpecRow(strings.packageSize, prod.packageSize)
                        if (prod.oemNumber.isNotBlank()) SpecRow("OEM №", prod.oemNumber)
                        if (prod.barcode.isNotBlank()) SpecRow("Barkod", prod.barcode)
                        if (prod.viscosity.isNotBlank()) SpecRow(strings.viscosity, prod.viscosity)
                        if (prod.aceaSpec.isNotBlank()) SpecRow("ACEA", prod.aceaSpec)
                        if (prod.apiSpec.isNotBlank()) SpecRow("API", prod.apiSpec)
                        if (prod.oemApprovals.isNotBlank()) SpecRow(strings.approvals, prod.oemApprovals)
                        if (prod.compatibleVehicles.isNotBlank()) SpecRow(if (language == AppLanguage.AZ) "Uyğun modellər" else if (language == AppLanguage.RU) "Совместимые авто" else "Compatible cars", prod.compatibleVehicles)
                        if (prod.warrantyInfo.isNotBlank()) SpecRow(strings.warranty, prod.warrantyInfo)
                        SpecRow(strings.inStock, "${prod.stockQty}")
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { onToggleCompare(prod.id) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.CompareArrows, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(if (prod.id in compareIds) "✓ ${strings.compare}" else strings.compare)
                    }
                    Button(
                        onClick = {
                            onAddToCart(prod)
                            detailProduct = null
                        },
                        enabled = prod.isOrderable(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(strings.addToCart)
                    }
                }
            }
        }
    }

    // Compare Sheet
    if (showCompareSheet) {
        val compareItems = allProducts.filter { it.id in compareIds }
        ModalBottomSheet(onDismissRequest = { showCompareSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.compareTitle, style = MaterialTheme.typography.headlineMedium)
                    TextButton(onClick = { onClearCompare(); showCompareSheet = false }) {
                        Text(strings.clearCompare)
                    }
                }
                compareItems.forEach { item ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${item.brand} — ${item.name}", style = MaterialTheme.typography.titleMedium)
                            SpecRow(strings.viscosity, item.viscosity.ifBlank { "—" })
                            SpecRow("ACEA / API", "${item.aceaSpec} ${item.apiSpec}".trim().ifBlank { "—" })
                            SpecRow(strings.approvals, item.oemApprovals.ifBlank { "—" })
                            SpecRow(strings.packageSize, "${item.packageSize} • ${formatAzn(item.finalPrice(), strings.currency)}")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpecRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.size(12.dp))
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartCheckoutSheet(
    strings: RxStrings,
    cart: List<CartItem>,
    branch: Branch?,
    coupons: List<Coupon>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onUpdateQty: (String, Int) -> Unit,
    onPlaceOrder: (Branch, PaymentMethod, String, Coupon?, String) -> Unit
) {
    var couponCodeInput by remember { mutableStateOf("") }
    var appliedCoupon by remember { mutableStateOf<Coupon?>(null) }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH_BRANCH) }
    var pickupWindow by remember { mutableStateOf("10:00 – 13:00") }
    var orderNote by remember { mutableStateOf("") }

    val pickupWindows = listOf("09:00 – 12:00", "12:00 – 15:00", "15:00 – 18:00", "18:00 – 20:00")
    val subtotal = cart.sumOf { it.product.finalPrice() * it.quantity }
    val discount = appliedCoupon?.let { c ->
        if (c.activeCoupon && subtotal >= c.minOrderAzn) subtotal * c.discountPercent / 100.0 else 0.0
    } ?: 0.0
    val total = (subtotal - discount).coerceAtLeast(0.0)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(strings.cartTitle, style = MaterialTheme.typography.headlineMedium)
            BranchPickupStrip(strings = strings, branchName = branch?.let { "${it.name} • ${it.address}" })

            if (cart.isEmpty()) {
                RxEmptyState(
                    icon = Icons.Filled.ShoppingCart,
                    title = strings.cartEmpty,
                    description = strings.noHomeDelivery
                )
            } else {
                cart.forEach { item ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.product.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${item.product.packageSize} • ${formatAzn(item.product.finalPrice(), strings.currency)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { onUpdateQty(item.product.id, -1) }) {
                                    Icon(Icons.Filled.Remove, contentDescription = "Decrease")
                                }
                                Text("${item.quantity}", style = MaterialTheme.typography.titleMedium)
                                IconButton(onClick = { onUpdateQty(item.product.id, 1) }) {
                                    Icon(Icons.Filled.Add, contentDescription = "Increase")
                                }
                            }
                        }
                    }
                }

                // Pickup Window
                Text(strings.selectPickupWindow, style = MaterialTheme.typography.titleMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(pickupWindows) { win ->
                        FilterChip(
                            selected = pickupWindow == win,
                            onClick = { pickupWindow = win },
                            label = { Text(win) }
                        )
                    }
                }

                // Coupon
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = couponCodeInput,
                        onValueChange = { couponCodeInput = it.uppercase() },
                        placeholder = { Text(strings.couponPlaceholder) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(onClick = {
                        appliedCoupon = coupons.firstOrNull {
                            it.activeCoupon && it.code.equals(couponCodeInput.trim(), ignoreCase = true)
                        }
                    }) {
                        Text(strings.applyCoupon)
                    }
                }

                // Payment Methods (Strict honest gateway handling)
                Text(strings.paymentMethod, style = MaterialTheme.typography.titleMedium)
                PaymentOptionRow(
                    selected = paymentMethod == PaymentMethod.CASH_BRANCH,
                    label = strings.payCashBranch,
                    badge = null,
                    onClick = { paymentMethod = PaymentMethod.CASH_BRANCH }
                )
                PaymentOptionRow(
                    selected = paymentMethod == PaymentMethod.CARD_POS_BRANCH,
                    label = strings.payCardPosBranch,
                    badge = null,
                    onClick = { paymentMethod = PaymentMethod.CARD_POS_BRANCH }
                )
                PaymentOptionRow(
                    selected = paymentMethod == PaymentMethod.ONLINE_UNCONFIGURED,
                    label = strings.payOnlineUnconfigured,
                    badge = strings.setupRequiredBadge,
                    onClick = { paymentMethod = PaymentMethod.ONLINE_UNCONFIGURED }
                )
                if (paymentMethod == PaymentMethod.ONLINE_UNCONFIGURED) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = StatusAmber.copy(alpha = 0.14f)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Warning, contentDescription = null, tint = StatusAmber)
                            Text(strings.onlineSetupNotice, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }

                OutlinedTextField(
                    value = orderNote,
                    onValueChange = { orderNote = it },
                    placeholder = { Text(strings.orderNoteHint) },
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider()
                SpecRow(strings.subtotal, formatAzn(subtotal, strings.currency))
                if (discount > 0.0) {
                    SpecRow(strings.discount, "-${formatAzn(discount, strings.currency)}")
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(strings.total, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(formatAzn(total, strings.currency), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }

                if (branch == null) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = StatusAmber.copy(alpha = 0.14f)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Warning, contentDescription = null, tint = StatusAmber)
                            Text("Aktiv təhvil filialı tapılmadı. Admin Paneldən filial aktivləşdirin.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }

                Button(
                    onClick = {
                        if (branch != null) {
                            onPlaceOrder(branch, paymentMethod, pickupWindow, appliedCoupon, orderNote)
                        }
                    },
                    enabled = !isBusy && branch != null && paymentMethod != PaymentMethod.ONLINE_UNCONFIGURED,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("confirm_order_button")
                ) {
                    Text(strings.confirmOrder)
                }
            }
        }
    }
}

@Composable
private fun PaymentOptionRow(selected: Boolean, label: String, badge: String?, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                RadioButton(selected = selected, onClick = onClick)
                Text(label, style = MaterialTheme.typography.titleMedium)
            }
            if (badge != null) {
                StatusPill(badge, StatusAmber.copy(alpha = 0.18f), StatusAmber)
            }
        }
    }
}
