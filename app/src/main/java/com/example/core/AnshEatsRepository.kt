package com.example.core

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AnshEatsRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

  private fun <T> Flow<T>.logFirestoreErrors(path: String): Flow<T> =
    catch { error ->
      val firestoreError =
        generateSequence(error) { it.cause }
          .filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>()
          .firstOrNull()
      if (firestoreError == null && error is CancellationException) throw error
      val ex = firestoreError ?: (error as? Exception)
      if (ex != null && auth.currentUser != null) {
        handleFirestoreError(ex, OperationType.LIST, path)
      }
      throw error
    }

  // --- USER PROFILE ---
  fun observeCurrentUserProfile(uid: String): Flow<UserProfile?> = flow {
    val activeUid = requireUserId()
    check(activeUid == uid) { "Auth UID mismatch" }
    val path = "users/$uid"
    emitAll(
      db.collection("users").document(uid)
        .snapshots()
        .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .logFirestoreErrors(path)
    )
  }

  suspend fun createOrLoadUserProfile(
    role: AppRole,
    displayName: String,
    phoneNumber: String,
    passwordPlain: String,
  ): Result<UserProfile> {
    val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
    val email = auth.currentUser?.email.orEmpty()
    val docRef = db.collection("users").document(uid)
    return try {
      val existing = docRef.get().await()
      if (existing.exists()) {
        val loaded = existing.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        if (loaded != null) return Result.success(loaded)
      }
      val safeRole = if (role == AppRole.ADMIN && email.equals("anshxff3@gmail.com", ignoreCase = true)) {
        "ADMIN"
      } else if (role == AppRole.ADMIN) {
        "CUSTOMER"
      } else {
        role.name
      }
      val payload =
        mapOf(
          "userId" to uid,
          "displayName" to displayName.ifBlank { auth.currentUser?.displayName ?: "AnshEats User" }.take(80),
          "email" to email.take(120),
          "phoneNumber" to phoneNumber.take(20),
          "passwordHash" to if (passwordPlain.isNotBlank()) GeoAndPricing.sha256(passwordPlain) else "",
          "role" to safeRole,
          "preferredLanguage" to "EN",
          "walletBalance" to 0.0,
          "kycStatus" to "NONE",
          "accountStatus" to "ACTIVE",
          "activeGigSlot" to "",
          "vehicleNumber" to "",
          "onlineActive" to false,
          "currentLat" to 30.7333,
          "currentLng" to 76.7794,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      docRef.set(payload).await()
      val created = docRef.get().await().toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      Result.success(created ?: UserProfile(id = uid, userId = uid, displayName = displayName, role = safeRole))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun updateUserCredentialsAndPhone(
    uid: String,
    displayName: String,
    phoneNumber: String,
    passwordPlain: String,
  ): Result<Unit> =
    try {
      requireUserId()
      val updates =
        mutableMapOf<String, Any>(
          "displayName" to displayName.trim().take(80),
          "phoneNumber" to phoneNumber.trim().take(20),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      if (passwordPlain.isNotBlank()) {
        updates["passwordHash"] = GeoAndPricing.sha256(passwordPlain)
      }
      db.collection("users").document(uid).update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
      Result.failure(e)
    }

  suspend fun updatePreferredLanguage(uid: String, lang: AppLanguage): Result<Unit> =
    try {
      requireUserId()
      db.collection("users").document(uid)
        .update(mapOf("preferredLanguage" to lang.code, "updatedAt" to FieldValue.serverTimestamp()))
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
      Result.failure(e)
    }

  suspend fun updateDriverOnlineAndLocation(
    uid: String,
    onlineActive: Boolean,
    activeGigSlot: String,
    lat: Double,
    lng: Double,
  ): Result<Unit> =
    try {
      requireUserId()
      db.collection("users").document(uid)
        .update(
          mapOf(
            "onlineActive" to onlineActive,
            "activeGigSlot" to activeGigSlot.take(60),
            "currentLat" to lat,
            "currentLng" to lng,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
      Result.failure(e)
    }

  // --- PLATFORM SETTINGS ---
  fun observePlatformSettings(): Flow<PlatformSettings> = flow {
    requireUserId()
    emitAll(
      db.collection("platform_settings").document("config")
        .snapshots()
        .map { snap ->
          snap.toObject(PlatformSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: PlatformSettings()
        }
        .catch { emit(PlatformSettings()) }
    )
  }

  suspend fun savePlatformSettings(settings: PlatformSettings): Result<Unit> =
    try {
      requireUserId()
      val payload =
        mapOf(
          "platformFee" to settings.platformFee,
          "donateFee" to settings.donateFee,
          "supplyFee" to settings.supplyFee,
          "freeDeliveryRadiusKm" to settings.freeDeliveryRadiusKm,
          "perKmFeeAboveFree" to settings.perKmFeeAboveFree,
          "nightFareStartHourIst" to settings.nightFareStartHourIst,
          "nightFareBonus" to settings.nightFareBonus,
          "quickDropBonusKm" to settings.quickDropBonusKm,
          "quickDropBonusAmount" to settings.quickDropBonusAmount,
          "longDistanceBonusAmount" to settings.longDistanceBonusAmount,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      db.collection("platform_settings").document("config").set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "platform_settings/config")
      Result.failure(e)
    }

  // --- RESTAURANTS & MENU ---
  fun observeActiveRestaurants(): Flow<List<Restaurant>> = flow {
    requireUserId()
    emitAll(
      db.collection("restaurants")
        .whereEqualTo("listingActive", true)
        .snapshots()
        .map { it.toObjects(Restaurant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .logFirestoreErrors("restaurants")
    )
  }

  fun observePartnerRestaurants(ownerId: String): Flow<List<Restaurant>> = flow {
    requireUserId()
    emitAll(
      db.collection("restaurants")
        .whereEqualTo("ownerId", ownerId)
        .snapshots()
        .map { it.toObjects(Restaurant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .logFirestoreErrors("restaurants")
    )
  }

  fun observeAllRestaurantsAdmin(): Flow<List<Restaurant>> = flow {
    requireUserId()
    emitAll(
      db.collection("restaurants")
        .snapshots()
        .map { it.toObjects(Restaurant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .logFirestoreErrors("restaurants")
    )
  }

  fun observeActiveMenu(restaurantId: String): Flow<List<MenuItem>> = flow {
    requireUserId()
    emitAll(
      db.collection("restaurants").document(restaurantId).collection("menu_items")
        .whereEqualTo("listingActive", true)
        .snapshots()
        .map { it.toObjects(MenuItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .logFirestoreErrors("restaurants/$restaurantId/menu_items")
    )
  }

  fun observePartnerMenu(restaurantId: String, ownerId: String): Flow<List<MenuItem>> = flow {
    requireUserId()
    emitAll(
      db.collection("restaurants").document(restaurantId).collection("menu_items")
        .whereEqualTo("ownerId", ownerId)
        .snapshots()
        .map { it.toObjects(MenuItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .logFirestoreErrors("restaurants/$restaurantId/menu_items")
    )
  }

  suspend fun createOrUpdatePartnerRestaurant(
    existingId: String?,
    name: String,
    cuisine: String,
    address: String,
    city: String,
    lat: Double,
    lng: Double,
    prepTimeMinutes: Long,
    vegOnly: Boolean,
    fssaiNumber: String,
    panNumber: String,
    gstinNumber: String,
    shopPhotoUri: String,
  ): Result<String> {
    val path = "restaurants/${existingId ?: "new"}"
    return try {
      val uid = requireUserId()
      if (existingId.isNullOrBlank()) {
        val ref = db.collection("restaurants").document()
        val payload =
          mapOf(
            "ownerId" to uid,
            "name" to name.trim().take(100),
            "cuisine" to cuisine.trim().take(100),
            "address" to address.trim().take(240),
            "city" to city.trim().take(80),
            "lat" to lat,
            "lng" to lng,
            "rating" to 4.5,
            "prepTimeMinutes" to prepTimeMinutes.coerceIn(5L, 180L),
            "vegOnly" to vegOnly,
            "listingActive" to false,
            "kycApproved" to false,
            "fssaiNumber" to fssaiNumber.trim().take(30),
            "panNumber" to panNumber.trim().take(20),
            "gstinNumber" to gstinNumber.trim().take(30),
            "shopPhotoUri" to shopPhotoUri.take(150000),
            "virtualNumber" to GeoAndPricing.generateVirtualNumber(uid),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ref.set(payload).await()
        Result.success(ref.id)
      } else {
        db.collection("restaurants").document(existingId)
          .update(
            mapOf(
              "name" to name.trim().take(100),
              "cuisine" to cuisine.trim().take(100),
              "address" to address.trim().take(240),
              "city" to city.trim().take(80),
              "lat" to lat,
              "lng" to lng,
              "prepTimeMinutes" to prepTimeMinutes.coerceIn(5L, 180L),
              "vegOnly" to vegOnly,
              "shopPhotoUri" to shopPhotoUri.take(150000),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
        Result.success(existingId)
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun toggleRestaurantListing(restaurantId: String, listingActive: Boolean): Result<Unit> =
    try {
      requireUserId()
      db.collection("restaurants").document(restaurantId)
        .update(mapOf("listingActive" to listingActive, "updatedAt" to FieldValue.serverTimestamp()))
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "restaurants/$restaurantId")
      Result.failure(e)
    }

  suspend fun addMenuItem(
    restaurantId: String,
    name: String,
    description: String,
    category: String,
    price: Double,
    veg: Boolean,
  ): Result<Unit> =
    try {
      val uid = requireUserId()
      val ref = db.collection("restaurants").document(restaurantId).collection("menu_items").document()
      ref.set(
        mapOf(
          "restaurantId" to restaurantId,
          "ownerId" to uid,
          "name" to name.trim().take(100),
          "description" to description.trim().take(300),
          "category" to category.trim().take(60),
          "price" to price.coerceAtLeast(1.0),
          "veg" to veg,
          "available" to true,
          "listingActive" to true,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "restaurants/$restaurantId/menu_items")
      Result.failure(e)
    }

  suspend fun toggleMenuItemAvailability(restaurantId: String, itemId: String, available: Boolean): Result<Unit> =
    try {
      requireUserId()
      db.collection("restaurants").document(restaurantId).collection("menu_items").document(itemId)
        .update(mapOf("available" to available, "updatedAt" to FieldValue.serverTimestamp()))
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "restaurants/$restaurantId/menu_items/$itemId")
      Result.failure(e)
    }

  // --- KYC SUBMISSIONS ---
  fun observeUserKyc(uid: String): Flow<List<KycSubmission>> = flow {
    requireUserId()
    emitAll(
      db.collection("kyc_submissions")
        .whereEqualTo("userId", uid)
        .snapshots()
        .map { it.toObjects(KycSubmission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .logFirestoreErrors("kyc_submissions")
    )
  }

  fun observeAllKycAdmin(): Flow<List<KycSubmission>> = flow {
    requireUserId()
    emitAll(
      db.collection("kyc_submissions")
        .snapshots()
        .map { it.toObjects(KycSubmission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .logFirestoreErrors("kyc_submissions")
    )
  }

  suspend fun submitKyc(submission: KycSubmission): Result<Unit> =
    try {
      val uid = requireUserId()
      val ref = db.collection("kyc_submissions").document()
      val payload =
        mapOf(
          "userId" to uid,
          "role" to submission.role,
          "applicantName" to submission.applicantName.trim().take(100),
          "businessName" to submission.businessName.trim().take(120),
          "phoneNumber" to submission.phoneNumber.trim().take(20),
          "panNumber" to submission.panNumber.trim().take(20),
          "fssaiNumber" to submission.fssaiNumber.trim().take(30),
          "gstinNumber" to submission.gstinNumber.trim().take(30),
          "dlOrAadharNumber" to submission.dlOrAadharNumber.trim().take(30),
          "vehicleNumber" to submission.vehicleNumber.trim().take(30),
          "bankAccountNumber" to submission.bankAccountNumber.trim().take(40),
          "ifscCode" to submission.ifscCode.trim().take(20),
          "panPhotoUri" to submission.panPhotoUri.take(150000),
          "fssaiPhotoUri" to submission.fssaiPhotoUri.take(150000),
          "shopPhotoUri" to submission.shopPhotoUri.take(150000),
          "selfiePhotoUri" to submission.selfiePhotoUri.take(150000),
          "status" to "PENDING",
          "adminRemarks" to "",
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ref.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "kyc_submissions")
      Result.failure(e)
    }

  // --- ORDERS ---
  fun observeCustomerOrders(uid: String): Flow<List<Order>> = flow {
    requireUserId()
    emitAll(
      db.collection("orders")
        .whereEqualTo("customerId", uid)
        .snapshots()
        .map { it.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .logFirestoreErrors("orders")
    )
  }

  fun observePartnerOrders(ownerId: String): Flow<List<Order>> = flow {
    requireUserId()
    emitAll(
      db.collection("orders")
        .whereEqualTo("restaurantOwnerId", ownerId)
        .snapshots()
        .map { it.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .logFirestoreErrors("orders")
    )
  }

  fun observeAvailableOrdersForDrivers(): Flow<List<Order>> = flow {
    requireUserId()
    emitAll(
      db.collection("orders")
        .whereEqualTo("status", "READY_FOR_PICKUP")
        .whereEqualTo("driverId", "")
        .snapshots()
        .map { it.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .logFirestoreErrors("orders")
    )
  }

  fun observeDriverOrders(driverId: String): Flow<List<Order>> = flow {
    requireUserId()
    emitAll(
      db.collection("orders")
        .whereEqualTo("driverId", driverId)
        .snapshots()
        .map { it.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .logFirestoreErrors("orders")
    )
  }

  fun observeAllOrdersAdmin(): Flow<List<Order>> = flow {
    requireUserId()
    emitAll(
      db.collection("orders")
        .snapshots()
        .map { it.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .logFirestoreErrors("orders")
    )
  }

  suspend fun placeOrder(
    customer: UserProfile,
    restaurant: Restaurant,
    cart: List<CartEntry>,
    fees: FeeBreakdown,
    paymentMethod: String,
    utrReference: String,
    customerLat: Double,
    customerLng: Double,
    deliveryAddress: String,
  ): Result<String> {
    val path = "orders"
    return try {
      val uid = requireUserId()
      if (paymentMethod == "ANSHEATS_MONEY") {
        if (customer.walletBalance < fees.totalAmount) {
          return Result.failure(IllegalArgumentException("Insufficient AnshEats Money balance"))
        }
      }
      val orderRef = db.collection("orders").document()
      val itemsSummary = cart.joinToString(", ") { "${it.quantity}x ${it.item.name}" }.take(600)
      val totalCount = cart.sumOf { it.quantity }.toLong().coerceAtLeast(1L)
      val paymentStatus =
        when (paymentMethod) {
          "COD" -> "COD_DUE"
          "ANSHEATS_MONEY" -> "VERIFIED"
          else -> "PENDING_VERIFICATION"
        }
      val timeLabel = GeoAndPricing.currentIstTimeLabel()
      val timeline =
        listOf(
          "PLACED|$timeLabel|Order placed (${paymentMethod}, 0% GST)",
        )
      val orderPayload =
        mapOf(
          "customerId" to uid,
          "customerName" to customer.displayName.ifBlank { "Customer" }.take(100),
          "restaurantId" to restaurant.id,
          "restaurantOwnerId" to restaurant.ownerId,
          "restaurantName" to restaurant.name.take(120),
          "driverId" to "",
          "driverName" to "",
          "itemsSummary" to itemsSummary,
          "itemCount" to totalCount,
          "subtotal" to fees.subtotal,
          "platformFee" to fees.platformFee,
          "donateFee" to fees.donateFee,
          "supplyFee" to fees.supplyFee,
          "deliveryFee" to fees.deliveryFee,
          "totalAmount" to fees.totalAmount,
          "distanceKm" to fees.distanceKm,
          "paymentMethod" to paymentMethod,
          "paymentReference" to utrReference.trim().take(120),
          "paymentStatus" to paymentStatus,
          "status" to "PLACED",
          "pickupOtp" to GeoAndPricing.generatePickupOtp(),
          "restaurantLat" to restaurant.lat,
          "restaurantLng" to restaurant.lng,
          "customerLat" to customerLat,
          "customerLng" to customerLng,
          "driverLat" to restaurant.lat,
          "driverLng" to restaurant.lng,
          "driverHeadingDeg" to 0.0,
          "trackingMode" to "LIVE_GPS",
          "deliveryAddress" to deliveryAddress.trim().take(300),
          "restaurantVirtualNumber" to restaurant.virtualNumber.ifBlank { GeoAndPricing.generateVirtualNumber(restaurant.id) },
          "driverVirtualNumber" to GeoAndPricing.generateVirtualNumber(orderRef.id),
          "customerVirtualNumber" to GeoAndPricing.generateVirtualNumber(uid),
          "driverPayout" to 0.0,
          "nightFareBonus" to 0.0,
          "distanceBonus" to 0.0,
          "timeline" to timeline,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      orderRef.set(orderPayload).await()

      if (paymentMethod == "ANSHEATS_MONEY") {
        val newBalance = (customer.walletBalance - fees.totalAmount).coerceAtLeast(0.0)
        db.collection("users").document(uid)
          .update(mapOf("walletBalance" to newBalance, "updatedAt" to FieldValue.serverTimestamp()))
          .await()
      } else if (paymentMethod == "ONLINE" && utrReference.isNotBlank()) {
        db.collection("payment_verifications").document()
          .set(
            mapOf(
              "userId" to uid,
              "userName" to customer.displayName.take(100),
              "orderId" to orderRef.id,
              "purpose" to "ORDER_ONLINE",
              "amount" to fees.totalAmount,
              "utrReference" to utrReference.trim().take(120),
              "methodLabel" to "Online UPI",
              "status" to "PENDING",
              "adminNote" to "",
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
      Result.success(orderRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateOrderStatusByPartner(
    order: Order,
    newStatus: String,
    note: String,
    paymentStatus: String? = null,
  ): Result<Unit> =
    try {
      requireUserId()
      val updatedTimeline = (order.timeline + "$newStatus|${GeoAndPricing.currentIstTimeLabel()}|$note").takeLast(25)
      val payload =
        mutableMapOf<String, Any>(
          "status" to newStatus,
          "timeline" to updatedTimeline,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      if (paymentStatus != null) payload["paymentStatus"] = paymentStatus
      db.collection("orders").document(order.id).update(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "orders/${order.id}")
      Result.failure(e)
    }

  suspend fun claimOrderAsDriver(order: Order, driver: UserProfile): Result<Unit> =
    try {
      val uid = requireUserId()
      val updatedTimeline =
        (order.timeline + "RIDER_ASSIGNED|${GeoAndPricing.currentIstTimeLabel()}|${driver.displayName} accepted").takeLast(25)
      db.collection("orders").document(order.id)
        .update(
          mapOf(
            "driverId" to uid,
            "driverName" to driver.displayName.ifBlank { "Delivery Partner" }.take(100),
            "driverVirtualNumber" to GeoAndPricing.generateVirtualNumber(uid),
            "status" to "RIDER_ASSIGNED",
            "timeline" to updatedTimeline,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "orders/${order.id}")
      Result.failure(e)
    }

  suspend fun updateDriverOrderProgress(
    order: Order,
    newStatus: String? = null,
    timelineNote: String? = null,
    driverLat: Double = order.driverLat,
    driverLng: Double = order.driverLng,
    headingDeg: Double = order.driverHeadingDeg,
    trackingMode: String = order.trackingMode,
    settings: PlatformSettings = PlatformSettings(),
    creditWalletIfDelivered: Boolean = false,
    currentDriverWallet: Double = 0.0,
  ): Result<Unit> =
    try {
      val uid = requireUserId()
      val remainingKm = GeoAndPricing.haversineKm(driverLat, driverLng, order.customerLat, order.customerLng)
      val updates =
        mutableMapOf<String, Any>(
          "driverLat" to driverLat,
          "driverLng" to driverLng,
          "driverHeadingDeg" to headingDeg,
          "trackingMode" to trackingMode,
          "distanceKm" to remainingKm,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      if (newStatus != null) {
        updates["status"] = newStatus
        val note = timelineNote ?: newStatus
        updates["timeline"] = (order.timeline + "$newStatus|${GeoAndPricing.currentIstTimeLabel()}|$note").takeLast(25)
      }
      if (newStatus == "DELIVERED") {
        val (basePay, distBonus, nightBonus) = GeoAndPricing.calculateDriverPayout(order.distanceKm.coerceAtLeast(1.0), settings)
        val totalPayout = (basePay + distBonus + nightBonus).coerceAtMost(499.0)
        updates["driverPayout"] = totalPayout
        updates["distanceBonus"] = distBonus
        updates["nightFareBonus"] = nightBonus
        db.collection("orders").document(order.id).update(updates).await()
        if (creditWalletIfDelivered) {
          db.collection("users").document(uid)
            .update(
              mapOf(
                "walletBalance" to (currentDriverWallet + totalPayout),
                "updatedAt" to FieldValue.serverTimestamp(),
              )
            )
            .await()
        }
      } else {
        db.collection("orders").document(order.id).update(updates).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "orders/${order.id}")
      Result.failure(e)
    }

  // --- GIGS ---
  fun observeDriverGigs(driverId: String): Flow<List<GigBooking>> = flow {
    requireUserId()
    emitAll(
      db.collection("gigs")
        .whereEqualTo("driverId", driverId)
        .snapshots()
        .map { it.toObjects(GigBooking::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .logFirestoreErrors("gigs")
    )
  }

  suspend fun bookGig(driver: UserProfile, slot: GigSlotTemplate, dateIso: String): Result<Unit> =
    try {
      val uid = requireUserId()
      val ref = db.collection("gigs").document()
      ref.set(
        mapOf(
          "driverId" to uid,
          "driverName" to driver.displayName.take(100),
          "slotLabel" to slot.label,
          "dateIso" to dateIso,
          "startHourIst" to slot.startHourIst.toLong(),
          "endHourIst" to slot.endHourIst.toLong(),
          "nightFareSlot" to slot.isNightFare,
          "status" to "BOOKED",
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "gigs")
      Result.failure(e)
    }

  suspend fun updateGigStatus(gigId: String, status: String): Result<Unit> =
    try {
      requireUserId()
      db.collection("gigs").document(gigId)
        .update(mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp()))
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "gigs/$gigId")
      Result.failure(e)
    }

  // --- WITHDRAWALS ---
  fun observeUserWithdrawals(uid: String): Flow<List<WithdrawalRequest>> = flow {
    requireUserId()
    emitAll(
      db.collection("withdrawals")
        .whereEqualTo("userId", uid)
        .snapshots()
        .map { it.toObjects(WithdrawalRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .logFirestoreErrors("withdrawals")
    )
  }

  fun observeAllWithdrawalsAdmin(): Flow<List<WithdrawalRequest>> = flow {
    requireUserId()
    emitAll(
      db.collection("withdrawals")
        .snapshots()
        .map { it.toObjects(WithdrawalRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .logFirestoreErrors("withdrawals")
    )
  }

  suspend fun requestWithdrawal(
    user: UserProfile,
    amount: Double,
    bonusIncluded: Double,
    upiOrBank: String,
  ): Result<Unit> =
    try {
      val uid = requireUserId()
      if (amount <= 0 || amount > user.walletBalance) {
        return Result.failure(IllegalArgumentException("Invalid withdrawal amount"))
      }
      db.collection("withdrawals").document()
        .set(
          mapOf(
            "userId" to uid,
            "userName" to user.displayName.take(100),
            "role" to if (user.role == "PARTNER") "PARTNER" else "DELIVERY",
            "amount" to amount,
            "bonusIncluded" to bonusIncluded,
            "upiOrBank" to upiOrBank.trim().take(120),
            "status" to "PENDING",
            "adminNote" to "",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      db.collection("users").document(uid)
        .update(
          mapOf(
            "walletBalance" to (user.walletBalance - amount).coerceAtLeast(0.0),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "withdrawals")
      Result.failure(e)
    }

  // --- MANUAL PAYMENT VERIFICATIONS ---
  fun observeUserPaymentVerifications(uid: String): Flow<List<PaymentVerification>> = flow {
    requireUserId()
    emitAll(
      db.collection("payment_verifications")
        .whereEqualTo("userId", uid)
        .snapshots()
        .map { it.toObjects(PaymentVerification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .logFirestoreErrors("payment_verifications")
    )
  }

  fun observeAllPaymentVerificationsAdmin(): Flow<List<PaymentVerification>> = flow {
    requireUserId()
    emitAll(
      db.collection("payment_verifications")
        .snapshots()
        .map { it.toObjects(PaymentVerification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .logFirestoreErrors("payment_verifications")
    )
  }

  suspend fun requestWalletTopUp(user: UserProfile, amount: Double, utr: String): Result<Unit> =
    try {
      val uid = requireUserId()
      db.collection("payment_verifications").document()
        .set(
          mapOf(
            "userId" to uid,
            "userName" to user.displayName.take(100),
            "orderId" to "",
            "purpose" to "WALLET_TOPUP",
            "amount" to amount,
            "utrReference" to utr.trim().take(120),
            "methodLabel" to "AnshEats Money Top-up",
            "status" to "PENDING",
            "adminNote" to "",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "payment_verifications")
      Result.failure(e)
    }

  // --- WEBRTC VIRTUAL-NUMBER CALL SESSIONS ---
  fun observeIncomingCalls(uid: String): Flow<List<CallSession>> = flow {
    requireUserId()
    emitAll(
      db.collection("call_sessions")
        .whereEqualTo("calleeId", uid)
        .snapshots()
        .map { it.toObjects(CallSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .logFirestoreErrors("call_sessions")
    )
  }

  fun observeOutgoingCalls(uid: String): Flow<List<CallSession>> = flow {
    requireUserId()
    emitAll(
      db.collection("call_sessions")
        .whereEqualTo("callerId", uid)
        .snapshots()
        .map { it.toObjects(CallSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .logFirestoreErrors("call_sessions")
    )
  }

  fun observeAllCallSessionsAdmin(): Flow<List<CallSession>> = flow {
    requireUserId()
    emitAll(
      db.collection("call_sessions")
        .snapshots()
        .map { it.toObjects(CallSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .logFirestoreErrors("call_sessions")
    )
  }

  suspend fun createCallSession(
    orderId: String,
    caller: UserProfile,
    calleeId: String,
    calleeName: String,
    calleeRole: String,
    virtualNumber: String,
    offerSdp: String,
  ): Result<String> =
    try {
      val uid = requireUserId()
      val ref = db.collection("call_sessions").document()
      ref.set(
        mapOf(
          "orderId" to orderId,
          "callerId" to uid,
          "callerName" to caller.displayName.take(100),
          "callerRole" to caller.role,
          "calleeId" to calleeId,
          "calleeName" to calleeName.take(100),
          "calleeRole" to calleeRole.take(30),
          "virtualNumber" to virtualNumber.take(24),
          "status" to "RINGING",
          "offerSdp" to offerSdp.take(16000),
          "answerSdp" to "",
          "iceCandidates" to emptyList<String>(),
          "durationSeconds" to 0L,
          "recordingSaved" to false,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(ref.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "call_sessions")
      Result.failure(e)
    }

  suspend fun updateCallSession(
    sessionId: String,
    status: String? = null,
    answerSdp: String? = null,
    iceCandidate: String? = null,
    existingCandidates: List<String> = emptyList(),
    durationSeconds: Long? = null,
    recordingSaved: Boolean? = null,
  ): Result<Unit> =
    try {
      requireUserId()
      val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
      if (status != null) updates["status"] = status
      if (answerSdp != null) updates["answerSdp"] = answerSdp.take(16000)
      if (iceCandidate != null) updates["iceCandidates"] = (existingCandidates + iceCandidate).takeLast(30)
      if (durationSeconds != null) updates["durationSeconds"] = durationSeconds
      if (recordingSaved != null) updates["recordingSaved"] = recordingSaved
      db.collection("call_sessions").document(sessionId).update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "call_sessions/$sessionId")
      Result.failure(e)
    }

  // --- SUPPORT TICKETS ---
  fun observeUserTickets(uid: String): Flow<List<SupportTicket>> = flow {
    requireUserId()
    emitAll(
      db.collection("support_tickets")
        .whereEqualTo("userId", uid)
        .snapshots()
        .map { it.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .logFirestoreErrors("support_tickets")
    )
  }

  fun observeAllTicketsAdmin(): Flow<List<SupportTicket>> = flow {
    requireUserId()
    emitAll(
      db.collection("support_tickets")
        .snapshots()
        .map { it.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .logFirestoreErrors("support_tickets")
    )
  }

  suspend fun createSupportTicket(
    user: UserProfile,
    orderId: String,
    subject: String,
    message: String,
    supportPhone: String,
  ): Result<Unit> =
    try {
      val uid = requireUserId()
      db.collection("support_tickets").document()
        .set(
          mapOf(
            "userId" to uid,
            "userName" to user.displayName.take(100),
            "userRole" to user.role,
            "orderId" to orderId.take(128),
            "subject" to subject.trim().take(120),
            "message" to message.trim().take(1000),
            "supportPhone" to supportPhone.take(24),
            "status" to "OPEN",
            "adminReply" to "",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "support_tickets")
      Result.failure(e)
    }

  // --- ADMIN GOD OPERATIONS ---
  fun observeAllUsersAdmin(): Flow<List<UserProfile>> = flow {
    requireUserId()
    emitAll(
      db.collection("users")
        .snapshots()
        .map { it.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .logFirestoreErrors("users")
    )
  }

  fun observeAllGigsAdmin(): Flow<List<GigBooking>> = flow {
    requireUserId()
    emitAll(
      db.collection("gigs")
        .snapshots()
        .map { it.toObjects(GigBooking::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .logFirestoreErrors("gigs")
    )
  }

  fun observeAllMenuAdmin(restaurantId: String): Flow<List<MenuItem>> = flow {
    requireUserId()
    emitAll(
      db.collection("restaurants").document(restaurantId).collection("menu_items")
        .snapshots()
        .map { it.toObjects(MenuItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .logFirestoreErrors("restaurants/$restaurantId/menu_items")
    )
  }

  suspend fun adminUpdateUser(
    targetUid: String,
    displayName: String,
    phoneNumber: String,
    role: String,
    walletBalance: Double,
    accountStatus: String,
    kycStatus: String,
    newPasswordPlain: String = "",
  ): Result<Unit> =
    try {
      val adminUid = requireUserId()
      val updates =
        mutableMapOf<String, Any>(
          "displayName" to displayName.trim().take(80),
          "phoneNumber" to phoneNumber.trim().take(20),
          "role" to role,
          "walletBalance" to walletBalance.coerceIn(0.0, 1000000.0),
          "accountStatus" to accountStatus,
          "kycStatus" to kycStatus,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      if (newPasswordPlain.isNotBlank()) {
        updates["passwordHash"] = GeoAndPricing.sha256(newPasswordPlain)
      }
      db.collection("users").document(targetUid).update(updates).await()
      if (role == "ADMIN") {
        db.collection("admins").document(targetUid)
          .set(
            mapOf(
              "uid" to targetUid,
              "promotedBy" to adminUid,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      } else {
        runCatching { db.collection("admins").document(targetUid).delete().await() }
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "users/$targetUid")
      Result.failure(e)
    }

  suspend fun adminAdjustUserWallet(user: UserProfile, delta: Double): Result<Unit> =
    try {
      requireUserId()
      val nextWallet = (user.walletBalance + delta).coerceIn(0.0, 1000000.0)
      db.collection("users").document(user.userId)
        .update(
          mapOf(
            "walletBalance" to nextWallet,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "users/${user.userId}")
      Result.failure(e)
    }

  suspend fun adminUpdateRestaurant(
    restaurantId: String,
    name: String,
    cuisine: String,
    address: String,
    city: String,
    kycApproved: Boolean,
    listingActive: Boolean,
    virtualNumber: String,
  ): Result<Unit> =
    try {
      requireUserId()
      db.collection("restaurants").document(restaurantId)
        .update(
          mapOf(
            "name" to name.trim().take(100),
            "cuisine" to cuisine.trim().take(100),
            "address" to address.trim().take(240),
            "city" to city.trim().take(80),
            "kycApproved" to kycApproved,
            "listingActive" to listingActive,
            "virtualNumber" to virtualNumber.trim().take(24),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "restaurants/$restaurantId")
      Result.failure(e)
    }

  suspend fun adminDeleteRestaurant(restaurantId: String): Result<Unit> =
    try {
      requireUserId()
      db.collection("restaurants").document(restaurantId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, "restaurants/$restaurantId")
      Result.failure(e)
    }

  suspend fun adminAddMenuItemForRestaurant(
    restaurant: Restaurant,
    name: String,
    description: String,
    category: String,
    price: Double,
    veg: Boolean,
  ): Result<Unit> =
    try {
      requireUserId()
      val ref = db.collection("restaurants").document(restaurant.id).collection("menu_items").document()
      ref.set(
        mapOf(
          "restaurantId" to restaurant.id,
          "ownerId" to restaurant.ownerId,
          "name" to name.trim().take(100),
          "description" to description.trim().take(300),
          "category" to category.trim().take(60),
          "price" to price.coerceIn(1.0, 50000.0),
          "veg" to veg,
          "available" to true,
          "listingActive" to true,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "restaurants/${restaurant.id}/menu_items")
      Result.failure(e)
    }

  suspend fun adminDeleteMenuItem(restaurantId: String, itemId: String): Result<Unit> =
    try {
      requireUserId()
      db.collection("restaurants").document(restaurantId).collection("menu_items").document(itemId)
        .delete()
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, "restaurants/$restaurantId/menu_items/$itemId")
      Result.failure(e)
    }

  suspend fun adminAssignDriverToOrder(order: Order, driver: UserProfile): Result<Unit> =
    try {
      requireUserId()
      val nextStatus = if (order.status in listOf("PLACED", "CONFIRMED", "PREPARING", "READY_FOR_PICKUP")) "RIDER_ASSIGNED" else order.status
      val updatedTimeline =
        (order.timeline + "$nextStatus|${GeoAndPricing.currentIstTimeLabel()}|Admin assigned ${driver.displayName}").takeLast(25)
      db.collection("orders").document(order.id)
        .update(
          mapOf(
            "driverId" to driver.userId,
            "driverName" to driver.displayName.ifBlank { "Delivery Partner" }.take(100),
            "driverVirtualNumber" to GeoAndPricing.generateVirtualNumber(driver.userId),
            "status" to nextStatus,
            "timeline" to updatedTimeline,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "orders/${order.id}")
      Result.failure(e)
    }

  suspend fun adminReviewKyc(
    submission: KycSubmission,
    approve: Boolean,
    remarks: String,
  ): Result<Unit> =
    try {
      requireUserId()
      val nextStatus = if (approve) "APPROVED" else "REJECTED"
      db.collection("kyc_submissions").document(submission.id)
        .update(
          mapOf(
            "status" to nextStatus,
            "adminRemarks" to remarks.take(300),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      val userUpdates = mutableMapOf<String, Any>(
        "kycStatus" to nextStatus,
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (submission.role == "DELIVERY" && approve && submission.vehicleNumber.isNotBlank()) {
        userUpdates["vehicleNumber"] = submission.vehicleNumber.trim().take(30)
      }
      db.collection("users").document(submission.userId)
        .update(userUpdates)
        .await()
      if (submission.role == "PARTNER" && approve) {
        val partnerRestaurants =
          db.collection("restaurants").whereEqualTo("ownerId", submission.userId).get().await()
        partnerRestaurants.documents.forEach { doc ->
          doc.reference.update(
            mapOf(
              "kycApproved" to true,
              "listingActive" to true,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          ).await()
        }
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "kyc_submissions/${submission.id}")
      Result.failure(e)
    }

  suspend fun adminVerifyPayment(
    verification: PaymentVerification,
    approve: Boolean,
    adminNote: String,
  ): Result<Unit> =
    try {
      requireUserId()
      val nextStatus = if (approve) "VERIFIED" else "REJECTED"
      db.collection("payment_verifications").document(verification.id)
        .update(
          mapOf(
            "status" to nextStatus,
            "adminNote" to adminNote.take(300),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      if (verification.purpose == "ORDER_ONLINE" && verification.orderId.isNotBlank()) {
        db.collection("orders").document(verification.orderId)
          .update(mapOf("paymentStatus" to nextStatus, "updatedAt" to FieldValue.serverTimestamp()))
          .await()
      } else if (verification.purpose == "WALLET_TOPUP" && approve) {
        db.collection("users").document(verification.userId)
          .update(
            mapOf(
              "walletBalance" to FieldValue.increment(verification.amount),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "payment_verifications/${verification.id}")
      Result.failure(e)
    }

  suspend fun adminResolveWithdrawal(
    withdrawal: WithdrawalRequest,
    nextStatus: String,
    adminNote: String,
  ): Result<Unit> =
    try {
      requireUserId()
      db.collection("withdrawals").document(withdrawal.id)
        .update(
          mapOf(
            "status" to nextStatus,
            "adminNote" to adminNote.take(300),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      if (nextStatus == "REJECTED") {
        db.collection("users").document(withdrawal.userId)
          .update(
            mapOf(
              "walletBalance" to FieldValue.increment(withdrawal.amount),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "withdrawals/${withdrawal.id}")
      Result.failure(e)
    }

  suspend fun adminReplyTicket(ticketId: String, status: String, reply: String): Result<Unit> =
    try {
      requireUserId()
      db.collection("support_tickets").document(ticketId)
        .update(
          mapOf(
            "status" to status,
            "adminReply" to reply.take(500),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "support_tickets/$ticketId")
      Result.failure(e)
    }

  suspend fun adminForceOrderStatus(
    order: Order,
    status: String,
    paymentStatus: String? = null,
    note: String = "Admin override",
  ): Result<Unit> =
    try {
      requireUserId()
      val updated = (order.timeline + "$status|${GeoAndPricing.currentIstTimeLabel()}|$note").takeLast(25)
      val updates =
        mutableMapOf<String, Any>(
          "status" to status,
          "timeline" to updated,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      if (paymentStatus != null) {
        updates["paymentStatus"] = paymentStatus
      }
      db.collection("orders").document(order.id).update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "orders/${order.id}")
      Result.failure(e)
    }
}
