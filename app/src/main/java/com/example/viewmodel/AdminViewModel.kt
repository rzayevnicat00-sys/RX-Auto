package com.example.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.ReportExporter
import com.example.core.UiState
import com.example.data.AdminAccessLog
import com.example.data.AdminAccount
import com.example.data.AdminRepository
import com.example.data.AdminRole
import com.example.data.AppNotification
import com.example.data.AuditLogEntry
import com.example.data.BookingStatus
import com.example.data.Branch
import com.example.data.Brand
import com.example.data.Campaign
import com.example.data.Coupon
import com.example.data.CustomCategory
import com.example.data.EditableServiceOffering
import com.example.data.Order
import com.example.data.OrderStatus
import com.example.data.Product
import com.example.data.RequestStatus
import com.example.data.ServiceBooking
import com.example.data.ServiceRequest
import com.example.data.StockMovement
import com.example.data.SupportTicket
import com.example.data.SystemSettings
import com.example.data.TicketStatus
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AdminSection(val titleAz: String) {
    DASHBOARD("İdarə paneli"),
    PRODUCTS("Məhsullar"),
    CATEGORIES("Kateqoriyalar"),
    BRANDS("Brendlər"),
    INVENTORY("Anbar & Stok"),
    ORDERS("Sifariş & Ödəniş"),
    SERVICE("Servis"),
    BRANCHES("Filiallar"),
    CUSTOMERS("Müştərilər"),
    CAMPAIGNS("Kampaniya & Kupon"),
    NOTIFICATIONS("Bildirişlər"),
    REPORTS("Hesabatlar"),
    TICKETS("Dəstək müraciətləri"),
    STAFF("Admin heyəti"),
    SETTINGS("Sistem parametrləri"),
    AUDIT("Audit & Giriş")
}

