package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = "tenant",
    val status: String = "active",
    val region: String = "Dar es Salaam",
    val district: String = "",
    val language: String = "sw",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Property(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val ownerPhone: String = "",
    val title: String = "",
    val description: String = "",
    val region: String = "Dar es Salaam",
    val district: String = "",
    val ward: String = "",
    val locationText: String = "",
    val houseType: String = "Apartment",
    val monthlyRentTzs: Long = 0L,
    val roomsCount: Long = 1L,
    val availableRooms: Long = 1L,
    val imageKey: String = "apt",
    val amenities: String = "",
    val published: Boolean = true,
    val approvalStatus: String = "pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Room(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val propertyId: String = "",
    val published: Boolean = true,
    val roomNumber: String = "",
    val title: String = "",
    val monthlyRentTzs: Long = 0L,
    val occupied: Boolean = false,
    val description: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RentalApplication(
    @DocumentId val id: String = "",
    val tenantId: String = "",
    val tenantName: String = "",
    val tenantPhone: String = "",
    val landlordId: String = "",
    val propertyId: String = "",
    val propertyTitle: String = "",
    val roomTitle: String = "",
    val monthlyRentTzs: Long = 0L,
    val moveInDate: String = "",
    val message: String = "",
    val status: String = "pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Lease(
    @DocumentId val id: String = "",
    val tenantId: String = "",
    val tenantName: String = "",
    val landlordId: String = "",
    val landlordName: String = "",
    val propertyId: String = "",
    val propertyTitle: String = "",
    val roomTitle: String = "",
    val monthlyRentTzs: Long = 0L,
    val startDate: String = "",
    val endDate: String = "",
    val terms: String = "",
    val status: String = "active",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RentInvoice(
    @DocumentId val id: String = "",
    val tenantId: String = "",
    val tenantName: String = "",
    val landlordId: String = "",
    val propertyId: String = "",
    val propertyTitle: String = "",
    val leaseId: String = "",
    val periodLabel: String = "",
    val dueDate: String = "",
    val amountTzs: Long = 0L,
    val status: String = "unpaid",
    val lastPaymentRef: String = "",
    val paidAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RentPayment(
    @DocumentId val id: String = "",
    val tenantId: String = "",
    val tenantName: String = "",
    val landlordId: String = "",
    val invoiceId: String = "",
    val propertyTitle: String = "",
    val periodLabel: String = "",
    val phoneNumber: String = "",
    val provider: String = "SELCOM",
    val channel: String = "MPESA",
    val reference: String = "",
    val amountTzs: Long = 0L,
    val status: String = "awaiting_verification",
    val receiptNumber: String = "",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SubscriptionPlan(
    @DocumentId val id: String = "",
    val nameSw: String = "",
    val nameEn: String = "",
    val priceTzs: Long = 0L,
    val durationDays: Long = 30L,
    val maxProperties: Long = 5L,
    val features: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LandlordSubscription(
    @DocumentId val id: String = "",
    val landlordId: String = "",
    val planId: String = "",
    val planName: String = "",
    val status: String = "trial",
    val startedAt: Timestamp? = null,
    val expiresAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SubscriptionTransaction(
    @DocumentId val id: String = "",
    val landlordId: String = "",
    val landlordName: String = "",
    val planId: String = "",
    val planName: String = "",
    val phoneNumber: String = "",
    val provider: String = "SELCOM",
    val channel: String = "MPESA",
    val reference: String = "",
    val amountTzs: Long = 0L,
    val status: String = "awaiting_verification",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val recipientId: String = "",
    val senderId: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = "general",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val recipientId: String = "",
    val propertyId: String = "",
    val propertyTitle: String = "",
    val participantIds: List<String> = emptyList(),
    val body: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MaintenanceRequest(
    @DocumentId val id: String = "",
    val tenantId: String = "",
    val tenantName: String = "",
    val landlordId: String = "",
    val propertyId: String = "",
    val propertyTitle: String = "",
    val title: String = "",
    val description: String = "",
    val priority: String = "medium",
    val status: String = "open",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PropertyReview(
    @DocumentId val id: String = "",
    val propertyId: String = "",
    val tenantId: String = "",
    val tenantName: String = "",
    val rating: Long = 5L,
    val comment: String = "",
    val publicVisible: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminSettings(
    @DocumentId val id: String = "",
    val trialDurationDays: Long = 14L,
    val platformAnnouncementSw: String = "",
    val platformAnnouncementEn: String = "",
    val selcomMode: String = "sandbox",
    val supportPhone: String = "255700000000",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val actorId: String = "",
    val actorEmail: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
