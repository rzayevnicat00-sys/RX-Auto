package com.example.data

import androidx.annotation.Keep
import com.example.core.AppLanguage
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ProductCategory(val az: String, val en: String, val ru: String) {
    ENGINE_OIL("Mühərrik yağları", "Engine Oils", "Моторные масла"),
    TRANSMISSION_OIL("Transmissiya", "Transmission", "Трансмиссия"),
    ATF("ATF", "ATF", "ATF"),
    GEAR_OIL("Reduktor yağı", "Gear Oil", "Редукторные масла"),
    COOLANT("Soyuducu maye", "Coolants", "Антифриз"),
    BRAKE_FLUID("Əyləc mayesi", "Brake Fluid", "Тормозная жидкость"),
    POWER_STEERING("Sükan mayesi", "Power Steering", "ГУР"),
    OIL_FILTER("Yağ filtri", "Oil Filters", "Масляные фильтры"),
    AIR_FILTER("Hava filtri", "Air Filters", "Воздушные фильтры"),
    CABIN_FILTER("Salon filtri", "Cabin Filters", "Салонные фильтры"),
    FUEL_FILTER("Yanacaq filtri", "Fuel Filters", "Топливные фильтры"),
    CONSUMABLES("Sərfiyyat", "Consumables", "Расходники");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.AZ -> az
        AppLanguage.EN -> en
        AppLanguage.RU -> ru
    }

    companion object {
        fun safeFrom(raw: String?): ProductCategory =
            entries.firstOrNull { it.name == raw } ?: ENGINE_OIL
    }
}

enum class FuelType(val az: String, val en: String, val ru: String) {
    PETROL("Benzin", "Petrol", "Бензин"),
    DIESEL("Dizel", "Diesel", "Дизель"),
    HYBRID("Hibrid", "Hybrid", "Гибрид"),
    ELECTRIC("Elektrik", "Electric", "Электро"),
    LPG("Qaz (LPG)", "LPG", "Газ (LPG)");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.AZ -> az
        AppLanguage.EN -> en
        AppLanguage.RU -> ru
    }

    companion object {
        fun safeFrom(raw: String?): FuelType =
            entries.firstOrNull { it.name == raw } ?: PETROL
    }
}

enum class OrderStatus(val az: String, val en: String, val ru: String) {
    PENDING("Gözləyir", "Pending", "Ожидает"),
    CONFIRMED("Təsdiqləndi", "Confirmed", "Подтверждён"),
    PREPARING("Hazırlanır", "Preparing", "Готовится"),
    READY_FOR_PICKUP("Hazırdır", "Ready for pickup", "Готов к выдаче"),
    DELIVERING("Çatdırılır", "Delivering", "Доставляется"),
    COMPLETED("Tamamlandı", "Completed", "Завершён"),
    COLLECTED("Təhvil verildi", "Collected", "Выдан"),
    CANCELLED("Ləğv edildi", "Cancelled", "Отменён"),
    REFUND_REQUESTED("Geri ödəniş sorğusu", "Refund requested", "Запрос возврата"),
    REFUNDED("Geri ödənildi", "Refunded", "Возвращён");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.AZ -> az
        AppLanguage.EN -> en
        AppLanguage.RU -> ru
    }

    companion object {
        fun safeFrom(raw: String?): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class PaymentMethod {
    CASH_BRANCH,
    CARD_POS_BRANCH,
    ONLINE_UNCONFIGURED;

    companion object {
        fun safeFrom(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: CASH_BRANCH
    }
}

enum class BookingStatus(val az: String, val en: String, val ru: String) {
    BOOKED("Rezerv edilib", "Booked", "Записан"),
    CONFIRMED("Təsdiqləndi", "Confirmed", "Подтверждён"),
    IN_SERVICE("Servisdə", "In service", "В работе"),
    WAITING_PARTS("Ehtiyat hissəsi gözləyir", "Waiting parts", "Ожидание деталей"),
    COMPLETED("Tamamlandı", "Completed", "Завершён"),
    CANCELLED("Ləğv edildi", "Cancelled", "Отменён");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.AZ -> az
        AppLanguage.EN -> en
        AppLanguage.RU -> ru
    }

    companion object {
        fun safeFrom(raw: String?): BookingStatus =
            entries.firstOrNull { it.name == raw } ?: BOOKED
    }
}

enum class RequestStatus(val az: String, val en: String, val ru: String) {
    SUBMITTED("Göndərilib", "Submitted", "Отправлено"),
    UNDER_REVIEW("Baxılır", "Under review", "На рассмотрении"),
    APPROVED("Təsdiqləndi", "Approved", "Одобрено"),
    ALTERNATIVE_TIME("Alternativ vaxt", "Alternative time", "Другое время"),
    CONFIRMED("Təsdiq olundu", "Confirmed", "Подтверждено"),
    IN_SERVICE("Servisdə", "In service", "В сервисе"),
    COMPLETED("Tamamlandı", "Completed", "Завершено"),
    REJECTED("Rədd edildi", "Rejected", "Отклонено"),
    CANCELLED("Ləğv edildi", "Cancelled", "Отменено");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.AZ -> az
        AppLanguage.EN -> en
        AppLanguage.RU -> ru
    }

    companion object {
        fun safeFrom(raw: String?): RequestStatus =
            entries.firstOrNull { it.name == raw } ?: SUBMITTED
    }
}

