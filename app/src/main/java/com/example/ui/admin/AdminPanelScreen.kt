package com.example.ui.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCartCheckout
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.core.AppLanguage
import com.example.core.ThemeMode
import com.example.data.AdminRepository
import com.example.data.ErpRepository
import com.example.ui.components.StatusPill
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusRose
import com.example.viewmodel.AdminSection
import com.example.viewmodel.AdminViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelScreen(
    currentUserId: String,
    language: AppLanguage,
    themeMode: ThemeMode,
    onThemeSelected: (ThemeMode) -> Unit,
    onExit: () -> Unit
) {
    BackHandler { onExit() }

    val vm: AdminViewModel = viewModel(
        key = "admin_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                AdminViewModel(
                    repository = AdminRepository(db, contentResolver = app.contentResolver),
                    currentUserId = currentUserId,
                    currentUserEmail = Firebase.auth.currentUser?.email ?: "staff@rxauto.az",
                    erpRepository = ErpRepository(db)
                )
            }
        }
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }

    val roleResolved by vm.roleResolved.collectAsStateWithLifecycle()
    val role by vm.adminRole.collectAsStateWithLifecycle()
    val perms by vm.adminPermissions.collectAsStateWithLifecycle()
    val section by vm.selectedSection.collectAsStateWithLifecycle()
    val sessionExpired by vm.sessionExpired.collectAsStateWithLifecycle()
    val remainingSec by vm.remainingSeconds.collectAsStateWithLifecycle()
    val isBusy by vm.isBusy.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()

    val productsState by vm.products.collectAsStateWithLifecycle()
    val productCostsState by vm.productCosts.collectAsStateWithLifecycle()
    val categoriesState by vm.categories.collectAsStateWithLifecycle()
    val brandsState by vm.brands.collectAsStateWithLifecycle()
    val branchesState by vm.branches.collectAsStateWithLifecycle()
    val movementsState by vm.stockMovements.collectAsStateWithLifecycle()
    val ordersState by vm.orders.collectAsStateWithLifecycle()
    val bookingsState by vm.bookings.collectAsStateWithLifecycle()
    val requestsState by vm.serviceRequests.collectAsStateWithLifecycle()
    val offeringsState by vm.serviceOfferings.collectAsStateWithLifecycle()
    val customersState by vm.customers.collectAsStateWithLifecycle()
    val campaignsState by vm.campaigns.collectAsStateWithLifecycle()
    val couponsState by vm.coupons.collectAsStateWithLifecycle()
    val notificationsState by vm.notifications.collectAsStateWithLifecycle()
    val ticketsState by vm.tickets.collectAsStateWithLifecycle()
    val staffState by vm.staffAccounts.collectAsStateWithLifecycle()
    val systemSettingsState by vm.systemSettings.collectAsStateWithLifecycle()
    val auditState by vm.auditLogs.collectAsStateWithLifecycle()
    val accessState by vm.accessLogs.collectAsStateWithLifecycle()
    val suppliersState by vm.suppliers.collectAsStateWithLifecycle()
    val goodsReceiptsState by vm.goodsReceipts.collectAsStateWithLifecycle()
    val purchaseOrdersState by vm.purchaseOrders.collectAsStateWithLifecycle()
    val branchTransfersState by vm.branchTransfers.collectAsStateWithLifecycle()
    val warrantyClaimsState by vm.warrantyClaims.collectAsStateWithLifecycle()
    val authenticityState by vm.authenticityRecords.collectAsStateWithLifecycle()

    LaunchedEffect(message) {
        val m = message
        if (m != null) {
            snackbarHostState.showSnackbar(m)
            vm.clearMessage()
        }
    }

    if (!roleResolved) {
        Surface(Modifier.fillMaxSize()) {
            Box(contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator()
                    Text("İcazələr yoxlanılır...", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        return
    }

    // Strict Access Denied guard (already logged to adminAccessLogs in AdminViewModel)
    if (!role.isStaff || sessionExpired) {
        Surface(Modifier.fillMaxSize()) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(24.dp)) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "Giriş qadağandır",
                        tint = if (sessionExpired) StatusAmber else StatusRose,
                        modifier = Modifier.size(56.dp)
                    )
                    Text(
                        text = if (sessionExpired) "Sessiya vaxtı bitdi" else "İcazəsiz giriş cəhdi qeydə alındı",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (sessionExpired) {
                            "Təhlükəsizlik səbəbindən 15 dəqiqəlik hərəkətsizlikdən sonra admin sessiyası bağlandı."
                        } else {
                            "Bu hesabın RX Auto Admin Panelə giriş səlahiyyəti yoxdur."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(onClick = onExit, modifier = Modifier.height(48.dp)) {
                        Text("Tətbiqə qayıt")
                    }
                }
            }
        }
        return
    }

    val sections = remember(role, perms) { vm.allowedSections(role, perms) }
    val timeLabel = remember(remainingSec) {
        val m = remainingSec / 60
        val s = remainingSec % 60
        String.format("%02d:%02d", m, s)
    }

    val drawerContent: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.rx_auto_logo),
                    contentDescription = "RX Auto",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(44.dp)
                )
                Column {
                    Text("RX AUTO ADMIN", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(vm.currentUserEmail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
            }
            Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(role.label(language), MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                StatusPill("Sessiya $timeLabel", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
            }
            HorizontalDivider(Modifier.padding(vertical = 8.dp))

            sections.forEach { item ->
                NavigationDrawerItem(
                    label = { Text(item.titleAz) },
                    selected = section == item,
                    onClick = {
                        vm.selectSection(item)
                        scope.launch { drawerState.close() }
                    },
                    icon = { Icon(item.iconVector(), contentDescription = item.titleAz) },
                    modifier = Modifier.padding(vertical = 1.dp)
                )
            }

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            NavigationDrawerItem(
                label = { Text(if (themeMode == ThemeMode.DARK) "İşıqlı tema" else "Qaranlıq tema") },
                selected = false,
                onClick = {
                    onThemeSelected(if (themeMode == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK)
                },
                icon = {
                    Icon(
                        if (themeMode == ThemeMode.DARK) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                        contentDescription = "Tema"
                    )
                }
            )
            NavigationDrawerItem(
                label = { Text("Müştəri tətbiqinə qayıt") },
                selected = false,
                onClick = onExit,
                icon = { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Çıxış") }
            )
            Spacer(Modifier.height(12.dp))
        }
    }

    val panelBody: @Composable (Boolean) -> Unit = { isWide ->
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(section.titleAz, fontWeight = FontWeight.Bold) },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                    navigationIcon = {
                        if (!isWide) {
                            IconButton(
                                onClick = { scope.launch { drawerState.open() } },
                                modifier = Modifier.testTag("admin_menu_button")
                            ) {
                                Icon(Icons.Filled.Menu, contentDescription = "Menyu")
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = onExit, modifier = Modifier.testTag("admin_exit_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                        }
                    }
                )
            },
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize()
            ) {
                if (isBusy) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (section) {
                    AdminSection.DASHBOARD -> AdminDashboardTab(
                        role = role,
                        ordersState = ordersState,
                        productsState = productsState,
                        bookingsState = bookingsState,
                        customersState = customersState,
                        auditLogsState = auditState,
                        isBusy = isBusy,
                        onInitCatalog = vm::initCatalog,
                        onNavigateSection = vm::selectSection
                    )
                    AdminSection.PRODUCTS -> AdminProductsTab(
                        role = role,
                        permissions = perms,
                        productsState = productsState,
                        productCostsState = productCostsState,
                        categoriesState = categoriesState,
                        brandsState = brandsState,
                        branchesState = branchesState,
                        isBusy = isBusy,
                        onUploadImage = vm::uploadProductImage,
                        onSaveProduct = vm::saveProduct,
                        onSetActive = vm::setProductActive,
                        onDeleteProduct = vm::deleteProduct,
                        onSaveCategory = { c, az, en, ru, parent, done ->
                            vm.saveCategory(c, az, en, ru, parentCode = parent, onDone = done)
                        }
                    )
                    AdminSection.CATEGORIES -> AdminCategoriesTab(
                        role = role,
                        categoriesState = categoriesState,
                        isBusy = isBusy,
                        onSaveCategory = { c, az, en, ru, id, active, parent, done ->
                            vm.saveCategory(c, az, en, ru, id, active, parent, done)
                        },
                        onDeleteCategory = vm::deleteCategory
                    )
                    AdminSection.BRANDS -> AdminBrandsTab(
                        role = role,
                        brandsState = brandsState,
                        isBusy = isBusy,
                        onSaveBrand = vm::saveBrand,
                        onDeleteBrand = vm::deleteBrand
                    )
                    AdminSection.INVENTORY -> AdminInventoryTab(
                        productsState = productsState,
                        movementsState = movementsState,
                        branchesState = branchesState,
                        isBusy = isBusy,
                        onAdjustStock = vm::adjustStock
                    )
                    AdminSection.SUPPLIERS -> AdminSuppliersTab(
                        suppliersState = suppliersState,
                        isBusy = isBusy,
                        onSaveSupplier = vm::saveSupplier
                    )
                    AdminSection.GOODS_RECEIPTS -> AdminGoodsReceiptsTab(
                        receiptsState = goodsReceiptsState,
                        suppliersState = suppliersState,
                        branchesState = branchesState,
                        productsState = productsState,
                        isBusy = isBusy,
                        onCreateReceipt = vm::createGoodsReceipt
                    )
                    AdminSection.PURCHASE_ORDERS -> AdminPurchaseOrdersTab(
                        poState = purchaseOrdersState,
                        suppliersState = suppliersState,
                        branchesState = branchesState,
                        isBusy = isBusy,
                        onSavePo = vm::savePurchaseOrder,
                        onUpdatePoStatus = vm::updatePurchaseOrderStatus
                    )
                    AdminSection.BRANCH_TRANSFERS -> AdminBranchTransfersTab(
                        transfersState = branchTransfersState,
                        branchesState = branchesState,
                        productsState = productsState,
                        isBusy = isBusy,
                        onCreateTransfer = vm::createBranchTransfer
                    )
                    AdminSection.WARRANTY_CLAIMS -> AdminWarrantyClaimsTab(
                        claimsState = warrantyClaimsState,
                        onUpdateStatus = vm::updateWarrantyClaimStatus
                    )
                    AdminSection.AUTHENTICITY -> AdminAuthenticityTab(
                        recordsState = authenticityState,
                        isBusy = isBusy,
                        onSaveRecord = vm::saveAuthenticityRecord
                    )
                    AdminSection.ANALYTICS -> AdminAnalyticsAndStaffTab(
                        ordersState = ordersState,
                        productCostsState = productCostsState,
                        bookingsState = bookingsState,
                        auditState = auditState
                    )
                    AdminSection.ORDERS -> AdminOrdersTab(
                        ordersState = ordersState,
                        onUpdateOrderStatus = vm::updateOrderStatus,
                        onUpdatePaymentStatus = vm::updateOrderPaymentStatus
                    )
                    AdminSection.SERVICE -> AdminServiceTab(
                        bookingsState = bookingsState,
                        requestsState = requestsState,
                        offeringsState = offeringsState,
                        staffState = staffState,
                        isBusy = isBusy,
                        onUpdateBooking = vm::updateBooking,
                        onUpdateRequest = vm::updateServiceRequest,
                        onSaveOffering = vm::saveServiceOffering,
                        onDeleteOffering = vm::deleteServiceOffering
                    )
                    AdminSection.BRANCHES -> AdminBranchesTab(
                        role = role,
                        branchesState = branchesState,
                        productsState = productsState,
                        isBusy = isBusy,
                        onSaveBranch = vm::saveBranch,
                        onDeleteBranch = vm::deleteBranch
                    )
                    AdminSection.CUSTOMERS -> AdminCustomersTab(
                        customersState = customersState,
                        ordersState = ordersState,
                        isBusy = isBusy,
                        onSetCustomerActive = vm::setCustomerActive,
                        onSendDirectNotification = vm::sendNotification
                    )
                    AdminSection.CAMPAIGNS -> AdminCampaignsTab(
                        campaignsState = campaignsState,
                        couponsState = couponsState,
                        isBusy = isBusy,
                        onUploadBannerImage = { uri, hint, done -> vm.uploadStorageImage(uri, "campaigns", hint, done) },
                        onSaveCampaign = vm::saveCampaign,
                        onToggleCampaign = vm::toggleCampaign,
                        onDeleteCampaign = vm::deleteCampaign,
                        onCreateCoupon = vm::createCoupon,
                        onToggleCoupon = vm::toggleCoupon,
                        onDeleteCoupon = vm::deleteCoupon
                    )
                    AdminSection.NOTIFICATIONS -> AdminNotificationsTab(
                        notificationsState = notificationsState,
                        isBusy = isBusy,
                        onSendNotification = vm::sendNotification
                    )
                    AdminSection.REPORTS -> AdminReportsTab(
                        ordersState = ordersState,
                        productsState = productsState,
                        bookingsState = bookingsState,
                        onExportCsv = { vm.exportCsv(context) },
                        onExportPdf = { vm.exportPdf(context) }
                    )
                    AdminSection.TICKETS -> AdminTicketsTab(
                        ticketsState = ticketsState,
                        onReplyTicket = vm::replyTicket
                    )
                    AdminSection.STAFF -> AdminStaffTab(
                        staffState = staffState,
                        isBusy = isBusy,
                        onSaveStaff = vm::saveAdminAccount
                    )
                    AdminSection.SETTINGS -> AdminSettingsTab(
                        role = role,
                        settingsState = systemSettingsState,
                        isBusy = isBusy,
                        onSaveSettings = vm::saveSystemSettings
                    )
                    AdminSection.AUDIT -> AdminAuditTab(
                        auditState = auditState,
                        accessState = accessState
                    )
                }
                }
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 840.dp
        if (isWide) {
            PermanentNavigationDrawer(
                drawerContent = {
                    PermanentDrawerSheet(modifier = Modifier.width(276.dp)) { drawerContent() }
                }
            ) {
                panelBody(true)
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(modifier = Modifier.width(288.dp)) { drawerContent() }
                }
            ) {
                panelBody(false)
            }
        }
    }
}

