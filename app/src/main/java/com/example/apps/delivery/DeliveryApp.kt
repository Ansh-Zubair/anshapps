package com.example.apps.delivery

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.RotateLeft
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.UTurnLeft
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.AppRole
import com.example.core.GeoAndPricing
import com.example.core.KycSubmission
import com.example.core.LocationService
import com.example.core.Order
import com.example.core.UserProfile
import com.example.core.WebRtcCallEngine
import com.example.ui.MainViewModel
import com.example.ui.UiState
import com.example.ui.components.KycPhotoPreview
import com.example.ui.components.LeafletRouteMapView
import com.example.ui.components.OrderDeepTimelineCard
import com.example.ui.components.PendingCallTarget
import com.example.ui.components.SupportAndCallAnalyticsSection
import com.example.ui.components.VirtualCallWorkflowOverlay
import com.example.ui.components.encodePickedPhotoToDataUri
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.ElectricBlueRoute
import com.example.ui.theme.EmeraldPartner
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeliveryAppScreen(
  viewModel: MainViewModel,
  profile: UserProfile,
  onSignOut: () -> Unit,
) {
  val context = LocalContext.current
  val locationService = remember(context) { LocationService(context) }
  val callEngine = remember(context) { WebRtcCallEngine(context) }
  val snackbarHostState = remember { SnackbarHostState() }

  val availableState by viewModel.availableOrdersForDrivers.collectAsStateWithLifecycle()
  val myOrdersState by viewModel.driverOrders.collectAsStateWithLifecycle()
  val gigsState by viewModel.driverGigs.collectAsStateWithLifecycle()
  val kycState by viewModel.userKyc.collectAsStateWithLifecycle()
  val withdrawalsState by viewModel.userWithdrawals.collectAsStateWithLifecycle()
  val ticketsState by viewModel.userTickets.collectAsStateWithLifecycle()
  val settings by viewModel.platformSettings.collectAsStateWithLifecycle()
  val incomingCallsState by viewModel.incomingCalls.collectAsStateWithLifecycle()
  val outgoingCallsState by viewModel.outgoingCalls.collectAsStateWithLifecycle()
  val banner by viewModel.bannerMessage.collectAsStateWithLifecycle()

  val gigs = (gigsState as? UiState.Success)?.data ?: emptyList()
  val activeGig = gigs.firstOrNull { GeoAndPricing.isGigActiveNow(it) }
  val nightFareOn = GeoAndPricing.isNightFareActiveIst(settings.nightFareStartHourIst.toInt())

  val kycList = (kycState as? UiState.Success)?.data ?: emptyList()
  val latestKyc = kycList.maxByOrNull { it.createdAt?.seconds ?: 0L }
  val effectiveKycStatus =
    if (profile.kycStatus == "APPROVED" || latestKyc?.status == "APPROVED") "APPROVED"
    else latestKyc?.status ?: profile.kycStatus
  val isKycApproved = effectiveKycStatus == "APPROVED"

  var activeTab by remember { mutableIntStateOf(0) }
  var trackingMode by remember { mutableStateOf("MANUAL_BIKE") }
  var driverLat by remember(profile.currentLat) { mutableDoubleStateOf(profile.currentLat) }
  var driverLng by remember(profile.currentLng) { mutableDoubleStateOf(profile.currentLng) }
  var headingDeg by remember { mutableDoubleStateOf(0.0) }
  var otpInput by remember { mutableStateOf("") }
  var pendingCallTarget by remember { mutableStateOf<PendingCallTarget?>(null) }
  var activeCallId by remember { mutableStateOf<String?>(null) }

  val myOrders = ((myOrdersState as? UiState.Success)?.data ?: emptyList())
    .sortedByDescending { it.createdAt?.seconds ?: 0L }
  val activeDelivery = myOrders.firstOrNull { it.status !in listOf("DELIVERED", "CANCELLED") }

  val gpsPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { perms ->
      val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
        perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
      if (granted) {
        trackingMode = "LIVE_GPS"
        viewModel.showBanner("Live GPS enabled for mobile verification")
      }
    }

  // Enforce Gig Window & KYC gate: Auto-offline when gig ends or KYC not approved
  LaunchedEffect(gigs, profile.onlineActive, isKycApproved) {
    while (true) {
      val currentActive = gigs.firstOrNull { GeoAndPricing.isGigActiveNow(it) }
      if (profile.onlineActive && (!isKycApproved || currentActive == null)) {
        viewModel.setDriverOnlineStatus(false, "", driverLat, driverLng)
        if (!isKycApproved) {
          viewModel.showBanner("Admin KYC approval required to stay Online.")
        } else {
          viewModel.showBanner("Gig ended! Automatically switched Offline.")
        }
      }
      delay(15000)
    }
  }

  // Live GPS stream when in LIVE_GPS mode
  LaunchedEffect(trackingMode, activeDelivery?.id) {
    if (trackingMode == "LIVE_GPS") {
      val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
      if (hasFine) {
        locationService.observeLiveLocation(3500L).collect { coord ->
          driverLat = coord.lat
          driverLng = coord.lng
          activeDelivery?.let { order ->
            viewModel.updateDriverProgress(
              order = order,
              lat = coord.lat,
              lng = coord.lng,
              headingDeg = headingDeg,
              trackingMode = "LIVE_GPS",
              driverWallet = profile.walletBalance,
            )
          }
        }
      }
    }
  }

  LaunchedEffect(banner) {
    val msg = banner ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(msg)
    viewModel.clearBanner()
  }

  val incomingList = (incomingCallsState as? UiState.Success)?.data ?: emptyList()
  val outgoingList = (outgoingCallsState as? UiState.Success)?.data ?: emptyList()
  val allMyCalls = (incomingList + outgoingList).distinctBy { it.id }
  val incomingRinging = incomingList.firstOrNull { it.status == "RINGING" }
  val activeCallSession = allMyCalls.firstOrNull { it.id == activeCallId && (it.status == "RINGING" || it.status == "ACCEPTED") }
    ?: incomingList.firstOrNull { it.status == "ACCEPTED" }

  Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
      snackbarHost = { SnackbarHost(snackbarHostState) },
      topBar = {
        TopAppBar(
          title = {
            Column {
              Text(AppRole.DELIVERY.title, style = MaterialTheme.typography.titleLarge)
              Text(
                text = "KYC: $effectiveKycStatus • ${if (profile.onlineActive) "ONLINE" else "OFFLINE"} • ${GeoAndPricing.currentIstTimeLabel()} ${if (nightFareOn) "• NIGHT FARE" else ""}",
                style = MaterialTheme.typography.labelSmall,
                color = if (profile.onlineActive) EmeraldPartner else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          },
          actions = {
            Switch(
              checked = profile.onlineActive,
              onCheckedChange = { wantOnline ->
                if (wantOnline && !isKycApproved) {
                  viewModel.showBanner("Complete Delivery KYC & wait for Admin approval first!")
                  activeTab = 2
                } else if (wantOnline && activeGig == null) {
                  viewModel.showBanner("Book an active IST Gig slot first to go Online!")
                  activeTab = 1
                } else {
                  viewModel.setDriverOnlineStatus(wantOnline, activeGig?.slotLabel ?: "", driverLat, driverLng)
                }
              },
            )
            IconButton(onClick = onSignOut) {
              Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign Out")
            }
          },
        )
      },
      bottomBar = {
        NavigationBar {
          NavigationBarItem(
            selected = activeTab == 0,
            onClick = { activeTab = 0 },
            icon = { Icon(Icons.Default.DeliveryDining, contentDescription = "Deliveries") },
            label = { Text("Deliveries") },
          )
          NavigationBarItem(
            selected = activeTab == 1,
            onClick = { activeTab = 1 },
            icon = { Icon(Icons.Default.CalendarMonth, contentDescription = "Gigs") },
            label = { Text("Gigs") },
          )
          NavigationBarItem(
            selected = activeTab == 2,
            onClick = { activeTab = 2 },
            icon = { Icon(Icons.Default.AccountBalanceWallet, contentDescription = "Wallet") },
            label = { Text("KYC & Wallet") },
          )
          NavigationBarItem(
            selected = activeTab == 3,
            onClick = { activeTab = 3 },
            icon = { Icon(Icons.Default.SupportAgent, contentDescription = "Support") },
            label = { Text("Help & Calls") },
          )
        }
      },
    ) { innerPadding ->
      Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        when (activeTab) {
          0 -> {
            val available = (availableState as? UiState.Success)?.data ?: emptyList()
            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
              if (nightFareOn) {
                Surface(color = Color(0xFF1E1B4B), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                  Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.NightlightRound, contentDescription = null, tint = Color(0xFFFDE047))
                    Spacer(Modifier.width(8.dp))
                    Text("Night Fare Active (10 PM+ IST): +₹${settings.nightFareBonus.toInt()} extra bonus per delivery!", color = Color.White, style = MaterialTheme.typography.labelLarge)
                  }
                }
              }

              if (activeDelivery != null) {
                ActiveDeliveryWorkspace(
                  order = activeDelivery,
                  trackingMode = trackingMode,
                  driverLat = driverLat,
                  driverLng = driverLng,
                  headingDeg = headingDeg,
                  otpInput = otpInput,
                  onOtpChange = { otpInput = it },
                  onSwitchMode = { mode ->
                    if (mode == "LIVE_GPS") {
                      val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                      if (hasFine) {
                        trackingMode = "LIVE_GPS"
                      } else {
                        gpsPermissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                      }
                    } else {
                      trackingMode = "MANUAL_BIKE"
                    }
                  },
                  onRotateAngle = { newAngle, moveForward ->
                    val normalized = ((newAngle % 360.0) + 360.0) % 360.0
                    headingDeg = normalized
                    if (moveForward) {
                      val (nLat, nLng) = GeoAndPricing.stepCoordinateByHeading(driverLat, driverLng, normalized, 55.0)
                      driverLat = nLat
                      driverLng = nLng
                    }
                    viewModel.updateDriverProgress(
                      order = activeDelivery,
                      lat = driverLat,
                      lng = driverLng,
                      headingDeg = normalized,
                      trackingMode = "MANUAL_BIKE",
                      driverWallet = profile.walletBalance,
                    )
                  },
                  onStatusStep = { nextStatus, note ->
                    if (nextStatus == "PICKED_UP" && otpInput.trim() != activeDelivery.pickupOtp) {
                      viewModel.showBanner("Invalid Pickup OTP! Ask restaurant for 4-digit OTP.")
                      return@ActiveDeliveryWorkspace
                    }
                    viewModel.updateDriverProgress(
                      order = activeDelivery,
                      newStatus = nextStatus,
                      note = note,
                      lat = driverLat,
                      lng = driverLng,
                      headingDeg = headingDeg,
                      trackingMode = trackingMode,
                      driverWallet = profile.walletBalance,
                    )
                  },
                  onCallRestaurant = {
                    pendingCallTarget = PendingCallTarget(
                      orderId = activeDelivery.id,
                      calleeId = activeDelivery.restaurantOwnerId,
                      calleeName = activeDelivery.restaurantName,
                      calleeRole = "Restaurant",
                      virtualNumber = activeDelivery.restaurantVirtualNumber,
                    )
                  },
                  onCallCustomer = {
                    pendingCallTarget = PendingCallTarget(
                      orderId = activeDelivery.id,
                      calleeId = activeDelivery.customerId,
                      calleeName = activeDelivery.customerName,
                      calleeRole = "Customer",
                      virtualNumber = activeDelivery.customerVirtualNumber,
                    )
                  },
                )
              } else if (!isKycApproved) {
                Box(modifier = Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(18.dp))) {
                  Image(
                    painter = painterResource(id = R.drawable.img_delivery_hero_1797419212310),
                    contentDescription = "AnshEats Delivery",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                  )
                }
                Card(
                  shape = RoundedCornerShape(18.dp),
                  colors = CardDefaults.cardColors(
                    containerColor = if (effectiveKycStatus == "PENDING") MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                  ),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                      Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                      Text(
                        text = when (effectiveKycStatus) {
                          "PENDING" -> "Delivery KYC Under Admin Review"
                          "REJECTED" -> "Delivery KYC Rejected — Resubmit Required"
                          else -> "Complete Delivery KYC for Approval"
                        },
                        style = MaterialTheme.typography.titleLarge,
                      )
                    }
                    Text(
                      text = when (effectiveKycStatus) {
                        "PENDING" -> "Your PAN, DL/RC & Selfie photos have been uploaded. Once AnshEats Admin approves your KYC, you can go Online and accept deliveries."
                        "REJECTED" -> "Admin Remarks: ${latestKyc?.adminRemarks?.ifBlank { "Please re-upload clear document & selfie photos." } ?: "Please re-upload documents."}"
                        else -> "Upload your PAN Card, Driving License / Aadhar, Vehicle RC, and Live Selfie photo in the KYC tab. Admin approval unlocks live orders."
                      },
                      style = MaterialTheme.typography.bodyMedium,
                    )
                    if (latestKyc != null) {
                      Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOfNotNull(
                          latestKyc.panPhotoUri.takeIf { it.isNotBlank() }?.let { "PAN" to it },
                          latestKyc.shopPhotoUri.takeIf { it.isNotBlank() }?.let { "DL/RC" to it },
                          latestKyc.selfiePhotoUri.takeIf { it.isNotBlank() }?.let { "Selfie" to it },
                        ).forEach { (lbl, uri) ->
                          Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            KycPhotoPreview(uri, lbl, Modifier.size(64.dp).clip(RoundedCornerShape(10.dp)))
                            Text(lbl, style = MaterialTheme.typography.labelSmall)
                          }
                        }
                      }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                      Button(
                        onClick = { activeTab = 2 },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("open_delivery_kyc_button"),
                      ) {
                        Text(if (effectiveKycStatus == "PENDING") "View / Update KYC" else "Upload KYC & Photos")
                      }
                      OutlinedButton(
                        onClick = { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${AppRole.DELIVERY.supportPhone}"))) },
                        modifier = Modifier.height(48.dp),
                      ) {
                        Text("Help")
                      }
                    }
                  }
                }
              } else {
                Box(modifier = Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(18.dp))) {
                  Image(
                    painter = painterResource(id = R.drawable.img_delivery_hero_1797419212310),
                    contentDescription = "AnshEats Delivery",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                  )
                }
                Text("Available Ready-for-Pickup Orders (${available.size})", style = MaterialTheme.typography.titleMedium)
                if (!profile.onlineActive) {
                  Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                    Text(
                      "KYC Approved ✓ You are Offline. Book an active IST Gig slot and toggle Online to accept deliveries.",
                      modifier = Modifier.padding(14.dp),
                      style = MaterialTheme.typography.bodyMedium,
                    )
                  }
                }
                if (available.isEmpty()) {
                  Text("Waiting for restaurants to mark orders Ready for Pickup...", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                  available.forEach { order ->
                    val (base, dBonus, nBonus) = GeoAndPricing.calculateDriverPayout(order.distanceKm.coerceAtLeast(1.0), settings)
                    Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${order.restaurantName} -> ${order.deliveryAddress}", style = MaterialTheme.typography.titleMedium)
                        Text("${order.itemsSummary} • ${order.distanceKm} km", style = MaterialTheme.typography.bodyMedium)
                        Text("Est. Payout: ₹${"%.0f".format(base)} + Bonus ₹${"%.0f".format(dBonus + nBonus)}", style = MaterialTheme.typography.labelLarge, color = EmeraldPartner)
                        Button(
                          onClick = {
                            if (!profile.onlineActive) {
                              viewModel.showBanner("Go Online with an active Gig slot first!")
                            } else {
                              driverLat = order.restaurantLat
                              driverLng = order.restaurantLng
                              viewModel.claimOrder(order, profile)
                            }
                          },
                          modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                          Text("Accept Delivery")
                        }
                      }
                    }
                  }
                }
              }
            }
          }

          1 -> {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text("Book Gigs (${GeoAndPricing.currentIstDateIso()} IST)", style = MaterialTheme.typography.titleLarge)
              Text("Auto-offline activates automatically when your gig window ends. Night fare starts 10:00 PM IST.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
              LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(GeoAndPricing.standardGigSlots, key = { it.id }) { slot ->
                  val booked = gigs.firstOrNull { it.slotLabel == slot.label && it.dateIso == GeoAndPricing.currentIstDateIso() && it.status != "CANCELLED" }
                  val isActiveNow = booked != null && GeoAndPricing.isGigActiveNow(booked)
                  Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text(slot.label, style = MaterialTheme.typography.titleMedium)
                        Text(
                          if (slot.isNightFare) "Night Fare (+₹${settings.nightFareBonus.toInt()} Bonus)" else "Standard Surge Slot",
                          style = MaterialTheme.typography.labelSmall,
                          color = if (slot.isNightFare) ElectricBlueRoute else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                      if (booked == null) {
                        Button(onClick = { viewModel.bookGig(profile, slot) }, modifier = Modifier.height(48.dp)) {
                          Text("Book Gig")
                        }
                      } else {
                        Surface(
                          color = if (isActiveNow) EmeraldPartner.copy(alpha = 0.16f) else MaterialTheme.colorScheme.secondaryContainer,
                          shape = RoundedCornerShape(50),
                        ) {
                          Text(
                            if (isActiveNow) "ACTIVE NOW" else booked.status,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isActiveNow) EmeraldPartner else MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                          )
                        }
                      }
                    }
                  }
                }
              }
            }
          }

          2 -> {
            DeliveryWalletAndKycTab(
              profile = profile,
              myOrders = myOrders,
              latestKyc = latestKyc,
              effectiveKycStatus = effectiveKycStatus,
              withdrawals = (withdrawalsState as? UiState.Success)?.data ?: emptyList(),
              onWithdraw = { amt, bonus, upi -> viewModel.requestWithdrawal(profile, amt, bonus, upi) },
              onSubmitKyc = { sub -> viewModel.submitKycApplication(sub) },
              onValidationError = { msg -> viewModel.showBanner(msg) },
            )
          }

          3 -> {
            val tickets = (ticketsState as? UiState.Success)?.data ?: emptyList()
            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
              SupportAndCallAnalyticsSection(
                role = AppRole.DELIVERY,
                tickets = tickets,
                calls = allMyCalls,
                callEngine = callEngine,
                onCreateTicket = { sub, msg ->
                  viewModel.createTicket(profile, activeDelivery?.id ?: "", sub, msg, AppRole.DELIVERY.supportPhone)
                },
              )
            }
          }
        }
      }
    }

    VirtualCallWorkflowOverlay(
      pendingTarget = pendingCallTarget,
      activeSession = activeCallSession,
      incomingRingingSession = incomingRinging,
      callerProfile = profile,
      callEngine = callEngine,
      onClearTarget = { pendingCallTarget = null },
      onStartSession = { target, offer ->
        viewModel.startVirtualCall(
          orderId = target.orderId,
          caller = profile,
          calleeId = target.calleeId,
          calleeName = target.calleeName,
          calleeRole = target.calleeRole,
          virtualNumber = target.virtualNumber,
          offerSdp = offer,
        ) { newId ->
          activeCallId = newId
          pendingCallTarget = null
        }
      },
      onUpdateSession = { sessionId, status, answerSdp, durationSec, recorded ->
        viewModel.updateCallSession(sessionId, status, answerSdp, durationSeconds = durationSec, recordingSaved = recorded)
        if (status == "ENDED" || status == "REJECTED") activeCallId = null
      },
    )
  }
}