enum class TicketStatus(val az: String, val en: String, val ru: String) {
    OPEN("Açıq", "Open", "Открыт"),
    IN_PROGRESS("İşlənir", "In progress", "В работе"),
    RESOLVED("Həll edildi", "Resolved", "Решён"),
    CLOSED("Bağlı", "Closed", "Закрыт");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.AZ -> az
        AppLanguage.EN -> en
        AppLanguage.RU -> ru
    }

    companion object {
        fun safeFrom(raw: String?): TicketStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

enum class ProductStatus(val az: String, val en: String, val ru: String) {
    ON_SALE("Satışda", "On sale", "В продаже"),
    LOW_STOCK("Stok azdır", "Low stock", "Мало на складе"),
    OUT_OF_STOCK("Stokda yoxdur", "Out of stock", "Нет в наличии"),
    PAUSED("Müvəqqəti dayandırılıb", "Paused", "Приостановлен"),
    ARCHIVED("Arxivdə", "Archived", "В архиве");

    fun label(lang: AppLanguage): String = when (lang) {
        AppLanguage.AZ -> az
        AppLanguage.EN -> en
        AppLanguage.RU -> ru
    }

    companion object {
        fun safeFrom(raw: String?): ProductStatus =
            entries.firstOrNull { it.name == raw } ?: ON_SALE

        fun deriveFromStock(currentStatusRaw: String, stockQty: Long, threshold: Long, activeProduct: Boolean): ProductStatus {
            val current = safeFrom(currentStatusRaw)
            if (!activeProduct || current == ARCHIVED) return ARCHIVED
            if (current == PAUSED) return PAUSED
            return when {
                stockQty <= 0L -> OUT_OF_STOCK
                stockQty <= threshold -> LOW_STOCK
                else -> ON_SALE
            }
        }
    }
}

enum class CompatibilityLevel {
    EXACT_OEM_AND_VISCOSITY,
    VISCOSITY_ONLY_VERIFY_OEM,
    MANUAL_CONFIRMATION_REQUIRED
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val phone: String = "",
    val email: String = "",
    val accountActive: Boolean = true,
    val role: String = "CUSTOMER",
    val membershipTier: String = "STANDARD",
    val bonusBalance: Double = 0.0,
    val preferredLanguage: String = "AZ",
    val notificationsEnabled: Boolean = true,
    val termsAccepted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Vehicle(
    @DocumentId val id: String = "",
    val userId: String = "",
    val make: String = "",
    val model: String = "",
    val year: Long = 2020L,
    val engineType: String = "",
    val fuelType: String = "PETROL",
    val engineCapacityLiters: Double = 2.0,
    val vin: String = "",
    val plateNumber: String = "",
    val requiredViscosity: String = "",
    val requiredApproval: String = "",
    val lastMileageKm: Long = 0L,
    val primaryVehicle: Boolean = false,
    val verificationStatus: String = "OWNER_SPECIFIED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun displayName(): String = "$make $model ($year)".trim()
}

@Keep
@IgnoreExtraProperties
data class BonusTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val referenceCode: String = "",
    val txType: String = "EARN_PURCHASE",
    val pointsDelta: Double = 0.0,
    val description: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val name: String = "",
    val brand: String = "",
    val sku: String = "",
    val barcode: String = "",
    val oemNumber: String = "",
    val category: String = "ENGINE_OIL",
    val viscosity: String = "",
    val packageSize: String = "",
    val priceAzn: Double = 0.0,
    val discountAzn: Double = 0.0,
    val stockQty: Long = 0L,
    val lowStockThreshold: Long = 5L,
    val activeProduct: Boolean = true,
    val productStatus: String = "ON_SALE",
    val branchId: String = "",
    val branchName: String = "",
    val branchStocks: Map<String, Long> = emptyMap(),
    val oemApprovals: String = "",
    val aceaSpec: String = "",
    val apiSpec: String = "",
    val recommendedLiters: Double = 0.0,
    val imageKey: String = "oil",
    val imageUrl: String = "",
    val compatibleVehicles: String = "",
    val description: String = "",
    val warrantyInfo: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun finalPrice(): Double = (priceAzn - discountAzn).coerceAtLeast(0.0)

    fun effectiveStatus(): ProductStatus =
        ProductStatus.deriveFromStock(productStatus, stockQty, lowStockThreshold, activeProduct)

    fun isVisibleToCustomer(): Boolean {
        val st = effectiveStatus()
        return activeProduct && st != ProductStatus.ARCHIVED && st != ProductStatus.PAUSED
    }

    fun isOrderable(): Boolean {
        val st = effectiveStatus()
        return isVisibleToCustomer() && stockQty > 0L && st != ProductStatus.OUT_OF_STOCK
    }
}

@Keep
@IgnoreExtraProperties
data class Branch(
    @DocumentId val id: String = "",
    val name: String = "",
    val city: String = "",
    val address: String = "",
    val phone: String = "",
    val whatsapp: String = "",
    val workingHours: String = "",
    val pickupInstructions: String = "",
    val serviceBayCount: Long = 3L,
    val activeBranch: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OrderLineItem(
    val productId: String = "",
    val sku: String = "",
    val name: String = "",
    val quantity: Long = 1L,
    val unitPriceAzn: Double = 0.0
)

@Keep
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val userId: String = "",
    val orderNumber: String = "",
    val branchId: String = "",
    val branchName: String = "",
    val itemsSummary: String = "",
    val items: List<OrderLineItem> = emptyList(),
    val itemCount: Long = 1L,
    val subtotalAzn: Double = 0.0,
    val discountAzn: Double = 0.0,
    val bonusRedeemed: Double = 0.0,
    val totalAzn: Double = 0.0,
    val couponCode: String = "",
    val paymentMethod: String = "CASH_BRANCH",
    val paymentStatus: String = "PENDING_AT_BRANCH",
    val pickupWindow: String = "",
    val status: String = "PENDING",
    val stockDeducted: Boolean = false,
    val statusHistory: List<String> = emptyList(),
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ServiceBooking(
    @DocumentId val id: String = "",
    val userId: String = "",
    val vehicleId: String = "",
    val vehicleLabel: String = "",
    val branchId: String = "",
    val branchName: String = "",
    val serviceName: String = "",
    val serviceCategory: String = "",
    val durationMinutes: Long = 45L,
    val priceAzn: Double = 0.0,
    val appointmentDate: String = "",
    val appointmentTime: String = "",
    val status: String = "BOOKED",
    val mileageKm: Long = 0L,
    val replacedOil: String = "",
    val oilViscosity: String = "",
    val oilQuantityLiters: Double = 0.0,
    val replacedFilters: String = "",
    val technicianNotes: String = "",
    val assignedStaffUid: String = "",
    val assignedStaffName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ServiceRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val vehicleId: String = "",
    val vehicleLabel: String = "",
    val contactPhone: String = "",
    val serviceType: String = "",
    val description: String = "",
    val preferredDate: String = "",
    val preferredTime: String = "",
    val status: String = "SUBMITTED",
    val staffNote: String = "",
    val assignedStaffUid: String = "",
    val assignedStaffName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ServiceHistoryRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val vehicleId: String = "",
    val vehicleLabel: String = "",
    val bookingId: String = "",
    val receiptNumber: String = "",
    val serviceDate: String = "",
    val mileageKm: Long = 0L,
    val oilBrand: String = "",
    val oilViscosity: String = "",
    val oilQuantityLiters: Double = 0.0,
    val filtersReplaced: String = "",
    val additionalServices: String = "",
    val technicianName: String = "",
    val totalCostAzn: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val subject: String = "",
    val referenceCode: String = "",
    val message: String = "",
    val staffReply: String = "",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Coupon(
    @DocumentId val id: String = "",
    val code: String = "",
    val discountPercent: Double = 0.0,
    val minOrderAzn: Double = 0.0,
    val usageLimit: Long = 0L,
    val usedCount: Long = 0L,
    val expiresAt: String = "",
    val activeCoupon: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class CartItem(
    val product: Product,
    val quantity: Int
)

data class ServiceOffering(
    val id: String,
    val category: String,
    val titleAz: String,
    val titleEn: String,
    val titleRu: String,
    val durationMinutes: Long,
    val priceAzn: Double
) {
    fun title(lang: AppLanguage): String = when (lang) {
        AppLanguage.AZ -> titleAz
        AppLanguage.EN -> titleEn
        AppLanguage.RU -> titleRu
    }
}

val DefaultServiceOfferings = listOf(
    ServiceOffering("srv_oil", "OIL_CHANGE", "Mühərrik yağı dəyişimi", "Engine Oil Replacement", "Замена моторного масла", 45, 25.0),
    ServiceOffering("srv_oil_filter", "FILTERS", "Yağ və filtr paketi", "Oil & Filter Service", "Масло и замена фильтров", 60, 40.0),
    ServiceOffering("srv_air_cabin", "FILTERS", "Hava və salon filtri", "Air & Cabin Filter", "Воздушный и салонный фильтр", 30, 20.0),
    ServiceOffering("srv_fuel", "FILTERS", "Yanacaq filtri dəyişimi", "Fuel Filter Replacement", "Замена топливного фильтра", 50, 35.0),
    ServiceOffering("srv_atf", "TRANSMISSION", "Transmissiya / ATF yağı", "Transmission / ATF Oil", "Замена масла АКПП / ATF", 90, 75.0),
    ServiceOffering("srv_coolant", "FLUIDS", "Soyuducu maye dəyişimi", "Coolant Flush", "Замена антифриза", 60, 45.0),
    ServiceOffering("srv_brake", "FLUIDS", "Əyləc mayesi dəyişimi", "Brake Fluid Service", "Замена тормозной жидкости", 45, 35.0),
    ServiceOffering("srv_inspect", "INSPECTION", "Ümumi texniki baxış", "Vehicle Inspection", "Технический осмотр", 60, 30.0)
)

/**
 * Rule-based Smart Oil Compatibility Engine.
 * Never claims compatibility based purely on viscosity when OEM approvals are required.
 */
object OilCompatibilityEngine {
    fun evaluate(vehicle: Vehicle?, product: Product): CompatibilityLevel {
        if (vehicle == null) return CompatibilityLevel.MANUAL_CONFIRMATION_REQUIRED
        val cat = ProductCategory.safeFrom(product.category)
        if (cat != ProductCategory.ENGINE_OIL && cat != ProductCategory.TRANSMISSION_OIL && cat != ProductCategory.ATF && cat != ProductCategory.GEAR_OIL) {
            return CompatibilityLevel.MANUAL_CONFIRMATION_REQUIRED
        }
        val reqVisc = vehicle.requiredViscosity.trim().uppercase()
        val prodVisc = product.viscosity.trim().uppercase()
        val reqApproval = vehicle.requiredApproval.trim().uppercase()
        val prodApprovals = "${product.oemApprovals} ${product.aceaSpec} ${product.apiSpec}".uppercase()

        if (reqVisc.isEmpty()) return CompatibilityLevel.MANUAL_CONFIRMATION_REQUIRED
        val viscosityMatch = prodVisc.contains(reqVisc)
        if (!viscosityMatch) return CompatibilityLevel.MANUAL_CONFIRMATION_REQUIRED

        if (reqApproval.isEmpty()) return CompatibilityLevel.VISCOSITY_ONLY_VERIFY_OEM

        val tokens = reqApproval.split(",", ";", "/").map { it.trim() }.filter { it.isNotEmpty() }
        val allMatched = tokens.isNotEmpty() && tokens.any { token -> prodApprovals.contains(token) }
        return if (allMatched) {
            CompatibilityLevel.EXACT_OEM_AND_VISCOSITY
        } else {
            CompatibilityLevel.VISCOSITY_ONLY_VERIFY_OEM
        }
    }
}
