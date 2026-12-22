package com.example.data

import com.example.core.OperationType
import com.example.core.SelcomPaymentConfig
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Date

class MakaziRepository(
    val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUid(): String {
        val uid = auth.currentUser?.uid
        require(!uid.isNullOrBlank()) { "User must be signed in with Google." }
        return uid
    }

    private fun cleanMap(vararg pairs: Pair<String, Any?>): Map<String, Any> {
        val result = mutableMapOf<String, Any>()
        for ((k, v) in pairs) {
            if (v != null) result[k] = v
        }
        return result
    }

    // --- Profile ---
    fun observeMyProfile(uid: String): Flow<UserProfile?> =
        db.collection("users").document(uid).snapshots().map { snap ->
            if (snap.exists()) snap.toObject(UserProfile::class.java, ServerTimestampBehavior.ESTIMATE) else null
        }

    suspend fun createProfile(
        fullName: String,
        phone: String,
        role: String,
        region: String,
        district: String,
        language: String,
        trialDays: Long = 14L
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val email = auth.currentUser?.email ?: return Result.failure(IllegalStateException("Missing email"))
        val path = "users/$uid"
        return try {
            val safeRole = when {
                role == "admin" && email.equals(SelcomPaymentConfig.BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true) && auth.currentUser?.isEmailVerified == true -> "admin"
                role == "landlord" -> "landlord"
                else -> "tenant"
            }
            val data = cleanMap(
                "userId" to uid,
                "fullName" to fullName.trim().take(100),
                "email" to email.trim().take(160),
                "phone" to phone.trim().take(30).ifBlank { null },
                "role" to safeRole,
                "status" to "active",
                "region" to region.trim().take(60).ifBlank { null },
                "district" to district.trim().take(60).ifBlank { null },
                "language" to if (language == "en") "en" else "sw",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.document(path).set(data).await()

            // Automatically start free trial for eligible new landlords
            if (safeRole == "landlord") {
                val safeDays = trialDays.coerceIn(1L, 90L)
                val expiry = Timestamp(Date(System.currentTimeMillis() + safeDays * 86_400_000L))
                val subData = cleanMap(
                    "landlordId" to uid,
                    "planId" to "free_trial",
                    "planName" to if (language == "en") "Free Trial ($safeDays days)" else "Majaribio Bure (Siku $safeDays)",
                    "status" to "trial",
                    "startedAt" to FieldValue.serverTimestamp(),
                    "expiresAt" to expiry,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                db.collection("landlord_subscriptions").document(uid).set(subData).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMyProfile(
        fullName: String,
        phone: String,
        region: String,
        district: String,
        language: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val updates = cleanMap(
                "fullName" to fullName.trim().take(100),
                "phone" to phone.trim().take(30),
                "region" to region.trim().take(60),
                "district" to district.trim().take(60),
                "language" to if (language == "en") "en" else "sw",
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.document(path).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateLanguage(language: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            db.collection("users").document(uid).update(
                mapOf("language" to if (language == "en") "en" else "sw", "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    // --- Properties & Rooms ---
    fun observeApprovedProperties(): Flow<List<Property>> =
        db.collection("properties")
            .whereEqualTo("published", true)
            .whereEqualTo("approvalStatus", "approved")
            .snapshots()
            .map { snap ->
                snap.toObjects(Property::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeLandlordProperties(uid: String): Flow<List<Property>> =
        db.collection("properties")
            .whereEqualTo("ownerId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(Property::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeRoomsForProperty(propertyId: String, isOwnerOrAdmin: Boolean, uid: String): Flow<List<Room>> {
        val base = db.collection("properties").document(propertyId).collection("rooms")
        val query = if (isOwnerOrAdmin) base.whereEqualTo("ownerId", uid) else base.whereEqualTo("published", true)
        return query.snapshots().map { snap ->
            snap.toObjects(Room::class.java, ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.roomNumber }
        }
    }

    suspend fun createProperty(
        ownerName: String,
        ownerPhone: String,
        title: String,
        description: String,
        region: String,
        district: String,
        ward: String,
        locationText: String,
        houseType: String,
        monthlyRentTzs: Long,
        roomsCount: Long,
        availableRooms: Long,
        imageKey: String,
        amenities: String,
        autoApproveAsAdmin: Boolean = false
    ): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val docRef = db.collection("properties").document()
        return try {
            require(title.trim().length >= 3) { "Title must be at least 3 characters" }
            require(description.trim().length >= 5) { "Description must be at least 5 characters" }
            require(monthlyRentTzs > 0L) { "Monthly rent must be positive" }
            val payload = cleanMap(
                "ownerId" to uid,
                "ownerName" to ownerName.trim().take(100),
                "ownerPhone" to ownerPhone.trim().take(30).ifBlank { null },
                "title" to title.trim().take(120),
                "description" to description.trim().take(2000),
                "region" to region.trim().take(60),
                "district" to district.trim().take(60),
                "ward" to ward.trim().take(60).ifBlank { null },
                "locationText" to locationText.trim().take(160).ifBlank { null },
                "houseType" to houseType.trim().take(40),
                "monthlyRentTzs" to monthlyRentTzs,
                "roomsCount" to roomsCount.coerceIn(1L, 200L),
                "availableRooms" to availableRooms.coerceIn(0L, 200L),
                "imageKey" to imageKey.ifBlank { "apt" },
                "amenities" to amenities.trim().take(400).ifBlank { null },
                "published" to true,
                "approvalStatus" to if (autoApproveAsAdmin) "approved" else "pending",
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

    suspend fun togglePropertyPublished(propertyId: String, published: Boolean): Result<Unit> =
        try {
            db.collection("properties").document(propertyId).update(
                mapOf("published" to published, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "properties/$propertyId")
            Result.failure(e)
        }

    suspend fun addRoom(
        propertyId: String,
        roomNumber: String,
        title: String,
        monthlyRentTzs: Long,
        description: String
    ): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val docRef = db.collection("properties").document(propertyId).collection("rooms").document()
        return try {
            val payload = cleanMap(
                "ownerId" to uid,
                "propertyId" to propertyId,
                "published" to true,
                "roomNumber" to roomNumber.trim().take(30),
                "title" to title.trim().take(100),
                "monthlyRentTzs" to monthlyRentTzs.coerceAtLeast(1L),
                "occupied" to false,
                "description" to description.trim().take(500).ifBlank { null },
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

    suspend fun toggleRoomOccupied(propertyId: String, roomId: String, occupied: Boolean): Result<Unit> =
        try {
            db.collection("properties").document(propertyId).collection("rooms").document(roomId)
                .update(mapOf("occupied" to occupied, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "properties/$propertyId/rooms/$roomId")
            Result.failure(e)
        }

    // --- Applications ---
    fun observeTenantApplications(uid: String): Flow<List<RentalApplication>> =
        db.collection("rental_applications")
            .whereEqualTo("tenantId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(RentalApplication::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    fun observeLandlordApplications(uid: String): Flow<List<RentalApplication>> =
        db.collection("rental_applications")
            .whereEqualTo("landlordId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(RentalApplication::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }

    suspend fun submitApplication(
        property: Property,
        tenantName: String,
        tenantPhone: String,
        roomTitle: String,
        moveInDate: String,
        message: String
    ): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val docRef = db.collection("rental_applications").document()
        return try {
            val payload = cleanMap(
                "tenantId" to uid,
                "tenantName" to tenantName.trim().take(100),
                "tenantPhone" to tenantPhone.trim().take(30).ifBlank { null },
                "landlordId" to property.ownerId,
                "propertyId" to property.id,
                "propertyTitle" to property.title.take(120),
                "roomTitle" to roomTitle.trim().take(100).ifBlank { null },
                "monthlyRentTzs" to property.monthlyRentTzs,
                "moveInDate" to moveInDate.trim().take(40).ifBlank { null },
                "message" to message.trim().take(1000).ifBlank { null },
                "status" to "pending",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            sendNotification(
                recipientId = property.ownerId,
                title = "Ombi Jipya la Kupanga",
                body = "$tenantName ameomba kupanga ${property.title}.",
                category = "application"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun decideApplication(
        application: RentalApplication,
        approve: Boolean,
        landlordName: String
    ): Result<Unit> = try {
        val uid = requireUid()
        val newStatus = if (approve) "approved" else "rejected"
        db.collection("rental_applications").document(application.id)
            .update(mapOf("status" to newStatus, "updatedAt" to FieldValue.serverTimestamp()))
            .await()

        if (approve) {
            val leaseRef = db.collection("leases").document()
            val leaseData = cleanMap(
                "tenantId" to application.tenantId,
                "tenantName" to application.tenantName,
                "landlordId" to uid,
                "landlordName" to landlordName.take(100),
                "propertyId" to application.propertyId,
                "propertyTitle" to application.propertyTitle,
                "roomTitle" to application.roomTitle.ifBlank { null },
                "monthlyRentTzs" to application.monthlyRentTzs,
                "startDate" to application.moveInDate.ifBlank { "2026-12-25" },
                "endDate" to "2027-12-25",
                "terms" to "Malipo ya kodi ya kila mwezi kupitia Selcom ndani ya Makazi Kiganjani.",
                "status" to "active",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            leaseRef.set(leaseData).await()
        }

        sendNotification(
            recipientId = application.tenantId,
            title = if (approve) "Ombi Limekubaliwa" else "Ombi Limekataliwa",
            body = if (approve) "Ombi lako la ${application.propertyTitle} limekubaliwa! Mkataba umeundwa."
            else "Samahani, ombi lako la ${application.propertyTitle} halikukubaliwa.",
            category = "application"
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "rental_applications/${application.id}")
        Result.failure(e)
    }

    // --- Leases ---
    fun observeTenantLeases(uid: String): Flow<List<Lease>> =
        db.collection("leases").whereEqualTo("tenantId", uid).snapshots().map { snap ->
            snap.toObjects(Lease::class.java, ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    fun observeLandlordLeases(uid: String): Flow<List<Lease>> =
        db.collection("leases").whereEqualTo("landlordId", uid).snapshots().map { snap ->
            snap.toObjects(Lease::class.java, ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    // --- Invoices & Selcom Payments ---
    fun observeTenantInvoices(uid: String): Flow<List<RentInvoice>> =
        db.collection("rent_invoices").whereEqualTo("tenantId", uid).snapshots().map { snap ->
            snap.toObjects(RentInvoice::class.java, ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    fun observeLandlordInvoices(uid: String): Flow<List<RentInvoice>> =
        db.collection("rent_invoices").whereEqualTo("landlordId", uid).snapshots().map { snap ->
            snap.toObjects(RentInvoice::class.java, ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    suspend fun createRentInvoice(
        lease: Lease,
        periodLabel: String,
        dueDate: String,
        amountTzs: Long
    ): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val docRef = db.collection("rent_invoices").document()
        return try {
            val payload = cleanMap(
                "tenantId" to lease.tenantId,
                "tenantName" to lease.tenantName,
                "landlordId" to uid,
                "propertyId" to lease.propertyId,
                "propertyTitle" to lease.propertyTitle,
                "leaseId" to lease.id,
                "periodLabel" to periodLabel.trim().take(60),
                "dueDate" to dueDate.trim().take(40),
                "amountTzs" to amountTzs.coerceAtLeast(1L),
                "status" to "unpaid",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            sendNotification(
                recipientId = lease.tenantId,
                title = "Ankara Mpya ya Kodi",
                body = "${lease.propertyTitle} ($periodLabel) - TZS $amountTzs. Mwisho: $dueDate.",
                category = "invoice"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeTenantPayments(uid: String): Flow<List<RentPayment>> =
        db.collection("rent_payments").whereEqualTo("tenantId", uid).snapshots().map { snap ->
            snap.toObjects(RentPayment::class.java, ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    fun observeLandlordPayments(uid: String): Flow<List<RentPayment>> =
        db.collection("rent_payments").whereEqualTo("landlordId", uid).snapshots().map { snap ->
            snap.toObjects(RentPayment::class.java, ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    suspend fun initiateSelcomRentPayment(
        invoice: RentInvoice,
        phoneNumber: String,
        channel: String
    ): Result<String> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val normalizedPhone = SelcomPaymentConfig.normalizeTzPhone(phoneNumber)
        if (!SelcomPaymentConfig.isValidTzPhone(normalizedPhone)) {
            return Result.failure(IllegalArgumentException("Tumia namba sahihi ya Tanzania (mfano 255712345678)."))
        }
        val reference = SelcomPaymentConfig.generateReference("MKR")
        val payRef = db.collection("rent_payments").document()
        return try {
            val payload = cleanMap(
                "tenantId" to uid,
                "tenantName" to invoice.tenantName,
                "landlordId" to invoice.landlordId,
                "invoiceId" to invoice.id,
                "propertyTitle" to invoice.propertyTitle,
                "periodLabel" to invoice.periodLabel,
                "phoneNumber" to normalizedPhone,
                "provider" to SelcomPaymentConfig.PROVIDER_NAME,
                "channel" to channel,
                "reference" to reference,
                "amountTzs" to invoice.amountTzs,
                "status" to "awaiting_verification",
                "note" to "Inasubiri uthibitisho wa webhook ya Selcom au msimamizi.",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            payRef.set(payload).await()
            db.collection("rent_invoices").document(invoice.id).update(
                mapOf(
                    "status" to "pending_payment",
                    "lastPaymentRef" to reference,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            sendNotification(
                recipientId = invoice.landlordId,
                title = "Ombi la Malipo (Selcom)",
                body = "${invoice.tenantName} ameanzisha malipo $reference kwa ${invoice.periodLabel}.",
                category = "payment"
            )
            Result.success(reference)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, payRef.path)
            Result.failure(e)
        }
    }

    // --- Maintenance ---
    fun observeTenantMaintenance(uid: String): Flow<List<MaintenanceRequest>> =
        db.collection("maintenance_requests").whereEqualTo("tenantId", uid).snapshots().map { snap ->
            snap.toObjects(MaintenanceRequest::class.java, ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    fun observeLandlordMaintenance(uid: String): Flow<List<MaintenanceRequest>> =
        db.collection("maintenance_requests").whereEqualTo("landlordId", uid).snapshots().map { snap ->
            snap.toObjects(MaintenanceRequest::class.java, ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    suspend fun submitMaintenance(
        lease: Lease,
        title: String,
        description: String,
        priority: String
    ): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val docRef = db.collection("maintenance_requests").document()
        return try {
            val payload = cleanMap(
                "tenantId" to uid,
                "tenantName" to lease.tenantName,
                "landlordId" to lease.landlordId,
                "propertyId" to lease.propertyId,
                "propertyTitle" to lease.propertyTitle,
                "title" to title.trim().take(120),
                "description" to description.trim().take(1000),
                "priority" to if (priority in listOf("low", "medium", "high")) priority else "medium",
                "status" to "open",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            sendNotification(
                recipientId = lease.landlordId,
                title = "Ombi la Matengenezo",
                body = "${lease.propertyTitle}: $title",
                category = "maintenance"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateMaintenanceStatus(reqId: String, status: String): Result<Unit> =
        try {
            db.collection("maintenance_requests").document(reqId).update(
                mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "maintenance_requests/$reqId")
            Result.failure(e)
        }

    // --- Reviews ---
    fun observePublicReviews(): Flow<List<PropertyReview>> =
        db.collection("reviews").whereEqualTo("publicVisible", true).snapshots().map { snap ->
            snap.toObjects(PropertyReview::class.java, ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    suspend fun submitReview(propertyId: String, tenantName: String, rating: Int, comment: String): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val docRef = db.collection("reviews").document()
        return try {
            val payload = cleanMap(
                "propertyId" to propertyId,
                "tenantId" to uid,
                "tenantName" to tenantName.trim().take(100),
                "rating" to rating.coerceIn(1, 5).toLong(),
                "comment" to comment.trim().take(600),
                "publicVisible" to true,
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

    // --- Messages & Notifications ---
    fun observeMessages(uid: String): Flow<List<ChatMessage>> =
        db.collection("messages").whereArrayContains("participantIds", uid).snapshots().map { snap ->
            snap.toObjects(ChatMessage::class.java, ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.createdAt ?: Timestamp(0, 0) }
        }

    suspend fun sendMessage(
        senderName: String,
        recipientId: String,
        propertyId: String,
        propertyTitle: String,
        body: String
    ): Result<Unit> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        if (recipientId.isBlank() || recipientId == uid) {
            return Result.failure(IllegalArgumentException("Mpokeaji si sahihi."))
        }
        val docRef = db.collection("messages").document()
        return try {
            val payload = cleanMap(
                "senderId" to uid,
                "senderName" to senderName.trim().take(100),
                "recipientId" to recipientId,
                "propertyId" to propertyId.ifBlank { null },
                "propertyTitle" to propertyTitle.take(120).ifBlank { null },
                "participantIds" to listOf(uid, recipientId).distinct(),
                "body" to body.trim().take(1200),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            sendNotification(
                recipientId = recipientId,
                title = "Ujumbe mpya kutoka $senderName",
                body = body.trim().take(120),
                category = "message"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeNotifications(uid: String): Flow<List<NotificationItem>> =
        db.collection("notifications").whereEqualTo("recipientId", uid).snapshots().map { snap ->
            snap.toObjects(NotificationItem::class.java, ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    suspend fun sendNotification(recipientId: String, title: String, body: String, category: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (recipientId.isBlank()) return Result.success(Unit)
        val docRef = db.collection("notifications").document()
        return try {
            val payload = cleanMap(
                "recipientId" to recipientId,
                "senderId" to uid,
                "title" to title.take(120),
                "body" to body.take(600),
                "category" to category.take(40),
                "read" to false,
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

    suspend fun markNotificationRead(notifId: String): Result<Unit> =
        try {
            db.collection("notifications").document(notifId).update(
                mapOf("read" to true, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "notifications/$notifId")
            Result.failure(e)
        }
}
