package com.example.data

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class RxAutoRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun <T> Flow<T>.logAndRethrow(uid: String, op: OperationType, path: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val ex = firestoreError ?: (error as? Exception)
            if (ex != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(ex, op, path)
            }
            throw error
        }

    suspend fun resolveStaffRole(uid: String): AdminRole {
        val user = auth.currentUser
        if (user != null && user.isEmailVerified && user.email.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)) {
            return AdminRole.SUPER_ADMIN
        }
        return try {
            val snap = db.collection("admins").document(uid).get().await()
            if (!snap.exists()) return AdminRole.NONE
            val active = snap.getBoolean("activeAdmin") ?: false
            if (!active) return AdminRole.NONE
            AdminRole.safeFrom(snap.getString("role"))
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            AdminRole.NONE
        }
    }

    suspend fun checkIsAdmin(uid: String): Boolean = resolveStaffRole(uid).isStaff

    suspend fun ensureUserProfile(
        preferredLangCode: String = "AZ",
        pendingName: String = "",
        pendingPhone: String = "",
        pendingTermsAccepted: Boolean = false
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val ref = db.collection("users").document(uid)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val user = auth.currentUser
                val name = pendingName.trim().takeUnless { it.isBlank() }
                    ?: user?.displayName?.trim().takeUnless { it.isNullOrBlank() }
                    ?: "RX Auto Müştəri"
                val phone = pendingPhone.trim().takeUnless { it.isBlank() }
                    ?: user?.phoneNumber?.take(40)
                    ?: ""
                val email = user?.email?.trim().takeUnless { it.isNullOrBlank() } ?: "user@rxauto.az"
                val payload = mapOf(
                    "userId" to uid,
                    "fullName" to name.take(120),
                    "phone" to phone.take(40),
                    "email" to email.take(180),
                    "role" to "CUSTOMER",
                    "membershipTier" to "STANDARD",
                    "bonusBalance" to 0.0,
                    "preferredLanguage" to preferredLangCode.take(2),
                    "notificationsEnabled" to true,
                    "termsAccepted" to pendingTermsAccepted,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            } else if (pendingName.isNotBlank() || pendingPhone.isNotBlank() || pendingTermsAccepted) {
                val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
                if (pendingName.isNotBlank()) updates["fullName"] = pendingName.trim().take(120)
                if (pendingPhone.isNotBlank()) updates["phone"] = pendingPhone.trim().take(40)
                if (pendingTermsAccepted) updates["termsAccepted"] = true
                ref.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeSystemSettings(): Flow<SystemSettings?> = flow {
        val uid = requireUserId()
        val path = "systemSettings/global"
        emitAll(
            db.collection("systemSettings").document("global")
                .snapshots()
                .map { it.toObject(SystemSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logAndRethrow(uid, OperationType.GET, path)
        )
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logAndRethrow(uid, OperationType.GET, path)
        )
    }

    suspend fun updateUserProfile(
        userId: String,
        fullName: String,
        phone: String,
        preferredLanguage: String,
        notificationsEnabled: Boolean
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Cross-user profile write blocked" }
            val cleanName = fullName.trim()
            require(cleanName.isNotEmpty() && cleanName.length <= 120) { "Invalid name length" }
            db.collection("users").document(userId).update(
                mapOf(
                    "fullName" to cleanName,
                    "phone" to phone.trim().take(40),
                    "preferredLanguage" to preferredLanguage,
                    "notificationsEnabled" to notificationsEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Garage Vehicles ---
    fun observeVehicles(userId: String): Flow<List<Vehicle>> = flow {
        val uid = requireUserId()
        val path = "users/$userId/vehicles"
        emitAll(
            db.collection("users").document(userId).collection("vehicles")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Vehicle::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareByDescending<Vehicle> { it.primaryVehicle }.thenByDescending { it.createdAt ?: Timestamp(0, 0) })
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    suspend fun saveVehicle(userId: String, vehicle: Vehicle): Result<Unit> {
        val isNew = vehicle.id.isBlank()
        val docRef = if (isNew) {
            db.collection("users").document(userId).collection("vehicles").document()
        } else {
            db.collection("users").document(userId).collection("vehicles").document(vehicle.id)
        }
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Cross-user vehicle write blocked" }
            require(vehicle.make.trim().isNotEmpty() && vehicle.model.trim().isNotEmpty()) { "Make and model required" }
            if (isNew) {
                val payload = mapOf(
                    "userId" to uid,
                    "make" to vehicle.make.trim().take(60),
                    "model" to vehicle.model.trim().take(80),
                    "year" to vehicle.year.coerceIn(1950L, 2035L),
                    "engineType" to vehicle.engineType.trim().ifEmpty { "Standard" }.take(60),
                    "fuelType" to FuelType.safeFrom(vehicle.fuelType).name,
                    "engineCapacityLiters" to vehicle.engineCapacityLiters.coerceIn(0.0, 16.0),
                    "vin" to vehicle.vin.trim().uppercase().take(30),
                    "plateNumber" to vehicle.plateNumber.trim().uppercase().take(24),
                    "requiredViscosity" to vehicle.requiredViscosity.trim().uppercase().take(24),
                    "requiredApproval" to vehicle.requiredApproval.trim().take(120),
                    "lastMileageKm" to vehicle.lastMileageKm.coerceIn(0L, 5000000L),
                    "primaryVehicle" to vehicle.primaryVehicle,
                    "verificationStatus" to "OWNER_SPECIFIED",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "make" to vehicle.make.trim().take(60),
                        "model" to vehicle.model.trim().take(80),
                        "year" to vehicle.year.coerceIn(1950L, 2035L),
                        "engineType" to vehicle.engineType.trim().ifEmpty { "Standard" }.take(60),
                        "fuelType" to FuelType.safeFrom(vehicle.fuelType).name,
                        "engineCapacityLiters" to vehicle.engineCapacityLiters.coerceIn(0.0, 16.0),
                        "vin" to vehicle.vin.trim().uppercase().take(30),
                        "plateNumber" to vehicle.plateNumber.trim().uppercase().take(24),
                        "requiredViscosity" to vehicle.requiredViscosity.trim().uppercase().take(24),
                        "requiredApproval" to vehicle.requiredApproval.trim().take(120),
                        "lastMileageKm" to vehicle.lastMileageKm.coerceIn(0L, 5000000L),
                        "primaryVehicle" to vehicle.primaryVehicle,
                        "verificationStatus" to "OWNER_SPECIFIED",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun setPrimaryVehicle(userId: String, targetVehicleId: String, allVehicles: List<Vehicle>): Result<Unit> {
        val path = "users/$userId/vehicles"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Cross-user vehicle update blocked" }
            val batch = db.batch()
            allVehicles.forEach { v ->
                val ref = db.collection("users").document(userId).collection("vehicles").document(v.id)
                batch.update(ref, mapOf("primaryVehicle" to (v.id == targetVehicleId), "updatedAt" to FieldValue.serverTimestamp()))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteVehicle(userId: String, vehicleId: String): Result<Unit> {
        val path = "users/$userId/vehicles/$vehicleId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Cross-user delete blocked" }
            db.collection("users").document(userId).collection("vehicles").document(vehicleId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Bonus Ledger ---
    fun observeBonusLedger(userId: String): Flow<List<BonusTransaction>> = flow {
        val uid = requireUserId()
        val path = "users/$userId/bonusLedger"
        emitAll(
            db.collection("users").document(userId).collection("bonusLedger")
                .snapshots()
                .map { snap ->
                    snap.toObjects(BonusTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    // --- Catalog & Branches ---
    fun observeProducts(): Flow<List<Product>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("products")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Product::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name }
                }
                .logAndRethrow(uid, OperationType.LIST, "products")
        )
    }

    fun observeBranches(): Flow<List<Branch>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("branches")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Branch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.activeBranch }
                }
                .logAndRethrow(uid, OperationType.LIST, "branches")
        )
    }

    fun observeCoupons(): Flow<List<Coupon>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("coupons")
                .snapshots()
                .map { it.toObjects(Coupon::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logAndRethrow(uid, OperationType.LIST, "coupons")
        )
    }

    fun observeCategories(): Flow<List<CustomCategory>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("categories")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CustomCategory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.activeCategory }
                        .sortedBy { it.nameAz }
                }
                .logAndRethrow(uid, OperationType.LIST, "categories")
        )
    }

    fun observeBrands(): Flow<List<Brand>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("brands")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Brand::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.activeBrand }
                        .sortedBy { it.name }
                }
                .logAndRethrow(uid, OperationType.LIST, "brands")
        )
    }

    fun observeCampaigns(): Flow<List<Campaign>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("campaigns")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Campaign::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.activeCampaign }
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(uid, OperationType.LIST, "campaigns")
        )
    }

    fun observeServiceOfferings(): Flow<List<EditableServiceOffering>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("serviceOfferings")
                .snapshots()
                .map { snap ->
                    snap.toObjects(EditableServiceOffering::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.activeService }
                        .sortedBy { it.titleAz }
                }
                .logAndRethrow(uid, OperationType.LIST, "serviceOfferings")
        )
    }

    fun observeCustomerNotifications(userId: String): Flow<List<AppNotification>> = flow {
        val uid = requireUserId()
        val broadcastFlow = db.collection("notifications")
            .whereEqualTo("targetScope", "ALL")
            .snapshots()
            .map { it.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        val directFlow = db.collection("notifications")
            .whereEqualTo("targetUserId", userId)
            .snapshots()
            .map { it.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        emitAll(
            combine(broadcastFlow, directFlow) { all, direct ->
                (all + direct)
                    .distinctBy { it.id }
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }.logAndRethrow(uid, OperationType.LIST, "notifications")
        )
    }

    // --- Orders (Branch Pickup Only) ---
    fun observeOrders(userId: String, isAdmin: Boolean): Flow<List<Order>> = flow {
        val uid = requireUserId()
        val query = if (isAdmin) db.collection("orders") else db.collection("orders").whereEqualTo("userId", userId)
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(uid, OperationType.LIST, "orders")
        )
    }

    suspend fun createOrder(
        userId: String,
        branch: Branch,
        cart: List<CartItem>,
        paymentMethod: PaymentMethod,
        pickupWindow: String,
        coupon: Coupon?,
        note: String
    ): Result<String> {
        val docRef = db.collection("orders").document()
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Cross-user order blocked" }
            require(cart.isNotEmpty()) { "Səbət boşdur" }
            require(paymentMethod != PaymentMethod.ONLINE_UNCONFIGURED) { "Onlayn ödəniş şlüzü hələ konfiqurasiya edilməyib" }
            cart.forEach { item ->
                require(item.product.isOrderable()) { "${item.product.name} hazırda satışda deyil və ya stokda yoxdur" }
                require(item.quantity in 1..item.product.stockQty.toInt()) {
                    "${item.product.name} üçün kifayət qədər stok yoxdur (qalıq: ${item.product.stockQty})"
                }
            }
            val subtotal = cart.sumOf { it.product.finalPrice() * it.quantity }
            val discount = if (coupon != null && coupon.activeCoupon && subtotal >= coupon.minOrderAzn) {
                (subtotal * coupon.discountPercent / 100.0).coerceAtMost(subtotal)
            } else 0.0
            val total = (subtotal - discount).coerceAtLeast(0.0)
            val orderNo = "RX-${UUID.randomUUID().toString().take(6).uppercase()}"
            val summary = cart.joinToString("; ") { "${it.quantity}x ${it.product.name} (${it.product.packageSize})" }.take(1000)
            val count = cart.sumOf { it.quantity.toLong() }.coerceAtLeast(1L)
            val structuredItems = cart.map { item ->
                mapOf(
                    "productId" to item.product.id,
                    "sku" to item.product.sku.take(64),
                    "name" to item.product.name.take(140),
                    "quantity" to item.quantity.toLong(),
                    "unitPriceAzn" to item.product.finalPrice()
                )
            }
            val timestampLabel = java.text.SimpleDateFormat("dd.MM.yyyy HH:mm", java.util.Locale.US).format(java.util.Date())

            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "orderNumber" to orderNo,
                "branchId" to branch.id.ifBlank { "branch_baku_main" },
                "branchName" to branch.name.take(120),
                "itemsSummary" to summary,
                "items" to structuredItems,
                "itemCount" to count,
                "subtotalAzn" to subtotal,
                "discountAzn" to discount,
                "bonusRedeemed" to 0.0,
                "totalAzn" to total,
                "paymentMethod" to paymentMethod.name,
                "paymentStatus" to "PENDING_AT_BRANCH",
                "pickupWindow" to pickupWindow.trim().take(80),
                "status" to "PENDING",
                "stockDeducted" to false,
                "statusHistory" to listOf("PENDING • $timestampLabel"),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (coupon != null && discount > 0) payload["couponCode"] = coupon.code.trim().uppercase().take(40)
            if (note.isNotBlank()) payload["note"] = note.trim().take(500)

            docRef.set(payload).await()
            Result.success(orderNo)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun cancelOrder(orderId: String): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId()
            db.collection("orders").document(orderId).update(
                mapOf("status" to "CANCELLED", "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateOrderStatus(orderId: String, newStatus: OrderStatus, paymentStatus: String? = null): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId()
            val updateMap = mutableMapOf<String, Any>(
                "status" to newStatus.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (paymentStatus != null) updateMap["paymentStatus"] = paymentStatus
            db.collection("orders").document(orderId).update(updateMap).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Service Bookings ---
    fun observeBookings(userId: String, isAdmin: Boolean): Flow<List<ServiceBooking>> = flow {
        val uid = requireUserId()
        val query = if (isAdmin) db.collection("serviceBookings") else db.collection("serviceBookings").whereEqualTo("userId", userId)
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(ServiceBooking::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(uid, OperationType.LIST, "serviceBookings")
        )
    }

    suspend fun createServiceBooking(
        userId: String,
        vehicle: Vehicle,
        branch: Branch,
        offering: ServiceOffering,
        date: String,
        time: String
    ): Result<Unit> {
        val docRef = db.collection("serviceBookings").document()
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Cross-user booking blocked" }
            val payload = mapOf(
                "userId" to uid,
                "vehicleId" to vehicle.id,
                "vehicleLabel" to vehicle.displayName().take(140),
                "branchId" to branch.id.ifBlank { "branch_baku_main" },
                "branchName" to branch.name.take(120),
                "serviceName" to offering.titleAz.take(120),
                "serviceCategory" to offering.category.take(60),
                "durationMinutes" to offering.durationMinutes,
                "priceAzn" to offering.priceAzn,
                "appointmentDate" to date.take(24),
                "appointmentTime" to time.take(16),
                "status" to "BOOKED",
                "mileageKm" to vehicle.lastMileageKm,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun cancelBooking(bookingId: String): Result<Unit> {
        val path = "serviceBookings/$bookingId"
        return try {
            requireUserId()
            db.collection("serviceBookings").document(bookingId).update(
                mapOf("status" to "CANCELLED", "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun workshopCompleteBooking(
        booking: ServiceBooking,
        newStatus: BookingStatus,
        mileageKm: Long,
        replacedOil: String,
        oilViscosity: String,
        oilQuantityLiters: Double,
        replacedFilters: String,
        technicianNotes: String,
        issueReceipt: Boolean
    ): Result<Unit> {
        val bookingRef = db.collection("serviceBookings").document(booking.id)
        return try {
            requireUserId()
            val updateMap = mapOf(
                "status" to newStatus.name,
                "mileageKm" to mileageKm.coerceIn(0L, 5000000L),
                "replacedOil" to replacedOil.trim().take(140),
                "oilViscosity" to oilViscosity.trim().take(24),
                "oilQuantityLiters" to oilQuantityLiters.coerceIn(0.0, 50.0),
                "replacedFilters" to replacedFilters.trim().take(240),
                "technicianNotes" to technicianNotes.trim().take(800),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (issueReceipt && newStatus == BookingStatus.COMPLETED) {
                val receiptRef = db.collection("serviceHistory").document()
                val receiptNo = "SRV-${UUID.randomUUID().toString().take(6).uppercase()}"
                val techName = auth.currentUser?.displayName?.take(120) ?: "RX Auto Usta"
                val batch = db.batch()
                batch.update(bookingRef, updateMap)
                batch.set(
                    receiptRef,
                    mapOf(
                        "userId" to booking.userId,
                        "vehicleId" to booking.vehicleId,
                        "vehicleLabel" to booking.vehicleLabel,
                        "bookingId" to booking.id,
                        "receiptNumber" to receiptNo,
                        "serviceDate" to booking.appointmentDate,
                        "mileageKm" to mileageKm.coerceIn(0L, 5000000L),
                        "oilBrand" to replacedOil.trim().take(120),
                        "oilViscosity" to oilViscosity.trim().take(24),
                        "oilQuantityLiters" to oilQuantityLiters.coerceIn(0.0, 50.0),
                        "filtersReplaced" to replacedFilters.trim().take(240),
                        "additionalServices" to booking.serviceName.take(400),
                        "technicianName" to techName,
                        "totalCostAzn" to booking.priceAzn,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()
            } else {
                bookingRef.update(updateMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, bookingRef.path)
            Result.failure(e)
        }
    }

    // --- Service Requests ---
    fun observeServiceRequests(userId: String, isAdmin: Boolean): Flow<List<ServiceRequest>> = flow {
        val uid = requireUserId()
        val query = if (isAdmin) db.collection("serviceRequests") else db.collection("serviceRequests").whereEqualTo("userId", userId)
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(ServiceRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(uid, OperationType.LIST, "serviceRequests")
        )
    }

    suspend fun createServiceRequest(
        userId: String,
        vehicleId: String,
        vehicleLabel: String,
        contactPhone: String,
        serviceType: String,
        description: String,
        preferredDate: String,
        preferredTime: String
    ): Result<Unit> {
        val docRef = db.collection("serviceRequests").document()
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Cross-user request blocked" }
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "vehicleLabel" to vehicleLabel.trim().take(140),
                "contactPhone" to contactPhone.trim().take(40),
                "serviceType" to serviceType.trim().take(120),
                "description" to description.trim().take(1000),
                "preferredDate" to preferredDate.trim().take(32),
                "preferredTime" to preferredTime.trim().take(32),
                "status" to "SUBMITTED",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (vehicleId.isNotBlank()) payload["vehicleId"] = vehicleId
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateRequestStatus(requestId: String, status: RequestStatus, staffNote: String): Result<Unit> {
        val path = "serviceRequests/$requestId"
        return try {
            requireUserId()
            db.collection("serviceRequests").document(requestId).update(
                mapOf(
                    "status" to status.name,
                    "staffNote" to staffNote.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Immutable Service History ---
    fun observeServiceHistory(userId: String, isAdmin: Boolean): Flow<List<ServiceHistoryRecord>> = flow {
        val uid = requireUserId()
        val query = if (isAdmin) db.collection("serviceHistory") else db.collection("serviceHistory").whereEqualTo("userId", userId)
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(ServiceHistoryRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(uid, OperationType.LIST, "serviceHistory")
        )
    }

    // --- Support Tickets ---
    fun observeTickets(userId: String, isAdmin: Boolean): Flow<List<SupportTicket>> = flow {
        val uid = requireUserId()
        val query = if (isAdmin) db.collection("supportTickets") else db.collection("supportTickets").whereEqualTo("userId", userId)
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(uid, OperationType.LIST, "supportTickets")
        )
    }

    suspend fun createTicket(userId: String, subject: String, referenceCode: String, message: String): Result<Unit> {
        val docRef = db.collection("supportTickets").document()
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Cross-user ticket blocked" }
            val email = auth.currentUser?.email ?: "user@rxauto.az"
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "userEmail" to email.take(180),
                "subject" to subject.trim().take(140),
                "message" to message.trim().take(1200),
                "status" to "OPEN",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (referenceCode.isNotBlank()) payload["referenceCode"] = referenceCode.trim().take(64)
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun adminReplyTicket(ticketId: String, reply: String, status: TicketStatus): Result<Unit> {
        val path = "supportTickets/$ticketId"
        return try {
            requireUserId()
            db.collection("supportTickets").document(ticketId).update(
                mapOf(
                    "staffReply" to reply.trim().take(1200),
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Admin Actions ---
    suspend fun adminInitializeCatalogAndBranch(): Result<Unit> {
        return try {
            requireUserId()
            val batch = db.batch()
            batch.set(db.collection("branches").document("branch_baku_main"), DefaultCatalogSeed.primaryBranchMap())
            DefaultCatalogSeed.starterProducts().forEach { (id, map) ->
                batch.set(db.collection("products").document(id), map)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "products/branches")
            Result.failure(e)
        }
    }

    suspend fun adminUpdateProductStock(productId: String, newStockQty: Long): Result<Unit> {
        val path = "products/$productId"
        return try {
            requireUserId()
            db.collection("products").document(productId).update(
                mapOf(
                    "stockQty" to newStockQty.coerceIn(0L, 100000L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminCreateCoupon(code: String, discountPercent: Double, minOrderAzn: Double): Result<Unit> {
        val cleanCode = code.trim().uppercase().replace(Regex("[^A-Z0-9_-]"), "")
        val docRef = db.collection("coupons").document("cpn_${cleanCode.lowercase()}")
        return try {
            requireUserId()
            require(cleanCode.length >= 3) { "Coupon code must be at least 3 chars" }
            docRef.set(
                mapOf(
                    "code" to cleanCode.take(32),
                    "discountPercent" to discountPercent.coerceIn(1.0, 90.0),
                    "minOrderAzn" to minOrderAzn.coerceAtLeast(0.0),
                    "activeCoupon" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    companion object {
        const val BOOTSTRAP_ADMIN_EMAIL = "rzayevnicat00@gmail.com"
    }
}
