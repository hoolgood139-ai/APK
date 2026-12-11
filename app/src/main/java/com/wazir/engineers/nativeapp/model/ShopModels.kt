package com.wazir.engineers.nativeapp.model

import androidx.compose.ui.graphics.Color

enum class DeviceStatus(
    val key: String,
    val label: String,
    val badgeColor: Color
) {
    RECEIVED("received", "تم الاستلام", Color(0xFF0FA3A3)),
    INSPECTING("inspecting", "قيد الفحص", Color(0xFFE08A1E)),
    REPAIRING("repairing", "قيد الإصلاح", Color(0xFF0FA3A3)),
    TESTING("testing", "فترة تجربة", Color(0xFF0FA3A3)),
    READY("ready", "جاهز", Color(0xFF2E9E5B)),
    DELIVERED("delivered", "تم التسليم", Color(0xFF2E9E5B)),
    DELAYED("delayed", "متأخر / بانتظار ملحق استثنائي", Color(0xFFC94A4A));

    companion object {
        fun fromKey(key: String?): DeviceStatus {
            return entries.firstOrNull { it.key == key } ?: RECEIVED
        }
    }
}

enum class InspectionMode(val key: String, val label: String) {
    AT_DELIVERY("at_delivery", "فحص وقت التسليم"),
    DELAYED("delayed", "قد يتأخر الفحص حسب الحالة");

    companion object {
        fun fromKey(key: String?): InspectionMode {
            return entries.firstOrNull { it.key == key } ?: AT_DELIVERY
        }
    }
}

data class StaffPermissions(
    val canEnterCost: Boolean = true,
    val canTriggerAddendum: Boolean = true,
    val canReplyInquiries: Boolean = true,
    val canSendNotifications: Boolean = true
)

data class RoleCheckResult(
    val authorized: Boolean,
    val role: String?,
    val displayName: String,
    val permissions: StaffPermissions
)

data class TimelineEntry(
    val status: DeviceStatus,
    val timestampIso: String,
    val note: String,
    val byEmail: String
)

data class NotificationLogEntry(
    val channel: String,
    val deliveryStatus: String,
    val message: String,
    val sentAtIso: String,
    val sentByEmail: String
)

data class DeviceRecord(
    val id: String,
    val publicId: String,
    val customerName: String,
    val customerNameNormalized: String,
    val phone: String,
    val phoneNormalized: String,
    val phoneMasked: String,
    val phoneHash: String,
    val deviceType: String,
    val faultDescription: String,
    val receivedAtLabel: String,
    val inspectionMode: InspectionMode,
    val status: DeviceStatus,
    val internalNotes: String,
    val costSAR: Double,
    val costUSD: Double,
    val costYER: Double,
    val hideCostFromCustomer: Boolean,
    val hasExceptionalAddendum: Boolean,
    val addendumDescription: String,
    val addendumCostImpact: String,
    val timeline: List<TimelineEntry>,
    val notificationsLog: List<NotificationLogEntry>,
    val createdByEmail: String,
    val assignedStaffEmail: String,
    val assignedStaffName: String,
    val createdAtAny: Any? = null
)

data class PublicCandidate(
    val publicId: String,
    val customerName: String,
    val customerNameNormalized: String,
    val phoneMasked: String,
    val phoneHash: String,
    val deviceType: String
)

data class CustomerInquiry(
    val id: String,
    val customerName: String,
    val phone: String,
    val deviceType: String,
    val message: String,
    val status: String,
    val replyText: String,
    val repliedByEmail: String,
    val convertedDeviceId: String
)

data class InternalNotification(
    val id: String,
    val type: String,
    val title: String,
    val body: String,
    val targetType: String,
    val targetId: String,
    val isRead: Boolean,
    val createdByEmail: String
)

data class SearchEvent(
    val id: String,
    val eventType: String,
    val queryPreview: String,
    val matchedPublicId: String,
    val isRead: Boolean
)

data class NotificationRequest(
    val id: String,
    val publicId: String,
    val customerName: String,
    val phoneMasked: String,
    val preferredChannel: String,
    val status: String
)

data class StaffInvite(
    val id: String,
    val email: String,
    val displayName: String,
    val role: String,
    val active: Boolean,
    val canEnterCost: Boolean = true,
    val canTriggerAddendum: Boolean = true,
    val canReplyInquiries: Boolean = true,
    val canSendNotifications: Boolean = true,
    val createdAtAny: Any? = null
)

data class ShopSettings(
    val callPhone1: String = "772030666",
    val callPhone2: String = "779781761",
    val whatsappPhone: String = "777047767",
    val address: String = "اليمن — المحل الوحيد ولا يوجد له أي فرع آخر",
    val workingHours: String = "9 صباحاً إلى 12 مساءً",
    val heroTagline: String = "تابع حالة جهازك… التكلفة بعد الفحص",
    val exchangeRateSarToYer: Double = 140.0,
    val exchangeRateUsdToYer: Double = 530.0,
    val exchangeRateUsdToSar: Double = 3.75,
    val smsSenderName: String = "WazirEng",
    val smsTemplateStatus: String = "محل وزير المهندسين: مرحباً {name}، حالة جهازك ({device}) أصبحت الآن: {status}.",
    val smsTemplateReady: String = "محل وزير المهندسين: مرحباً {name}، جهازك ({device}) جاهز للاستلام. التكلفة النهائية: {cost}. أوقات العمل: {hours}.",
    val smsTemplateAddendum: String = "محل وزير المهندسين: مرحباً {name}، ظهر ملحق استثنائي أثناء إصلاح جهازك ({device}): {addendum}. للتواصل: 772030666",
    val privacyPolicyText: String = "يحترم محل وزير المهندسين خصوصية عملائه الكرام.",
    val apkDownloadUrl: String = "",
    val staffApkDownloadUrl: String = "",
    val ownerApkDownloadUrl: String = ""
)
