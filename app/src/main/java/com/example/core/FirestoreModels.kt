package com.example.core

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
  val displayName: String = "",
  val email: String = "",
  val phoneNumber: String = "",
  val passwordHash: String = "",
  val role: String = "CUSTOMER",
  val preferredLanguage: String = "EN",
  val walletBalance: Double = 0.0,
  val kycStatus: String = "NONE",
  val accountStatus: String = "ACTIVE",
  val activeGigSlot: String = "",
  val vehicleNumber: String = "",
  val onlineActive: Boolean = false,
  val currentLat: Double = 30.7333,
  val currentLng: Double = 76.7794,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Restaurant(
  @DocumentId val id: String = "",
  val ownerId: String = "",
  val name: String = "",
  val cuisine: String = "",
  val address: String = "",
  val city: String = "",
  val lat: Double = 30.7333,
  val lng: Double = 76.7794,
  val rating: Double = 4.5,
  val prepTimeMinutes: Long = 25L,
  val vegOnly: Boolean = false,
  val listingActive: Boolean = false,
  val kycApproved: Boolean = false,
  val fssaiNumber: String = "",
  val panNumber: String = "",
  val gstinNumber: String = "",
  val shopPhotoUri: String = "",
  val virtualNumber: String = "+91 44 4012 8821",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MenuItem(
  @DocumentId val id: String = "",
  val restaurantId: String = "",
  val ownerId: String = "",
  val name: String = "",
  val description: String = "",
  val category: String = "Mains",
  val price: Double = 0.0,
  val veg: Boolean = true,
  val available: Boolean = true,
  val listingActive: Boolean = true,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class KycSubmission(
  @DocumentId val id: String = "",
  val userId: String = "",
  val role: String = "PARTNER",
  val applicantName: String = "",
  val businessName: String = "",
  val phoneNumber: String = "",
  val panNumber: String = "",
  val fssaiNumber: String = "",
  val gstinNumber: String = "",
  val dlOrAadharNumber: String = "",
  val vehicleNumber: String = "",
  val bankAccountNumber: String = "",
  val ifscCode: String = "",
  val panPhotoUri: String = "",
  val fssaiPhotoUri: String = "",
  val shopPhotoUri: String = "",
  val selfiePhotoUri: String = "",
  val status: String = "PENDING",
  val adminRemarks: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Order(
  @DocumentId val id: String = "",
  val customerId: String = "",
  val customerName: String = "",
  val restaurantId: String = "",
  val restaurantOwnerId: String = "",
  val restaurantName: String = "",
  val driverId: String = "",
  val driverName: String = "",
  val itemsSummary: String = "",
  val itemCount: Long = 1L,
  val subtotal: Double = 0.0,
  val platformFee: Double = 5.0,
  val donateFee: Double = 2.0,
  val supplyFee: Double = 3.0,
  val deliveryFee: Double = 0.0,
  val totalAmount: Double = 0.0,
  val distanceKm: Double = 0.0,
  val paymentMethod: String = "COD",
  val paymentReference: String = "",
  val paymentStatus: String = "COD_DUE",
  val status: String = "PLACED",
  val pickupOtp: String = "1234",
  val restaurantLat: Double = 30.7333,
  val restaurantLng: Double = 76.7794,
  val customerLat: Double = 30.7500,
  val customerLng: Double = 76.7900,
  val driverLat: Double = 30.7333,
  val driverLng: Double = 76.7794,
  val driverHeadingDeg: Double = 0.0,
  val trackingMode: String = "LIVE_GPS",
  val deliveryAddress: String = "",
  val restaurantVirtualNumber: String = "+91 44 4012 8821",
  val driverVirtualNumber: String = "+91 80 4419 7701",
  val customerVirtualNumber: String = "+91 22 4891 1022",
  val driverPayout: Double = 0.0,
  val nightFareBonus: Double = 0.0,
  val distanceBonus: Double = 0.0,
  val timeline: List<String> = emptyList(),
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class GigBooking(
  @DocumentId val id: String = "",
  val driverId: String = "",
  val driverName: String = "",
  val slotLabel: String = "",
  val dateIso: String = "",
  val startHourIst: Long = 8L,
  val endHourIst: Long = 10L,
  val nightFareSlot: Boolean = false,
  val status: String = "BOOKED",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WithdrawalRequest(
  @DocumentId val id: String = "",
  val userId: String = "",
  val userName: String = "",
  val role: String = "DELIVERY",
  val amount: Double = 0.0,
  val bonusIncluded: Double = 0.0,
  val upiOrBank: String = "",
  val status: String = "PENDING",
  val adminNote: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PaymentVerification(
  @DocumentId val id: String = "",
  val userId: String = "",
  val userName: String = "",
  val orderId: String = "",
  val purpose: String = "ORDER_ONLINE",
  val amount: Double = 0.0,
  val utrReference: String = "",
  val methodLabel: String = "UPI",
  val status: String = "PENDING",
  val adminNote: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CallSession(
  @DocumentId val id: String = "",
  val orderId: String = "",
  val callerId: String = "",
  val callerName: String = "",
  val callerRole: String = "",
  val calleeId: String = "",
  val calleeName: String = "",
  val calleeRole: String = "",
  val virtualNumber: String = "+91 44 4012 8821",
  val status: String = "RINGING",
  val offerSdp: String = "",
  val answerSdp: String = "",
  val iceCandidates: List<String> = emptyList(),
  val durationSeconds: Long = 0L,
  val recordingSaved: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SupportTicket(
  @DocumentId val id: String = "",
  val userId: String = "",
  val userName: String = "",
  val userRole: String = "CUSTOMER",
  val orderId: String = "",
  val subject: String = "",
  val message: String = "",
  val supportPhone: String = "+91 9779502674",
  val status: String = "OPEN",
  val adminReply: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PlatformSettings(
  @DocumentId val id: String = "config",
  val platformFee: Double = 5.0,
  val donateFee: Double = 2.0,
  val supplyFee: Double = 3.0,
  val freeDeliveryRadiusKm: Double = 7.0,
  val perKmFeeAboveFree: Double = 12.0,
  val nightFareStartHourIst: Long = 22L,
  val nightFareBonus: Double = 25.0,
  val quickDropBonusKm: Double = 3.0,
  val quickDropBonusAmount: Double = 15.0,
  val longDistanceBonusAmount: Double = 30.0,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class CartEntry(
  val item: MenuItem,
  val quantity: Int,
)
