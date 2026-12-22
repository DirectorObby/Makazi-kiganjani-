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

class AdminSubscriptionRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUid(): String {
        val uid = auth.currentUser?.uid
        require(!uid.isNullOrBlank()) { "User must be signed in." }
        return uid
    }

    private fun cleanMap(vararg pairs: Pair<String, Any?>): Map<String, Any> {
        val map = mutableMapOf<String, Any>()
        for ((k, v) in pairs) if (v != null) map[k] = v
        return map
    }

    // --- Shared settings & plans ---
    fun observePlatformSettings(): Flow<AdminSettings?> =
        db.collection("admin_settings").document("platform").snapshots().map { snap ->
            if (snap.exists()) snap.toObject(AdminSettings::class.java, ServerTimestampBehavior.ESTIMATE) else null
        }

    fun observeActivePlans(): Flow<List<SubscriptionPlan>> =
        db.collection("subscription_plans").whereEqualTo("active", true).snapshots().map { snap ->
            snap.toObjects(SubscriptionPlan::class.java, ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.priceTzs }
        }

    fun observeAllPlansAdmin(): Flow<List<SubscriptionPlan>> =
        db.collection("subscription_plans").snapshots().map { snap ->
            snap.toObjects(SubscriptionPlan::class.java, ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.priceTzs }
        }

    fun observeMySubscription(landlordId: String): Flow<LandlordSubscription?> =
        db.collection("landlord_subscriptions").document(landlordId).snapshots().map { snap ->
            if (snap.exists()) snap.toObject(LandlordSubscription::class.java, ServerTimestampBehavior.ESTIMATE) else null
        }

    fun observeMySubTransactions(landlordId: String): Flow<List<SubscriptionTransaction>> =
        db.collection("subscription_transactions").whereEqualTo("landlordId", landlordId).snapshots().map { snap ->
            snap.toObjects(SubscriptionTransaction::class.java, ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    suspend fun ensureFreeTrial(landlordId: String, trialDays: Long, isEnglish: Boolean): Result<Unit> = try {
        val safeDays = trialDays.coerceIn(1L, 90L)
        val expiry = Timestamp(Date(System.currentTimeMillis() + safeDays * 86_400_000L))
        db.collection("landlord_subscriptions").document(landlordId).set(
            cleanMap(
                "landlordId" to landlordId,
                "planId" to "free_trial",
                "planName" to if (isEnglish) "Free Trial ($safeDays days)" else "Majaribio Bure (Siku $safeDays)",
                "status" to "trial",
                "startedAt" to FieldValue.serverTimestamp(),
                "expiresAt" to expiry,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "landlord_subscriptions/$landlordId")
        Result.failure(e)
    }

    suspend fun initiateSelcomSubscriptionPayment(
        landlordName: String,
        plan: SubscriptionPlan,
        phoneNumber: String,
        channel: String
    ): Result<String> {
        val uid = try { requireUid() } catch (e: Exception) { return Result.failure(e) }
        val normPhone = SelcomPaymentConfig.normalizeTzPhone(phoneNumber)
        if (!SelcomPaymentConfig.isValidTzPhone(normPhone)) {
            return Result.failure(IllegalArgumentException("Tumia namba sahihi ya Tanzania (2557...)."))
        }
        val reference = SelcomPaymentConfig.generateReference("MKS")
        val docRef = db.collection("subscription_transactions").document()
        return try {
            docRef.set(
                cleanMap(
                    "landlordId" to uid,
                    "landlordName" to landlordName.take(100),
                    "planId" to plan.id,
                    "planName" to plan.nameSw.ifBlank { plan.nameEn }.take(80),
                    "phoneNumber" to normPhone,
                    "provider" to SelcomPaymentConfig.PROVIDER_NAME,
                    "channel" to channel,
                    "reference" to reference,
                    "amountTzs" to plan.priceTzs.coerceAtLeast(1L),
                    "status" to "awaiting_verification",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(reference)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Admin-only Streams ---
    fun observeAllUsers(): Flow<List<UserProfile>> =
        db.collection("users").snapshots().map { snap ->
            snap.toObjects(UserProfile::class.java, ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    fun observeAllPropertiesAdmin(): Flow<List<Property>> =
        db.collection("properties").snapshots().map { snap ->
            snap.toObjects(Property::class.java, ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    fun observeAllRentPaymentsAdmin(): Flow<List<RentPayment>> =
        db.collection("rent_payments").snapshots().map { snap ->
            snap.toObjects(RentPayment::class.java, ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    fun observeAllSubTransactionsAdmin(): Flow<List<SubscriptionTransaction>> =
        db.collection("subscription_transactions").snapshots().map { snap ->
            snap.toObjects(SubscriptionTransaction::class.java, ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    fun observeAllSubscriptionsAdmin(): Flow<List<LandlordSubscription>> =
        db.collection("landlord_subscriptions").snapshots().map { snap ->
            snap.toObjects(LandlordSubscription::class.java, ServerTimestampBehavior.ESTIMATE)
        }

    fun observeAuditLogsAdmin(): Flow<List<AuditLog>> =
        db.collection("audit_logs").snapshots().map { snap ->
            snap.toObjects(AuditLog::class.java, ServerTimestampBehavior.ESTIMATE)
                .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }

    // --- Admin-only Mutations ---
    private suspend fun logAudit(action: String, targetType: String, targetId: String, details: String) {
        val uid = auth.currentUser?.uid ?: return
        val email = auth.currentUser?.email ?: SelcomPaymentConfig.BOOTSTRAP_ADMIN_EMAIL
        try {
            db.collection("audit_logs").document().set(
                cleanMap(
                    "actorId" to uid,
                    "actorEmail" to email.take(160),
                    "action" to action.take(80),
                    "targetType" to targetType.take(60),
                    "targetId" to targetId.take(128),
                    "details" to details.take(600),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
            // Do not crash primary action if audit write fails
        }
    }

    suspend fun setUserStatus(userId: String, status: String): Result<Unit> = try {
        db.collection("users").document(userId).update(
            mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        logAudit("user_status_$status", "user", userId, "Updated user status to $status")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/$userId")
        Result.failure(e)
    }

    suspend fun approveOrRejectProperty(propertyId: String, status: String): Result<Unit> = try {
        db.collection("properties").document(propertyId).update(
            mapOf("approvalStatus" to status, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        logAudit("property_$status", "property", propertyId, "Set approvalStatus=$status")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "properties/$propertyId")
        Result.failure(e)
    }

    suspend fun deletePropertyAdmin(propertyId: String): Result<Unit> = try {
        db.collection("properties").document(propertyId).delete().await()
        logAudit("property_deleted", "property", propertyId, "Removed property listing")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "properties/$propertyId")
        Result.failure(e)
    }

    suspend fun verifyRentPayment(payment: RentPayment, approve: Boolean): Result<Unit> = try {
        val status = if (approve) "completed" else "failed"
        val receipt = if (approve) "RCP-${payment.reference.takeLast(6)}" else ""
        db.collection("rent_payments").document(payment.id).update(
            cleanMap(
                "status" to status,
                "receiptNumber" to receipt.ifBlank { null },
                "note" to if (approve) "Imethibitishwa na msimamizi (Selcom)." else "Malipo hayakuthibitishwa.",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        db.collection("rent_invoices").document(payment.invoiceId).update(
            cleanMap(
                "status" to if (approve) "paid" else "unpaid",
                "paidAt" to if (approve) FieldValue.serverTimestamp() else null,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        logAudit("rent_payment_$status", "rent_payment", payment.id, "Ref ${payment.reference} -> $status")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "rent_payments/${payment.id}")
        Result.failure(e)
    }

    suspend fun verifySubscriptionPayment(
        tx: SubscriptionTransaction,
        approve: Boolean,
        durationDays: Long
    ): Result<Unit> = try {
        val status = if (approve) "completed" else "failed"
        db.collection("subscription_transactions").document(tx.id).update(
            mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp())
        ).await()

        if (approve) {
            val expiry = Timestamp(Date(System.currentTimeMillis() + durationDays.coerceAtLeast(1L) * 86_400_000L))
            db.collection("landlord_subscriptions").document(tx.landlordId).set(
                cleanMap(
                    "landlordId" to tx.landlordId,
                    "planId" to tx.planId,
                    "planName" to tx.planName,
                    "status" to "active",
                    "startedAt" to FieldValue.serverTimestamp(),
                    "expiresAt" to expiry,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        logAudit("sub_payment_$status", "subscription_transaction", tx.id, "Ref ${tx.reference} -> $status")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "subscription_transactions/${tx.id}")
        Result.failure(e)
    }

    suspend fun createSubscriptionPlan(
        nameSw: String,
        nameEn: String,
        priceTzs: Long,
        durationDays: Long,
        maxProperties: Long,
        features: String
    ): Result<Unit> {
        val docRef = db.collection("subscription_plans").document()
        return try {
            docRef.set(
                cleanMap(
                    "nameSw" to nameSw.trim().take(80),
                    "nameEn" to nameEn.trim().take(80),
                    "priceTzs" to priceTzs.coerceAtLeast(0L),
                    "durationDays" to durationDays.coerceIn(1L, 3650L),
                    "maxProperties" to maxProperties.coerceIn(1L, 5000L),
                    "features" to features.trim().take(600).ifBlank { null },
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAudit("plan_created", "subscription_plan", docRef.id, "Created plan $nameSw ($priceTzs TZS)")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun togglePlanActive(planId: String, active: Boolean): Result<Unit> = try {
        db.collection("subscription_plans").document(planId).update(
            mapOf("active" to active, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        logAudit("plan_active_$active", "subscription_plan", planId, "Set active=$active")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "subscription_plans/$planId")
        Result.failure(e)
    }

    suspend fun savePlatformSettings(
        trialDurationDays: Long,
        announcementSw: String,
        announcementEn: String,
        selcomMode: String,
        supportPhone: String
    ): Result<Unit> = try {
        db.collection("admin_settings").document("platform").set(
            cleanMap(
                "trialDurationDays" to trialDurationDays.coerceIn(1L, 90L),
                "platformAnnouncementSw" to announcementSw.trim().take(400),
                "platformAnnouncementEn" to announcementEn.trim().take(400),
                "selcomMode" to if (selcomMode == "production") "production" else "sandbox",
                "supportPhone" to supportPhone.trim().take(30),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        logAudit("settings_updated", "admin_settings", "platform", "Trial=$trialDurationDays days, mode=$selcomMode")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "admin_settings/platform")
        Result.failure(e)
    }

    suspend fun setLandlordSubscriptionStatus(landlordId: String, status: String, daysToAdd: Long = 30L): Result<Unit> = try {
        val expiry = Timestamp(Date(System.currentTimeMillis() + daysToAdd.coerceAtLeast(1L) * 86_400_000L))
        db.collection("landlord_subscriptions").document(landlordId).update(
            mapOf(
                "status" to status,
                "expiresAt" to expiry,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        logAudit("subscription_status_$status", "landlord_subscription", landlordId, "Set status=$status")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "landlord_subscriptions/$landlordId")
        Result.failure(e)
    }
}
