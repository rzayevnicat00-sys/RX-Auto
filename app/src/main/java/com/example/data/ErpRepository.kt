package com.example.data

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

class ErpRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Google authentication required.")

    private fun actorEmail(): String =
        auth.currentUser?.email?.trim().takeUnless { it.isNullOrBlank() } ?: "user@rxauto.az"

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

    // --- 1. Oil Change Maintenance Reminders (Customer-scoped) ---
    fun observeMaintenanceReminders(userId: String): Flow<List<MaintenanceReminder>> = flow {
        val uid = requireUid()
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("users").document(userId).collection("maintenanceReminders")
                .snapshots()
                .map { snap ->
                    snap.toObjects(MaintenanceReminder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(uid, OperationType.LIST, "users/$userId/maintenanceReminders")
        )
    }

    suspend fun saveMaintenanceReminder(reminder: MaintenanceReminder): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val isNew = reminder.id.isBlank()
        val ref = if (isNew) {
            db.collection("users").document(uid).collection("maintenanceReminders").document()
        } else {
            db.collection("users").document(uid).collection("maintenanceReminders").document(reminder.id)
        }
        return try {
            require(reminder.vehicleLabel.trim().length >= 2) { "Avtomobil seçilməlidir" }
            require(reminder.intervalKm in 1000L..50000L) { "İnterval 1000 – 50000 km aralığında olmalıdır" }
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "vehicleId" to reminder.vehicleId.trim().take(128),
                "vehicleLabel" to reminder.vehicleLabel.trim().take(140),
                "lastOilChangeDate" to reminder.lastOilChangeDate.trim().take(32),
                "lastOilChangeMileageKm" to reminder.lastOilChangeMileageKm.coerceAtLeast(0L),
                "intervalKm" to reminder.intervalKm,
                "currentMileageKm" to reminder.currentMileageKm.coerceAtLeast(0L),
                "oilSpecUsed" to reminder.oilSpecUsed.trim().take(120),
                "notes" to reminder.notes.trim().take(400),
                "reminderEnabled" to reminder.reminderEnabled,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload).await()
            } else {
                ref.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteMaintenanceReminder(reminderId: String): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val ref = db.collection("users").document(uid).collection("maintenanceReminders").document(reminderId)
        return try {
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    // --- 2. Product Authenticity Check (QR / Serial) ---
    suspend fun verifyAuthenticityCode(rawCode: String): Result<AuthenticityRecord?> {
        val normalized = rawCode.trim().uppercase().replace(Regex("[^A-Z0-9_\\-]"), "")
        return try {
            requireUid()
            require(normalized.length in 4..128) { "QR / seriya kodu 4–128 simvol olmalıdır." }
            val ref = db.collection("authenticityRecords").document(normalized)
            val snap = ref.get().await()
            if (!snap.exists()) {
                return Result.success(null)
            }
            val record = snap.toObject(AuthenticityRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            try {
                ref.update(
                    mapOf(
                        "verificationCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } catch (_: Exception) {
                // Read verification result even if counter increment fails.
            }
            Result.success(record?.copy(verificationCount = (record.verificationCount) + 1L))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "authenticityRecords/$normalized")
            Result.failure(e)
        }
    }

    fun observeAuthenticityRecords(): Flow<List<AuthenticityRecord>> = flow {
        val uid = requireUid()
        emitAll(
            db.collection("authenticityRecords")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AuthenticityRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(uid, OperationType.LIST, "authenticityRecords")
        )
    }

    suspend fun saveAuthenticityRecord(record: AuthenticityRecord): Result<Unit> {
        val code = record.serialCode.trim().uppercase().replace(Regex("[^A-Z0-9_\\-]"), "")
        val ref = db.collection("authenticityRecords").document(code.ifEmpty { "invalid" })
        return try {
            requireUid()
            require(code.length in 4..128) { "Seriya / QR kodu 4–128 simvol olmalıdır" }
            require(record.productName.trim().length >= 2) { "Məhsul adı tələb olunur" }
            require(record.supplierName.trim().length >= 2) { "Rəsmi təchizatçı adı tələb olunur" }
            val existing = ref.get().await().exists()
            val payload = mutableMapOf<String, Any>(
                "serialCode" to code,
                "productSku" to record.productSku.trim().uppercase().take(64),
                "productName" to record.productName.trim().take(140),
                "brand" to record.brand.trim().take(80),
                "batchNumber" to record.batchNumber.trim().take(64),
                "supplierName" to record.supplierName.trim().take(120),
                "manufactureDate" to record.manufactureDate.trim().take(32),
                "originCountry" to record.originCountry.trim().take(80),
                "verifiedAuthentic" to record.verifiedAuthentic,
                "verificationCount" to if (existing) record.verificationCount else 0L,
                "createdByEmail" to actorEmail().take(180),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!existing) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload).await()
            } else {
                ref.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    // --- 3. Suppliers ---
    fun observeSuppliers(): Flow<List<Supplier>> = flow {
        val uid = requireUid()
        emitAll(
            db.collection("suppliers")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Supplier::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name }
                }
                .logAndRethrow(uid, OperationType.LIST, "suppliers")
        )
    }

    suspend fun saveSupplier(supplier: Supplier): Result<Unit> {
        val isNew = supplier.id.isBlank()
        val ref = if (isNew) db.collection("suppliers").document() else db.collection("suppliers").document(supplier.id)
        return try {
            requireUid()
            require(supplier.name.trim().length >= 2) { "Təchizatçı adı ən azı 2 simvol olmalıdır" }
            val payload = mutableMapOf<String, Any>(
                "name" to supplier.name.trim().take(120),
                "contactPerson" to supplier.contactPerson.trim().take(100),
                "phone" to supplier.phone.trim().take(40),
                "email" to supplier.email.trim().take(160),
                "brandsSupplied" to supplier.brandsSupplied.trim().take(240),
                "paymentTerms" to supplier.paymentTerms.trim().take(160),
                "activeSupplier" to supplier.activeSupplier,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload).await()
            } else {
                ref.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    // --- 4. Goods Receipts (Atomic stock IN + cost price update) ---
    fun observeGoodsReceipts(): Flow<List<GoodsReceipt>> = flow {
        val uid = requireUid()
        emitAll(
            db.collection("goodsReceipts")
                .snapshots()
                .map { snap ->
                    snap.toObjects(GoodsReceipt::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(uid, OperationType.LIST, "goodsReceipts")
        )
    }

    suspend fun createGoodsReceiptAtomic(
        supplier: Supplier,
        branch: Branch,
        product: Product,
        quantity: Long,
        unitCostAzn: Double,
        invoiceRef: String,
        note: String,
        updateCostPrice: Boolean
    ): Result<Unit> {
        val receiptRef = db.collection("goodsReceipts").document()
        val productRef = db.collection("products").document(product.id)
        val movementRef = db.collection("stockMovements").document()
        val costRef = db.collection("productCosts").document(product.id)
        val receiptNum = "GR-${UUID.randomUUID().toString().take(6).uppercase()}"
        return try {
            requireUid()
            require(quantity in 1L..100000L) { "Miqdar 1-dən böyük olmalıdır" }
            require(unitCostAzn >= 0.0) { "Alış qiyməti mənfi ola bilməz" }
            val email = actorEmail().take(180)
            db.runTransaction { tx ->
                val prodSnap = tx.get(productRef)
                if (!prodSnap.exists()) throw IllegalStateException("Məhsul tapılmadı")
                val prevQty = prodSnap.getLong("stockQty") ?: 0L
                val threshold = prodSnap.getLong("lowStockThreshold") ?: 5L
                val active = prodSnap.getBoolean("activeProduct") ?: true
                val statusRaw = prodSnap.getString("productStatus") ?: "ON_SALE"
                @Suppress("UNCHECKED_CAST")
                val branchStocks = (prodSnap.get("branchStocks") as? Map<String, Any?>)
                    ?.mapValues { (it.value as? Number)?.toLong() ?: 0L }
                    ?.toMutableMap()
                    ?: mutableMapOf()
                val branchPrev = branchStocks[branch.id] ?: 0L
                branchStocks[branch.id] = branchPrev + quantity
                val newQty = prevQty + quantity
                val derived = ProductStatus.deriveFromStock(statusRaw, newQty, threshold, active).name

                tx.update(
                    productRef,
                    mapOf(
                        "stockQty" to newQty,
                        "branchStocks" to branchStocks,
                        "productStatus" to derived,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    receiptRef,
                    mapOf(
                        "receiptNumber" to receiptNum,
                        "supplierId" to supplier.id,
                        "supplierName" to supplier.name.take(120),
                        "branchId" to branch.id,
                        "branchName" to branch.name.take(120),
                        "productId" to product.id,
                        "productName" to product.name.take(140),
                        "sku" to product.sku.take(64),
                        "quantity" to quantity,
                        "unitCostAzn" to unitCostAzn,
                        "totalCostAzn" to (unitCostAzn * quantity),
                        "invoiceRef" to invoiceRef.trim().take(80),
                        "note" to note.trim().take(300),
                        "actorEmail" to email,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    movementRef,
                    mapOf(
                        "productId" to product.id,
                        "productName" to product.name.take(140),
                        "sku" to product.sku.take(64),
                        "branchId" to branch.id,
                        "movementType" to "IN",
                        "deltaQty" to quantity,
                        "previousQty" to prevQty,
                        "newQty" to newQty,
                        "note" to "Mal qəbulu $receiptNum (${supplier.name})".take(300),
                        "actorEmail" to email,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                if (updateCostPrice && unitCostAzn > 0.0) {
                    tx.set(
                        costRef,
                        mapOf(
                            "productId" to product.id,
                            "costPriceAzn" to unitCostAzn,
                            "updatedByEmail" to email,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, receiptRef.path)
            Result.failure(e)
        }
    }

    // --- 5. Purchase Orders ---
    fun observePurchaseOrders(): Flow<List<PurchaseOrder>> = flow {
        val uid = requireUid()
        emitAll(
            db.collection("purchaseOrders")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PurchaseOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(uid, OperationType.LIST, "purchaseOrders")
        )
    }

    suspend fun savePurchaseOrder(po: PurchaseOrder): Result<Unit> {
        val isNew = po.id.isBlank()
        val ref = if (isNew) db.collection("purchaseOrders").document() else db.collection("purchaseOrders").document(po.id)
        val poNum = po.poNumber.ifBlank { "PO-${UUID.randomUUID().toString().take(6).uppercase()}" }
        return try {
            requireUid()
            require(po.supplierName.trim().length >= 2) { "Təchizatçı seçilməlidir" }
            require(po.itemsSummary.trim().length >= 2) { "Sifariş məzmunu daxil edilməlidir" }
            val payload = mutableMapOf<String, Any>(
                "poNumber" to poNum,
                "supplierId" to po.supplierId.trim().take(128),
                "supplierName" to po.supplierName.trim().take(120),
                "branchId" to po.branchId.trim().take(128),
                "branchName" to po.branchName.trim().take(120),
                "itemsSummary" to po.itemsSummary.trim().take(800),
                "totalCostAzn" to po.totalCostAzn.coerceAtLeast(0.0),
                "expectedDate" to po.expectedDate.trim().take(32),
                "status" to po.status,
                "note" to po.note.trim().take(300),
                "actorEmail" to actorEmail().take(180),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload).await()
            } else {
                ref.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun updatePurchaseOrderStatus(poId: String, status: String): Result<Unit> = try {
        requireUid()
        db.collection("purchaseOrders").document(poId)
            .update(mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp()))
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "purchaseOrders/$poId")
        Result.failure(e)
    }

    // --- 6. Branch Transfers (Atomic move between branchStocks) ---
    fun observeBranchTransfers(): Flow<List<BranchTransfer>> = flow {
        val uid = requireUid()
        emitAll(
            db.collection("branchTransfers")
                .snapshots()
                .map { snap ->
                    snap.toObjects(BranchTransfer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(uid, OperationType.LIST, "branchTransfers")
        )
    }

    suspend fun createBranchTransferAtomic(
        product: Product,
        fromBranch: Branch,
        toBranch: Branch,
        quantity: Long,
        note: String
    ): Result<Unit> {
        val transferRef = db.collection("branchTransfers").document()
        val productRef = db.collection("products").document(product.id)
        val movementRef = db.collection("stockMovements").document()
        val trNum = "TR-${UUID.randomUUID().toString().take(6).uppercase()}"
        return try {
            requireUid()
            require(fromBranch.id != toBranch.id) { "Mənbə və hədəf filial fərqli olmalıdır" }
            require(quantity in 1L..100000L) { "Transfer miqdarı 1-dən böyük olmalıdır" }
            val email = actorEmail().take(180)
            db.runTransaction { tx ->
                val prodSnap = tx.get(productRef)
                if (!prodSnap.exists()) throw IllegalStateException("Məhsul tapılmadı")
                val totalStock = prodSnap.getLong("stockQty") ?: 0L
                @Suppress("UNCHECKED_CAST")
                val branchStocks = (prodSnap.get("branchStocks") as? Map<String, Any?>)
                    ?.mapValues { (it.value as? Number)?.toLong() ?: 0L }
                    ?.toMutableMap()
                    ?: mutableMapOf()
                val sourceQty = branchStocks[fromBranch.id] ?: totalStock
                if (sourceQty < quantity) {
                    throw IllegalStateException("Mənbə filialda (${fromBranch.name}) yetərli stok yoxdur: $sourceQty ədəd")
                }
                branchStocks[fromBranch.id] = sourceQty - quantity
                branchStocks[toBranch.id] = (branchStocks[toBranch.id] ?: 0L) + quantity

                tx.update(
                    productRef,
                    mapOf(
                        "branchStocks" to branchStocks,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    transferRef,
                    mapOf(
                        "transferNumber" to trNum,
                        "productId" to product.id,
                        "productName" to product.name.take(140),
                        "sku" to product.sku.take(64),
                        "fromBranchId" to fromBranch.id,
                        "fromBranchName" to fromBranch.name.take(120),
                        "toBranchId" to toBranch.id,
                        "toBranchName" to toBranch.name.take(120),
                        "quantity" to quantity,
                        "status" to "COMPLETED",
                        "note" to note.trim().take(300),
                        "actorEmail" to email,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    movementRef,
                    mapOf(
                        "productId" to product.id,
                        "productName" to product.name.take(140),
                        "sku" to product.sku.take(64),
                        "branchId" to toBranch.id,
                        "movementType" to "ADJUST",
                        "deltaQty" to 0L,
                        "previousQty" to totalStock,
                        "newQty" to totalStock,
                        "note" to "Transfer $trNum: ${fromBranch.name} -> ${toBranch.name} ($quantity ədəd)".take(300),
                        "actorEmail" to email,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, transferRef.path)
            Result.failure(e)
        }
    }

    // --- 7. Returns & Warranty Claims ---
    fun observeWarrantyClaims(userId: String, isStaff: Boolean): Flow<List<WarrantyClaim>> = flow {
        val uid = requireUid()
        val query = if (isStaff) {
            db.collection("warrantyClaims")
        } else {
            db.collection("warrantyClaims").whereEqualTo("userId", userId)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(WarrantyClaim::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(uid, OperationType.LIST, "warrantyClaims")
        )
    }

    suspend fun submitWarrantyClaim(
        orderNumber: String,
        productSku: String,
        productName: String,
        claimType: String,
        description: String
    ): Result<String> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val ref = db.collection("warrantyClaims").document()
        val claimNo = "WR-${UUID.randomUUID().toString().take(6).uppercase()}"
        return try {
            require(description.trim().length >= 5) { "Problem təsviri ən azı 5 simvol olmalıdır" }
            val payload = mapOf(
                "userId" to uid,
                "userEmail" to actorEmail().take(180),
                "claimNumber" to claimNo,
                "orderNumber" to orderNumber.trim().take(48),
                "productSku" to productSku.trim().uppercase().take(64),
                "productName" to productName.trim().ifEmpty { "Məhsul" }.take(140),
                "claimType" to claimType.takeIf { it in listOf("RETURN", "WARRANTY", "DEFECT") }.orEmpty().ifEmpty { "WARRANTY" },
                "description" to description.trim().take(1000),
                "status" to "OPEN",
                "resolutionNote" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(claimNo)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun updateWarrantyClaimStatus(claimId: String, status: String, resolutionNote: String): Result<Unit> = try {
        requireUid()
        db.collection("warrantyClaims").document(claimId).update(
            mapOf(
                "status" to status,
                "resolutionNote" to resolutionNote.trim().take(600),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "warrantyClaims/$claimId")
        Result.failure(e)
    }
}