@OptIn(ExperimentalCoroutinesApi::class)
class AdminViewModel(
    private val repository: AdminRepository,
    val currentUserId: String,
    val currentUserEmail: String
) : ViewModel() {

    private val _roleResolved = MutableStateFlow(false)
    val roleResolved: StateFlow<Boolean> = _roleResolved.asStateFlow()

    private val _adminRole = MutableStateFlow(AdminRole.NONE)
    val adminRole: StateFlow<AdminRole> = _adminRole.asStateFlow()

    private val _selectedSection = MutableStateFlow(AdminSection.DASHBOARD)
    val selectedSection: StateFlow<AdminSection> = _selectedSection.asStateFlow()

    private val _sessionExpired = MutableStateFlow(false)
    val sessionExpired: StateFlow<Boolean> = _sessionExpired.asStateFlow()

    private val _remainingSeconds = MutableStateFlow(SESSION_TIMEOUT_SECONDS)
    val remainingSeconds: StateFlow<Int> = _remainingSeconds.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private var lastActivityMs: Long = System.currentTimeMillis()
    private var loggedEntry = false

    init {
        viewModelScope.launch {
            val resolved = repository.resolveStaffRole(currentUserId)
            _adminRole.value = resolved
            _roleResolved.value = true
            if (!loggedEntry) {
                loggedEntry = true
                if (resolved.isStaff) {
                    repository.logAccessAttempt("AUTHORIZED", resolved)
                } else {
                    repository.logAccessAttempt("DENIED_UNAUTHORIZED", resolved)
                }
            }
        }
        viewModelScope.launch {
            while (true) {
                delay(1000L)
                if (_adminRole.value.isStaff && !_sessionExpired.value) {
                    val elapsedSec = ((System.currentTimeMillis() - lastActivityMs) / 1000L).toInt()
                    val left = (SESSION_TIMEOUT_SECONDS - elapsedSec).coerceAtLeast(0)
                    _remainingSeconds.value = left
                    if (left == 0) {
                        _sessionExpired.value = true
                        repository.logAccessAttempt("SESSION_TIMEOUT", _adminRole.value)
                    }
                }
            }
        }
    }

    fun registerInteraction() {
        lastActivityMs = System.currentTimeMillis()
        if (!_sessionExpired.value) {
            _remainingSeconds.value = SESSION_TIMEOUT_SECONDS
        }
    }

    fun selectSection(section: AdminSection) {
        registerInteraction()
        _selectedSection.value = section
    }

    fun clearMessage() {
        _message.value = null
    }

    fun allowedSections(role: AdminRole): List<AdminSection> = buildList {
        if (role.canViewDashboard) add(AdminSection.DASHBOARD)
        if (role.canManageProducts) {
            add(AdminSection.PRODUCTS)
            add(AdminSection.CATEGORIES)
            add(AdminSection.BRANDS)
            add(AdminSection.INVENTORY)
        }
        if (role.canManageOrders) add(AdminSection.ORDERS)
        if (role.canManageService) add(AdminSection.SERVICE)
        if (role.canViewAudit) add(AdminSection.BRANCHES)
        if (role.canManageCustomers) add(AdminSection.CUSTOMERS)
        if (role.canManageCampaigns) add(AdminSection.CAMPAIGNS)
        if (role.canSendNotifications) add(AdminSection.NOTIFICATIONS)
        if (role.canViewReports) add(AdminSection.REPORTS)
        if (role.canManageTickets) add(AdminSection.TICKETS)
        if (role.canManageStaff) add(AdminSection.STAFF)
        if (role.canManageSettings) add(AdminSection.SETTINGS)
        if (role.canViewAudit) add(AdminSection.AUDIT)
    }

    private fun <T> Flow<T>.toUiState(): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(UiState.Error((firestoreError ?: error).localizedMessage ?: "Xəta baş verdi"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private fun <T> roleGatedList(
        allow: (AdminRole) -> Boolean,
        source: () -> Flow<List<T>>
    ): StateFlow<UiState<List<T>>> = _adminRole
        .flatMapLatest { role ->
            if (allow(role)) source() else flowOf(emptyList())
        }
        .toUiState()

    val products: StateFlow<UiState<List<Product>>> =
        roleGatedList({ it.isStaff }, repository::observeProducts)

    val categories: StateFlow<UiState<List<CustomCategory>>> =
        roleGatedList({ it.isStaff }, repository::observeCategories)

    val brands: StateFlow<UiState<List<Brand>>> =
        roleGatedList({ it.isStaff }, repository::observeBrands)

    val branches: StateFlow<UiState<List<Branch>>> =
        roleGatedList({ it.isStaff }, repository::observeBranches)

    val stockMovements: StateFlow<UiState<List<StockMovement>>> =
        roleGatedList({ it.canManageProducts }, repository::observeStockMovements)

    val orders: StateFlow<UiState<List<Order>>> =
        roleGatedList({ it.canManageOrders }, repository::observeOrders)

    val bookings: StateFlow<UiState<List<ServiceBooking>>> =
        roleGatedList({ it.canManageService }, repository::observeBookings)

    val serviceRequests: StateFlow<UiState<List<ServiceRequest>>> =
        roleGatedList({ it.canManageService }, repository::observeServiceRequests)

    val serviceOfferings: StateFlow<UiState<List<EditableServiceOffering>>> =
        roleGatedList({ it.isStaff }, repository::observeServiceOfferings)

    val customers: StateFlow<UiState<List<UserProfile>>> =
        roleGatedList({ it.canManageCustomers }, repository::observeCustomers)

    val campaigns: StateFlow<UiState<List<Campaign>>> =
        roleGatedList({ it.isStaff }, repository::observeCampaigns)

    val coupons: StateFlow<UiState<List<Coupon>>> =
        roleGatedList({ it.isStaff }, repository::observeCoupons)

    val notifications: StateFlow<UiState<List<AppNotification>>> =
        roleGatedList({ it.isStaff }, repository::observeAllNotifications)

    val tickets: StateFlow<UiState<List<SupportTicket>>> =
        roleGatedList({ it.isStaff }, repository::observeTickets)

    val staffAccounts: StateFlow<UiState<List<AdminAccount>>> =
        roleGatedList({ it.canManageStaff }, repository::observeAdminAccounts)

    val auditLogs: StateFlow<UiState<List<AuditLogEntry>>> =
        roleGatedList({ it.canViewAudit }, repository::observeAuditLogs)

    val accessLogs: StateFlow<UiState<List<AdminAccessLog>>> =
        roleGatedList({ it.canViewAudit }, repository::observeAccessLogs)

    val systemSettings: StateFlow<UiState<SystemSettings?>> = _adminRole
        .flatMapLatest { role ->
            if (role.isStaff) repository.observeSystemSettings() else flowOf(null)
        }
        .toUiState()

    private fun runMutation(successMsg: String, block: suspend (AdminRole) -> Result<*>, onDone: (() -> Unit)? = null) {
        registerInteraction()
        val role = _adminRole.value
        if (!role.isStaff) {
            _message.value = "İcazəniz yoxdur"
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = block(role)
            _isBusy.value = false
            if (res.isSuccess) {
                _message.value = successMsg
                onDone?.invoke()
            } else {
                _message.value = res.exceptionOrNull()?.localizedMessage ?: "Əməliyyat uğursuz oldu"
            }
        }
    }

    fun initCatalog() = runMutation("Filial, brend, kateqoriya, məhsul və servis kataloqu yaradıldı", { repository.initializeCatalogAndBranch(it) })

    fun uploadProductImage(uri: Uri, skuHint: String, onUploaded: (String) -> Unit) =
        uploadStorageImage(uri, "products", skuHint, onUploaded)

    fun uploadStorageImage(uri: Uri, folder: String, nameHint: String, onUploaded: (String) -> Unit) {
        registerInteraction()
        val allowed = if (folder == "campaigns") _adminRole.value.canManageCampaigns else _adminRole.value.canManageProducts
        if (!allowed) {
            _message.value = "İcazəniz yoxdur"
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.uploadStorageImage(uri, folder, nameHint)
            _isBusy.value = false
            if (res.isSuccess) {
                val url = res.getOrNull().orEmpty()
                onUploaded(url)
                _message.value = "Şəkil yükləndi"
            } else {
                _message.value = res.exceptionOrNull()?.localizedMessage ?: "Şəkil yükləmə xətası"
            }
        }
    }

    fun saveProduct(product: Product, onDone: () -> Unit) =
        runMutation("Məhsul yadda saxlanıldı", { repository.saveProduct(it, product) }, onDone)

    fun setProductActive(product: Product, active: Boolean) =
        runMutation(if (active) "Məhsul aktivləşdirildi" else "Məhsul arxivləşdirildi", { repository.setProductActive(it, product, active) })

    fun deleteProduct(product: Product) =
        runMutation("Məhsul silindi", { repository.deleteProduct(it, product) })

    fun adjustStock(product: Product, type: String, qty: Long, note: String, onDone: () -> Unit) =
        runMutation("Stok yeniləndi", { repository.adjustStock(it, product, type, qty, note) }, onDone)

    fun saveCategory(
        code: String,
        nameAz: String,
        nameEn: String,
        nameRu: String,
        existingId: String = "",
        activeCategory: Boolean = true,
        parentCode: String = "",
        onDone: () -> Unit
    ) = runMutation(
        "Kateqoriya yadda saxlanıldı",
        { repository.saveCategory(it, code, nameAz, nameEn, nameRu, existingId, activeCategory, parentCode) },
        onDone
    )

    fun deleteCategory(category: CustomCategory) =
        runMutation("Kateqoriya silindi", { repository.deleteCategory(it, category) })

    fun saveBrand(brand: Brand, onDone: () -> Unit) =
        runMutation("Brend yadda saxlanıldı", { repository.saveBrand(it, brand) }, onDone)

    fun deleteBrand(brand: Brand) =
        runMutation("Brend silindi", { repository.deleteBrand(it, brand) })

    fun saveBranch(branch: Branch, onDone: () -> Unit) =
        runMutation("Filial yadda saxlanıldı", { repository.saveBranch(it, branch) }, onDone)

    fun deleteBranch(branch: Branch) =
        runMutation("Filial silindi", { repository.deleteBranch(it, branch) })

    fun updateOrderStatus(order: Order, status: OrderStatus, notify: Boolean) =
        runMutation("Sifariş statusu yeniləndi", { repository.updateOrderStatus(it, order, status, notify) })

    fun updateOrderPaymentStatus(order: Order, paymentStatus: String) =
        runMutation("Ödəniş statusu yeniləndi", { repository.updateOrderPaymentStatus(it, order, paymentStatus) })

    fun updateBooking(
        booking: ServiceBooking,
        newStatus: BookingStatus,
        mileageKm: Long,
        replacedOil: String,
        oilViscosity: String,
        oilQuantityLiters: Double,
        replacedFilters: String,
        technicianNotes: String,
        issueReceipt: Boolean,
        assignedStaffUid: String = booking.assignedStaffUid,
        assignedStaffName: String = booking.assignedStaffName,
        onDone: () -> Unit
    ) = runMutation(
        "Servis qeydi yeniləndi",
        {
            repository.updateBooking(
                it, booking, newStatus, mileageKm, replacedOil, oilViscosity,
                oilQuantityLiters, replacedFilters, technicianNotes, issueReceipt,
                assignedStaffUid, assignedStaffName
            )
        },
        onDone
    )

    fun updateServiceRequest(
        req: ServiceRequest,
        status: RequestStatus,
        staffNote: String,
        assignedStaffUid: String = req.assignedStaffUid,
        assignedStaffName: String = req.assignedStaffName
    ) = runMutation(
        "Sorğu yeniləndi",
        { repository.updateServiceRequest(it, req, status, staffNote, assignedStaffUid, assignedStaffName) }
    )

    fun saveServiceOffering(offering: EditableServiceOffering, onDone: () -> Unit) =
        runMutation("Xidmət yadda saxlanıldı", { repository.saveServiceOffering(it, offering) }, onDone)

    fun deleteServiceOffering(offering: EditableServiceOffering) =
        runMutation("Xidmət silindi", { repository.deleteServiceOffering(it, offering) })

    fun setCustomerActive(customer: UserProfile, active: Boolean) =
        runMutation(if (active) "Müştəri aktivləşdirildi" else "Müştəri deaktiv edildi", { repository.setCustomerActive(it, customer, active) })

    fun saveCampaign(campaign: Campaign, onDone: () -> Unit) =
        runMutation("Kampaniya yadda saxlanıldı", { repository.saveCampaign(it, campaign) }, onDone)

    fun toggleCampaign(campaign: Campaign, active: Boolean) =
        runMutation("Kampaniya yeniləndi", { repository.toggleCampaign(it, campaign, active) })

    fun deleteCampaign(campaign: Campaign) =
        runMutation("Kampaniya silindi", { repository.deleteCampaign(it, campaign) })

    fun createCoupon(code: String, percent: Double, minOrder: Double, usageLimit: Long, expiresAt: String, onDone: () -> Unit) =
        runMutation("Kupon yaradıldı", { repository.createCoupon(it, code, percent, minOrder, usageLimit, expiresAt) }, onDone)

    fun toggleCoupon(coupon: Coupon, active: Boolean) =
        runMutation("Kupon yeniləndi", { repository.toggleCoupon(it, coupon, active) })

    fun deleteCoupon(coupon: Coupon) =
        runMutation("Kupon silindi", { repository.deleteCoupon(it, coupon) })

    fun saveSystemSettings(settings: SystemSettings, onDone: () -> Unit = {}) =
        runMutation("Sistem parametrləri yadda saxlanıldı", { repository.saveSystemSettings(it, settings) }, onDone)

    fun sendNotification(scope: String, targetUserId: String, title: String, body: String, category: String, onDone: () -> Unit) =
        runMutation("Bildiriş göndərildi", { repository.sendNotification(it, scope, targetUserId, title, body, category) }, onDone)

    fun replyTicket(ticket: SupportTicket, reply: String, status: TicketStatus) =
        runMutation("Cavab göndərildi", { repository.replyTicket(it, ticket, reply, status) })

    fun saveAdminAccount(
        targetUid: String,
        email: String,
        fullName: String,
        role: AdminRole,
        active: Boolean,
        note: String,
        isExisting: Boolean,
        onDone: () -> Unit
    ) = runMutation(
        "Admin hesabı yadda saxlanıldı",
        { repository.saveAdminAccount(it, targetUid, email, fullName, role, active, note, isExisting) },
        onDone
    )

    fun exportCsv(context: Context) {
        registerInteraction()
        val o = (orders.value as? UiState.Success)?.data.orEmpty()
        val p = (products.value as? UiState.Success)?.data.orEmpty()
        val b = (bookings.value as? UiState.Success)?.data.orEmpty()
        val res = ReportExporter.exportCsvAndShare(context, o, p, b)
        _message.value = if (res.isSuccess) "CSV hazırlandı: ${res.getOrNull()}" else res.exceptionOrNull()?.localizedMessage
    }

    fun exportPdf(context: Context) {
        registerInteraction()
        val o = (orders.value as? UiState.Success)?.data.orEmpty()
        val p = (products.value as? UiState.Success)?.data.orEmpty()
        val b = (bookings.value as? UiState.Success)?.data.orEmpty()
        val res = ReportExporter.exportPdfAndShare(context, o, p, b)
        _message.value = if (res.isSuccess) "PDF hazırlandı: ${res.getOrNull()}" else res.exceptionOrNull()?.localizedMessage
    }

    companion object {
        const val SESSION_TIMEOUT_SECONDS = 15 * 60
    }
}
