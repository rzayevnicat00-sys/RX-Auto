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
    ADMIN("Administrator", "Administrator", "Администратор"),
    BRANCH_MANAGER("Filial Meneceri", "Branch Manager", "Менеджер филиала"),
    MANAGER("Menecer", "Manager", "Менеджер"),
    SALES_STAFF("Satış Əməkdaşı", "Sales Staff", "Сотрудник продаж"),
    WAREHOUSE("Anbar Əməkdaşı", "Warehouse Staff", "Кладовщик"),
    SERVICE_MANAGER("Servis Meneceri", "Service Manager", "Сервис-менеджер"),
    TECHNICIAN("Texniki Usta", "Technician", "Технический мастер"),
    SUPPORT_STAFF("Müştəri Dəstəyi", "Customer Support", "Поддержка клиентов");

    val isStaff: Boolean get() = this != NONE
    val isSuperAdmin: Boolean get() = this == SUPER_ADMIN
    val canManageStaff: Boolean get() = this == SUPER_ADMIN
    val canViewAudit: Boolean get() = this == SUPER_ADMIN || this == ADMIN
    val canManageSettings: Boolean get() = this == SUPER_ADMIN || this == ADMIN
    val canViewDashboard: Boolean get() = this != NONE
    val canManageProducts: Boolean get() = this in setOf(SUPER_ADMIN, ADMIN, BRANCH_MANAGER, WAREHOUSE)
    val canManageOrders: Boolean get() = this in setOf(SUPER_ADMIN, ADMIN, BRANCH_MANAGER, MANAGER, SALES_STAFF)
    val canManageService: Boolean get() = this in setOf(SUPER_ADMIN, ADMIN, BRANCH_MANAGER, SERVICE_MANAGER, TECHNICIAN)
    val canManageCustomers: Boolean get() = this in setOf(SUPER_ADMIN, ADMIN, BRANCH_MANAGER, MANAGER, SALES_STAFF, SUPPORT_STAFF)
    val canManageCampaigns: Boolean get() = this in setOf(SUPER_ADMIN, ADMIN, BRANCH_MANAGER, MANAGER)
    val canManageTickets: Boolean get() = this in setOf(SUPER_ADMIN, ADMIN, BRANCH_MANAGER, MANAGER, SUPPORT_STAFF)
    val canSendNotifications: Boolean get() = this != NONE
    val canViewReports: Boolean get() = this in setOf(SUPER_ADMIN, ADMIN, BRANCH_MANAGER, MANAGER)

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.AZ -> az
        AppLanguage.EN -> en
        AppLanguage.RU -> ru
    }

    companion object {
        fun safeFrom(raw: String?): AdminRole =
            entries.firstOrNull { it.name == raw } ?: NONE

        val assignableRoles: List<AdminRole> = listOf(
            SUPER_ADMIN, ADMIN, BRANCH_MANAGER, SALES_STAFF, WAREHOUSE, SERVICE_MANAGER, TECHNICIAN, SUPPORT_STAFF, MANAGER
        )
    }
}

