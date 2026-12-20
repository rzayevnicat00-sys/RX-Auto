package com.example.data

import androidx.annotation.Keep
import com.example.core.AppLanguage
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AdminRole(val az: String, val en: String, val ru: String) {
    NONE("Müştəri", "Customer", "Клиент"),
    SUPER_ADMIN("Super Admin", "Super Admin", "Супер Админ"),
    ADMIN("Admin", "Admin", "Админ"),
    MANAGER("Menecer", "Manager", "Менеджер"),
    WAREHOUSE("Anbar əməkdaşı", "Warehouse Staff", "Кладовщик"),
    SERVICE_MANAGER("Servis meneceri", "Service Manager", "Сервис-менеджер");

    val isStaff: Boolean get() = this != NONE
    val isSuperAdmin: Boolean get() = this == SUPER_ADMIN
    val canManageStaff: Boolean get() = this == SUPER_ADMIN
    val canViewAudit: Boolean get() = this == SUPER_ADMIN || this == ADMIN
    val canViewDashboard: Boolean get() = this != NONE
    val canManageProducts: Boolean get() = this == SUPER_ADMIN || this == ADMIN || this == WAREHOUSE
    val canManageOrders: Boolean get() = this == SUPER_ADMIN || this == ADMIN || this == MANAGER
    val canManageService: Boolean get() = this == SUPER_ADMIN || this == ADMIN || this == SERVICE_MANAGER
    val canManageCustomers: Boolean get() = this == SUPER_ADMIN || this == ADMIN || this == MANAGER
    val canManageCampaigns: Boolean get() = this == SUPER_ADMIN || this == ADMIN || this == MANAGER
    val canSendNotifications: Boolean get() = this != NONE
    val canViewReports: Boolean get() = this == SUPER_ADMIN || this == ADMIN || this == MANAGER

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.AZ -> az
        AppLanguage.EN -> en
        AppLanguage.RU -> ru
    }

    companion object {
        fun safeFrom(raw: String?): AdminRole =
            entries.firstOrNull { it.name == raw } ?: NONE

        val assignableRoles: List<AdminRole> = listOf(SUPER_ADMIN, ADMIN, MANAGER, WAREHOUSE, SERVICE_MANAGER)
    }
}

@Keep
@IgnoreExtraProperties
data class AdminAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val fullName: String = "",
    val role: String = "MANAGER",
    val activeAdmin: Boolean = true,
    val permissionsNote: String = "",
    val grantedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLogEntry(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorEmail: String = "",
    val actorRole: String = "",
    val action: String = "",
    val targetCollection: String = "",
    val targetId: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminAccessLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val role: String = "",
    val outcome: String = "AUTHORIZED",
    val deviceInfo: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StockMovement(
    @DocumentId val id: String = "",
    val productId: String = "",
    val productName: String = "",
    val sku: String = "",
    val movementType: String = "ADJUST",
    val deltaQty: Long = 0L,
    val previousQty: Long = 0L,
    val newQty: Long = 0L,
    val note: String = "",
    val actorEmail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CustomCategory(
    @DocumentId val id: String = "",
    val code: String = "",
    val nameAz: String = "",
    val nameEn: String = "",
    val nameRu: String = "",
    val activeCategory: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EditableServiceOffering(
    @DocumentId val id: String = "",
    val category: String = "OIL_CHANGE",
    val titleAz: String = "",
    val titleEn: String = "",
    val titleRu: String = "",
    val durationMinutes: Long = 45L,
    val priceAzn: Double = 0.0,
    val activeService: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Campaign(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val discountPercent: Double = 0.0,
    val startDate: String = "",
    val endDate: String = "",
    val bannerText: String = "",
    val activeCampaign: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val targetScope: String = "ALL",
    val targetUserId: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = "SYSTEM",
    val referenceCode: String = "",
    val sentByEmail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