@Composable
private fun ActiveDeliveryWorkspace(
  order: Order,
  trackingMode: String,
  driverLat: Double,
  driverLng: Double,
  headingDeg: Double,
  otpInput: String,
  onOtpChange: (String) -> Unit,
  onSwitchMode: (String) -> Unit,
  onRotateAngle: (Double, Boolean) -> Unit,
  onStatusStep: (String, String) -> Unit,
  onCallRestaurant: () -> Unit,
  onCallCustomer: () -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      FilterChip(
        selected = trackingMode == "MANUAL_BIKE",
        onClick = { onSwitchMode("MANUAL_BIKE") },
        label = { Text("Manual Run Bike (Steering)") },
        leadingIcon = { Icon(Icons.Default.DeliveryDining, contentDescription = null, modifier = Modifier.size(16.dp)) },
      )
      FilterChip(
        selected = trackingMode == "LIVE_GPS",
        onClick = { onSwitchMode("LIVE_GPS") },
        label = { Text("Live GPS (Mobile Verify)") },
        leadingIcon = { Icon(Icons.Default.GpsFixed, contentDescription = null, modifier = Modifier.size(16.dp)) },
      )
    }

    LeafletRouteMapView(
      restaurantLat = order.restaurantLat,
      restaurantLng = order.restaurantLng,
      customerLat = order.customerLat,
      customerLng = order.customerLng,
      driverLat = driverLat,
      driverLng = driverLng,
      driverHeadingDeg = headingDeg,
      restaurantName = order.restaurantName,
      modifier = Modifier.fillMaxWidth().height(215.dp),
    )

    if (trackingMode == "MANUAL_BIKE") {
      Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Bike Steering Wheel (Angle Only: Left, Right, U-Turn)", style = MaterialTheme.typography.titleMedium)
          SteeringWheelControl(
            angleDeg = headingDeg,
            onAngleChanged = { newAngle -> onRotateAngle(newAngle, false) },
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
              onClick = { onRotateAngle(headingDeg - 30.0, false) },
              modifier = Modifier.weight(1f).height(48.dp),
            ) {
              Icon(Icons.AutoMirrored.Filled.RotateLeft, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text("Left")
            }
            OutlinedButton(
              onClick = { onRotateAngle(headingDeg + 180.0, false) },
              modifier = Modifier.weight(1f).height(48.dp).testTag("uturn_button"),
            ) {
              Icon(Icons.Default.UTurnLeft, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text("U-Turn")
            }
            OutlinedButton(
              onClick = { onRotateAngle(headingDeg + 30.0, false) },
              modifier = Modifier.weight(1f).height(48.dp),
            ) {
              Icon(Icons.AutoMirrored.Filled.RotateRight, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text("Right")
            }
          }
          Button(
            onClick = { onRotateAngle(headingDeg, true) },
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("run_bike_forward_button"),
          ) {
            Text("Run Bike Along ${headingDeg.toInt()}° Angle")
          }
        }
      }
    }

    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("${order.restaurantName} -> ${order.customerName}", style = MaterialTheme.typography.titleMedium)
        Text("Drop: ${order.deliveryAddress} • ${order.distanceKm} km", style = MaterialTheme.typography.bodyMedium)

        when (order.status) {
          "RIDER_ASSIGNED" -> {
            Button(
              onClick = { onStatusStep("REACHED_RESTAURANT", "Driver reached restaurant & picking order") },
              modifier = Modifier.fillMaxWidth().height(50.dp),
            ) {
              Text("Reached Restaurant (Picking Order)")
            }
          }
          "REACHED_RESTAURANT" -> {
            OutlinedTextField(
              value = otpInput,
              onValueChange = onOtpChange,
              label = { Text("Enter 4-Digit Pickup OTP") },
              modifier = Modifier.fillMaxWidth().testTag("pickup_otp_input"),
              singleLine = true,
            )
            Button(
              onClick = { onStatusStep("PICKED_UP", "Pickup OTP verified — Picked your order") },
              modifier = Modifier.fillMaxWidth().height(50.dp).testTag("verify_otp_button"),
            ) {
              Text("Verify Pickup OTP & Pick Order")
            }
          }
          "PICKED_UP" -> {
            Button(
              onClick = { onStatusStep("ON_THE_WAY", "Driver is on the way with live GPS") },
              modifier = Modifier.fillMaxWidth().height(50.dp),
            ) {
              Text("Start Trip (On The Way)")
            }
          }
          "ON_THE_WAY" -> {
            Button(
              onClick = { onStatusStep("DELIVERED", "Delivered safely to customer") },
              colors = ButtonDefaults.buttonColors(containerColor = EmeraldPartner),
              modifier = Modifier.fillMaxWidth().height(50.dp),
            ) {
              Text("Complete Delivery & Credit Bonus")
            }
          }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
          OutlinedButton(onClick = onCallRestaurant, modifier = Modifier.weight(1f).height(48.dp)) {
            Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Call Restaurant")
          }
          OutlinedButton(onClick = onCallCustomer, modifier = Modifier.weight(1f).height(48.dp)) {
            Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Call Customer")
          }
        }
      }
    }

    OrderDeepTimelineCard(timeline = order.timeline, currentStatus = order.status)
  }
}

