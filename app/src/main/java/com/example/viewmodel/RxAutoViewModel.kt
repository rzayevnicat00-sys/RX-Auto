package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AppPreferences
import com.example.core.UiState
import com.example.data.AdminRole
import com.example.data.AppNotification
import com.example.data.BonusTransaction
import com.example.data.BookingStatus
import com.example.data.SystemSettings
import com.example.data.Branch
import com.example.data.Brand
import com.example.data.Campaign
import com.example.data.CartItem
import com.example.data.Coupon
import com.example.data.CustomCategory
import com.example.data.EditableServiceOffering
import com.example.data.Order
import com.example.data.OrderStatus
import com.example.data.PaymentMethod
import com.example.data.Product
import com.example.data.RequestStatus
import com.example.data.RxAutoRepository
import com.example.data.ServiceBooking
import com.example.data.ServiceHistoryRecord
import com.example.data.ServiceOffering
import com.example.data.ServiceRequest
import com.example.data.SupportTicket
import com.example.data.TicketStatus
import com.example.data.UserProfile
import com.example.data.Vehicle
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class RxAutoViewModel(
    private val repository: RxAutoRepository,
    val currentUserId: String,
    initialLanguageCode: String,
    private val appPreferences: AppPreferences? = null
) : ViewModel() {

    private val _staffRole = MutableStateFlow(AdminRole.NONE)
    val staffRole: StateFlow<AdminRole> = _staffRole.asStateFlow()

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    // In-memory store interaction state
    private val _cart = MutableStateFlow<List<CartItem>>(emptyList())
    val cart: StateFlow<List<CartItem>> = _cart.asStateFlow()

    private val _favoriteProductIds = MutableStateFlow<Set<String>>(emptySet())
    val favoriteProductIds: StateFlow<Set<String>> = _favoriteProductIds.asStateFlow()

    private val _compareProductIds = MutableStateFlow<List<String>>(emptyList())
    val compareProductIds: StateFlow<List<String>> = _compareProductIds.asStateFlow()

    init {
        viewModelScope.launch {
            val pending = appPreferences?.consumePendingRegistration()
            repository.ensureUserProfile(
                preferredLangCode = initialLanguageCode,
                pendingName = pending?.fullName.orEmpty(),
                pendingPhone = pending?.phone.orEmpty(),
                pendingTermsAccepted = pending?.termsAccepted ?: false
            )
            val resolved = repository.resolveStaffRole(currentUserId)
            _staffRole.value = resolved
            _isAdmin.value = resolved.isStaff
        }
    }

    private fun <T> Flow<T>.asUiStateFlow(): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                emit(UiState.Error(rootError.localizedMessage ?: "Data error"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val userProfile: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).asUiStateFlow()

    val systemSettings: StateFlow<UiState<SystemSettings?>> =
        repository.observeSystemSettings().asUiStateFlow()

    val vehicles: StateFlow<UiState<List<Vehicle>>> =
        repository.observeVehicles(currentUserId).asUiStateFlow()

    val bonusLedger: StateFlow<UiState<List<BonusTransaction>>> =
        repository.observeBonusLedger(currentUserId).asUiStateFlow()

    val products: StateFlow<UiState<List<Product>>> =
        repository.observeProducts().asUiStateFlow()

    val branches: StateFlow<UiState<List<Branch>>> =
        repository.observeBranches().asUiStateFlow()

    val coupons: StateFlow<UiState<List<Coupon>>> =
        repository.observeCoupons().asUiStateFlow()

    val categories: StateFlow<UiState<List<CustomCategory>>> =
        repository.observeCategories().asUiStateFlow()

    val brands: StateFlow<UiState<List<Brand>>> =
        repository.observeBrands().asUiStateFlow()

    val campaigns: StateFlow<UiState<List<Campaign>>> =
        repository.observeCampaigns().asUiStateFlow()

    val serviceOfferings: StateFlow<UiState<List<EditableServiceOffering>>> =
        repository.observeServiceOfferings().asUiStateFlow()

    val notifications: StateFlow<UiState<List<AppNotification>>> =
        repository.observeCustomerNotifications(currentUserId).asUiStateFlow()

    val orders: StateFlow<UiState<List<Order>>> =
        repository.observeOrders(currentUserId, isAdmin = false).asUiStateFlow()

    val bookings: StateFlow<UiState<List<ServiceBooking>>> =
        repository.observeBookings(currentUserId, isAdmin = false).asUiStateFlow()

    val serviceRequests: StateFlow<UiState<List<ServiceRequest>>> =
        repository.observeServiceRequests(currentUserId, isAdmin = false).asUiStateFlow()

    val serviceHistory: StateFlow<UiState<List<ServiceHistoryRecord>>> =
        repository.observeServiceHistory(currentUserId, isAdmin = false).asUiStateFlow()

    val tickets: StateFlow<UiState<List<SupportTicket>>> =
        repository.observeTickets(currentUserId, isAdmin = false).asUiStateFlow()

    fun clearBanner() {
        _bannerMessage.value = null
    }

    fun showMessage(msg: String) {
        _bannerMessage.value = msg
    }

    // --- Cart & Compare & Favorites ---
    fun addToCart(product: Product, addedMsg: String) {
        if (product.stockQty <= 0L) return
        _cart.update { items ->
            val existing = items.firstOrNull { it.product.id == product.id }
            if (existing != null) {
                val nextQty = (existing.quantity + 1).coerceAtMost(product.stockQty.toInt())
                items.map { if (it.product.id == product.id) it.copy(quantity = nextQty) else it }
            } else {
                items + CartItem(product, 1)
            }
        }
        _bannerMessage.value = addedMsg
    }

    fun updateCartQty(productId: String, delta: Int) {
        _cart.update { items ->
            items.mapNotNull { item ->
                if (item.product.id == productId) {
                    val next = item.quantity + delta
                    when {
                        next <= 0 -> null
                        next > item.product.stockQty.toInt() -> item
                        else -> item.copy(quantity = next)
                    }
                } else item
            }
        }
    }

    fun clearCart() {
        _cart.value = emptyList()
    }

    fun toggleFavorite(productId: String) {
        _favoriteProductIds.update { set ->
            if (productId in set) set - productId else set + productId
        }
    }

    fun toggleCompare(productId: String) {
        _compareProductIds.update { list ->
            when {
                productId in list -> list - productId
                list.size >= 2 -> listOf(list.last(), productId)
                else -> list + productId
            }
        }
    }

    fun clearCompare() {
        _compareProductIds.value = emptyList()
    }

    // --- Mutations ---
    fun updateProfile(fullName: String, phone: String, langCode: String, notificationsEnabled: Boolean, successMsg: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateUserProfile(currentUserId, fullName, phone, langCode, notificationsEnabled)
            _isBusy.value = false
            _bannerMessage.value = if (res.isSuccess) successMsg else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun saveVehicle(vehicle: Vehicle, onDone: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.saveVehicle(currentUserId, vehicle)
            _isBusy.value = false
            if (res.isSuccess) onDone()
            else _bannerMessage.value = res.exceptionOrNull()?.localizedMessage
        }
    }

    fun setPrimaryVehicle(targetId: String, all: List<Vehicle>) {
        viewModelScope.launch {
            val res = repository.setPrimaryVehicle(currentUserId, targetId, all)
            if (res.isFailure) _bannerMessage.value = res.exceptionOrNull()?.localizedMessage
        }
    }

    fun deleteVehicle(vehicleId: String) {
        viewModelScope.launch {
            val res = repository.deleteVehicle(currentUserId, vehicleId)
            if (res.isFailure) _bannerMessage.value = res.exceptionOrNull()?.localizedMessage
        }
    }

    fun placeOrder(
        branch: Branch,
        paymentMethod: PaymentMethod,
        pickupWindow: String,
        coupon: Coupon?,
        note: String,
        successPrefix: String,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createOrder(currentUserId, branch, _cart.value, paymentMethod, pickupWindow, coupon, note)
            _isBusy.value = false
            if (res.isSuccess) {
                val orderNo = res.getOrNull().orEmpty()
                _cart.value = emptyList()
                _bannerMessage.value = "$successPrefix: $orderNo"
                onDone()
            } else {
                _bannerMessage.value = res.exceptionOrNull()?.localizedMessage
            }
        }
    }

    fun cancelOrder(orderId: String) {
        viewModelScope.launch {
            val res = repository.cancelOrder(orderId)
            if (res.isFailure) _bannerMessage.value = res.exceptionOrNull()?.localizedMessage
        }
    }

    fun createBooking(
        vehicle: Vehicle,
        branch: Branch,
        offering: ServiceOffering,
        date: String,
        time: String,
        successMsg: String,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createServiceBooking(currentUserId, vehicle, branch, offering, date, time)
            _isBusy.value = false
            if (res.isSuccess) {
                _bannerMessage.value = successMsg
                onDone()
            } else {
                _bannerMessage.value = res.exceptionOrNull()?.localizedMessage
            }
        }
    }

    fun cancelBooking(bookingId: String) {
        viewModelScope.launch {
            val res = repository.cancelBooking(bookingId)
            if (res.isFailure) _bannerMessage.value = res.exceptionOrNull()?.localizedMessage
        }
    }

    fun createServiceRequest(
        vehicleId: String,
        vehicleLabel: String,
        contactPhone: String,
        serviceType: String,
        description: String,
        preferredDate: String,
        preferredTime: String,
        successMsg: String,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createServiceRequest(
                currentUserId, vehicleId, vehicleLabel, contactPhone, serviceType, description, preferredDate, preferredTime
            )
            _isBusy.value = false
            if (res.isSuccess) {
                _bannerMessage.value = successMsg
                onDone()
            } else {
                _bannerMessage.value = res.exceptionOrNull()?.localizedMessage
            }
        }
    }

    fun createTicket(subject: String, refCode: String, message: String, onDone: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createTicket(currentUserId, subject, refCode, message)
            _isBusy.value = false
            if (res.isSuccess) onDone()
            else _bannerMessage.value = res.exceptionOrNull()?.localizedMessage
        }
    }

    // --- Admin & Workshop ---
    fun adminInitCatalog(successMsg: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.adminInitializeCatalogAndBranch()
            _isBusy.value = false
            _bannerMessage.value = if (res.isSuccess) successMsg else res.exceptionOrNull()?.localizedMessage
        }
    }

    fun adminUpdateOrderStatus(orderId: String, status: OrderStatus, paymentStatus: String? = null) {
        viewModelScope.launch {
            val res = repository.adminUpdateOrderStatus(orderId, status, paymentStatus)
            if (res.isFailure) _bannerMessage.value = res.exceptionOrNull()?.localizedMessage
        }
    }

    fun adminUpdateRequestStatus(requestId: String, status: RequestStatus, staffNote: String) {
        viewModelScope.launch {
            val res = repository.adminUpdateRequestStatus(requestId, status, staffNote)
            if (res.isFailure) _bannerMessage.value = res.exceptionOrNull()?.localizedMessage
        }
    }

    fun workshopCompleteBooking(
        booking: ServiceBooking,
        newStatus: BookingStatus,
        mileageKm: Long,
        replacedOil: String,
        oilViscosity: String,
        oilQuantityLiters: Double,
        replacedFilters: String,
        technicianNotes: String,
        issueReceipt: Boolean,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.workshopCompleteBooking(
                booking, newStatus, mileageKm, replacedOil, oilViscosity, oilQuantityLiters, replacedFilters, technicianNotes, issueReceipt
            )
            _isBusy.value = false
            if (res.isSuccess) onDone()
            else _bannerMessage.value = res.exceptionOrNull()?.localizedMessage
        }
    }

    fun adminReplyTicket(ticketId: String, reply: String, status: TicketStatus) {
        viewModelScope.launch {
            val res = repository.adminReplyTicket(ticketId, reply, status)
            if (res.isFailure) _bannerMessage.value = res.exceptionOrNull()?.localizedMessage
        }
    }

    fun adminUpdateStock(productId: String, qty: Long) {
        viewModelScope.launch {
            val res = repository.adminUpdateProductStock(productId, qty)
            if (res.isFailure) _bannerMessage.value = res.exceptionOrNull()?.localizedMessage
        }
    }

    fun adminCreateCoupon(code: String, percent: Double, minOrder: Double, onDone: () -> Unit) {
        viewModelScope.launch {
            val res = repository.adminCreateCoupon(code, percent, minOrder)
            if (res.isSuccess) onDone()
            else _bannerMessage.value = res.exceptionOrNull()?.localizedMessage
        }
    }

    companion object {
        private const val STOP_TIMEOUT_MS = 5000L
    }
}
