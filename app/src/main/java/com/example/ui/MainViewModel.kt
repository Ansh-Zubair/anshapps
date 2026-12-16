package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AnshEatsRepository
import com.example.core.AppLanguage
import com.example.core.AppRole
import com.example.core.CallSession
import com.example.core.CartEntry
import com.example.core.FeeBreakdown
import com.example.core.GeoAndPricing
import com.example.core.GigBooking
import com.example.core.GigSlotTemplate
import com.example.core.GpsCoordinate
import com.example.core.KycSubmission
import com.example.core.MenuItem
import com.example.core.Order
import com.example.core.PaymentVerification
import com.example.core.PlatformSettings
import com.example.core.Restaurant
import com.example.core.SupportTicket
import com.example.core.UserProfile
import com.example.core.WithdrawalRequest
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

class MainViewModel(
  private val repo: AnshEatsRepository,
  val currentUserId: String,
  val activeRole: AppRole,
) : ViewModel() {

  private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
    this.map<T, UiState<T>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing $label", rootError)
        emit(UiState.Error(rootError.message ?: "Failed to load $label"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading,
      )

  val userProfile: StateFlow<UiState<UserProfile?>> =
    repo.observeCurrentUserProfile(currentUserId).toUiState("profile")

  val platformSettings: StateFlow<PlatformSettings> =
    repo.observePlatformSettings()
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), PlatformSettings())

  // Customer streams (only active when role == CUSTOMER)
  val activeRestaurants: StateFlow<UiState<List<Restaurant>>> =
    if (activeRole == AppRole.CUSTOMER) {
      repo.observeActiveRestaurants().toUiState("restaurants")
    } else {
      MutableStateFlow(UiState.Success(emptyList()))
    }

  val customerOrders: StateFlow<UiState<List<Order>>> =
    if (activeRole == AppRole.CUSTOMER) {
      repo.observeCustomerOrders(currentUserId).toUiState("orders")
    } else {
      MutableStateFlow(UiState.Success(emptyList()))
    }

  // Partner streams (only active when role == PARTNER)
  val partnerRestaurants: StateFlow<UiState<List<Restaurant>>> =
    if (activeRole == AppRole.PARTNER) {
      repo.observePartnerRestaurants(currentUserId).toUiState("partner restaurants")
    } else {
      MutableStateFlow(UiState.Success(emptyList()))
    }

  val partnerOrders: StateFlow<UiState<List<Order>>> =
    if (activeRole == AppRole.PARTNER) {
      repo.observePartnerOrders(currentUserId).toUiState("partner orders")
    } else {
      MutableStateFlow(UiState.Success(emptyList()))
    }

  // Delivery streams (only active when role == DELIVERY)
  val availableOrdersForDrivers: StateFlow<UiState<List<Order>>> =
    if (activeRole == AppRole.DELIVERY) {
      repo.observeAvailableOrdersForDrivers().toUiState("available orders")
    } else {
      MutableStateFlow(UiState.Success(emptyList()))
    }

  val driverOrders: StateFlow<UiState<List<Order>>> =
    if (activeRole == AppRole.DELIVERY) {
      repo.observeDriverOrders(currentUserId).toUiState("driver orders")
    } else {
      MutableStateFlow(UiState.Success(emptyList()))
    }

  val driverGigs: StateFlow<UiState<List<GigBooking>>> =
    if (activeRole == AppRole.DELIVERY) {
      repo.observeDriverGigs(currentUserId).toUiState("gigs")
    } else {
      MutableStateFlow(UiState.Success(emptyList()))
    }

  // Admin God-Mode streams (only active when role == ADMIN)
  val adminUsers: StateFlow<UiState<List<UserProfile>>> =
    if (activeRole == AppRole.ADMIN) {
      repo.observeAllUsersAdmin().toUiState("all users")
    } else {
      MutableStateFlow(UiState.Success(emptyList()))
    }

  val adminRestaurants: StateFlow<UiState<List<Restaurant>>> =
    if (activeRole == AppRole.ADMIN) {
      repo.observeAllRestaurantsAdmin().toUiState("all restaurants")
    } else {
      MutableStateFlow(UiState.Success(emptyList()))
    }

  val adminOrders: StateFlow<UiState<List<Order>>> =
    if (activeRole == AppRole.ADMIN) {
      repo.observeAllOrdersAdmin().toUiState("all orders")
    } else {
      MutableStateFlow(UiState.Success(emptyList()))
    }

  val adminKycList: StateFlow<UiState<List<KycSubmission>>> =
    if (activeRole == AppRole.ADMIN) {
      repo.observeAllKycAdmin().toUiState("all kyc")
    } else {
      MutableStateFlow(UiState.Success(emptyList()))
    }

  val adminPayments: StateFlow<UiState<List<PaymentVerification>>> =
    if (activeRole == AppRole.ADMIN) {
      repo.observeAllPaymentVerificationsAdmin().toUiState("payment verifications")
    } else {
      MutableStateFlow(UiState.Success(emptyList()))
    }

  val adminWithdrawals: StateFlow<UiState<List<WithdrawalRequest>>> =
    if (activeRole == AppRole.ADMIN) {
      repo.observeAllWithdrawalsAdmin().toUiState("all withdrawals")
    } else {
      MutableStateFlow(UiState.Success(emptyList()))
    }

  val adminTickets: StateFlow<UiState<List<SupportTicket>>> =
    if (activeRole == AppRole.ADMIN) {
      repo.observeAllTicketsAdmin().toUiState("all tickets")
    } else {
      MutableStateFlow(UiState.Success(emptyList()))
    }

  val adminCallSessions: StateFlow<UiState<List<CallSession>>> =
    if (activeRole == AppRole.ADMIN) {
      repo.observeAllCallSessionsAdmin().toUiState("all calls")
    } else {
      MutableStateFlow(UiState.Success(emptyList()))
    }

  val adminGigs: StateFlow<UiState<List<GigBooking>>> =
    if (activeRole == AppRole.ADMIN) {
      repo.observeAllGigsAdmin().toUiState("all gigs")
    } else {
      MutableStateFlow(UiState.Success(emptyList()))
    }

  // Shared per-user streams
  val userKyc: StateFlow<UiState<List<KycSubmission>>> =
    repo.observeUserKyc(currentUserId).toUiState("user kyc")

  val userWithdrawals: StateFlow<UiState<List<WithdrawalRequest>>> =
    repo.observeUserWithdrawals(currentUserId).toUiState("withdrawals")

  val userPaymentVerifications: StateFlow<UiState<List<PaymentVerification>>> =
    repo.observeUserPaymentVerifications(currentUserId).toUiState("user payment verifications")

  val userTickets: StateFlow<UiState<List<SupportTicket>>> =
    repo.observeUserTickets(currentUserId).toUiState("tickets")

  val incomingCalls: StateFlow<UiState<List<CallSession>>> =
    repo.observeIncomingCalls(currentUserId).toUiState("incoming calls")

  val outgoingCalls: StateFlow<UiState<List<CallSession>>> =
    repo.observeOutgoingCalls(currentUserId).toUiState("outgoing calls")

  // Customer UI local cart + selected restaurant
  private val _selectedRestaurantId = MutableStateFlow<String?>(null)
  val selectedRestaurantId = _selectedRestaurantId.asStateFlow()

  private val _selectedMenu = MutableStateFlow<List<MenuItem>>(emptyList())
  val selectedMenu = _selectedMenu.asStateFlow()

  private val _adminInspectedMenu = MutableStateFlow<List<MenuItem>>(emptyList())
  val adminInspectedMenu = _adminInspectedMenu.asStateFlow()

  private val _cart = MutableStateFlow<List<CartEntry>>(emptyList())
  val cart = _cart.asStateFlow()

  private val _customerLocation = MutableStateFlow(GpsCoordinate(30.7415, 76.7845))
  val customerLocation = _customerLocation.asStateFlow()

  private val _bannerMessage = MutableStateFlow<String?>(null)
  val bannerMessage = _bannerMessage.asStateFlow()

  private var menuCollectJob: kotlinx.coroutines.Job? = null
  private var adminMenuJob: kotlinx.coroutines.Job? = null

  fun clearBanner() {
    _bannerMessage.value = null
  }

  fun showBanner(msg: String) {
    _bannerMessage.value = msg
  }

  fun updateCustomerLocation(coord: GpsCoordinate) {
    _customerLocation.value = coord
  }

  fun selectRestaurantForBrowsing(restaurantId: String, partnerMode: Boolean = false) {
    _selectedRestaurantId.value = restaurantId
    menuCollectJob?.cancel()
    menuCollectJob =
      viewModelScope.launch {
        val flow =
          if (partnerMode) repo.observePartnerMenu(restaurantId, currentUserId)
          else repo.observeActiveMenu(restaurantId)
        flow
          .catch { error ->
            val firestoreError =
              generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            _bannerMessage.value = firestoreError?.message ?: error.message
          }
          .collect { items -> _selectedMenu.value = items }
      }
  }

  fun addToCart(item: MenuItem) {
    val current = _cart.value
    if (current.isNotEmpty() && current.first().item.restaurantId != item.restaurantId) {
      _cart.value = listOf(CartEntry(item, 1))
      _bannerMessage.value = "Cart refreshed for ${item.name}'s restaurant"
      return
    }
    val existing = current.indexOfFirst { it.item.id == item.id }
    _cart.value =
      if (existing >= 0) {
        current.mapIndexed { idx, entry ->
          if (idx == existing) entry.copy(quantity = entry.quantity + 1) else entry
        }
      } else {
        current + CartEntry(item, 1)
      }
  }

  fun updateCartQty(itemId: String, delta: Int) {
    _cart.value =
      _cart.value
        .mapNotNull { entry ->
          if (entry.item.id == itemId) {
            val next = entry.quantity + delta
            if (next <= 0) null else entry.copy(quantity = next)
          } else {
            entry
          }
        }
  }

  fun clearCart() {
    _cart.value = emptyList()
  }

  fun saveCredentialsAndPhone(displayName: String, phone: String, passwordPlain: String) {
    viewModelScope.launch {
      repo.updateUserCredentialsAndPhone(currentUserId, displayName, phone, passwordPlain)
        .onSuccess { _bannerMessage.value = "Credentials & phone saved" }
        .onFailure { _bannerMessage.value = it.localizedMessage ?: "Failed to save" }
    }
  }

  fun setLanguage(lang: AppLanguage) {
    viewModelScope.launch {
      repo.updatePreferredLanguage(currentUserId, lang)
        .onFailure { _bannerMessage.value = it.localizedMessage ?: "Language update failed" }
    }
  }

  fun placeCustomerOrder(
    customer: UserProfile,
    restaurant: Restaurant,
    fees: FeeBreakdown,
    paymentMethod: String,
    utrReference: String,
    deliveryAddress: String,
    onPlaced: (String) -> Unit,
  ) {
    val items = _cart.value
    if (items.isEmpty()) return
    val loc = _customerLocation.value
    viewModelScope.launch {
      repo.placeOrder(
        customer = customer,
        restaurant = restaurant,
        cart = items,
        fees = fees,
        paymentMethod = paymentMethod,
        utrReference = utrReference,
        customerLat = loc.lat,
        customerLng = loc.lng,
        deliveryAddress = deliveryAddress,
      ).onSuccess { orderId ->
        _cart.value = emptyList()
        _bannerMessage.value = "Order placed! 0% GST applied."
        onPlaced(orderId)
      }.onFailure {
        _bannerMessage.value = it.localizedMessage ?: "Order failed"
      }
    }
  }

  fun requestWalletTopUp(user: UserProfile, amount: Double, utr: String) {
    viewModelScope.launch {
      repo.requestWalletTopUp(user, amount, utr)
        .onSuccess { _bannerMessage.value = "Top-up UTR submitted for manual verification" }
        .onFailure { _bannerMessage.value = it.localizedMessage ?: "Top-up failed" }
    }
  }

  fun submitKycApplication(submission: KycSubmission, restaurantName: String = "", cuisine: String = "", address: String = "", city: String = "", lat: Double = 30.7333, lng: Double = 76.7794) {
    viewModelScope.launch {
      repo.submitKyc(submission)
        .onSuccess {
          if (submission.role == "PARTNER" && restaurantName.isNotBlank()) {
            repo.createOrUpdatePartnerRestaurant(
              existingId = null,
              name = restaurantName,
              cuisine = cuisine.ifBlank { "Indian, Fast Food" },
              address = address.ifBlank { "Main Market Road" },
              city = city.ifBlank { "Chandigarh" },
              lat = lat,
              lng = lng,
              prepTimeMinutes = 25L,
              vegOnly = false,
              fssaiNumber = submission.fssaiNumber,
              panNumber = submission.panNumber,
              gstinNumber = submission.gstinNumber,
              shopPhotoUri = submission.shopPhotoUri,
            )
          }
          _bannerMessage.value = "KYC submitted! Admin verification pending."
        }
        .onFailure { _bannerMessage.value = it.localizedMessage ?: "KYC submission failed" }
    }
  }

  fun addDish(restaurantId: String, name: String, desc: String, category: String, price: Double, veg: Boolean) {
    viewModelScope.launch {
      repo.addMenuItem(restaurantId, name, desc, category, price, veg)
        .onSuccess { _bannerMessage.value = "Dish added to live menu" }
        .onFailure { _bannerMessage.value = it.localizedMessage ?: "Failed to add dish" }
    }
  }

  fun toggleDish(restaurantId: String, itemId: String, available: Boolean) {
    viewModelScope.launch {
      repo.toggleMenuItemAvailability(restaurantId, itemId, available)
        .onFailure { _bannerMessage.value = it.localizedMessage ?: "Failed to update dish" }
    }
  }

  fun toggleRestaurantActive(restaurantId: String, active: Boolean) {
    viewModelScope.launch {
      repo.toggleRestaurantListing(restaurantId, active)
        .onFailure { _bannerMessage.value = it.localizedMessage ?: "Failed to toggle storefront" }
    }
  }

  fun updateOrderByPartner(order: Order, nextStatus: String, note: String, paymentStatus: String? = null) {
    viewModelScope.launch {
      repo.updateOrderStatusByPartner(order, nextStatus, note, paymentStatus)
        .onSuccess { _bannerMessage.value = "Order updated to $nextStatus" }
        .onFailure { _bannerMessage.value = it.localizedMessage ?: "Update failed" }
    }
  }

  fun bookGig(driver: UserProfile, slot: GigSlotTemplate) {
    viewModelScope.launch {
      repo.bookGig(driver, slot, GeoAndPricing.currentIstDateIso())
        .onSuccess { _bannerMessage.value = "Gig ${slot.label} booked" }
        .onFailure { _bannerMessage.value = it.localizedMessage ?: "Gig booking failed" }
    }
  }

  fun setDriverOnlineStatus(online: Boolean, activeGigSlot: String, lat: Double, lng: Double) {
    viewModelScope.launch {
      repo.updateDriverOnlineAndLocation(currentUserId, online, activeGigSlot, lat, lng)
    }
  }

  fun claimOrder(order: Order, driver: UserProfile) {
    viewModelScope.launch {
      repo.claimOrderAsDriver(order, driver)
        .onSuccess { _bannerMessage.value = "Order accepted! Head to restaurant." }
        .onFailure { _bannerMessage.value = it.localizedMessage ?: "Could not claim order" }
    }
  }

  fun updateDriverProgress(
    order: Order,
    newStatus: String? = null,
    note: String? = null,
    lat: Double = order.driverLat,
    lng: Double = order.driverLng,
    headingDeg: Double = order.driverHeadingDeg,
    trackingMode: String = order.trackingMode,
    driverWallet: Double = 0.0,
  ) {
    viewModelScope.launch {
      repo.updateDriverOrderProgress(
        order = order,
        newStatus = newStatus,
        timelineNote = note,
        driverLat = lat,
        driverLng = lng,
        headingDeg = headingDeg,
        trackingMode = trackingMode,
        settings = platformSettings.value,
        creditWalletIfDelivered = newStatus == "DELIVERED",
        currentDriverWallet = driverWallet,
      ).onSuccess {
        if (newStatus != null) _bannerMessage.value = "Status: $newStatus"
      }.onFailure {
        _bannerMessage.value = it.localizedMessage ?: "Progress update failed"
      }
    }
  }

  fun requestWithdrawal(user: UserProfile, amount: Double, bonusIncluded: Double, upi: String) {
    viewModelScope.launch {
      repo.requestWithdrawal(user, amount, bonusIncluded, upi)
        .onSuccess { _bannerMessage.value = "Withdrawal request submitted" }
        .onFailure { _bannerMessage.value = it.localizedMessage ?: "Withdrawal failed" }
    }
  }

  fun createTicket(user: UserProfile, orderId: String, subject: String, msg: String, phone: String) {
    viewModelScope.launch {
      repo.createSupportTicket(user, orderId, subject, msg, phone)
        .onSuccess { _bannerMessage.value = "Support ticket opened" }
        .onFailure { _bannerMessage.value = it.localizedMessage ?: "Failed to open ticket" }
    }
  }

  // Call signaling actions
  fun startVirtualCall(
    orderId: String,
    caller: UserProfile,
    calleeId: String,
    calleeName: String,
    calleeRole: String,
    virtualNumber: String,
    offerSdp: String,
    onCreated: (String) -> Unit,
  ) {
    viewModelScope.launch {
      repo.createCallSession(orderId, caller, calleeId, calleeName, calleeRole, virtualNumber, offerSdp)
        .onSuccess(onCreated)
        .onFailure { _bannerMessage.value = it.localizedMessage ?: "Call failed" }
    }
  }

  fun updateCallSession(
    sessionId: String,
    status: String? = null,
    answerSdp: String? = null,
    iceCandidate: String? = null,
    existingCandidates: List<String> = emptyList(),
    durationSeconds: Long? = null,
    recordingSaved: Boolean? = null,
  ) {
    viewModelScope.launch {
      repo.updateCallSession(
        sessionId = sessionId,
        status = status,
        answerSdp = answerSdp,
        iceCandidate = iceCandidate,
        existingCandidates = existingCandidates,
        durationSeconds = durationSeconds,
        recordingSaved = recordingSaved,
      )
    }
  }

  // Admin God-Mode Actions
  fun adminInspectRestaurantMenu(restaurantId: String) {
    adminMenuJob?.cancel()
    adminMenuJob =
      viewModelScope.launch {
        repo.observeAllMenuAdmin(restaurantId)
          .catch { error ->
            val firestoreError =
              generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            _bannerMessage.value = firestoreError?.message ?: error.message
          }
          .collect { items -> _adminInspectedMenu.value = items }
      }
  }

  fun adminSaveUser(
    uid: String,
    name: String,
    phone: String,
    role: String,
    wallet: Double,
    accountStatus: String,
    kycStatus: String,
    newPasswordPlain: String = "",
  ) {
    viewModelScope.launch {
      repo.adminUpdateUser(uid, name, phone, role, wallet, accountStatus, kycStatus, newPasswordPlain)
        .onSuccess { _bannerMessage.value = "User updated ($role)" }
        .onFailure { _bannerMessage.value = it.localizedMessage ?: "Admin update failed" }
    }
  }

  fun adminAdjustWallet(user: UserProfile, delta: Double) {
    viewModelScope.launch {
      repo.adminAdjustUserWallet(user, delta)
        .onSuccess {
          val sign = if (delta >= 0) "+" else ""
          _bannerMessage.value = "${user.displayName} wallet ${sign}₹${delta.toInt()}"
        }
        .onFailure { _bannerMessage.value = it.localizedMessage ?: "Wallet adjust failed" }
    }
  }

  fun adminSaveRestaurant(
    restaurantId: String,
    name: String,
    cuisine: String,
    address: String,
    city: String,
    kycApproved: Boolean,
    listingActive: Boolean,
    virtualNumber: String,
  ) {
    viewModelScope.launch {
      repo.adminUpdateRestaurant(restaurantId, name, cuisine, address, city, kycApproved, listingActive, virtualNumber)
        .onSuccess { _bannerMessage.value = "Storefront updated" }
        .onFailure { _bannerMessage.value = it.localizedMessage ?: "Store update failed" }
    }
  }

  fun adminRemoveRestaurant(restaurantId: String) {
    viewModelScope.launch {
      repo.adminDeleteRestaurant(restaurantId)
        .onSuccess { _bannerMessage.value = "Restaurant deleted" }
        .onFailure { _bannerMessage.value = it.localizedMessage ?: "Delete failed" }
    }
  }

  fun adminAddDishForRestaurant(
    restaurant: Restaurant,
    name: String,
    desc: String,
    category: String,
    price: Double,
    veg: Boolean,
  ) {
    viewModelScope.launch {
      repo.adminAddMenuItemForRestaurant(restaurant, name, desc, category, price, veg)
        .onSuccess { _bannerMessage.value = "Dish added to ${restaurant.name}" }
        .onFailure { _bannerMessage.value = it.localizedMessage ?: "Add dish failed" }
    }
  }

  fun adminDeleteDish(restaurantId: String, itemId: String) {
    viewModelScope.launch {
      repo.adminDeleteMenuItem(restaurantId, itemId)
        .onSuccess { _bannerMessage.value = "Dish removed" }
        .onFailure { _bannerMessage.value = it.localizedMessage ?: "Delete dish failed" }
    }
  }

  fun adminAssignDriver(order: Order, driver: UserProfile) {
    viewModelScope.launch {
      repo.adminAssignDriverToOrder(order, driver)
        .onSuccess { _bannerMessage.value = "Assigned ${driver.displayName} to #${order.id.take(6)}" }
        .onFailure { _bannerMessage.value = it.localizedMessage ?: "Driver assign failed" }
    }
  }

  fun adminReviewKyc(sub: KycSubmission, approve: Boolean, remarks: String) {
    viewModelScope.launch {
      repo.adminReviewKyc(sub, approve, remarks)
        .onSuccess { _bannerMessage.value = if (approve) "KYC Approved & Storefront Activated" else "KYC Rejected" }
        .onFailure { _bannerMessage.value = it.localizedMessage ?: "KYC review failed" }
    }
  }

  fun adminVerifyPayment(pv: PaymentVerification, approve: Boolean, note: String) {
    viewModelScope.launch {
      repo.adminVerifyPayment(pv, approve, note)
        .onSuccess { _bannerMessage.value = if (approve) "Payment Verified" else "Payment Rejected" }
        .onFailure { _bannerMessage.value = it.localizedMessage ?: "Verification failed" }
    }
  }

  fun adminResolveWithdrawal(w: WithdrawalRequest, status: String, note: String) {
    viewModelScope.launch {
      repo.adminResolveWithdrawal(w, status, note)
        .onSuccess { _bannerMessage.value = "Withdrawal marked $status" }
        .onFailure { _bannerMessage.value = it.localizedMessage ?: "Withdrawal update failed" }
    }
  }

  fun adminReplyTicket(ticketId: String, status: String, reply: String) {
    viewModelScope.launch {
      repo.adminReplyTicket(ticketId, status, reply)
        .onSuccess { _bannerMessage.value = "Ticket updated" }
        .onFailure { _bannerMessage.value = it.localizedMessage ?: "Ticket update failed" }
    }
  }

  fun adminSetGigStatus(gigId: String, status: String) {
    viewModelScope.launch {
      repo.updateGigStatus(gigId, status)
        .onSuccess { _bannerMessage.value = "Gig marked $status" }
        .onFailure { _bannerMessage.value = it.localizedMessage ?: "Gig update failed" }
    }
  }

  fun adminForceOrder(order: Order, status: String, paymentStatus: String? = null, note: String = "Admin override") {
    viewModelScope.launch {
      repo.adminForceOrderStatus(order, status, paymentStatus, note)
        .onSuccess { _bannerMessage.value = "Order overridden to $status" }
        .onFailure { _bannerMessage.value = it.localizedMessage ?: "Override failed" }
    }
  }

  fun adminSaveSettings(settings: PlatformSettings) {
    viewModelScope.launch {
      repo.savePlatformSettings(settings)
        .onSuccess { _bannerMessage.value = "Platform fees & rules updated" }
        .onFailure { _bannerMessage.value = it.localizedMessage ?: "Settings save failed" }
    }
  }

  private companion object {
    const val TAG = "MainViewModel"
  }
}