@Composable
private fun SteeringWheelControl(
  angleDeg: Double,
  onAngleChanged: (Double) -> Unit,
) {
  Box(
    modifier = Modifier
      .size(156.dp)
      .pointerInput(Unit) {
        detectDragGestures { change, _ ->
          change.consume()
          val cx = size.width / 2f
          val cy = size.height / 2f
          val rad = atan2(change.position.y - cy, change.position.x - cx)
          val deg = Math.toDegrees(rad.toDouble()) + 90.0
          onAngleChanged(deg)
        }
      },
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val radius = size.minDimension / 2f - 14f
      val center = Offset(size.width / 2f, size.height / 2f)
      drawCircle(color = ElectricBlueRoute.copy(alpha = 0.14f), radius = radius, center = center)
      drawCircle(color = ElectricBlueRoute, radius = radius, center = center, style = Stroke(width = 14f))
      val rad = Math.toRadians(angleDeg - 90.0)
      val tip = Offset(center.x + (radius * cos(rad)).toFloat(), center.y + (radius * sin(rad)).toFloat())
      drawLine(color = Color(0xFFD92A39), start = center, end = tip, strokeWidth = 10f, cap = StrokeCap.Round)
      drawCircle(color = ElectricBlueRoute, radius = 16f, center = center)
    }
    Text("${angleDeg.toInt()}°", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
  }
}

