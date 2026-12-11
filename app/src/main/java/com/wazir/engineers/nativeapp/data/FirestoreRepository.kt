package com.wazir.engineers.nativeapp.data

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.wazir.engineers.nativeapp.BuildConfig
import com.wazir.engineers.nativeapp.model.CustomerInquiry
import com.wazir.engineers.nativeapp.model.DeviceRecord
import com.wazir.engineers.nativeapp.model.DeviceStatus
import com.wazir.engineers.nativeapp.model.InspectionMode
import com.wazir.engineers.nativeapp.model.InternalNotification
import com.wazir.engineers.nativeapp.model.NotificationLogEntry
import com.wazir.engineers.nativeapp.model.NotificationRequest
import com.wazir.engineers.nativeapp.model.PublicCandidate
import com.wazir.engineers.nativeapp.model.RoleCheckResult
import com.wazir.engineers.nativeapp.model.SearchEvent
import com.wazir.engineers.nativeapp.model.ShopSettings
import com.wazir.engineers.nativeapp.model.StaffInvite
import com.wazir.engineers.nativeapp.model.StaffPermissions
import com.wazir.engineers.nativeapp.model.TimelineEntry
import com.wazir.engineers.nativeapp.util.ArabicNormalizer
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.Locale

class FirestoreRepository {
    private val db get() = FirebaseProvider.firestore

    private fun shouldExposeCost(
        status: DeviceStatus,
        hideCost: Boolean,
        sar: Double,
        usd: Double,
        yer: Double
    ): Boolean {
        if (hideCost) return false
        if (status == DeviceStatus.RECEIVED) return false
        return sar > 0 || usd > 0 || yer > 0
    }

    suspend fun checkStaffRole(email: String?): RoleCheckResult {
        if (email.isNullOrBlank()) {
            return RoleCheckResult(false, null, "", StaffPermissions())
        }
        val lower = email.trim().lowercase(Locale.ROOT)
        if (lower == BuildConfig.BOOTSTRAPPED_OWNER_EMAIL.lowercase(Locale.ROOT)) {
            return RoleCheckResult(true, "owner", "مالك المحل", StaffPermissions())
        }
        val key = ArabicNormalizer.safeEmailKey(lower)
        val snap = db.collection("staff_invites").document(key).get(Source.SERVER).await()
        if (!snap.exists()) {
            return RoleCheckResult(false, null, "", StaffPermissions())
        }
        val active = snap.getBoolean("active") == true
        if (!active) {
            return RoleCheckResult(false, null, "", StaffPermissions())
        }
        val role = snap.getString("role") ?: "staff"
        val displayName = snap.getString("displayName") ?: lower
        val perms = if (role == "owner") {
            StaffPermissions()
        } else {
            StaffPermissions(
                canEnterCost = snap.getBoolean("canEnterCost") ?: true,
                canTriggerAddendum = snap.getBoolean("canTriggerAddendum") ?: true,
                canReplyInquiries = snap.getBoolean("canReplyInquiries") ?: true,
                canSendNotifications = snap.getBoolean("canSendNotifications") ?: true
            )
        }
        return RoleCheckResult(true, role, displayName, perms)
    }

