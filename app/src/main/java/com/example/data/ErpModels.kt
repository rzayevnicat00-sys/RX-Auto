package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class MaintenanceReminder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val vehicleId: String = "",
    val vehicleLabel: String = "",
    val lastOilChangeDate: String = "",
    val lastOilChangeMileageKm: Long = 0L,
    val intervalKm: Long = 8000L,
    val currentMileageKm: Long = 0L,
    val oilSpecUsed: String = "",
    val notes: String = "",
    val reminderEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun nextDueMileageKm(): Long = lastOilChangeMileageKm + intervalKm
    fun remainingKm(): Long = nextDueMileageKm() - currentMileageKm
    fun progressFraction(): Float {
        if (intervalKm <= 0L) return 1f
        val driven = (currentMileageKm - lastOilChangeMileageKm).coerceAtLeast(0L)
        return (driven.toFloat() / intervalKm.toFloat()).coerceIn(0f, 1f)
    }
    fun isDueSoon(): Boolean = remainingKm() <= 1000L
    fun isOverdue(): Boolean = remainingKm() <= 0L
}

@Keep
@IgnoreExtraProperties
data class AuthenticityRecord(
    @DocumentId val id: String = "",
    val serialCode: String = "",
    val productSku: String = "",
    val productName: String = "",
    val brand: String = "",
    val batchNumber: String = "",
    val supplierName: String = "",
    val manufactureDate: String = "",
    val originCountry: String = "",
    val verifiedAuthentic: Boolean = true,
    val verificationCount: Long = 0L,
    val createdByEmail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Supplier(
    @DocumentId val id: String = "",
    val name: String = "",
    val contactPerson: String = "",
    val phone: String = "",
    val email: String = "",
    val brandsSupplied: String = "",
    val paymentTerms: String = "",
    val activeSupplier: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GoodsReceipt(
    @DocumentId val id: String = "",
    val receiptNumber: String = "",
    val supplierId: String = "",
    val supplierName: String = "",
    val branchId: String = "",
    val branchName: String = "",
    val productId: String = "",
    val productName: String = "",
    val sku: String = "",
    val quantity: Long = 0L,
    val unitCostAzn: Double = 0.0,
    val totalCostAzn: Double = 0.0,
    val invoiceRef: String = "",
    val note: String = "",
    val actorEmail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PurchaseOrder(
    @DocumentId val id: String = "",
    val poNumber: String = "",
    val supplierId: String = "",
    val supplierName: String = "",
    val branchId: String = "",
    val branchName: String = "",
    val itemsSummary: String = "",
    val totalCostAzn: Double = 0.0,
    val expectedDate: String = "",
    val status: String = "DRAFT", // DRAFT, ORDERED, RECEIVED, CANCELLED
    val note: String = "",
    val actorEmail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BranchTransfer(
    @DocumentId val id: String = "",
    val transferNumber: String = "",
    val productId: String = "",
    val productName: String = "",
    val sku: String = "",
    val fromBranchId: String = "",
    val fromBranchName: String = "",
    val toBranchId: String = "",
    val toBranchName: String = "",
    val quantity: Long = 0L,
    val status: String = "COMPLETED", // COMPLETED, CANCELLED
    val note: String = "",
    val actorEmail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WarrantyClaim(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val claimNumber: String = "",
    val orderNumber: String = "",
    val productSku: String = "",
    val productName: String = "",
    val claimType: String = "WARRANTY", // RETURN, WARRANTY, DEFECT
    val description: String = "",
    val status: String = "OPEN", // OPEN, UNDER_REVIEW, APPROVED, REJECTED, RESOLVED
    val resolutionNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