@Composable
private fun DeliveryWalletAndKycTab(
  profile: UserProfile,
  myOrders: List<Order>,
  latestKyc: KycSubmission?,
  effectiveKycStatus: String,
  withdrawals: List<com.example.core.WithdrawalRequest>,
  onWithdraw: (Double, Double, String) -> Unit,
  onSubmitKyc: (KycSubmission) -> Unit,
  onValidationError: (String) -> Unit,
) {
  val context = LocalContext.current
  val totalBonus = myOrders.filter { it.status == "DELIVERED" }.sumOf { it.distanceBonus + it.nightFareBonus }
  var upi by remember { mutableStateOf("") }
  var amount by remember { mutableStateOf("") }

  var kycStep by remember { mutableIntStateOf(1) }
  if (kycStep > 1) {
    BackHandler { kycStep -= 1 }
  }

  var fullName by remember(profile.userId) { mutableStateOf(latestKyc?.applicantName?.ifBlank { profile.displayName } ?: profile.displayName) }
  var phone by remember(profile.userId) { mutableStateOf(latestKyc?.phoneNumber?.ifBlank { profile.phoneNumber } ?: profile.phoneNumber) }
  var panNumber by remember(latestKyc?.id) { mutableStateOf(latestKyc?.panNumber ?: "") }
  var dlNumber by remember(latestKyc?.id) { mutableStateOf(latestKyc?.dlOrAadharNumber ?: "") }
  var vehicle by remember(latestKyc?.id) { mutableStateOf(latestKyc?.vehicleNumber?.ifBlank { profile.vehicleNumber } ?: profile.vehicleNumber) }
  var bankAcc by remember(latestKyc?.id) { mutableStateOf(latestKyc?.bankAccountNumber ?: "") }
  var ifsc by remember(latestKyc?.id) { mutableStateOf(latestKyc?.ifscCode ?: "") }

  var panPhotoUri by remember(latestKyc?.id) { mutableStateOf(latestKyc?.panPhotoUri ?: "") }
  var dlPhotoUri by remember(latestKyc?.id) { mutableStateOf(latestKyc?.shopPhotoUri ?: "") }
  var selfiePhotoUri by remember(latestKyc?.id) { mutableStateOf(latestKyc?.selfiePhotoUri ?: "") }
  var photoTarget by remember { mutableStateOf("SELFIE") }

  val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
    if (uri != null) {
      val encoded = encodePickedPhotoToDataUri(context, uri)
      when (photoTarget) {
        "PAN" -> panPhotoUri = encoded
        "DL" -> dlPhotoUri = encoded
        else -> selfiePhotoUri = encoded
      }
    }
  }

  Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
    // 1. Live KYC Approval Status Banner
    Card(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(
        containerColor = when (effectiveKycStatus) {
          "APPROVED" -> EmeraldPartner.copy(alpha = 0.14f)
          "REJECTED" -> CrimsonPrimary.copy(alpha = 0.12f)
          else -> MaterialTheme.colorScheme.secondaryContainer
        },
      ),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Text("Delivery Partner KYC Status", style = MaterialTheme.typography.titleMedium)
          Surface(
            color = when (effectiveKycStatus) {
              "APPROVED" -> EmeraldPartner
              "REJECTED" -> CrimsonPrimary
              else -> ElectricBlueRoute
            },
            shape = RoundedCornerShape(50),
          ) {
            Text(
              effectiveKycStatus,
              style = MaterialTheme.typography.labelSmall,
              color = Color.White,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        }
        if (latestKyc != null) {
          Text(
            "PAN: ${latestKyc.panNumber} • DL/Aadhar: ${latestKyc.dlOrAadharNumber} • Bike: ${latestKyc.vehicleNumber}",
            style = MaterialTheme.typography.bodySmall,
          )
          if (latestKyc.adminRemarks.isNotBlank()) {
            Text("Admin Remarks: ${latestKyc.adminRemarks}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
          }
          val uploaded = listOfNotNull(
            latestKyc.panPhotoUri.takeIf { it.isNotBlank() }?.let { "PAN" to it },
            latestKyc.shopPhotoUri.takeIf { it.isNotBlank() }?.let { "DL/RC" to it },
            latestKyc.selfiePhotoUri.takeIf { it.isNotBlank() }?.let { "Selfie" to it },
          )
          if (uploaded.isNotEmpty()) {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              uploaded.forEach { (label, uri) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  KycPhotoPreview(uri, label, Modifier.size(64.dp).clip(RoundedCornerShape(10.dp)))
                  Text(label, style = MaterialTheme.typography.labelSmall)
                }
              }
            }
          }
        } else {
          Text("Upload PAN, DL/Aadhar, Bike RC, and Live Selfie photo below for Admin Approval.", style = MaterialTheme.typography.bodyMedium)
        }
      }
    }

    // 2. 4-Step Delivery KYC Form with Photo Uploads & Previews
    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Delivery Partner KYC Onboarding (Step $kycStep of 4)", style = MaterialTheme.typography.titleMedium)
        LinearProgressIndicator(progress = { kycStep / 4f }, modifier = Modifier.fillMaxWidth())

        when (kycStep) {
          1 -> {
            OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Legal Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number (+91)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = vehicle, onValueChange = { vehicle = it.uppercase() }, label = { Text("Bike / Scooter RC Number") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
          }
          2 -> {
            OutlinedTextField(value = panNumber, onValueChange = { panNumber = it.uppercase() }, label = { Text("PAN Card Number (e.g. ABCDE1234F)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedButton(
              onClick = {
                photoTarget = "PAN"
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
              },
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("delivery_pan_photo_button"),
            ) {
              Text(if (panPhotoUri.isBlank()) "Upload PAN Card Photo" else "PAN Card Photo Uploaded ✓")
            }
            if (panPhotoUri.isNotBlank()) {
              KycPhotoPreview(panPhotoUri, "PAN Card", Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(12.dp)))
            }
          }
          3 -> {
            OutlinedTextField(value = dlNumber, onValueChange = { dlNumber = it.uppercase() }, label = { Text("Driving License / Aadhar Number") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedButton(
              onClick = {
                photoTarget = "DL"
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
              },
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("delivery_dl_photo_button"),
            ) {
              Text(if (dlPhotoUri.isBlank()) "Upload DL / Aadhar / RC Photo" else "DL / RC Photo Uploaded ✓")
            }
            if (dlPhotoUri.isNotBlank()) {
              KycPhotoPreview(dlPhotoUri, "DL or RC Photo", Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(12.dp)))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedTextField(value = bankAcc, onValueChange = { bankAcc = it }, label = { Text("Bank Account") }, modifier = Modifier.weight(1.2f), singleLine = true)
              OutlinedTextField(value = ifsc, onValueChange = { ifsc = it.uppercase() }, label = { Text("IFSC") }, modifier = Modifier.weight(1f), singleLine = true)
            }
          }
          4 -> {
            OutlinedButton(
              onClick = {
                photoTarget = "SELFIE"
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
              },
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("delivery_selfie_photo_button"),
            ) {
              Text(if (selfiePhotoUri.isBlank()) "Upload Live Driver Selfie Photo" else "Driver Selfie Uploaded ✓")
            }
            if (selfiePhotoUri.isNotBlank()) {
              KycPhotoPreview(selfiePhotoUri, "Driver Selfie", Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(12.dp)))
            }
            Text(
              "Summary: $fullName • $phone\nPAN: $panNumber • DL/Aadhar: $dlNumber\nVehicle: $vehicle • Bank: ${bankAcc.ifBlank { "-" }} ($ifsc)",
              style = MaterialTheme.typography.bodySmall,
            )
          }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
          if (kycStep > 1) {
            OutlinedButton(onClick = { kycStep -= 1 }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Back") }
          }
          if (kycStep < 4) {
            Button(onClick = { kycStep += 1 }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Next") }
          } else {
            Button(
              onClick = {
                when {
                  fullName.trim().length < 2 -> onValidationError("Enter full legal name in Step 1")
                  panNumber.trim().length < 5 -> onValidationError("Enter valid PAN Card number in Step 2")
                  dlNumber.trim().length < 4 -> onValidationError("Enter Driving License / Aadhar number in Step 3")
                  vehicle.trim().length < 4 -> onValidationError("Enter Vehicle RC number in Step 1")
                  panPhotoUri.isBlank() || dlPhotoUri.isBlank() || selfiePhotoUri.isBlank() ->
                    onValidationError("Upload all 3 photos (PAN, DL/RC, and Live Selfie) before submitting")
                  else -> onSubmitKyc(
                    KycSubmission(
                      userId = profile.userId,
                      role = "DELIVERY",
                      applicantName = fullName.trim(),
                      businessName = "Delivery Rider ($vehicle)",
                      phoneNumber = phone.trim().ifBlank { "+91 9779502674" },
                      panNumber = panNumber.trim(),
                      dlOrAadharNumber = dlNumber.trim(),
                      vehicleNumber = vehicle.trim(),
                      bankAccountNumber = bankAcc.trim(),
                      ifscCode = ifsc.trim(),
                      panPhotoUri = panPhotoUri,
                      shopPhotoUri = dlPhotoUri,
                      selfiePhotoUri = selfiePhotoUri,
                    )
                  )
                }
              },
              modifier = Modifier.weight(1f).height(48.dp).testTag("submit_delivery_kyc_button"),
            ) {
              Text("Submit Delivery KYC")
            }
          }
        }
      }
    }

    // 3. Wallet & Bonus Withdrawals
    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Delivery Wallet & Bonuses", style = MaterialTheme.typography.titleMedium)
        Text("₹${"%.2f".format(profile.walletBalance)}", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
        Text("Includes km & night fare bonuses earned: ₹${"%.0f".format(totalBonus)}", style = MaterialTheme.typography.bodyMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("Amount ₹") }, modifier = Modifier.weight(1f), singleLine = true)
          OutlinedTextField(value = upi, onValueChange = { upi = it }, label = { Text("UPI / Bank") }, modifier = Modifier.weight(1.3f), singleLine = true)
        }
        Button(
          onClick = {
            val a = amount.toDoubleOrNull() ?: 0.0
            if (a > 0 && upi.isNotBlank()) {
              onWithdraw(a, totalBonus, upi)
              amount = ""; upi = ""
            } else {
              onValidationError("Enter valid amount and UPI/Bank details")
            }
          },
          modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
          Text("Withdraw Earnings + Bonus")
        }
        withdrawals.forEach { w ->
          Text("₹${"%.0f".format(w.amount)} (Bonus ₹${"%.0f".format(w.bonusIncluded)}) -> ${w.status}", style = MaterialTheme.typography.labelSmall)
        }
      }
    }
  }
}