private fun AdminSection.iconVector(): ImageVector = when (this) {
    AdminSection.DASHBOARD -> Icons.Filled.Dashboard
    AdminSection.PRODUCTS -> Icons.Filled.Storefront
    AdminSection.CATEGORIES -> Icons.Filled.Category
    AdminSection.BRANDS -> Icons.Filled.Label
    AdminSection.INVENTORY -> Icons.Filled.Inventory2
    AdminSection.SUPPLIERS -> Icons.Filled.LocalShipping
    AdminSection.GOODS_RECEIPTS -> Icons.Filled.Inventory2
    AdminSection.PURCHASE_ORDERS -> Icons.Filled.ShoppingCartCheckout
    AdminSection.BRANCH_TRANSFERS -> Icons.Filled.SwapHoriz
    AdminSection.ORDERS -> Icons.Filled.ReceiptLong
    AdminSection.WARRANTY_CLAIMS -> Icons.Filled.VerifiedUser
    AdminSection.AUTHENTICITY -> Icons.Filled.QrCode2
    AdminSection.SERVICE -> Icons.Filled.Build
    AdminSection.BRANCHES -> Icons.Filled.Storefront
    AdminSection.CUSTOMERS -> Icons.Filled.People
    AdminSection.CAMPAIGNS -> Icons.Filled.Campaign
    AdminSection.NOTIFICATIONS -> Icons.Filled.Notifications
    AdminSection.ANALYTICS -> Icons.Filled.Analytics
    AdminSection.REPORTS -> Icons.Filled.Assessment
    AdminSection.TICKETS -> Icons.Filled.SupportAgent
    AdminSection.STAFF -> Icons.Filled.AdminPanelSettings
    AdminSection.SETTINGS -> Icons.Filled.Settings
    AdminSection.AUDIT -> Icons.Filled.History
}