    fun observeDevices(): Flow<List<DeviceRecord>> = callbackFlow {
        val reg = db.collection("devices")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(150)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    close(err)
                    return@addSnapshotListener
                }
                val list = snap?.documents?.mapNotNull { parseDevice(it) } ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeInquiries(): Flow<List<CustomerInquiry>> = callbackFlow {
        val reg = db.collection("inquiries")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(100)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    close(err)
                    return@addSnapshotListener
                }
                val list = snap?.documents?.map { d ->
                    CustomerInquiry(
                        id = d.id,
                        customerName = d.getString("customerName") ?: "",
                        phone = d.getString("phone") ?: "",
                        deviceType = d.getString("deviceType") ?: "",
                        message = d.getString("message") ?: "",
                        status = d.getString("status") ?: "new",
                        replyText = d.getString("replyText") ?: "",
                        repliedByEmail = d.getString("repliedByEmail") ?: "",
                        convertedDeviceId = d.getString("convertedDeviceId") ?: ""
                    )
                } ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeNotifications(): Flow<List<InternalNotification>> = callbackFlow {
        val reg = db.collection("notifications")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(100)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    close(err)
                    return@addSnapshotListener
                }
                val list = snap?.documents?.map { d ->
                    InternalNotification(
                        id = d.id,
                        type = d.getString("type") ?: "status_change",
                        title = d.getString("title") ?: "",
                        body = d.getString("body") ?: "",
                        targetType = d.getString("targetType") ?: "device",
                        targetId = d.getString("targetId") ?: "",
                        isRead = d.getBoolean("isRead") ?: false,
                        createdByEmail = d.getString("createdByEmail") ?: ""
                    )
                } ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeSearchEvents(): Flow<List<SearchEvent>> = callbackFlow {
        val reg = db.collection("search_events")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(50)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    close(err)
                    return@addSnapshotListener
                }
                val list = snap?.documents?.map { d ->
                    SearchEvent(
                        id = d.id,
                        eventType = d.getString("eventType") ?: "search_miss",
                        queryPreview = d.getString("queryPreview") ?: "",
                        matchedPublicId = d.getString("matchedPublicId") ?: "",
                        isRead = d.getBoolean("isRead") ?: false
                    )
                } ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeNotificationRequests(): Flow<List<NotificationRequest>> = callbackFlow {
        val reg = db.collection("notification_requests")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(50)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    close(err)
                    return@addSnapshotListener
                }
                val list = snap?.documents?.map { d ->
                    NotificationRequest(
                        id = d.id,
                        publicId = d.getString("publicId") ?: "",
                        customerName = d.getString("customerName") ?: "",
                        phoneMasked = d.getString("phoneMasked") ?: "",
                        preferredChannel = d.getString("preferredChannel") ?: "whatsapp",
                        status = d.getString("status") ?: "pending"
                    )
                } ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeShopSettings(): Flow<ShopSettings> = callbackFlow {
        val reg = db.collection("settings").document("shop")
            .addSnapshotListener { snap, _ ->
                if (snap == null || !snap.exists()) {
                    trySend(ShopSettings())
                    return@addSnapshotListener
                }
                val defaults = ShopSettings()
                trySend(
                    ShopSettings(
                        callPhone1 = snap.getString("callPhone1") ?: defaults.callPhone1,
                        callPhone2 = snap.getString("callPhone2") ?: defaults.callPhone2,
                        whatsappPhone = snap.getString("whatsappPhone") ?: defaults.whatsappPhone,
                        address = snap.getString("address") ?: defaults.address,
                        workingHours = snap.getString("workingHours") ?: defaults.workingHours,
                        heroTagline = snap.getString("heroTagline") ?: defaults.heroTagline,
                        exchangeRateSarToYer = snap.getDouble("exchangeRateSarToYer") ?: defaults.exchangeRateSarToYer,
                        exchangeRateUsdToYer = snap.getDouble("exchangeRateUsdToYer") ?: defaults.exchangeRateUsdToYer,
                        exchangeRateUsdToSar = snap.getDouble("exchangeRateUsdToSar") ?: defaults.exchangeRateUsdToSar,
                        smsSenderName = snap.getString("smsSenderName") ?: defaults.smsSenderName,
                        smsTemplateStatus = snap.getString("smsTemplateStatus") ?: defaults.smsTemplateStatus,
                        smsTemplateReady = snap.getString("smsTemplateReady") ?: defaults.smsTemplateReady,
                        smsTemplateAddendum = snap.getString("smsTemplateAddendum") ?: defaults.smsTemplateAddendum,
                        privacyPolicyText = snap.getString("privacyPolicyText") ?: defaults.privacyPolicyText,
                        apkDownloadUrl = snap.getString("apkDownloadUrl") ?: "",
                        staffApkDownloadUrl = snap.getString("staffApkDownloadUrl") ?: "",
                        ownerApkDownloadUrl = snap.getString("ownerApkDownloadUrl") ?: ""
                    )
                )
            }
        awaitClose { reg.remove() }
    }

    suspend fun fetchStaffInvites(): List<StaffInvite> {
        val snap = db.collection("staff_invites").limit(50).get().await()
        return snap.documents.map { d ->
            StaffInvite(
                id = d.id,
                email = d.getString("email") ?: "",
                displayName = d.getString("displayName") ?: "",
                role = d.getString("role") ?: "staff",
                active = d.getBoolean("active") ?: true,
                canEnterCost = d.getBoolean("canEnterCost") ?: true,
                canTriggerAddendum = d.getBoolean("canTriggerAddendum") ?: true,
                canReplyInquiries = d.getBoolean("canReplyInquiries") ?: true,
                canSendNotifications = d.getBoolean("canSendNotifications") ?: true,
                createdAtAny = d.get("createdAt")
            )
        }
    }

