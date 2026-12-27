package com.example.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import com.example.BuildConfig
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.core.AppLanguage
import com.example.core.AppPreferences
import com.example.core.FcmManager
import com.example.core.RxAutoMessagingService
import com.example.core.RxStrings
import com.example.core.ThemeMode
import com.example.core.UiState
import com.example.core.signOutUser
import com.example.data.ErpRepository
import com.example.data.MaintenanceReminder
import com.example.data.RxAutoRepository
import com.example.data.ServiceOffering
import com.example.data.WarrantyClaim
import com.example.ui.admin.AdminPanelScreen
import com.example.ui.components.RxBrandLogo
import com.example.ui.components.RxEmptyState
import com.example.ui.components.StatusPill
import com.example.ui.screens.AuthenticityCheckSheet
import com.example.ui.screens.CartCheckoutSheet
import com.example.ui.screens.GarageScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OilRemindersSheet
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.QuickActionsSheet
import com.example.ui.screens.RxAiAssistantScreen
import com.example.ui.screens.ServiceScreen
import com.example.ui.screens.StoreScreen
import com.example.ui.screens.WarrantyClaimSheet
import com.example.ui.theme.RxBlueAccent
import com.example.ui.theme.RxBlueSoft
import com.example.ui.theme.RxBorderHairline
import com.example.ui.theme.RxLightCanvas
import com.example.ui.theme.RxNavLightSurface
import com.example.ui.theme.RxNavyMuted
import com.example.ui.theme.RxNavyPrimary
import com.example.viewmodel.RxAutoViewModel
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private enum class RxTab(
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", Icons.Filled.Home, Icons.Outlined.Home),
    STORE("store", Icons.Filled.Storefront, Icons.Outlined.Storefront),
    GARAGE("garage", Icons.Filled.DirectionsCar, Icons.Outlined.DirectionsCar),
    SERVICE("service", Icons.Filled.Build, Icons.Outlined.Build),
    PROFILE("profile", Icons.Filled.Person, Icons.Outlined.Person)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RxAutoApp(
    currentUserId: String,
    language: AppLanguage,
    themeMode: ThemeMode,
    strings: RxStrings,
    onLanguageSelected: (AppLanguage) -> Unit,
    onThemeSelected: (ThemeMode) -> Unit,
    onReplayOnboarding: () -> Unit = {}
) {
    val context = LocalContext.current
    val appPrefs = remember(context) { AppPreferences(context.applicationContext) }
    val db = remember(context) {
        val dbId = context.applicationContext.getString(R.string.firestore_database_id)
        FirebaseFirestore.getInstance(dbId)
    }
    val erpRepo = remember(db) { ErpRepository(db) }

    val vm: RxAutoViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val dbId = app.getString(R.string.firestore_database_id)
                val appDb = FirebaseFirestore.getInstance(dbId)
                RxAutoViewModel(
                    repository = RxAutoRepository(appDb),
                    currentUserId = currentUserId,
                    initialLanguageCode = language.code,
                    appPreferences = appPrefs
                )
            }
        }
    )

    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val isAdmin by vm.isAdmin.collectAsStateWithLifecycle()
    val isBusy by vm.isBusy.collectAsStateWithLifecycle()
    val bannerMessage by vm.bannerMessage.collectAsStateWithLifecycle()
    val cart by vm.cart.collectAsStateWithLifecycle()
    val favorites by vm.favoriteProductIds.collectAsStateWithLifecycle()
    val compareIds by vm.compareProductIds.collectAsStateWithLifecycle()

    val profileState by vm.userProfile.collectAsStateWithLifecycle()
    val vehiclesState by vm.vehicles.collectAsStateWithLifecycle()
    val bonusState by vm.bonusLedger.collectAsStateWithLifecycle()
    val productsState by vm.products.collectAsStateWithLifecycle()
    val categoriesState by vm.categories.collectAsStateWithLifecycle()
    val brandsState by vm.brands.collectAsStateWithLifecycle()
    val branchesState by vm.branches.collectAsStateWithLifecycle()
    val couponsState by vm.coupons.collectAsStateWithLifecycle()
    val campaignsState by vm.campaigns.collectAsStateWithLifecycle()
    val serviceOfferingsState by vm.serviceOfferings.collectAsStateWithLifecycle()
    val notificationsState by vm.notifications.collectAsStateWithLifecycle()
    val ordersState by vm.orders.collectAsStateWithLifecycle()
    val bookingsState by vm.bookings.collectAsStateWithLifecycle()
    val requestsState by vm.serviceRequests.collectAsStateWithLifecycle()
    val historyState by vm.serviceHistory.collectAsStateWithLifecycle()
    val ticketsState by vm.tickets.collectAsStateWithLifecycle()
    val systemSettingsState by vm.systemSettings.collectAsStateWithLifecycle()

    val remindersFlow = remember(erpRepo, currentUserId) { erpRepo.observeMaintenanceReminders(currentUserId) }
    val warrantyFlow = remember(erpRepo, currentUserId) { erpRepo.observeWarrantyClaims(currentUserId, isStaff = false) }
    val reminders by remindersFlow.collectAsState(initial = emptyList<MaintenanceReminder>())
    val warrantyClaims by warrantyFlow.collectAsState(initial = emptyList<WarrantyClaim>())

    var currentTab by remember { mutableStateOf(RxTab.HOME) }
    var storeInitialCategory by remember { mutableStateOf<String?>(null) }
    var showCartSheet by remember { mutableStateOf(false) }
    var showNotifSheet by remember { mutableStateOf(false) }
    var showAdminScreen by remember { mutableStateOf(false) }
    var showAiScreen by remember { mutableStateOf(false) }
    var aiAutoPickPhoto by remember { mutableStateOf(false) }
    var showQuickActionsSheet by remember { mutableStateOf(false) }
    var showAuthenticitySheet by remember { mutableStateOf(false) }
    var showRemindersSheet by remember { mutableStateOf(false) }
    var showWarrantySheet by remember { mutableStateOf(false) }
    var erpBusy by remember { mutableStateOf(false) }
    var dismissUpdateDialog by remember { mutableStateOf(false) }

    val view = LocalView.current
    val isAppDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    SideEffect {
        val window = (view.context as? ComponentActivity)?.window ?: return@SideEffect
        val controller = WindowCompat.getInsetsController(window, view)
        // Home uses the crisp white/light automotive header & 5-tab bar -> always dark system bar icons.
        val useLightBars = showAdminScreen.not() && showAiScreen.not() && (currentTab == RxTab.HOME || !isAppDark)
        controller.isAppearanceLightStatusBars = useLightBars
        controller.isAppearanceLightNavigationBars = useLightBars
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        scope.launch { FcmManager.syncCurrentToken(context.applicationContext, currentUserId) }
    }
    LaunchedEffect(currentUserId) {
        RxAutoMessagingService.ensureNotificationChannel(context.applicationContext)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            FcmManager.syncCurrentToken(context.applicationContext, currentUserId)
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(bannerMessage) {
        val msg = bannerMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            vm.clearBanner()
        }
    }

    val profile = (profileState as? UiState.Success)?.data
    val vehicles = (vehiclesState as? UiState.Success)?.data.orEmpty()
    val primaryVehicle = vehicles.firstOrNull { it.primaryVehicle } ?: vehicles.firstOrNull()
    val activeBranch = (branchesState as? UiState.Success)?.data?.firstOrNull { it.activeBranch }
        ?: (branchesState as? UiState.Success)?.data?.firstOrNull()
    val coupons = (couponsState as? UiState.Success)?.data.orEmpty()
    val campaigns = (campaignsState as? UiState.Success)?.data.orEmpty()
    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    val liveOfferings = remember(serviceOfferingsState) {
        (serviceOfferingsState as? UiState.Success)?.data.orEmpty().map {
            ServiceOffering(it.id, it.category, it.titleAz, it.titleEn, it.titleRu, it.durationMinutes, it.priceAzn)
        }
    }
    val liveCategories = (categoriesState as? UiState.Success)?.data.orEmpty()
    val liveBrands = (brandsState as? UiState.Success)?.data.orEmpty()
    val systemSettings = (systemSettingsState as? UiState.Success)?.data
    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val cartCount = cart.sumOf { it.quantity }

    if (showAdminScreen) {
        AdminPanelScreen(
            currentUserId = currentUserId,
            language = language,
            themeMode = themeMode,
            onThemeSelected = onThemeSelected,
            onExit = { showAdminScreen = false }
        )
        return
    }

    if (showAiScreen) {
        RxAiAssistantScreen(
            primaryVehicle = primaryVehicle,
            autoOpenPhotoPicker = aiAutoPickPhoto,
            onClose = {
                showAiScreen = false
                aiAutoPickPhoto = false
            }
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                containerColor = if (currentTab == RxTab.HOME) RxLightCanvas else MaterialTheme.colorScheme.background,
                topBar = {
                    if (currentTab != RxTab.HOME || useRail) {
                        TopAppBar(
                            title = { RxBrandLogo() },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = if (currentTab == RxTab.HOME) RxNavLightSurface else MaterialTheme.colorScheme.surface
                            ),
                            actions = {
                                IconButton(
                                    onClick = { showNotifSheet = true },
                                    modifier = Modifier.testTag("open_notifications_button")
                                ) {
                                    BadgedBox(
                                        badge = {
                                            if (notifications.isNotEmpty()) {
                                                Badge { Text("${notifications.size.coerceAtMost(99)}") }
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Filled.Notifications, contentDescription = strings.notifications)
                                    }
                                }
                                IconButton(
                                    onClick = { showCartSheet = true },
                                    modifier = Modifier.testTag("open_cart_button")
                                ) {
                                    BadgedBox(
                                        badge = {
                                            if (cartCount > 0) {
                                                Badge { Text("$cartCount") }
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Filled.ShoppingCart, contentDescription = strings.cartTitle)
                                    }
                                }
                            }
                        )
                    }
                },
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.padding(bottom = if (!useRail) 84.dp else 0.dp)
                    )
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail {
                            RxTab.entries.forEach { tab ->
                                val label = when (tab) {
                                    RxTab.HOME -> strings.navHome
                                    RxTab.STORE -> strings.navStore
                                    RxTab.GARAGE -> strings.navGarage
                                    RxTab.SERVICE -> strings.navService
                                    RxTab.PROFILE -> strings.navProfile
                                }
                                NavigationRailItem(
                                    selected = currentTab == tab,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (currentTab == tab) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = label
                                        )
                                    },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        when (currentTab) {
                            RxTab.HOME -> HomeScreen(
                                language = language,
                                strings = strings,
                                profile = profile,
                                vehiclesState = vehiclesState,
                                productsState = productsState,
                                branchesState = branchesState,
                                bookingsState = bookingsState,
                                ordersState = ordersState,
                                reminders = reminders,
                                campaigns = campaigns,
                                notificationCount = notifications.size,
                                cartCount = cartCount,
                                announcementText = systemSettings?.announcementBannerText.orEmpty(),
                                maintenanceMode = systemSettings?.maintenanceMode == true,
                                supportPhone = systemSettings?.supportPhone.orEmpty(),
                                whatsappNumber = systemSettings?.whatsappNumber.orEmpty(),
                                bonusEarnPercent = systemSettings?.bonusEarnPercent ?: 0.0,
                                favorites = favorites,
                                showHeader = !useRail,
                                onNavigateStore = { categoryCode ->
                                    storeInitialCategory = categoryCode
                                    currentTab = RxTab.STORE
                                },
                                onNavigateGarage = { currentTab = RxTab.GARAGE },
                                onNavigateService = { currentTab = RxTab.SERVICE },
                                onNavigateProfile = { currentTab = RxTab.PROFILE },
                                onOpenNotifications = { showNotifSheet = true },
                                onOpenCart = { showCartSheet = true },
                                onOpenAi = {
                                    aiAutoPickPhoto = false
                                    showAiScreen = true
                                },
                                onOpenAuthenticity = { showAuthenticitySheet = true },
                                onOpenReminders = { showRemindersSheet = true },
                                onOpenWarranty = { showWarrantySheet = true },
                                onAddToCart = { prod -> vm.addToCart(prod, strings.addedToCart) },
                                onToggleFavorite = vm::toggleFavorite
                            )
                            RxTab.STORE -> StoreScreen(
                                language = language,
                                strings = strings,
                                productsState = productsState,
                                vehiclesState = vehiclesState,
                                liveCategories = liveCategories,
                                liveBrands = liveBrands,
                                initialCategoryCode = storeInitialCategory,
                                favorites = favorites,
                                compareIds = compareIds,
                                onToggleFavorite = vm::toggleFavorite,
                                onToggleCompare = vm::toggleCompare,
                                onClearCompare = vm::clearCompare,
                                onAddToCart = { prod -> vm.addToCart(prod, strings.addedToCart) }
                            )
                            RxTab.GARAGE -> GarageScreen(
                                language = language,
                                strings = strings,
                                vehiclesState = vehiclesState,
                                productsState = productsState,
                                historyState = historyState,
                                isBusy = isBusy,
                                onSaveVehicle = vm::saveVehicle,
                                onSetPrimary = vm::setPrimaryVehicle,
                                onDeleteVehicle = vm::deleteVehicle,
                                onAddToCart = { prod -> vm.addToCart(prod, strings.addedToCart) }
                            )
                            RxTab.SERVICE -> ServiceScreen(
                                language = language,
                                strings = strings,
                                vehiclesState = vehiclesState,
                                branchesState = branchesState,
                                bookingsState = bookingsState,
                                requestsState = requestsState,
                                liveOfferings = liveOfferings,
                                isBusy = isBusy,
                                onCreateBooking = { v, b, o, d, t, done ->
                                    vm.createBooking(v, b, o, d, t, strings.bookingSuccess, done)
                                },
                                onCancelBooking = vm::cancelBooking,
                                onCreateRequest = { vId, vLbl, ph, srv, desc, pd, pt, done ->
                                    vm.createServiceRequest(vId, vLbl, ph, srv, desc, pd, pt, strings.requestSuccess, done)
                                },
                                onNavigateGarage = { currentTab = RxTab.GARAGE }
                            )
                            RxTab.PROFILE -> ProfileScreen(
                                language = language,
                                themeMode = themeMode,
                                strings = strings,
                                isAdmin = isAdmin,
                                profileState = profileState,
                                bonusState = bonusState,
                                ordersState = ordersState,
                                ticketsState = ticketsState,
                                branch = activeBranch,
                                systemSettings = systemSettings,
                                onLanguageSelected = onLanguageSelected,
                                onThemeSelected = onThemeSelected,
                                onUpdateProfile = { n, p, l, en ->
                                    vm.updateProfile(n, p, l, en, strings.save)
                                },
                                onCancelOrder = vm::cancelOrder,
                                onCreateTicket = vm::createTicket,
                                onOpenAdminWorkshop = { showAdminScreen = true },
                                onReplayOnboarding = onReplayOnboarding,
                                onUpdateCheckFeedback = { msg ->
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                },
                                onSignOut = {
                                    scope.launch {
                                        FcmManager.removeCurrentTokenOnSignOut(context.applicationContext)
                                        signOutUser(credentialManager, scope)
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // Premium 5-Tab Bottom Navigation: Əsas, Mağaza, Qaraj, Servis, Profil
            if (!useRail) {
                PremiumBottomNavBar(
                    currentTab = currentTab,
                    strings = strings,
                    cartCount = cartCount,
                    useLightStyle = currentTab == RxTab.HOME || !isAppDark,
                    onSelectTab = { tab ->
                        if (tab == RxTab.STORE && currentTab != RxTab.STORE) {
                            storeInitialCategory = null
                        }
                        currentTab = tab
                    },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }

    if (showQuickActionsSheet) {
        QuickActionsSheet(
            onDismiss = { showQuickActionsSheet = false },
            onOpenAi = {
                aiAutoPickPhoto = false
                showAiScreen = true
            },
            onOpenAiPhoto = {
                aiAutoPickPhoto = true
                showAiScreen = true
            },
            onOpenAuthenticity = { showAuthenticitySheet = true },
            onOpenReminders = { showRemindersSheet = true },
            onOpenWarranty = { showWarrantySheet = true },
            onOpenService = { currentTab = RxTab.SERVICE },
            onOpenStore = { currentTab = RxTab.STORE }
        )
    }

    if (showAuthenticitySheet) {
        AuthenticityCheckSheet(
            onVerifyCode = { code -> erpRepo.verifyAuthenticityCode(code) },
            onDismiss = { showAuthenticitySheet = false }
        )
    }

    if (showRemindersSheet) {
        OilRemindersSheet(
            vehicles = vehicles,
            reminders = reminders,
            isBusy = erpBusy,
            onSaveReminder = { r, done ->
                scope.launch {
                    erpBusy = true
                    val res = erpRepo.saveMaintenanceReminder(r)
                    erpBusy = false
                    if (res.isSuccess) {
                        snackbarHostState.showSnackbar("Xatırlatma yadda saxlanıldı")
                        done()
                    } else {
                        snackbarHostState.showSnackbar(res.exceptionOrNull()?.localizedMessage ?: "Xəta baş verdi")
                    }
                }
            },
            onDeleteReminder = { id ->
                scope.launch {
                    erpBusy = true
                    val res = erpRepo.deleteMaintenanceReminder(id)
                    erpBusy = false
                    if (res.isSuccess) {
                        snackbarHostState.showSnackbar("Xatırlatma silindi")
                    } else {
                        snackbarHostState.showSnackbar(res.exceptionOrNull()?.localizedMessage ?: "Xəta baş verdi")
                    }
                }
            },
            onDismiss = { showRemindersSheet = false }
        )
    }

    if (showWarrantySheet) {
        WarrantyClaimSheet(
            orders = orders,
            claims = warrantyClaims,
            isBusy = erpBusy,
            onSubmitClaim = { orderNo, sku, prodName, type, desc, done ->
                scope.launch {
                    erpBusy = true
                    val res = erpRepo.submitWarrantyClaim(orderNo, sku, prodName, type, desc)
                    erpBusy = false
                    if (res.isSuccess) {
                        snackbarHostState.showSnackbar("Müraciət qeydə alındı: ${res.getOrNull()}")
                        done()
                    } else {
                        snackbarHostState.showSnackbar(res.exceptionOrNull()?.localizedMessage ?: "Xəta baş verdi")
                    }
                }
            },
            onDismiss = { showWarrantySheet = false }
        )
    }

    if (showNotifSheet) {
        ModalBottomSheet(onDismissRequest = { showNotifSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(strings.notifications, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                if (notifications.isEmpty()) {
                    RxEmptyState(
                        icon = Icons.Filled.Notifications,
                        title = strings.notifications,
                        description = "Yeni bildiriş yoxdur."
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth().height(340.dp)
                    ) {
                        items(notifications, key = { it.id }) { n ->
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(n.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                        StatusPill(n.category, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                                    }
                                    Text(n.body, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
        }
    }

    if (showCartSheet) {
        CartCheckoutSheet(
            strings = strings,
            cart = cart,
            branch = activeBranch,
            coupons = coupons,
            isBusy = isBusy,
            onDismiss = { showCartSheet = false },
            onUpdateQty = vm::updateCartQty,
            onPlaceOrder = { branch, method, win, coupon, note ->
                vm.placeOrder(
                    branch = branch,
                    paymentMethod = method,
                    pickupWindow = win,
                    coupon = coupon,
                    note = note,
                    successPrefix = strings.orderPlacedSuccess,
                    onDone = {
                        showCartSheet = false
                        currentTab = RxTab.PROFILE
                    }
                )
            }
        )
    }

    val remoteVersionCode = systemSettings?.latestVersionCode ?: 0L
    val remoteUpdateUrl = systemSettings?.updateUrl?.trim().orEmpty()
    val forceUpdate = systemSettings?.forceUpdate == true
    if (remoteVersionCode > BuildConfig.VERSION_CODE.toLong() &&
        remoteUpdateUrl.startsWith("https://") &&
        (forceUpdate || !dismissUpdateDialog)
    ) {
        val label = systemSettings?.latestVersionName?.takeIf { it.isNotBlank() } ?: "Build $remoteVersionCode"
        AlertDialog(
            onDismissRequest = { if (!forceUpdate) dismissUpdateDialog = true },
            title = { Text("Yeni versiya mövcuddur: $label") },
            text = {
                Text(
                    systemSettings?.updateNotes?.takeIf { it.isNotBlank() }
                        ?: "RX Auto-nun yeni versiyası yayımlanıb (cari: v${BuildConfig.VERSION_NAME}). Təhlükəsiz yeniləmə üçün aşağıdakı düyməyə basın."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(remoteUpdateUrl)))
                        }.onFailure {
                            scope.launch { snackbarHostState.showSnackbar("Yeniləmə linki açıla bilmədi.") }
                        }
                    },
                    modifier = Modifier.testTag("in_app_update_dialog_confirm")
                ) {
                    Text("Yenilə")
                }
            },
            dismissButton = if (!forceUpdate) {
                {
                    TextButton(onClick = { dismissUpdateDialog = true }) {
                        Text("Sonra")
                    }
                }
            } else null
        )
    }
}

@Composable
private fun PremiumBottomNavBar(
    currentTab: RxTab,
    strings: RxStrings,
    cartCount: Int,
    useLightStyle: Boolean,
    onSelectTab: (RxTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val barColor = if (useLightStyle) RxNavLightSurface else MaterialTheme.colorScheme.surface
    val borderColor = if (useLightStyle) RxBorderHairline else MaterialTheme.colorScheme.outlineVariant
    val activeBg = if (useLightStyle) RxBlueSoft else MaterialTheme.colorScheme.primaryContainer
    val activeTint = if (useLightStyle) RxBlueAccent else MaterialTheme.colorScheme.primary
    val activeText = if (useLightStyle) RxNavyPrimary else MaterialTheme.colorScheme.onSurface
    val inactiveTint = if (useLightStyle) RxNavyMuted else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = barColor,
        shadowElevation = 8.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            HorizontalDivider(thickness = 1.dp, color = borderColor)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                RxTab.entries.forEach { tab ->
                    val selected = currentTab == tab
                    val label = when (tab) {
                        RxTab.HOME -> "Əsas"
                        RxTab.STORE -> "Mağaza"
                        RxTab.GARAGE -> "Qaraj"
                        RxTab.SERVICE -> "Servis"
                        RxTab.PROFILE -> "Profil"
                    }
                    val pillColor by animateColorAsState(
                        targetValue = if (selected) activeBg else Color.Transparent,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "nav_pill_color"
                    )
                    val tintColor by animateColorAsState(
                        targetValue = if (selected) activeTint else inactiveTint,
                        label = "nav_tint_color"
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = { onSelectTab(tab) })
                            .padding(vertical = 4.dp)
                            .testTag("nav_${tab.route}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(52.dp)
                                .height(30.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(pillColor),
                            contentAlignment = Alignment.Center
                        ) {
                            BadgedBox(
                                badge = {
                                    if (tab == RxTab.STORE && cartCount > 0) {
                                        Badge(
                                            containerColor = RxBlueAccent,
                                            contentColor = Color.White
                                        ) {
                                            Text(
                                                text = "${cartCount.coerceAtMost(99)}",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = label,
                                    tint = tintColor,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) activeText else inactiveTint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

