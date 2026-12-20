package com.example.data

import android.os.Build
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
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class AdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Google authentication required.")

    private fun actorEmail(): String =
        auth.currentUser?.email?.trim().takeUnless { it.isNullOrBlank() } ?: "staff@rxauto.az"

    private fun deviceLabel(): String =
        "${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE})".take(160)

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
        if (user != null && user.isEmailVerified && user.email.equals(RxAutoRepository.BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)) {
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

    suspend fun logAccessAttempt(outcome: String, role: AdminRole) {
        val uid = auth.currentUser?.uid ?: return
        try {
            val payload = mapOf(
                "userId" to uid,
                "email" to actorEmail().take(180),
                "role" to role.name.take(40),
                "outcome" to outcome,
                "deviceInfo" to deviceLabel(),
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("adminAccessLogs").document().set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Do not crash navigation if telemetry fails.
        }
    }

    suspend fun appendAuditLog(
        role: AdminRole,
        action: String,
        targetCollection: String,
        targetId: String,
        summary: String
    ) {
        val uid = auth.currentUser?.uid ?: return
        if (!role.isStaff) return
        try {
            val payload = mapOf(
                "actorUid" to uid,
                "actorEmail" to actorEmail().take(180),
                "actorRole" to role.name.take(40),
                "action" to action.trim().take(80),
                "targetCollection" to targetCollection.trim().take(60),
                "targetId" to targetId.trim().take(128),
                "summary" to summary.trim().ifEmpty { action }.take(600),
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("auditLogs").document().set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Best-effort audit write after primary mutation.
        }
    }

    // --- Streams (strictly role-aligned before subscribing) ---
    fun observeCustomers(): Flow<List<UserProfile>> = flow {
        val uid = requireUid()
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(uid, OperationType.LIST, "users")
        )
    }

    fun observeAdminAccounts(): Flow<List<AdminAccount>> = flow {
        val uid = requireUid()
        emitAll(
            db.collection("admins")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AdminAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(uid, OperationType.LIST, "admins")
        )
    }

    fun observeAuditLogs(): Flow<List<AuditLogEntry>> = flow {
        val uid = requireUid()
        emitAll(
            db.collection("auditLogs")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AuditLogEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(uid, OperationType.LIST, "auditLogs")
        )
    }

    fun observeAccessLogs(): Flow<List<AdminAccessLog>> = flow {
        val uid = requireUid()
        emitAll(
            db.collection("adminAccessLogs")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AdminAccessLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(uid, OperationType.LIST, "adminAccessLogs")
        )
    }

    fun observeStockMovements(): Flow<List<StockMovement>> = flow {
        val uid = requireUid()
        emitAll(
            db.collection("stockMovements")
                .snapshots()
                .map { snap ->
                    snap.toObjects(StockMovement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(uid, OperationType.LIST, "stockMovements")
        )
    }

    fun observeCategories(): Flow<List<CustomCategory>> = flow {
        val uid = requireUid()
        emitAll(
            db.collection("categories")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CustomCategory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.nameAz }
                }
                .logAndRethrow(uid, OperationType.LIST, "categories")
        )
    }

    fun observeServiceOfferings(): Flow<List<EditableServiceOffering>> = flow {
        val uid = requireUid()
        emitAll(
            db.collection("serviceOfferings")
                .snapshots()
                .map { snap ->
                    snap.toObjects(EditableServiceOffering::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.titleAz }
                }
                .logAndRethrow(uid, OperationType.LIST, "serviceOfferings")
        )
    }

    fun observeCampaigns(): Flow<List<Campaign>> = flow {
        val uid = requireUid()
        emitAll(
            db.collection("campaigns")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Campaign::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(uid, OperationType.LIST, "campaigns")
        )
    }

    fun observeAllNotifications(): Flow<List<AppNotification>> = flow {
        val uid = requireUid()
        emitAll(
            db.collection("notifications")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(uid, OperationType.LIST, "notifications")
        )
    }

    fun observeProducts(): Flow<List<Product>> = flow {
        val uid = requireUid()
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

    fun observeOrders(): Flow<List<Order>> = flow {
        val uid = requireUid()
        emitAll(
            db.collection("orders")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(uid, OperationType.LIST, "orders")
        )
    }

    fun observeBookings(): Flow<List<ServiceBooking>> = flow {
        val uid = requireUid()
        emitAll(
            db.collection("serviceBookings")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ServiceBooking::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(uid, OperationType.LIST, "serviceBookings")
        )
    }

    fun observeServiceRequests(): Flow<List<ServiceRequest>> = flow {
        val uid = requireUid()
        emitAll(
            db.collection("serviceRequests")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ServiceRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(uid, OperationType.LIST, "serviceRequests")
        )
    }

    fun observeTickets(): Flow<List<SupportTicket>> = flow {
        val uid = requireUid()
        emitAll(
            db.collection("supportTickets")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(uid, OperationType.LIST, "supportTickets")
        )
    }

    fun observeCoupons(): Flow<List<Coupon>> = flow {
        val uid = requireUid()
        emitAll(
            db.collection("coupons")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Coupon::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(uid, OperationType.LIST, "coupons")
        )
    }

    // --- Product & Inventory Mutations ---
    suspend fun saveProduct(role: AdminRole, product: Product): Result<Unit> {
        val isNew = product.id.isBlank()
        val safeSku = product.sku.trim().uppercase().replace(Regex("[^A-Z0-9_\\-]"), "")
        val docRef = if (isNew) {
            db.collection("products").document()
        } else {
            db.collection("products").document(product.id)
        }
        return try {
            requireUid()
            require(product.name.trim().length >= 2) { "Məhsul adı ən azı 2 simvol olmalıdır" }
            require(product.brand.trim().isNotEmpty()) { "Marka daxil edilməlidir" }
            require(safeSku.length >= 2) { "SKU ən azı 2 simvol olmalıdır" }
            val price = product.priceAzn.coerceIn(0.0, 50000.0)
            val discount = product.discountAzn.coerceIn(0.0, price)
            val stock = product.stockQty.coerceIn(0L, 100000L)
            val threshold = product.lowStockThreshold.coerceIn(0L, 10000L)
            val payload = mutableMapOf<String, Any>(
                "name" to product.name.trim().take(140),
                "brand" to product.brand.trim().take(80),
                "sku" to safeSku.take(64),
                "category" to product.category.trim().ifEmpty { "ENGINE_OIL" }.take(60),
                "viscosity" to product.viscosity.trim().uppercase().take(24),
                "packageSize" to product.packageSize.trim().ifEmpty { "4L" }.take(40),
                "priceAzn" to price,
                "discountAzn" to discount,
                "stockQty" to stock,
                "lowStockThreshold" to threshold,
                "activeProduct" to product.activeProduct,
                "oemApprovals" to product.oemApprovals.trim().take(240),
                "aceaSpec" to product.aceaSpec.trim().take(60),
                "apiSpec" to product.apiSpec.trim().take(60),
                "recommendedLiters" to product.recommendedLiters.coerceIn(0.0, 50.0),
                "imageKey" to (if (product.imageKey == "filter") "filter" else "oil"),
                "description" to product.description.trim().ifEmpty { product.name.trim() }.take(1200),
                "warrantyInfo" to product.warrantyInfo.trim().take(240),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (product.barcode.isNotBlank()) payload["barcode"] = product.barcode.trim().take(64)
            if (isNew) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
                appendAuditLog(role, "CREATE_PRODUCT", "products", docRef.id, "${product.brand} ${product.name} ($safeSku)")
            } else {
                docRef.update(payload).await()
                appendAuditLog(role, "UPDATE_PRODUCT", "products", docRef.id, "${product.brand} ${product.name} ($safeSku)")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun setProductActive(role: AdminRole, product: Product, active: Boolean): Result<Unit> {
        val docRef = db.collection("products").document(product.id)
        return try {
            requireUid()
            docRef.update(
                mapOf(
                    "activeProduct" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            appendAuditLog(
                role,
                if (active) "ACTIVATE_PRODUCT" else "ARCHIVE_PRODUCT",
                "products",
                product.id,
                "${product.sku} ${product.name}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteProduct(role: AdminRole, product: Product): Result<Unit> {
        val docRef = db.collection("products").document(product.id)
        return try {
            requireUid()
            docRef.delete().await()
            appendAuditLog(role, "DELETE_PRODUCT", "products", product.id, "${product.sku} ${product.name}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun adjustStock(
        role: AdminRole,
        product: Product,
        movementType: String,
        deltaOrTargetQty: Long,
        note: String
    ): Result<Long> {
        val prodRef = db.collection("products").document(product.id)
        val movRef = db.collection("stockMovements").document()
        return try {
            requireUid()
            val prevQty = product.stockQty.coerceAtLeast(0L)
            val newQty = when (movementType) {
                "IN" -> (prevQty + deltaOrTargetQty.coerceAtLeast(0L)).coerceAtMost(100000L)
                "OUT" -> (prevQty - deltaOrTargetQty.coerceAtLeast(0L)).coerceAtLeast(0L)
                else -> deltaOrTargetQty.coerceIn(0L, 100000L)
            }
            val actualDelta = newQty - prevQty
            val batch = db.batch()
            batch.update(
                prodRef,
                mapOf(
                    "stockQty" to newQty,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val movement = mutableMapOf<String, Any>(
                "productId" to product.id,
                "productName" to product.name.take(140),
                "sku" to product.sku.take(64),
                "movementType" to (if (movementType in listOf("IN", "OUT", "ADJUST", "ARCHIVE")) movementType else "ADJUST"),
                "deltaQty" to actualDelta,
                "previousQty" to prevQty,
                "newQty" to newQty,
                "actorEmail" to actorEmail().take(180),
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (note.isNotBlank()) movement["note"] = note.trim().take(300)
            batch.set(movRef, movement)
            batch.commit().await()
            appendAuditLog(role, "STOCK_$movementType", "products", product.id, "${product.sku}: $prevQty -> $newQty ($note)")
            Result.success(newQty)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, prodRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveCategory(role: AdminRole, code: String, nameAz: String, nameEn: String, nameRu: String): Result<Unit> {
        val cleanCode = code.trim().uppercase().replace(Regex("[^A-Z0-9_]"), "_")
        val docRef = db.collection("categories").document("cat_${cleanCode.lowercase()}")
        return try {
            requireUid()
            require(cleanCode.length >= 2 && nameAz.trim().length >= 2) { "Kateqoriya kodu və adı tələb olunur" }
            val payload = mapOf(
                "code" to cleanCode.take(48),
                "nameAz" to nameAz.trim().take(80),
                "nameEn" to nameEn.trim().ifEmpty { nameAz.trim() }.take(80),
                "nameRu" to nameRu.trim().ifEmpty { nameAz.trim() }.take(80),
                "activeCategory" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            appendAuditLog(role, "CREATE_CATEGORY", "categories", docRef.id, "$cleanCode - $nameAz")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Catalog initialization ---
    suspend fun initializeCatalogAndBranch(role: AdminRole): Result<Unit> = try {
        requireUid()
        val batch = db.batch()
        batch.set(db.collection("branches").document("branch_baku_main"), DefaultCatalogSeed.primaryBranchMap())
        DefaultCatalogSeed.starterProducts().forEach { (id, map) ->
            batch.set(db.collection("products").document(id), map)
        }
        batch.commit().await()
        appendAuditLog(role, "INIT_CATALOG", "products", "batch", "Başlanğıc filial və məhsul kataloqu yaradıldı")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "products/branches")
        Result.failure(e)
    }

    // --- Orders ---
    suspend fun updateOrderStatus(
        role: AdminRole,
        order: Order,
        newStatus: OrderStatus,
        notifyCustomer: Boolean,
        customMessage: String? = null
    ): Result<Unit> {
        val docRef = db.collection("orders").document(order.id)
        return try {
            requireUid()
            val updateMap = mutableMapOf<String, Any>(
                "status" to newStatus.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (newStatus == OrderStatus.COLLECTED || newStatus == OrderStatus.COMPLETED) {
                updateMap["paymentStatus"] = "PAID_VERIFIED"
            }
            docRef.update(updateMap).await()
            appendAuditLog(role, "ORDER_STATUS_${newStatus.name}", "orders", order.id, "${order.orderNumber}: ${order.status} -> ${newStatus.name}")
            if (notifyCustomer && order.userId.isNotBlank()) {
                sendNotification(
                    role = role,
                    targetScope = "USER",
                    targetUserId = order.userId,
                    title = "Sifariş ${order.orderNumber}: ${newStatus.az}",
                    body = customMessage?.takeIf { it.isNotBlank() }
                        ?: "Sifarişinizin statusu yeniləndi: ${newStatus.az}. Filial: ${order.branchName}",
                    category = "ORDER",
                    referenceCode = order.orderNumber
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Service Management ---
    suspend fun updateBooking(
        role: AdminRole,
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
            requireUid()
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
                appendAuditLog(role, "COMPLETE_SERVICE_RECEIPT", "serviceBookings", booking.id, "${booking.vehicleLabel} -> $receiptNo")
            } else {
                bookingRef.update(updateMap).await()
                appendAuditLog(role, "BOOKING_${newStatus.name}", "serviceBookings", booking.id, "${booking.vehicleLabel} (${booking.serviceName})")
            }
            sendNotification(
                role = role,
                targetScope = "USER",
                targetUserId = booking.userId,
                title = "Servis: ${newStatus.az}",
                body = "${booking.vehicleLabel} — ${booking.serviceName} (${booking.appointmentDate} ${booking.appointmentTime})",
                category = "SERVICE",
                referenceCode = booking.id.take(12)
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, bookingRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateServiceRequest(role: AdminRole, req: ServiceRequest, status: RequestStatus, staffNote: String): Result<Unit> {
        val docRef = db.collection("serviceRequests").document(req.id)
        return try {
            requireUid()
            docRef.update(
                mapOf(
                    "status" to status.name,
                    "staffNote" to staffNote.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            appendAuditLog(role, "REQUEST_${status.name}", "serviceRequests", req.id, "${req.vehicleLabel}: ${req.serviceType}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveServiceOffering(role: AdminRole, offering: EditableServiceOffering): Result<Unit> {
        val isNew = offering.id.isBlank()
        val docRef = if (isNew) db.collection("serviceOfferings").document() else db.collection("serviceOfferings").document(offering.id)
        return try {
            requireUid()
            require(offering.titleAz.trim().length >= 2) { "Xidmət adı daxil edilməlidir" }
            val payload = mutableMapOf<String, Any>(
                "category" to offering.category.trim().ifEmpty { "OIL_CHANGE" }.take(60),
                "titleAz" to offering.titleAz.trim().take(120),
                "titleEn" to offering.titleEn.trim().ifEmpty { offering.titleAz.trim() }.take(120),
                "titleRu" to offering.titleRu.trim().ifEmpty { offering.titleAz.trim() }.take(120),
                "durationMinutes" to offering.durationMinutes.coerceIn(10L, 600L),
                "priceAzn" to offering.priceAzn.coerceIn(0.0, 20000.0),
                "activeService" to offering.activeService,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            } else {
                docRef.update(payload).await()
            }
            appendAuditLog(role, if (isNew) "CREATE_SERVICE" else "UPDATE_SERVICE", "serviceOfferings", docRef.id, offering.titleAz)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteServiceOffering(role: AdminRole, offering: EditableServiceOffering): Result<Unit> {
        val docRef = db.collection("serviceOfferings").document(offering.id)
        return try {
            requireUid()
            docRef.delete().await()
            appendAuditLog(role, "DELETE_SERVICE", "serviceOfferings", offering.id, offering.titleAz)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Customers (never touches passwords) ---
    suspend fun setCustomerActive(role: AdminRole, customer: UserProfile, active: Boolean): Result<Unit> {
        val docRef = db.collection("users").document(customer.id)
        return try {
            requireUid()
            docRef.update(
                mapOf(
                    "accountActive" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            appendAuditLog(
                role,
                if (active) "ACTIVATE_CUSTOMER" else "DEACTIVATE_CUSTOMER",
                "users",
                customer.id,
                "${customer.fullName} (${customer.email})"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Campaigns & Coupons ---
    suspend fun saveCampaign(role: AdminRole, campaign: Campaign): Result<Unit> {
        val isNew = campaign.id.isBlank()
        val docRef = if (isNew) db.collection("campaigns").document() else db.collection("campaigns").document(campaign.id)
        return try {
            requireUid()
            require(campaign.title.trim().length >= 2) { "Kampaniya başlığı daxil edilməlidir" }
            val payload = mutableMapOf<String, Any>(
                "title" to campaign.title.trim().take(120),
                "description" to campaign.description.trim().ifEmpty { campaign.title.trim() }.take(500),
                "discountPercent" to campaign.discountPercent.coerceIn(0.0, 95.0),
                "startDate" to campaign.startDate.trim().ifEmpty { "2026-12-20" }.take(32),
                "endDate" to campaign.endDate.trim().ifEmpty { "2027-01-31" }.take(32),
                "bannerText" to campaign.bannerText.trim().take(180),
                "activeCampaign" to campaign.activeCampaign,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            } else {
                docRef.update(payload).await()
            }
            appendAuditLog(role, if (isNew) "CREATE_CAMPAIGN" else "UPDATE_CAMPAIGN", "campaigns", docRef.id, campaign.title)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleCampaign(role: AdminRole, campaign: Campaign, active: Boolean): Result<Unit> {
        val docRef = db.collection("campaigns").document(campaign.id)
        return try {
            requireUid()
            docRef.update(
                mapOf(
                    "activeCampaign" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            appendAuditLog(role, if (active) "ENABLE_CAMPAIGN" else "DISABLE_CAMPAIGN", "campaigns", campaign.id, campaign.title)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun createCoupon(
        role: AdminRole,
        code: String,
        discountPercent: Double,
        minOrderAzn: Double,
        usageLimit: Long,
        expiresAt: String
    ): Result<Unit> {
        val cleanCode = code.trim().uppercase().replace(Regex("[^A-Z0-9_\\-]"), "")
        val docRef = db.collection("coupons").document("cpn_${cleanCode.lowercase()}")
        return try {
            requireUid()
            require(cleanCode.length >= 3) { "Kupon kodu ən azı 3 simvol olmalıdır" }
            val payload = mutableMapOf<String, Any>(
                "code" to cleanCode.take(32),
                "discountPercent" to discountPercent.coerceIn(1.0, 90.0),
                "minOrderAzn" to minOrderAzn.coerceIn(0.0, 10000.0),
                "usageLimit" to usageLimit.coerceIn(0L, 1000000L),
                "usedCount" to 0L,
                "activeCoupon" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (expiresAt.isNotBlank()) payload["expiresAt"] = expiresAt.trim().take(32)
            docRef.set(payload).await()
            appendAuditLog(role, "CREATE_COUPON", "coupons", docRef.id, "$cleanCode (${discountPercent.toInt()}%)")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleCoupon(role: AdminRole, coupon: Coupon, active: Boolean): Result<Unit> {
        val docRef = db.collection("coupons").document(coupon.id)
        return try {
            requireUid()
            docRef.update(mapOf("activeCoupon" to active, "updatedAt" to FieldValue.serverTimestamp())).await()
            appendAuditLog(role, if (active) "ENABLE_COUPON" else "DISABLE_COUPON", "coupons", coupon.id, coupon.code)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Notifications ---
    suspend fun sendNotification(
        role: AdminRole,
        targetScope: String,
        targetUserId: String,
        title: String,
        body: String,
        category: String,
        referenceCode: String = ""
    ): Result<Unit> {
        val docRef = db.collection("notifications").document()
        return try {
            requireUid()
            require(title.trim().length >= 2 && body.trim().length >= 2) { "Başlıq və mətn tələb olunur" }
            val scope = if (targetScope == "USER" && targetUserId.isNotBlank()) "USER" else "ALL"
            val cat = if (category in listOf("ORDER", "SERVICE", "CAMPAIGN", "SYSTEM")) category else "SYSTEM"
            val payload = mutableMapOf<String, Any>(
                "targetScope" to scope,
                "title" to title.trim().take(140),
                "body" to body.trim().take(800),
                "category" to cat,
                "sentByEmail" to actorEmail().take(180),
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (scope == "USER") payload["targetUserId"] = targetUserId.trim().take(128)
            if (referenceCode.isNotBlank()) payload["referenceCode"] = referenceCode.trim().take(64)
            docRef.set(payload).await()
            appendAuditLog(role, "SEND_NOTIFICATION", "notifications", docRef.id, "$scope: ${title.take(80)}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Support Tickets ---
    suspend fun replyTicket(role: AdminRole, ticket: SupportTicket, reply: String, status: TicketStatus): Result<Unit> {
        val docRef = db.collection("supportTickets").document(ticket.id)
        return try {
            requireUid()
            docRef.update(
                mapOf(
                    "staffReply" to reply.trim().take(1200),
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            appendAuditLog(role, "REPLY_TICKET", "supportTickets", ticket.id, ticket.subject)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Admin Staff RBAC (SUPER_ADMIN only) ---
    suspend fun saveAdminAccount(
        actorRole: AdminRole,
        targetUid: String,
        email: String,
        fullName: String,
        assignedRole: AdminRole,
        activeAdmin: Boolean,
        permissionsNote: String,
        isExisting: Boolean
    ): Result<Unit> {
        val cleanUid = targetUid.trim()
        val docRef = db.collection("admins").document(cleanUid.ifEmpty { "invalid" })
        return try {
            val actorUid = requireUid()
            check(actorRole.canManageStaff) { "Yalnız Super Admin heyət hesablarını idarə edə bilər" }
            require(cleanUid.matches(Regex("^[a-zA-Z0-9_\\-]{4,128}$"))) { "Etibarlı Firebase UID daxil edin" }
            require(assignedRole in AdminRole.assignableRoles) { "Etibarlı rol seçin" }
            require(email.trim().length >= 3 && fullName.trim().isNotEmpty()) { "Ad və e-poçt tələb olunur" }
            val payload = mutableMapOf<String, Any>(
                "userId" to cleanUid,
                "email" to email.trim().take(180),
                "fullName" to fullName.trim().take(120),
                "role" to assignedRole.name,
                "activeAdmin" to activeAdmin,
                "permissionsNote" to permissionsNote.trim().take(300),
                "grantedByUid" to actorUid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isExisting) {
                docRef.update(payload).await()
            } else {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            }
            appendAuditLog(actorRole, if (isExisting) "UPDATE_STAFF" else "CREATE_STAFF", "admins", cleanUid, "$email -> ${assignedRole.name} (active=$activeAdmin)")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isExisting) OperationType.UPDATE else OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }
}