    suspend fun createDevice(
        customerName: String,
        phone: String,
        deviceType: String,
        faultDescription: String,
        receivedAtLabel: String,
        inspectionMode: InspectionMode,
        internalNotes: String,
        actorEmail: String,
        isOwnerRole: Boolean,
        assignedStaffEmail: String = "",
        assignedStaffName: String = ""
    ): String {
        val cleanName = customerName.trim().take(120)
        val nameNorm = ArabicNormalizer.normalizeArabicText(cleanName).take(120)
        val phoneNorm = ArabicNormalizer.normalizePhone(phone).take(20)
        require(cleanName.length >= 2 && nameNorm.length >= 2) { "أدخل اسم عميل صحيح (حرفان على الأقل)." }
        require(phoneNorm.length >= 7) { "أدخل رقم جوال صحيح (7 أرقام على الأقل)." }
        val cleanType = deviceType.trim().take(120)
        val cleanFault = faultDescription.trim().take(800)
        require(cleanType.length >= 2 && cleanFault.length >= 2) { "أدخل نوع الجهاز ووصف العطل." }

        val deviceId = ArabicNormalizer.generateId("dev")
        val publicId = ArabicNormalizer.generateId("pub")
        val phoneMasked = ArabicNormalizer.maskPhone(phoneNorm)
        val phoneHash = ArabicNormalizer.sha256Hex(phoneNorm)
        val label = receivedAtLabel.trim().ifBlank { ArabicNormalizer.nowLabelArabic() }.take(80)

        val initialTimeline = listOf(
            mapOf(
                "status" to DeviceStatus.RECEIVED.key,
                "timestampIso" to ArabicNormalizer.nowIsoUtc(),
                "note" to if (inspectionMode == InspectionMode.AT_DELIVERY)
                    "تم استلام الجهاز (يُفحص وقت التسليم)"
                else
                    "تم استلام الجهاز (قد يتأخر الفحص حسب الحالة)",
                "byEmail" to actorEmail
            )
        )

        val safeAssignedEmail = if (isOwnerRole) assignedStaffEmail.trim().take(160) else ""
        val safeAssignedName = if (isOwnerRole) assignedStaffName.trim().take(120) else ""

        val devicePayload = hashMapOf<String, Any>(
            "publicId" to publicId,
            "customerName" to cleanName,
            "customerNameNormalized" to nameNorm,
            "phone" to phoneNorm,
            "phoneNormalized" to phoneNorm,
            "phoneMasked" to phoneMasked,
            "phoneHash" to phoneHash,
            "deviceType" to cleanType,
            "faultDescription" to cleanFault,
            "receivedAtLabel" to label,
            "inspectionMode" to inspectionMode.key,
            "status" to DeviceStatus.RECEIVED.key,
            "internalNotes" to internalNotes.trim().take(1000),
            "costSAR" to 0.0,
            "costUSD" to 0.0,
            "costYER" to 0.0,
            "hideCostFromCustomer" to false,
            "hasExceptionalAddendum" to false,
            "addendumDescription" to "",
            "addendumCostImpact" to "",
            "timeline" to initialTimeline,
            "notificationsLog" to emptyList<Map<String, Any>>(),
            "createdByEmail" to actorEmail.take(160),
            "assignedStaffEmail" to safeAssignedEmail,
            "assignedStaffName" to safeAssignedName,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        val publicPayload = hashMapOf<String, Any>(
            "publicId" to publicId,
            "customerName" to cleanName,
            "phoneMasked" to phoneMasked,
            "phoneHash" to phoneHash,
            "deviceType" to cleanType,
            "receivedAtLabel" to label,
            "inspectionMode" to inspectionMode.key,
            "status" to DeviceStatus.RECEIVED.key,
            "costVisible" to false,
            "costSAR" to 0.0,
            "costUSD" to 0.0,
            "costYER" to 0.0,
            "hasExceptionalAddendum" to false,
            "addendumDescription" to "",
            "addendumCostImpact" to "",
            "timeline" to initialTimeline,
            "updatedAt" to FieldValue.serverTimestamp()
        )

        val batch = db.batch()
        batch.set(db.collection("devices").document(deviceId), devicePayload)
        batch.set(db.collection("public_statuses").document(publicId), publicPayload)
        batch.set(
            db.collection("notifications").document(ArabicNormalizer.generateId("ntf")),
            hashMapOf(
                "type" to "status_change",
                "title" to "تم استلام جهاز جديد — $cleanName",
                "body" to "$cleanType · $phoneMasked",
                "targetType" to "device",
                "targetId" to deviceId,
                "isRead" to false,
                "createdByEmail" to actorEmail.take(160),
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()

        val candidate = PublicCandidate(
            publicId = publicId,
            customerName = cleanName,
            customerNameNormalized = nameNorm,
            phoneMasked = phoneMasked,
            phoneHash = phoneHash,
            deviceType = cleanType
        )
        upsertCandidateInBucket("public_phone_index", phoneHash, candidate)
        for (token in ArabicNormalizer.getNameSearchTokens(nameNorm)) {
            upsertCandidateInBucket("public_prefix_index", ArabicNormalizer.sha256Hex(token), candidate)
        }
        ArabicNormalizer.getPhonePrefixToken(phoneNorm)?.let { pToken ->
            upsertCandidateInBucket("public_prefix_index", ArabicNormalizer.sha256Hex(pToken), candidate)
        }
        return deviceId
    }

    suspend fun updateDevice(
        current: DeviceRecord,
        nextStatus: DeviceStatus,
        timelineNote: String,
        internalNotes: String,
        costSAR: Double,
        costUSD: Double,
        costYER: Double,
        hideCostFromCustomer: Boolean,
        hasExceptionalAddendum: Boolean,
        addendumDescription: String,
        addendumCostImpact: String,
        inspectionMode: InspectionMode,
        deviceType: String,
        faultDescription: String,
        actorEmail: String,
        isOwnerRole: Boolean,
        permissions: StaffPermissions,
        newNotificationLog: NotificationLogEntry? = null,
        assignedStaffEmail: String? = null,
        assignedStaffName: String? = null
    ) {
        val statusChanged = nextStatus != current.status
        val addendumJustTriggered = hasExceptionalAddendum && !current.hasExceptionalAddendum

        val updatedTimeline = current.timeline.toMutableList()
        if (statusChanged || timelineNote.isNotBlank()) {
            updatedTimeline.add(
                TimelineEntry(
                    status = nextStatus,
                    timestampIso = ArabicNormalizer.nowIsoUtc(),
                    note = timelineNote.trim().ifBlank { "تحديث الحالة إلى: ${nextStatus.label}" },
                    byEmail = actorEmail
                )
            )
        }
        val timelineMaps = updatedTimeline.takeLast(30).map {
            mapOf(
                "status" to it.status.key,
                "timestampIso" to it.timestampIso,
                "note" to it.note,
                "byEmail" to it.byEmail
            )
        }

        val allowCost = isOwnerRole || permissions.canEnterCost
        val allowAddendum = isOwnerRole || permissions.canTriggerAddendum
        val allowNotif = isOwnerRole || permissions.canSendNotifications

        val finalSar = if (allowCost) costSAR.coerceIn(0.0, 100000000.0) else current.costSAR
        val finalUsd = if (allowCost) costUSD.coerceIn(0.0, 100000000.0) else current.costUSD
        val finalYer = if (allowCost) costYER.coerceIn(0.0, 1000000000.0) else current.costYER
        val finalHideCost = if (allowCost) hideCostFromCustomer else current.hideCostFromCustomer
        val finalAddendum = if (allowAddendum) hasExceptionalAddendum else current.hasExceptionalAddendum
        val finalAddDesc = if (allowAddendum) addendumDescription.trim().take(800) else current.addendumDescription
        val finalAddCost = if (allowAddendum) addendumCostImpact.trim().take(200) else current.addendumCostImpact

        val finalLogs = if (allowNotif && newNotificationLog != null) {
            (listOf(newNotificationLog) + current.notificationsLog).take(50)
        } else {
            current.notificationsLog
        }
        val logMaps = finalLogs.map {
            mapOf(
                "channel" to it.channel,
                "deliveryStatus" to it.deliveryStatus,
                "message" to it.message,
                "sentAtIso" to it.sentAtIso,
                "sentByEmail" to it.sentByEmail
            )
        }

        val finalType = deviceType.trim().ifBlank { current.deviceType }.take(120)
        val finalFault = faultDescription.trim().ifBlank { current.faultDescription }.take(800)
        val finalNotes = internalNotes.trim().take(1000)

        val updateMap = hashMapOf<String, Any>(
            "status" to nextStatus.key,
            "internalNotes" to finalNotes,
            "costSAR" to finalSar,
            "costUSD" to finalUsd,
            "costYER" to finalYer,
            "hideCostFromCustomer" to finalHideCost,
            "hasExceptionalAddendum" to finalAddendum,
            "addendumDescription" to finalAddDesc,
            "addendumCostImpact" to finalAddCost,
            "timeline" to timelineMaps,
            "notificationsLog" to logMaps,
            "inspectionMode" to inspectionMode.key,
            "deviceType" to finalType,
            "faultDescription" to finalFault,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (isOwnerRole && assignedStaffEmail != null) {
            updateMap["assignedStaffEmail"] = assignedStaffEmail.trim().take(160)
            updateMap["assignedStaffName"] = (assignedStaffName ?: "").trim().take(120)
        }

        val costVisible = shouldExposeCost(nextStatus, finalHideCost, finalSar, finalUsd, finalYer)
        val publicPayload = hashMapOf<String, Any>(
            "publicId" to current.publicId,
            "customerName" to current.customerName,
            "phoneMasked" to current.phoneMasked,
            "phoneHash" to current.phoneHash,
            "deviceType" to finalType,
            "receivedAtLabel" to current.receivedAtLabel,
            "inspectionMode" to inspectionMode.key,
            "status" to nextStatus.key,
            "costVisible" to costVisible,
            "costSAR" to if (costVisible) finalSar else 0.0,
            "costUSD" to if (costVisible) finalUsd else 0.0,
            "costYER" to if (costVisible) finalYer else 0.0,
            "hasExceptionalAddendum" to finalAddendum,
            "addendumDescription" to if (finalAddendum) finalAddDesc else "",
            "addendumCostImpact" to if (finalAddendum && costVisible) finalAddCost else "",
            "timeline" to timelineMaps,
            "updatedAt" to FieldValue.serverTimestamp()
        )

        val batch = db.batch()
        batch.update(db.collection("devices").document(current.id), updateMap)
        batch.set(db.collection("public_statuses").document(current.publicId), publicPayload)

        if (addendumJustTriggered && allowAddendum) {
            batch.set(
                db.collection("notifications").document(ArabicNormalizer.generateId("ntf")),
                hashMapOf(
                    "type" to "addendum",
                    "title" to "ظهر ملحق استثنائي — ${current.customerName}",
                    "body" to finalAddDesc.ifBlank { "ملحق استثنائي للجهاز $finalType" },
                    "targetType" to "device",
                    "targetId" to current.id,
                    "isRead" to false,
                    "createdByEmail" to actorEmail.take(160),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        } else if (statusChanged) {
            val isDelayed = nextStatus == DeviceStatus.DELAYED
            batch.set(
                db.collection("notifications").document(ArabicNormalizer.generateId("ntf")),
                hashMapOf(
                    "type" to if (isDelayed) "delayed" else "status_change",
                    "title" to if (isDelayed) "تنبيه تأخر جهاز — ${current.customerName}" else "تغيير حالة جهاز — ${current.customerName}",
                    "body" to "$finalType ← ${nextStatus.label}",
                    "targetType" to "device",
                    "targetId" to current.id,
                    "isRead" to false,
                    "createdByEmail" to actorEmail.take(160),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }

        batch.commit().await()
    }

    suspend fun deleteDevice(device: DeviceRecord) {
        val batch = db.batch()
        batch.delete(db.collection("devices").document(device.id))
        batch.delete(db.collection("public_statuses").document(device.publicId))
        batch.commit().await()
    }

    suspend fun replyToInquiry(inquiryId: String, replyText: String, actorEmail: String) {
        val cleanReply = replyText.trim().take(1000)
        val batch = db.batch()
        batch.update(
            db.collection("inquiries").document(inquiryId),
            mapOf(
                "status" to "replied",
                "replyText" to cleanReply,
                "repliedByEmail" to actorEmail.take(160),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.update(
            db.collection("public_inquiry_replies").document(inquiryId),
            mapOf(
                "status" to "replied",
                "replyText" to cleanReply,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
    }

    suspend fun convertInquiryToDevice(inquiry: CustomerInquiry, actorEmail: String, isOwnerRole: Boolean): String {
        val devId = createDevice(
            customerName = inquiry.customerName,
            phone = inquiry.phone,
            deviceType = inquiry.deviceType.ifBlank { "جهاز للعميل" },
            faultDescription = inquiry.message,
            receivedAtLabel = ArabicNormalizer.nowLabelArabic(),
            inspectionMode = InspectionMode.AT_DELIVERY,
            internalNotes = "محوّل من استفسار العميل",
            actorEmail = actorEmail,
            isOwnerRole = isOwnerRole
        )
        val batch = db.batch()
        batch.update(
            db.collection("inquiries").document(inquiry.id),
            mapOf(
                "status" to "converted",
                "convertedDeviceId" to devId,
                "repliedByEmail" to actorEmail.take(160),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.update(
            db.collection("public_inquiry_replies").document(inquiry.id),
            mapOf(
                "status" to "converted",
                "replyText" to "تم اعتماد الاستفسار وتحويله إلى طلب صيانة مسجل في المحل.",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        return devId
    }

    suspend fun markNotificationRead(id: String) {
        db.collection("notifications").document(id).update("isRead", true).await()
    }

    suspend fun markSearchEventRead(id: String) {
        db.collection("search_events").document(id).update("isRead", true).await()
    }

    suspend fun markNotificationRequestHandled(id: String) {
        db.collection("notification_requests").document(id).update(
            mapOf(
                "status" to "handled",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun saveStaffInvite(invite: StaffInvite) {
        val emailLower = invite.email.trim().lowercase(Locale.ROOT).take(160)
        val key = ArabicNormalizer.safeEmailKey(emailLower)
        val ref = db.collection("staff_invites").document(key)
        val snap = ref.get().await()
        if (snap.exists()) {
            ref.update(
                mapOf(
                    "displayName" to invite.displayName.trim().take(120),
                    "role" to invite.role,
                    "active" to invite.active,
                    "canEnterCost" to invite.canEnterCost,
                    "canTriggerAddendum" to invite.canTriggerAddendum,
                    "canReplyInquiries" to invite.canReplyInquiries,
                    "canSendNotifications" to invite.canSendNotifications,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            ref.set(
                hashMapOf(
                    "email" to emailLower,
                    "displayName" to invite.displayName.trim().take(120),
                    "role" to invite.role,
                    "active" to invite.active,
                    "canEnterCost" to invite.canEnterCost,
                    "canTriggerAddendum" to invite.canTriggerAddendum,
                    "canReplyInquiries" to invite.canReplyInquiries,
                    "canSendNotifications" to invite.canSendNotifications,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun deleteStaffInvite(id: String) {
        db.collection("staff_invites").document(id).delete().await()
    }

    suspend fun saveShopSettings(settings: ShopSettings) {
        val payload = hashMapOf<String, Any>(
            "callPhone1" to settings.callPhone1.trim().take(20),
            "callPhone2" to settings.callPhone2.trim().take(20),
            "whatsappPhone" to settings.whatsappPhone.trim().take(20),
            "address" to settings.address.trim().take(200),
            "workingHours" to settings.workingHours.trim().take(120),
            "heroTagline" to settings.heroTagline.trim().take(200),
            "exchangeRateSarToYer" to settings.exchangeRateSarToYer.coerceIn(1.0, 100000.0),
            "exchangeRateUsdToYer" to settings.exchangeRateUsdToYer.coerceIn(1.0, 100000.0),
            "exchangeRateUsdToSar" to settings.exchangeRateUsdToSar.coerceIn(0.1, 1000.0),
            "smsSenderName" to settings.smsSenderName.trim().take(60),
            "smsTemplateStatus" to settings.smsTemplateStatus.trim().take(500),
            "smsTemplateReady" to settings.smsTemplateReady.trim().take(500),
            "smsTemplateAddendum" to settings.smsTemplateAddendum.trim().take(500),
            "privacyPolicyText" to settings.privacyPolicyText.trim().take(2000),
            "apkDownloadUrl" to settings.apkDownloadUrl.trim().take(500),
            "staffApkDownloadUrl" to settings.staffApkDownloadUrl.trim().take(500),
            "ownerApkDownloadUrl" to settings.ownerApkDownloadUrl.trim().take(500),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection("settings").document("shop").set(payload).await()
    }

    private suspend fun upsertCandidateInBucket(
        collection: String,
        bucketKey: String,
        candidate: PublicCandidate
    ) {
        val ref = db.collection(collection).document(bucketKey)
        val snap = ref.get().await()
        val existingRaw = (snap.get("items") as? List<*>)?.mapNotNull { item ->
            @Suppress("UNCHECKED_CAST")
            val m = item as? Map<String, Any?> ?: return@mapNotNull null
            PublicCandidate(
                publicId = m["publicId"] as? String ?: return@mapNotNull null,
                customerName = m["customerName"] as? String ?: "",
                customerNameNormalized = m["customerNameNormalized"] as? String ?: "",
                phoneMasked = m["phoneMasked"] as? String ?: "",
                phoneHash = m["phoneHash"] as? String ?: "",
                deviceType = m["deviceType"] as? String ?: ""
            )
        } ?: emptyList()

        val merged = (listOf(candidate) + existingRaw.filter { it.publicId != candidate.publicId }).take(50)
        val serialized = merged.map {
            mapOf(
                "publicId" to it.publicId,
                "customerName" to it.customerName,
                "customerNameNormalized" to it.customerNameNormalized,
                "phoneMasked" to it.phoneMasked,
                "phoneHash" to it.phoneHash,
                "deviceType" to it.deviceType
            )
        }
        ref.set(
            hashMapOf(
                "items" to serialized,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    private fun parseDevice(d: DocumentSnapshot): DeviceRecord? {
        val publicId = d.getString("publicId") ?: return null
        val timelineRaw = (d.get("timeline") as? List<*>)?.mapNotNull { entry ->
            @Suppress("UNCHECKED_CAST")
            val m = entry as? Map<String, Any?> ?: return@mapNotNull null
            TimelineEntry(
                status = DeviceStatus.fromKey(m["status"] as? String),
                timestampIso = m["timestampIso"] as? String ?: "",
                note = m["note"] as? String ?: "",
                byEmail = m["byEmail"] as? String ?: ""
            )
        } ?: emptyList()

        val logsRaw = (d.get("notificationsLog") as? List<*>)?.mapNotNull { entry ->
            @Suppress("UNCHECKED_CAST")
            val m = entry as? Map<String, Any?> ?: return@mapNotNull null
            NotificationLogEntry(
                channel = m["channel"] as? String ?: "none",
                deliveryStatus = m["deliveryStatus"] as? String ?: "not_sent",
                message = m["message"] as? String ?: "",
                sentAtIso = m["sentAtIso"] as? String ?: "",
                sentByEmail = m["sentByEmail"] as? String ?: ""
            )
        } ?: emptyList()

        return DeviceRecord(
            id = d.id,
            publicId = publicId,
            customerName = d.getString("customerName") ?: "",
            customerNameNormalized = d.getString("customerNameNormalized") ?: "",
            phone = d.getString("phone") ?: "",
            phoneNormalized = d.getString("phoneNormalized") ?: "",
            phoneMasked = d.getString("phoneMasked") ?: "",
            phoneHash = d.getString("phoneHash") ?: "",
            deviceType = d.getString("deviceType") ?: "",
            faultDescription = d.getString("faultDescription") ?: "",
            receivedAtLabel = d.getString("receivedAtLabel") ?: "",
            inspectionMode = InspectionMode.fromKey(d.getString("inspectionMode")),
            status = DeviceStatus.fromKey(d.getString("status")),
            internalNotes = d.getString("internalNotes") ?: "",
            costSAR = d.getDouble("costSAR") ?: 0.0,
            costUSD = d.getDouble("costUSD") ?: 0.0,
            costYER = d.getDouble("costYER") ?: 0.0,
            hideCostFromCustomer = d.getBoolean("hideCostFromCustomer") ?: false,
            hasExceptionalAddendum = d.getBoolean("hasExceptionalAddendum") ?: false,
            addendumDescription = d.getString("addendumDescription") ?: "",
            addendumCostImpact = d.getString("addendumCostImpact") ?: "",
            timeline = timelineRaw,
            notificationsLog = logsRaw,
            createdByEmail = d.getString("createdByEmail") ?: "",
            assignedStaffEmail = d.getString("assignedStaffEmail") ?: "",
            assignedStaffName = d.getString("assignedStaffName") ?: "",
            createdAtAny = d.get("createdAt")
        )
    }
}
