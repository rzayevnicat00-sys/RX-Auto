package com.example.data

import android.content.ContentResolver
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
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
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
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
    private val auth: FirebaseAuth = Firebase.auth,
    private val storage: FirebaseStorage = FirebaseStorage.getInstance(),
    private val contentResolver: ContentResolver? = null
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

    suspend fun resolveStaffAccess(uid: String, forceRefreshToken: Boolean = false): Pair<AdminRole, AdminPermissions> {
        val user = auth.currentUser
        if (user != null && user.isEmailVerified && user.email.equals(RxAutoRepository.BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)) {
            return AdminRole.SUPER_ADMIN to AdminPermissions.allGranted()
        }
        return try {
            // 1. Check real server-side Firebase Custom Claims first (handles revocation immediately).
            if (user != null) {
                try {
                    val claims = user.getIdToken(forceRefreshToken).await().claims
                    val claimActive = claims["activeAdmin"] as? Boolean
                    if (claimActive == false) {
                        return AdminRole.NONE to AdminPermissions()
                    }
                    if (claimActive == true) {
                        val claimRole = AdminRole.safeFrom(claims["role"] as? String)
                        if (claimRole.isStaff) {
                            @Suppress("UNCHECKED_CAST")
                            val claimPerms = claims["permissions"] as? Map<String, Any?>
                            return claimRole to AdminPermissions.fromMap(claimPerms, claimRole)
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Fall through to Firestore allowlist check when claims are not minted yet.
                }
            }
            // 2. Fallback to Firestore admins/{uid} allowlist document.
            val snap = db.collection("admins").document(uid).get().await()
            if (!snap.exists()) return AdminRole.NONE to AdminPermissions()
            val active = snap.getBoolean("activeAdmin") ?: false
            if (!active) return AdminRole.NONE to AdminPermissions()
            val role = AdminRole.safeFrom(snap.getString("role"))
            @Suppress("UNCHECKED_CAST")
            val permsMap = snap.get("permissions") as? Map<String, Any?>
            role to AdminPermissions.fromMap(permsMap, role)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            AdminRole.NONE to AdminPermissions()
        }
    }

    fun observeAdminDocChanges(uid: String): Flow<Long> = flow {
        requireUid()
        emitAll(
            db.collection("admins").document(uid)
                .snapshots()
                .map { snap -> snap.getTimestamp("updatedAt")?.seconds ?: 0L }
                .catch { error ->
                    if (error is CancellationException) throw error
                }
        )
    }

    suspend fun resolveStaffRole(uid: String): AdminRole = resolveStaffAccess(uid).first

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

    fun observeBrands(): Flow<List<Brand>> = flow {
        val uid = requireUid()
        emitAll(
            db.collection("brands")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Brand::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name }
                }
                .logAndRethrow(uid, OperationType.LIST, "brands")
        )
    }

    fun observeBranches(): Flow<List<Branch>> = flow {
        val uid = requireUid()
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

    fun observeSystemSettings(): Flow<SystemSettings?> = flow {
        val uid = requireUid()
        emitAll(
            db.collection("systemSettings").document("global")
                .snapshots()
                .map { it.toObject(SystemSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logAndRethrow(uid, OperationType.GET, "systemSettings/global")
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

    fun observeProductCosts(): Flow<Map<String, ProductCost>> = flow {
        val uid = requireUid()
        emitAll(
            db.collection("productCosts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ProductCost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .associateBy { it.productId.ifBlank { it.id } }
                }
                .logAndRethrow(uid, OperationType.LIST, "productCosts")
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

    suspend fun uploadProductImage(uri: Uri, skuHint: String): Result<String> =
        uploadStorageImage(uri, "products", skuHint)

    suspend fun uploadStorageImage(uri: Uri, folder: String, nameHint: String): Result<String> = try {
        requireUid()
        val safeFolder = folder.trim().lowercase().takeIf { it in listOf("products", "brands", "campaigns") } ?: "products"
        val maxBytes = if (safeFolder == "brands") 2L * 1024L * 1024L else 5L * 1024L * 1024L
        val allowedMimes = setOf("image/jpeg", "image/png", "image/webp")
        val mimeType = contentResolver?.getType(uri)?.lowercase() ?: "image/jpeg"
        require(mimeType in allowedMimes) {
            "Yalnız JPEG, PNG və ya WebP şəkil formatları qəbul edilir."
        }
        contentResolver?.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                    val fileSize = cursor.getLong(sizeIndex)
                    require(fileSize in 1 until maxBytes) {
                        "Fayl ölçüsü ${maxBytes / (1024 * 1024)} MB limitini aşır."
                    }
                }
            }
        }
        val ext = when (mimeType) {
            "image/png" -> "png"
            "image/webp" -> "webp"
            else -> "jpg"
        }
        val safeHint = nameHint.trim().uppercase().replace(Regex("[^A-Z0-9_\\-]"), "").ifEmpty { "ITEM" }.take(32)
        val path = "$safeFolder/${safeHint}_${UUID.randomUUID().toString().take(8)}.$ext"
        val ref = storage.reference.child(path)
        val metadata = StorageMetadata.Builder().setContentType(mimeType).build()
        ref.putFile(uri, metadata).await()
        val downloadUrl = ref.downloadUrl.await().toString()
        require(downloadUrl.startsWith("https://")) { "Təhlükəsiz HTTPS linki alınmadı" }
        Result.success(downloadUrl)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(Exception("Şəkil yükləmə xətası: ${e.localizedMessage ?: "Firebase Storage qaydalarını yoxlayın"}", e))
    }

    // --- Product & Inventory Mutations ---
    suspend fun saveProduct(
        role: AdminRole,
        product: Product,
        costPriceAzn: Double? = null,
        canWriteCost: Boolean = false
    ): Result<Unit> {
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
            val cleanImgUrl = product.imageUrl.trim()
            require(cleanImgUrl.isEmpty() || cleanImgUrl.startsWith("https://")) {
                "Şəkil linki yalnız təhlükəsiz HTTPS ünvanı ola bilər (Base64 qadağandır)"
            }
            val price = product.priceAzn.coerceIn(0.0, 50000.0)
            val discount = product.discountAzn.coerceIn(0.0, price)
            val stock = product.stockQty.coerceIn(0L, 100000L)
            val threshold = product.lowStockThreshold.coerceIn(0L, 10000L)
            val effectiveStatus = ProductStatus.deriveFromStock(
                product.productStatus, stock, threshold, product.activeProduct
            )
            val activeFlag = effectiveStatus != ProductStatus.ARCHIVED
            val branchStocks = product.branchStocks.toMutableMap()
            if (product.branchId.isNotBlank() && branchStocks.isEmpty()) {
                branchStocks[product.branchId.trim()] = stock
            }
            val payload = mutableMapOf<String, Any>(
                "name" to product.name.trim().take(140),
                "brand" to product.brand.trim().take(80),
                "sku" to safeSku.take(64),
                "oemNumber" to product.oemNumber.trim().take(80),
                "category" to product.category.trim().ifEmpty { "ENGINE_OIL" }.take(60),
                "viscosity" to product.viscosity.trim().uppercase().take(24),
                "packageSize" to product.packageSize.trim().ifEmpty { "4L" }.take(40),
                "priceAzn" to price,
                "discountAzn" to discount,
                "stockQty" to stock,
                "lowStockThreshold" to threshold,
                "activeProduct" to activeFlag,
                "productStatus" to effectiveStatus.name,
                "branchId" to product.branchId.trim().take(128),
                "branchName" to product.branchName.trim().take(120),
                "branchStocks" to branchStocks.filterKeys { it.isNotBlank() }.mapValues { it.value.coerceIn(0L, 100000L) },
                "oemApprovals" to product.oemApprovals.trim().take(240),
                "aceaSpec" to product.aceaSpec.trim().take(60),
                "apiSpec" to product.apiSpec.trim().take(60),
                "recommendedLiters" to product.recommendedLiters.coerceIn(0.0, 50.0),
                "imageKey" to (if (product.imageKey == "filter") "filter" else "oil"),
                "imageUrl" to cleanImgUrl.take(1024),
                "compatibleVehicles" to product.compatibleVehicles.trim().take(400),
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
            if (canWriteCost && costPriceAzn != null && costPriceAzn >= 0.0) {
                db.collection("productCosts").document(docRef.id).set(
                    mapOf(
                        "productId" to docRef.id,
                        "costPriceAzn" to costPriceAzn.coerceIn(0.0, 50000.0),
                        "updatedByEmail" to actorEmail().take(180),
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

    suspend fun setProductActive(role: AdminRole, product: Product, active: Boolean): Result<Unit> {
        val docRef = db.collection("products").document(product.id)
        return try {
            requireUid()
            val nextStatus = ProductStatus.deriveFromStock(
                currentStatusRaw = if (active) ProductStatus.ON_SALE.name else ProductStatus.ARCHIVED.name,
                stockQty = product.stockQty,
                threshold = product.lowStockThreshold,
                activeProduct = active
            )
            docRef.update(
                mapOf(
                    "activeProduct" to active,
                    "productStatus" to nextStatus.name,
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
        note: String,
        branchId: String = ""
    ): Result<Long> {
        val prodRef = db.collection("products").document(product.id)
        val movRef = db.collection("stockMovements").document()
        val email = actorEmail().take(180)
        return try {
            requireUid()
            val resultQty = db.runTransaction { tx ->
                val snap = tx.get(prodRef)
                check(snap.exists()) { "Məhsul tapılmadı" }
                val prevTotal = (snap.getLong("stockQty") ?: 0L).coerceAtLeast(0L)
                val threshold = (snap.getLong("lowStockThreshold") ?: 5L).coerceAtLeast(0L)
                val isActive = snap.getBoolean("activeProduct") ?: true
                val currentStatus = snap.getString("productStatus") ?: ProductStatus.ON_SALE.name
                val cleanBranchId = branchId.trim()

                @Suppress("UNCHECKED_CAST")
                val rawBranchStocks = snap.get("branchStocks") as? Map<String, Any?>
                val branchStocks = mutableMapOf<String, Long>()
                rawBranchStocks?.forEach { (k, v) ->
                    val num = (v as? Number)?.toLong()?.coerceIn(0L, 100000L)
                    if (k.isNotBlank() && num != null) branchStocks[k] = num
                }

                val newTotal: Long = if (cleanBranchId.isNotBlank()) {
                    val prevBranch = branchStocks[cleanBranchId] ?: if (branchStocks.isEmpty()) prevTotal else 0L
                    val nextBranch = when (movementType) {
                        "IN" -> (prevBranch + deltaOrTargetQty.coerceAtLeast(0L)).coerceAtMost(100000L)
                        "OUT" -> (prevBranch - deltaOrTargetQty.coerceAtLeast(0L)).coerceAtLeast(0L)
                        else -> deltaOrTargetQty.coerceIn(0L, 100000L)
                    }
                    branchStocks[cleanBranchId] = nextBranch
                    branchStocks.values.sum().coerceIn(0L, 100000L)
                } else {
                    when (movementType) {
                        "IN" -> (prevTotal + deltaOrTargetQty.coerceAtLeast(0L)).coerceAtMost(100000L)
                        "OUT" -> (prevTotal - deltaOrTargetQty.coerceAtLeast(0L)).coerceAtLeast(0L)
                        else -> deltaOrTargetQty.coerceIn(0L, 100000L)
                    }
                }
                val actualDelta = newTotal - prevTotal
                val nextStatus = ProductStatus.deriveFromStock(currentStatus, newTotal, threshold, isActive).name

                tx.update(
                    prodRef,
                    mapOf(
                        "stockQty" to newTotal,
                        "productStatus" to nextStatus,
                        "branchStocks" to branchStocks,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val safeType = if (movementType in listOf("IN", "OUT", "ADJUST", "SALE", "RETURN", "ARCHIVE")) movementType else "ADJUST"
                val movement = mutableMapOf<String, Any>(
                    "productId" to product.id,
                    "productName" to (snap.getString("name") ?: product.name).take(140),
                    "sku" to (snap.getString("sku") ?: product.sku).take(64),
                    "movementType" to safeType,
                    "deltaQty" to actualDelta,
                    "previousQty" to prevTotal,
                    "newQty" to newTotal,
                    "actorEmail" to email,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                if (cleanBranchId.isNotBlank()) movement["branchId"] = cleanBranchId.take(128)
                if (note.isNotBlank()) movement["note"] = note.trim().take(300)
                tx.set(movRef, movement)
                prevTotal to newTotal
            }.await()

            val branchSuffix = if (branchId.isNotBlank()) " [filial: $branchId]" else ""
            appendAuditLog(
                role,
                "STOCK_$movementType",
                "products",
                product.id,
                "${product.sku}: ${resultQty.first} -> ${resultQty.second}$branchSuffix ($note)"
            )
            Result.success(resultQty.second)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, prodRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveCategory(
        role: AdminRole,
        code: String,
        nameAz: String,
        nameEn: String,
        nameRu: String,
        existingId: String = "",
        activeCategory: Boolean = true,
        parentCode: String = ""
    ): Result<Unit> {
        val cleanCode = code.trim().uppercase().replace(Regex("[^A-Z0-9_]"), "_")
        val isNew = existingId.isBlank()
        val docRef = if (isNew) {
            db.collection("categories").document("cat_${cleanCode.lowercase()}")
        } else {
            db.collection("categories").document(existingId)
        }
        return try {
            requireUid()
            require(cleanCode.length >= 2 && nameAz.trim().length >= 2) { "Kateqoriya kodu və adı tələb olunur" }
            val cleanParent = parentCode.trim().uppercase().replace(Regex("[^A-Z0-9_]"), "_")
            val payload = mutableMapOf<String, Any>(
                "code" to cleanCode.take(48),
                "nameAz" to nameAz.trim().take(80),
                "nameEn" to nameEn.trim().ifEmpty { nameAz.trim() }.take(80),
                "nameRu" to nameRu.trim().ifEmpty { nameAz.trim() }.take(80),
                "parentCode" to cleanParent.take(48),
                "activeCategory" to activeCategory,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
                appendAuditLog(role, "CREATE_CATEGORY", "categories", docRef.id, "$cleanCode - $nameAz")
            } else {
                docRef.update(payload).await()
                appendAuditLog(role, "UPDATE_CATEGORY", "categories", docRef.id, "$cleanCode - $nameAz")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteCategory(role: AdminRole, category: CustomCategory): Result<Unit> {
        val docRef = db.collection("categories").document(category.id)
        return try {
            requireUid()
            docRef.delete().await()
            appendAuditLog(role, "DELETE_CATEGORY", "categories", category.id, "${category.code} - ${category.nameAz}")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Brands CRUD ---
    suspend fun saveBrand(role: AdminRole, brand: Brand): Result<Unit> {
        val isNew = brand.id.isBlank()
        val slug = brand.name.trim().lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifEmpty { "brand" }
        val docRef = if (isNew) db.collection("brands").document("brd_$slug") else db.collection("brands").document(brand.id)
        return try {
            requireUid()
            require(brand.name.trim().isNotEmpty()) { "Brend adı tələb olunur" }
            val cleanLogo = brand.logoUrl.trim()
            require(cleanLogo.isEmpty() || cleanLogo.startsWith("https://")) { "Loqo URL yalnız HTTPS ola bilər (Base64 qadağandır)" }
            val payload = mutableMapOf<String, Any>(
                "name" to brand.name.trim().take(80),
                "country" to brand.country.trim().take(80),
                "logoUrl" to cleanLogo.take(1024),
                "activeBrand" to brand.activeBrand,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
                appendAuditLog(role, "CREATE_BRAND", "brands", docRef.id, brand.name)
            } else {
                docRef.update(payload).await()
                appendAuditLog(role, "UPDATE_BRAND", "brands", docRef.id, brand.name)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteBrand(role: AdminRole, brand: Brand): Result<Unit> {
        val docRef = db.collection("brands").document(brand.id)
        return try {
            requireUid()
            docRef.delete().await()
            appendAuditLog(role, "DELETE_BRAND", "brands", brand.id, brand.name)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Branches CRUD (single branch active now, multi-branch ready) ---
    suspend fun saveBranch(role: AdminRole, branch: Branch): Result<Unit> {
        val isNew = branch.id.isBlank()
        val docRef = if (isNew) db.collection("branches").document() else db.collection("branches").document(branch.id)
        return try {
            requireUid()
            require(branch.name.trim().length >= 2) { "Filial adı ən azı 2 simvol olmalıdır" }
            require(branch.city.trim().length >= 2 && branch.address.trim().length >= 4) { "Şəhər və ünvan daxil edilməlidir" }
            require(branch.phone.trim().length >= 5) { "Telefon nömrəsi daxil edilməlidir" }
            val payload = mutableMapOf<String, Any>(
                "name" to branch.name.trim().take(120),
                "city" to branch.city.trim().take(80),
                "address" to branch.address.trim().take(240),
                "phone" to branch.phone.trim().take(40),
                "workingHours" to branch.workingHours.trim().ifEmpty { "09:00 – 20:00" }.take(120),
                "pickupInstructions" to branch.pickupInstructions.trim().ifEmpty { "Sifariş nömrənizi təhvil masasına təqdim edin." }.take(400),
                "serviceBayCount" to branch.serviceBayCount.coerceIn(1L, 50L),
                "activeBranch" to branch.activeBranch,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (branch.whatsapp.isNotBlank()) payload["whatsapp"] = branch.whatsapp.trim().take(40)
            if (isNew) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
                appendAuditLog(role, "CREATE_BRANCH", "branches", docRef.id, branch.name)
            } else {
                docRef.update(payload).await()
                appendAuditLog(role, "UPDATE_BRANCH", "branches", docRef.id, branch.name)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteBranch(role: AdminRole, branch: Branch): Result<Unit> {
        val docRef = db.collection("branches").document(branch.id)
        return try {
            requireUid()
            docRef.delete().await()
            appendAuditLog(role, "DELETE_BRANCH", "branches", branch.id, branch.name)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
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
        ProductCategory.entries.forEach { cat ->
            batch.set(
                db.collection("categories").document("cat_${cat.name.lowercase()}"),
                mapOf(
                    "code" to cat.name,
                    "nameAz" to cat.az,
                    "nameEn" to cat.en,
                    "nameRu" to cat.ru,
                    "activeCategory" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        listOf("Mobil 1", "Castrol", "Shell", "Liqui Moly", "Motul", "MANN-FILTER", "MAHLE", "FEBI", "ATE").forEach { bName ->
            val slug = bName.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
            batch.set(
                db.collection("brands").document("brd_$slug"),
                mapOf(
                    "name" to bName,
                    "country" to "",
                    "logoUrl" to "",
                    "activeBrand" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        DefaultServiceOfferings.forEach { s ->
            batch.set(
                db.collection("serviceOfferings").document(s.id),
                mapOf(
                    "category" to s.category,
                    "titleAz" to s.titleAz,
                    "titleEn" to s.titleEn,
                    "titleRu" to s.titleRu,
                    "durationMinutes" to s.durationMinutes,
                    "priceAzn" to s.priceAzn,
                    "activeService" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.commit().await()
        appendAuditLog(role, "INIT_CATALOG", "products", "batch", "Filial, kateqoriya, brend, məhsul və servis kataloqu başladıldı")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "products/branches")
        Result.failure(e)
    }

    suspend fun updateOrderPaymentStatus(role: AdminRole, order: Order, paymentStatus: String): Result<Unit> {
        val docRef = db.collection("orders").document(order.id)
        return try {
            requireUid()
            require(paymentStatus in listOf("PENDING_AT_BRANCH", "PAID_VERIFIED", "REFUNDED", "SETUP_REQUIRED")) {
                "Etibarsız ödəniş statusu"
            }
            docRef.update(
                mapOf(
                    "paymentStatus" to paymentStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            appendAuditLog(role, "PAYMENT_$paymentStatus", "orders", order.id, "${order.orderNumber}: ödəniş -> $paymentStatus")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Orders (with atomic Firestore stock deduction/restoration transaction) ---
    suspend fun updateOrderStatus(
        role: AdminRole,
        order: Order,
        newStatus: OrderStatus,
        notifyCustomer: Boolean,
        customMessage: String? = null
    ): Result<Unit> {
        val orderRef = db.collection("orders").document(order.id)
        val email = actorEmail().take(180)
        val stamp = java.text.SimpleDateFormat("dd.MM.yyyy HH:mm", java.util.Locale.US).format(java.util.Date())
        val deductStatuses = setOf(
            OrderStatus.CONFIRMED,
            OrderStatus.PREPARING,
            OrderStatus.DELIVERING,
            OrderStatus.READY_FOR_PICKUP,
            OrderStatus.COMPLETED,
            OrderStatus.COLLECTED
        )
        val restoreStatuses = setOf(OrderStatus.CANCELLED, OrderStatus.REFUNDED)
        return try {
            requireUid()
            val stockNote = db.runTransaction { tx ->
                val orderSnap = tx.get(orderRef)
                check(orderSnap.exists()) { "Sifariş tapılmadı" }
                val alreadyDeducted = orderSnap.getBoolean("stockDeducted") ?: false
                val branchId = orderSnap.getString("branchId").orEmpty()
                val orderNo = orderSnap.getString("orderNumber") ?: order.orderNumber

                @Suppress("UNCHECKED_CAST")
                val rawItems = orderSnap.get("items") as? List<Map<String, Any?>> ?: emptyList()
                val lineItems = rawItems.mapNotNull { m ->
                    val pid = (m["productId"] as? String)?.trim().orEmpty()
                    val qty = (m["quantity"] as? Number)?.toLong()?.coerceAtLeast(1L) ?: 0L
                    if (pid.isNotEmpty() && qty > 0L) Triple(pid, qty, (m["name"] as? String).orEmpty()) else null
                }

                val shouldDeduct = newStatus in deductStatuses && !alreadyDeducted && lineItems.isNotEmpty()
                val shouldRestore = newStatus in restoreStatuses && alreadyDeducted && lineItems.isNotEmpty()

                // Firestore transaction rule: ALL reads MUST precede writes.
                val prodSnaps = if (shouldDeduct || shouldRestore) {
                    lineItems.map { it.first }.distinct().associateWith { pid ->
                        tx.get(db.collection("products").document(pid))
                    }
                } else emptyMap()

                var nextDeducted = alreadyDeducted
                var txSummary = ""

                if (shouldDeduct) {
                    val qtyByProd = lineItems.groupBy { it.first }.mapValues { e -> e.value.sumOf { it.second } }
                    qtyByProd.forEach { (pid, qty) ->
                        val pSnap = prodSnaps[pid]
                        if (pSnap != null && pSnap.exists()) {
                            val prev = (pSnap.getLong("stockQty") ?: 0L).coerceAtLeast(0L)
                            val pName = pSnap.getString("name") ?: pid
                            check(prev >= qty) { "$pName üçün kifayət qədər stok yoxdur (qalıq: $prev, tələb: $qty)" }
                            val next = prev - qty
                            val threshold = (pSnap.getLong("lowStockThreshold") ?: 5L).coerceAtLeast(0L)
                            val active = pSnap.getBoolean("activeProduct") ?: true
                            val curStatus = pSnap.getString("productStatus") ?: ProductStatus.ON_SALE.name
                            @Suppress("UNCHECKED_CAST")
                            val rawBs = pSnap.get("branchStocks") as? Map<String, Any?>
                            val bs = mutableMapOf<String, Long>()
                            rawBs?.forEach { (k, v) ->
                                (v as? Number)?.toLong()?.let { bs[k] = it.coerceIn(0L, 100000L) }
                            }
                            if (branchId.isNotBlank() && bs.containsKey(branchId)) {
                                bs[branchId] = (bs[branchId]!! - qty).coerceAtLeast(0L)
                            }
                            tx.update(
                                db.collection("products").document(pid),
                                mapOf(
                                    "stockQty" to next,
                                    "productStatus" to ProductStatus.deriveFromStock(curStatus, next, threshold, active).name,
                                    "branchStocks" to bs,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                            val movRef = db.collection("stockMovements").document()
                            val mov = mutableMapOf<String, Any>(
                                "productId" to pid,
                                "productName" to pName.take(140),
                                "sku" to (pSnap.getString("sku") ?: "SKU").take(64),
                                "movementType" to "SALE",
                                "deltaQty" to -qty,
                                "previousQty" to prev,
                                "newQty" to next,
                                "note" to "Sifariş təsdiqi: $orderNo",
                                "actorEmail" to email,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                            if (branchId.isNotBlank()) mov["branchId"] = branchId.take(128)
                            tx.set(movRef, mov)
                        }
                    }
                    nextDeducted = true
                    txSummary = " [stok çıxıldı]"
                } else if (shouldRestore) {
                    val qtyByProd = lineItems.groupBy { it.first }.mapValues { e -> e.value.sumOf { it.second } }
                    qtyByProd.forEach { (pid, qty) ->
                        val pSnap = prodSnaps[pid]
                        if (pSnap != null && pSnap.exists()) {
                            val prev = (pSnap.getLong("stockQty") ?: 0L).coerceAtLeast(0L)
                            val next = (prev + qty).coerceAtMost(100000L)
                            val pName = pSnap.getString("name") ?: pid
                            val threshold = (pSnap.getLong("lowStockThreshold") ?: 5L).coerceAtLeast(0L)
                            val active = pSnap.getBoolean("activeProduct") ?: true
                            val curStatus = pSnap.getString("productStatus") ?: ProductStatus.ON_SALE.name
                            @Suppress("UNCHECKED_CAST")
                            val rawBs = pSnap.get("branchStocks") as? Map<String, Any?>
                            val bs = mutableMapOf<String, Long>()
                            rawBs?.forEach { (k, v) ->
                                (v as? Number)?.toLong()?.let { bs[k] = it.coerceIn(0L, 100000L) }
                            }
                            if (branchId.isNotBlank() && bs.containsKey(branchId)) {
                                bs[branchId] = (bs[branchId]!! + qty).coerceAtMost(100000L)
                            }
                            tx.update(
                                db.collection("products").document(pid),
                                mapOf(
                                    "stockQty" to next,
                                    "productStatus" to ProductStatus.deriveFromStock(curStatus, next, threshold, active).name,
                                    "branchStocks" to bs,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                            val movRef = db.collection("stockMovements").document()
                            val mov = mutableMapOf<String, Any>(
                                "productId" to pid,
                                "productName" to pName.take(140),
                                "sku" to (pSnap.getString("sku") ?: "SKU").take(64),
                                "movementType" to "RETURN",
                                "deltaQty" to qty,
                                "previousQty" to prev,
                                "newQty" to next,
                                "note" to "Sifariş ləğvi/qaytarma: $orderNo",
                                "actorEmail" to email,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                            if (branchId.isNotBlank()) mov["branchId"] = branchId.take(128)
                            tx.set(movRef, mov)
                        }
                    }
                    nextDeducted = false
                    txSummary = " [stok qaytarıldı]"
                }

                @Suppress("UNCHECKED_CAST")
                val prevHistory = (orderSnap.get("statusHistory") as? List<String>).orEmpty()
                val newHistory = (prevHistory + "${newStatus.az} • $stamp • $email").takeLast(50)

                val updateMap = mutableMapOf<String, Any>(
                    "status" to newStatus.name,
                    "stockDeducted" to nextDeducted,
                    "statusHistory" to newHistory,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (newStatus == OrderStatus.COLLECTED || newStatus == OrderStatus.COMPLETED) {
                    updateMap["paymentStatus"] = "PAID_VERIFIED"
                }
                tx.update(orderRef, updateMap)
                txSummary
            }.await()

            appendAuditLog(role, "ORDER_STATUS_${newStatus.name}", "orders", order.id, "${order.orderNumber}: ${order.status} -> ${newStatus.name}$stockNote")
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
            handleFirestoreError(e, OperationType.UPDATE, orderRef.path)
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
        issueReceipt: Boolean,
        assignedStaffUid: String = booking.assignedStaffUid,
        assignedStaffName: String = booking.assignedStaffName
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
                "assignedStaffUid" to assignedStaffUid.trim().take(128),
                "assignedStaffName" to assignedStaffName.trim().take(120),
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

    suspend fun updateServiceRequest(
        role: AdminRole,
        req: ServiceRequest,
        status: RequestStatus,
        staffNote: String,
        assignedStaffUid: String = req.assignedStaffUid,
        assignedStaffName: String = req.assignedStaffName
    ): Result<Unit> {
        val docRef = db.collection("serviceRequests").document(req.id)
        return try {
            requireUid()
            docRef.update(
                mapOf(
                    "status" to status.name,
                    "staffNote" to staffNote.trim().take(500),
                    "assignedStaffUid" to assignedStaffUid.trim().take(128),
                    "assignedStaffName" to assignedStaffName.trim().take(120),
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
            val cleanImg = campaign.imageUrl.trim()
            require(cleanImg.isEmpty() || cleanImg.startsWith("https://")) { "Banner şəkli yalnız HTTPS URL ola bilər" }
            val payload = mutableMapOf<String, Any>(
                "title" to campaign.title.trim().take(120),
                "description" to campaign.description.trim().ifEmpty { campaign.title.trim() }.take(500),
                "discountPercent" to campaign.discountPercent.coerceIn(0.0, 95.0),
                "startDate" to campaign.startDate.trim().ifEmpty { "2026-12-20" }.take(32),
                "endDate" to campaign.endDate.trim().ifEmpty { "2027-01-31" }.take(32),
                "bannerText" to campaign.bannerText.trim().take(180),
                "imageUrl" to cleanImg.take(1024),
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

    suspend fun deleteCampaign(role: AdminRole, campaign: Campaign): Result<Unit> {
        val docRef = db.collection("campaigns").document(campaign.id)
        return try {
            requireUid()
            docRef.delete().await()
            appendAuditLog(role, "DELETE_CAMPAIGN", "campaigns", campaign.id, campaign.title)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteCoupon(role: AdminRole, coupon: Coupon): Result<Unit> {
        val docRef = db.collection("coupons").document(coupon.id)
        return try {
            requireUid()
            docRef.delete().await()
            appendAuditLog(role, "DELETE_COUPON", "coupons", coupon.id, coupon.code)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveSystemSettings(role: AdminRole, settings: SystemSettings): Result<Unit> {
        val docRef = db.collection("systemSettings").document("global")
        return try {
            requireUid()
            check(role.canManageSettings) { "Yalnız Administrator sistem parametrlərini dəyişə bilər" }
            require(settings.businessName.trim().length >= 2) { "Biznes adı ən azı 2 simvol olmalıdır" }
            val snap = docRef.get().await()
            val cleanUpdateUrl = settings.updateUrl.trim().take(500)
            require(cleanUpdateUrl.isEmpty() || cleanUpdateUrl.startsWith("https://")) {
                "Yeniləmə linki yalnız təhlükəsiz https:// formatında olmalıdır"
            }
            val payload = mutableMapOf<String, Any>(
                "businessName" to settings.businessName.trim().take(120),
                "supportEmail" to settings.supportEmail.trim().take(180),
                "supportPhone" to settings.supportPhone.trim().take(40),
                "whatsappNumber" to settings.whatsappNumber.trim().take(40),
                "currencyLabel" to settings.currencyLabel.trim().ifEmpty { "AZN" }.take(16),
                "bonusEarnPercent" to settings.bonusEarnPercent.coerceIn(0.0, 50.0),
                "minOrderForBonusAzn" to settings.minOrderForBonusAzn.coerceIn(0.0, 10000.0),
                "maintenanceMode" to settings.maintenanceMode,
                "branchPickupNotice" to settings.branchPickupNotice.trim().take(400),
                "announcementBannerText" to settings.announcementBannerText.trim().take(240),
                "paymentOnlineEnabled" to settings.paymentOnlineEnabled,
                "latestVersionCode" to settings.latestVersionCode.coerceIn(0L, 1_000_000L),
                "latestVersionName" to settings.latestVersionName.trim().take(40),
                "updateUrl" to cleanUpdateUrl,
                "updateNotes" to settings.updateNotes.trim().take(500),
                "forceUpdate" to settings.forceUpdate,
                "updatedByEmail" to actorEmail().take(180),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!snap.exists()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            } else {
                docRef.update(payload).await()
            }
            appendAuditLog(role, "UPDATE_SYSTEM_SETTINGS", "systemSettings", "global", settings.businessName)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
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
        permissions: AdminPermissions,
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
            if (email.trim().equals(RxAutoRepository.BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true) && (!activeAdmin || assignedRole != AdminRole.SUPER_ADMIN)) {
                error("Əsas Super Admin hesabını deaktiv etmək və ya rolunu endirmək qadağandır")
            }
            val effectivePerms = if (assignedRole == AdminRole.SUPER_ADMIN) AdminPermissions.allGranted() else permissions
            val payload = mutableMapOf<String, Any>(
                "userId" to cleanUid,
                "email" to email.trim().take(180),
                "fullName" to fullName.trim().take(120),
                "role" to assignedRole.name,
                "activeAdmin" to activeAdmin,
                "permissionsNote" to permissionsNote.trim().take(300),
                "permissions" to effectivePerms.toMap(),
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