@Keep
@IgnoreExtraProperties
data class AdminPermissions(
    val canAddProducts: Boolean = false,
    val canEditProducts: Boolean = false,
    val canAdjustStock: Boolean = false,
    val canManageOrders: Boolean = false,
    val canViewCustomers: Boolean = false,
    val canViewReports: Boolean = false,
    val canManageBranches: Boolean = false,
    val canManageCampaigns: Boolean = false,
    val canManageService: Boolean = false,
    val canManageTickets: Boolean = false,
    val canManageSettings: Boolean = false,
    val canViewCostPrice: Boolean = false
) {
    val canAccessCatalog: Boolean get() = canAddProducts || canEditProducts || canAdjustStock

    fun toMap(): Map<String, Boolean> = mapOf(
        "canAddProducts" to canAddProducts,
        "canEditProducts" to canEditProducts,
        "canAdjustStock" to canAdjustStock,
        "canManageOrders" to canManageOrders,
        "canViewCustomers" to canViewCustomers,
        "canViewReports" to canViewReports,
        "canManageBranches" to canManageBranches,
        "canManageCampaigns" to canManageCampaigns,
        "canManageService" to canManageService,
        "canManageTickets" to canManageTickets,
        "canManageSettings" to canManageSettings,
        "canViewCostPrice" to canViewCostPrice
    )

    companion object {
        fun allGranted(): AdminPermissions = AdminPermissions(
            canAddProducts = true,
            canEditProducts = true,
            canAdjustStock = true,
            canManageOrders = true,
            canViewCustomers = true,
            canViewReports = true,
            canManageBranches = true,
            canManageCampaigns = true,
            canManageService = true,
            canManageTickets = true,
            canManageSettings = true,
            canViewCostPrice = true
        )

        fun forRole(role: AdminRole): AdminPermissions = when (role) {
            AdminRole.SUPER_ADMIN -> allGranted()
            AdminRole.ADMIN -> AdminPermissions(
                canAddProducts = true,
                canEditProducts = true,
                canAdjustStock = true,
                canManageOrders = true,
                canViewCustomers = true,
                canViewReports = true,
                canManageBranches = true,
                canManageCampaigns = true,
                canManageService = true,
                canManageTickets = true,
                canManageSettings = true,
                canViewCostPrice = true
            )
            AdminRole.BRANCH_MANAGER -> AdminPermissions(
                canAddProducts = true,
                canEditProducts = true,
                canAdjustStock = true,
                canManageOrders = true,
                canViewCustomers = true,
                canViewReports = true,
                canManageBranches = false,
                canManageCampaigns = true,
                canManageService = true,
                canManageTickets = true,
                canManageSettings = false,
                canViewCostPrice = false
            )
            AdminRole.MANAGER -> AdminPermissions(
                canManageOrders = true,
                canViewCustomers = true,
                canViewReports = true,
                canManageCampaigns = true,
                canManageTickets = true
            )
            AdminRole.SALES_STAFF -> AdminPermissions(
                canManageOrders = true,
                canViewCustomers = true
            )
            AdminRole.WAREHOUSE -> AdminPermissions(
                canAddProducts = true,
                canEditProducts = true,
                canAdjustStock = true
            )
            AdminRole.SERVICE_MANAGER, AdminRole.TECHNICIAN -> AdminPermissions(
                canManageService = true
            )
            AdminRole.SUPPORT_STAFF -> AdminPermissions(
                canViewCustomers = true,
                canManageTickets = true
            )
            AdminRole.NONE -> AdminPermissions()
        }

        fun fromMap(map: Map<String, Any?>?, fallbackRole: AdminRole): AdminPermissions {
            if (fallbackRole == AdminRole.SUPER_ADMIN) return allGranted()
            if (map.isNullOrEmpty()) return forRole(fallbackRole)
            val base = forRole(fallbackRole)
            fun flag(key: String, default: Boolean): Boolean = (map[key] as? Boolean) ?: default
            return AdminPermissions(
                canAddProducts = flag("canAddProducts", base.canAddProducts),
                canEditProducts = flag("canEditProducts", base.canEditProducts),
                canAdjustStock = flag("canAdjustStock", base.canAdjustStock),
                canManageOrders = flag("canManageOrders", base.canManageOrders),
                canViewCustomers = flag("canViewCustomers", base.canViewCustomers),
                canViewReports = flag("canViewReports", base.canViewReports),
                canManageBranches = flag("canManageBranches", base.canManageBranches),
                canManageCampaigns = flag("canManageCampaigns", base.canManageCampaigns),
                canManageService = flag("canManageService", base.canManageService),
                canManageTickets = flag("canManageTickets", base.canManageTickets),
                canManageSettings = flag("canManageSettings", base.canManageSettings),
                canViewCostPrice = flag("canViewCostPrice", base.canViewCostPrice)
            )
        }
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
    val permissions: Map<String, Boolean> = emptyMap(),
    val grantedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedPermissions(): AdminPermissions =
        AdminPermissions.fromMap(permissions, AdminRole.safeFrom(role))
}

@Keep
@IgnoreExtraProperties
data class ProductCost(
    @DocumentId val id: String = "",
    val productId: String = "",
    val costPriceAzn: Double = 0.0,
    val updatedByEmail: String = "",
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
    val branchId: String = "",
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
    val parentCode: String = "",
    val activeCategory: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Brand(
    @DocumentId val id: String = "",
    val name: String = "",
    val country: String = "",
    val logoUrl: String = "",
    val activeBrand: Boolean = true,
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
    val imageUrl: String = "",
    val activeCampaign: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SystemSettings(
    @DocumentId val id: String = "global",
    val businessName: String = "RX Auto",
    val supportEmail: String = "",
    val supportPhone: String = "",
    val whatsappNumber: String = "",
    val currencyLabel: String = "AZN",
    val bonusEarnPercent: Double = 3.0,
    val minOrderForBonusAzn: Double = 0.0,
    val maintenanceMode: Boolean = false,
    val branchPickupNotice: String = "",
    val announcementBannerText: String = "",
    val paymentOnlineEnabled: Boolean = false,
    val latestVersionCode: Long = 0L,
    val latestVersionName: String = "",
    val updateUrl: String = "",
    val updateNotes: String = "",
    val forceUpdate: Boolean = false,
    val updatedByEmail: String = "",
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
