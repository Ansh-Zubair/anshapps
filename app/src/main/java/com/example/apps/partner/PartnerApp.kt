package com.example.apps.partner

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.AppRole
import com.example.core.KycSubmission
import com.example.core.Order
import com.example.core.UserProfile
import com.example.core.WebRtcCallEngine
import com.example.ui.MainViewModel
import com.example.ui.UiState
import com.example.ui.components.KycPhotoPreview
import com.example.ui.components.OrderDeepTimelineCard
import com.example.ui.components.PendingCallTarget
import com.example.ui.components.SupportAndCallAnalyticsSection
import com.example.ui.components.VirtualCallWorkflowOverlay
import com.example.ui.components.encodePickedPhotoToDataUri
import com.example.ui.theme.EmeraldPartner

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PartnerAppScreen(
  viewModel: MainViewModel,
  profile: UserProfile,
  onSignOut: () -> Unit,
) {
  val context = LocalContext.current
  val callEngine = remember(context) { WebRtcCallEngine(context) }
  val snackbarHostState = remember { SnackbarHostState() }

  val restaurantsState by viewModel.partnerRestaurants.collectAsStateWithLifecycle()
  val ordersState by viewModel.partnerOrders.collectAsStateWithLifecycle()
  val menuItems by viewModel.selectedMenu.collectAsStateWithLifecycle()
  val kycState by viewModel.userKyc.collectAsStateWithLifecycle()
  val withdrawalsState by viewModel.userWithdrawals.collectAsStateWithLifecycle()
  val ticketsState by viewModel.userTickets.collectAsStateWithLifecycle()
  val incomingCallsState by viewModel.incomingCalls.collectAsStateWithLifecycle()
  val outgoingCallsState by viewModel.outgoingCalls.collectAsStateWithLifecycle()
  val banner by viewModel.bannerMessage.collectAsStateWithLifecycle()

  val myRestaurants = (restaurantsState as? UiState.Success)?.data ?: emptyList()
  val primaryRest = myRestaurants.firstOrNull()
  val kycList = (kycState as? UiState.Success)?.data ?: emptyList()
  val latestKyc = kycList.maxByOrNull { it.createdAt?.seconds ?: 0L }

  var activeTab by remember { mutableIntStateOf(0) }
  var pendingCallTarget by remember { mutableStateOf<PendingCallTarget?>(null) }
  var activeCallId by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(primaryRest?.id) {
    val rid = primaryRest?.id ?: return@LaunchedEffect
    viewModel.selectRestaurantForBrowsing(rid, partnerMode = true)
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
              Text(primaryRest?.name ?: AppRole.PARTNER.title, style = MaterialTheme.typography.titleLarge)
              Text(
                text = "KYC: ${latestKyc?.status ?: profile.kycStatus} • ${AppRole.PARTNER.packageNameId}",
                style = MaterialTheme.typography.labelSmall,
                color = EmeraldPartner,
              )
            }
          },
          actions = {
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
            icon = { Icon(Icons.Default.ReceiptLong, contentDescription = "Orders") },
            label = { Text("Orders") },
          )
          NavigationBarItem(
            selected = activeTab == 1,
            onClick = { activeTab = 1 },
            icon = { Icon(Icons.Default.MenuBook, contentDescription = "Menu") },
            label = { Text("Menu") },
          )
          NavigationBarItem(
            selected = activeTab == 2,
            onClick = { activeTab = 2 },
            icon = { Icon(Icons.Default.VerifiedUser, contentDescription = "KYC") },
            label = { Text("KYC & Payout") },
          )
          NavigationBarItem(
            selected = activeTab == 3,
            onClick = { activeTab = 3 },
            icon = { Icon(Icons.Default.SupportAgent, contentDescription = "Support") },
            label = { Text("WhatsApp & Calls") },
          )
        }
      },
    ) { innerPadding ->
      Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        when (activeTab) {
          0 -> {
            val orders = ((ordersState as? UiState.Success)?.data ?: emptyList())
              .sortedByDescending { it.createdAt?.seconds ?: 0L }
            if (primaryRest == null || !primaryRest.kycApproved) {
              Column(
                modifier = Modifier.fillMaxSize().padding(20.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Text("Complete Restaurant KYC to Receive Live Orders", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Text(
                  "Submit PAN Card, FSSAI License, optional GSTIN, and Shop Photo in the KYC tab.",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(14.dp))
                Button(onClick = { activeTab = 2 }) { Text("Open 8-Step Partner KYC") }
              }
            } else if (orders.isEmpty()) {
              Box(Modifier.fillMaxSize(), Alignment.Center) {
                Text("No incoming customer orders yet. Keep your storefront active!", style = MaterialTheme.typography.bodyLarge)
              }
            } else {
              LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(orders, key = { it.id }) { order: Order ->
                  Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                          Text("Order #${order.id.take(6)} • ${order.customerName}", style = MaterialTheme.typography.titleMedium)
                          Text(order.itemsSummary, style = MaterialTheme.typography.bodyMedium)
                        }
                        Text("₹${"%.0f".format(order.totalAmount)}", style = MaterialTheme.typography.titleMedium, color = EmeraldPartner)
                      }
                      Text("Payment: ${order.paymentMethod} (${order.paymentStatus}) ${if (order.paymentReference.isNotBlank()) "• UTR: ${order.paymentReference}" else ""}", style = MaterialTheme.typography.labelSmall)

                      OrderDeepTimelineCard(timeline = order.timeline, currentStatus = order.status, pickupOtp = order.pickupOtp)

                      if (order.paymentStatus == "PENDING_VERIFICATION") {
                        Button(
                          onClick = { viewModel.updateOrderByPartner(order, order.status, "Manual UTR verified by restaurant", "VERIFIED") },
                          modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                          Text("Verify Manual Online Payment")
                        }
                      }

                      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        when (order.status) {
                          "PLACED" -> {
                            Button(onClick = { viewModel.updateOrderByPartner(order, "CONFIRMED", "Kitchen accepted order") }, modifier = Modifier.weight(1f).height(48.dp)) {
                              Text("Accept Order")
                            }
                            OutlinedButton(onClick = { viewModel.updateOrderByPartner(order, "CANCELLED", "Rejected by kitchen") }, modifier = Modifier.weight(1f).height(48.dp)) {
                              Text("Reject")
                            }
                          }
                          "CONFIRMED" -> {
                            Button(onClick = { viewModel.updateOrderByPartner(order, "PREPARING", "Chef started preparing") }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                              Text("Mark Preparing")
                            }
                          }
                          "PREPARING" -> {
                            Button(onClick = { viewModel.updateOrderByPartner(order, "READY_FOR_PICKUP", "Packed & ready for rider") }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                              Text("Mark Ready for Pickup")
                            }
                          }
                        }
                      }

                      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                          onClick = {
                            pendingCallTarget = PendingCallTarget(
                              orderId = order.id,
                              calleeId = order.customerId,
                              calleeName = order.customerName,
                              calleeRole = "Customer",
                              virtualNumber = order.customerVirtualNumber,
                            )
                          },
                          modifier = Modifier.weight(1f).height(48.dp),
                        ) {
                          Icon(Icons.Default.Call, contentDescription = null)
                          Spacer(Modifier.width(6.dp))
                          Text("Call Customer")
                        }
                        if (order.driverId.isNotBlank()) {
                          OutlinedButton(
                            onClick = {
                              pendingCallTarget = PendingCallTarget(
                                orderId = order.id,
                                calleeId = order.driverId,
                                calleeName = order.driverName.ifBlank { "Delivery Partner" },
                                calleeRole = "Delivery",
                                virtualNumber = order.driverVirtualNumber,
                              )
                            },
                            modifier = Modifier.weight(1f).height(48.dp),
                          ) {
                            Icon(Icons.Default.Call, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Call Rider")
                          }
                        }
                      }
                    }
                  }
                }
              }
            }
          }

          1 -> {
            var dishName by remember { mutableStateOf("") }
            var dishDesc by remember { mutableStateOf("") }
            var dishCat by remember { mutableStateOf("Mains") }
            var dishPrice by remember { mutableStateOf("") }
            var isVeg by remember { mutableStateOf(true) }

            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
              if (primaryRest == null) {
                Text("Submit Restaurant KYC first to create your storefront.", style = MaterialTheme.typography.titleMedium)
              } else {
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                  Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text("Storefront Live Visibility", style = MaterialTheme.typography.titleMedium)
                      Text(if (primaryRest.kycApproved) "KYC Approved" else "Pending Admin KYC Approval", style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(
                      checked = primaryRest.listingActive,
                      enabled = primaryRest.kycApproved,
                      onCheckedChange = { viewModel.toggleRestaurantActive(primaryRest.id, it) },
                    )
                  }
                }

                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                  Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Add New Dish", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = dishName, onValueChange = { dishName = it }, label = { Text("Dish Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = dishDesc, onValueChange = { dishDesc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                      OutlinedTextField(value = dishCat, onValueChange = { dishCat = it }, label = { Text("Category") }, modifier = Modifier.weight(1f), singleLine = true)
                      OutlinedTextField(value = dishPrice, onValueChange = { dishPrice = it }, label = { Text("Price ₹") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                      Text("Pure Veg Dish")
                      Switch(checked = isVeg, onCheckedChange = { isVeg = it })
                    }
                    Button(
                      onClick = {
                        val p = dishPrice.toDoubleOrNull() ?: 0.0
                        if (dishName.isNotBlank() && p >= 1.0) {
                          viewModel.addDish(primaryRest.id, dishName, dishDesc, dishCat, p, isVeg)
                          dishName = ""; dishDesc = ""; dishPrice = ""
                        }
                      },
                      modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                      Text("Publish Dish")
                    }
                  }
                }

                Text("Live Menu (${menuItems.size})", style = MaterialTheme.typography.titleMedium)
                menuItems.forEach { item ->
                  Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text("${if (item.veg) "🟢" else "🔴"} ${item.name}", style = MaterialTheme.typography.titleMedium)
                        Text("₹${"%.0f".format(item.price)} • ${item.category}", style = MaterialTheme.typography.bodyMedium)
                      }
                      Switch(checked = item.available, onCheckedChange = { viewModel.toggleDish(primaryRest.id, item.id, it) })
                    }
                  }
                }
              }
            }
          }

          2 -> {
            PartnerKycAndWithdrawalsTab(
              profile = profile,
              latestKyc = latestKyc,
              withdrawals = (withdrawalsState as? UiState.Success)?.data ?: emptyList(),
              onSubmitKyc = { sub, rName, cuisine, addr, city, lat, lng ->
                viewModel.submitKycApplication(sub, rName, cuisine, addr, city, lat, lng)
              },
              onRequestWithdraw = { amt, upi ->
                viewModel.requestWithdrawal(profile, amt, 0.0, upi)
              },
            )
          }

          3 -> {
            val tickets = (ticketsState as? UiState.Success)?.data ?: emptyList()
            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
              SupportAndCallAnalyticsSection(
                role = AppRole.PARTNER,
                tickets = tickets,
                calls = allMyCalls,
                callEngine = callEngine,
                onCreateTicket = { sub, msg ->
                  viewModel.createTicket(profile, "", sub, msg, AppRole.PARTNER.supportPhone)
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
private fun PartnerKycAndWithdrawalsTab(
  profile: UserProfile,
  latestKyc: KycSubmission?,
  withdrawals: List<com.example.core.WithdrawalRequest>,
  onSubmitKyc: (KycSubmission, String, String, String, String, Double, Double) -> Unit,
  onRequestWithdraw: (Double, String) -> Unit,
) {
  var step by remember { mutableIntStateOf(1) }
  if (step > 1) {
    BackHandler { step -= 1 }
  }

  var applicantName by remember { mutableStateOf(profile.displayName) }
  var restaurantName by remember { mutableStateOf("") }
  var cuisine by remember { mutableStateOf("North Indian, Biryani") }
  var address by remember { mutableStateOf("") }
  var city by remember { mutableStateOf("Chandigarh") }
  var phone by remember { mutableStateOf(profile.phoneNumber) }
  var panNumber by remember { mutableStateOf("") }
  var fssaiNumber by remember { mutableStateOf("") }
  var gstinNumber by remember { mutableStateOf("") }
  var bankAcc by remember { mutableStateOf("") }
  var ifsc by remember { mutableStateOf("") }
  var latStr by remember { mutableStateOf("30.7333") }
  var lngStr by remember { mutableStateOf("76.7794") }

  var panPhotoUri by remember { mutableStateOf("") }
  var fssaiPhotoUri by remember { mutableStateOf("") }
  var shopPhotoUri by remember { mutableStateOf("") }
  var activePhotoTarget by remember { mutableStateOf("SHOP") }

  val context = LocalContext.current
  val photoPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
      if (uri != null) {
        val encoded = encodePickedPhotoToDataUri(context, uri)
        when (activePhotoTarget) {
          "PAN" -> panPhotoUri = encoded
          "FSSAI" -> fssaiPhotoUri = encoded
          else -> shopPhotoUri = encoded
        }
      }
    }

  var withdrawAmt by remember { mutableStateOf("") }
  var withdrawUpi by remember { mutableStateOf("") }

  Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
    if (latestKyc != null) {
      Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text("KYC Application Status: ${latestKyc.status}", style = MaterialTheme.typography.titleMedium)
          Text("Business: ${latestKyc.businessName} • PAN: ${latestKyc.panNumber} • FSSAI: ${latestKyc.fssaiNumber}", style = MaterialTheme.typography.bodyMedium)
          if (latestKyc.adminRemarks.isNotBlank()) Text("Remarks: ${latestKyc.adminRemarks}", style = MaterialTheme.typography.bodyMedium)
        }
      }
    }

    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Restaurant KYC Onboarding (Step $step of 8)", style = MaterialTheme.typography.titleMedium)
        LinearProgressIndicator(progress = { step / 8f }, modifier = Modifier.fillMaxWidth())

        when (step) {
          1 -> {
            OutlinedTextField(value = applicantName, onValueChange = { applicantName = it }, label = { Text("Owner Full Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = restaurantName, onValueChange = { restaurantName = it }, label = { Text("Restaurant Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Business Phone") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
          }
          2 -> {
            OutlinedTextField(value = panNumber, onValueChange = { panNumber = it.uppercase() }, label = { Text("PAN Card Number (e.g. ABCDE1234F)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Button(onClick = {
              activePhotoTarget = "PAN"
              photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
              Text(if (panPhotoUri.isBlank()) "Upload PAN Card Photo" else "PAN Photo Selected ✓")
            }
            if (panPhotoUri.isNotBlank()) KycPhotoPreview(panPhotoUri, "PAN", Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(12.dp)))
          }
          3 -> {
            OutlinedTextField(value = fssaiNumber, onValueChange = { fssaiNumber = it }, label = { Text("14-Digit FSSAI License Number") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Button(onClick = {
              activePhotoTarget = "FSSAI"
              photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
              Text(if (fssaiPhotoUri.isBlank()) "Upload FSSAI Certificate" else "FSSAI Photo Selected ✓")
            }
            if (fssaiPhotoUri.isNotBlank()) KycPhotoPreview(fssaiPhotoUri, "FSSAI", Modifier.fillMaxWidth().height(120.dp).clip(RoundedCornerShape(12.dp)))
          }
          4 -> {
            OutlinedTextField(value = gstinNumber, onValueChange = { gstinNumber = it.uppercase() }, label = { Text("GSTIN Number (Optional — if you have)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Text("Note: AnshEats does not charge GST on customer bills.", style = MaterialTheme.typography.bodyMedium)
          }
          5 -> {
            OutlinedTextField(value = cuisine, onValueChange = { cuisine = it }, label = { Text("Cuisines Served") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Button(onClick = {
              activePhotoTarget = "SHOP"
              photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }, modifier = Modifier.fillMaxWidth().height(48.dp)) {
              Text(if (shopPhotoUri.isBlank()) "Upload Shop Front Photo" else "Shop Photo Selected ✓")
            }
            if (shopPhotoUri.isNotBlank()) KycPhotoPreview(shopPhotoUri, "Shop", Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(12.dp)))
          }
          6 -> {
            OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Shop Full Address") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedTextField(value = latStr, onValueChange = { latStr = it }, label = { Text("Latitude") }, modifier = Modifier.weight(1f), singleLine = true)
              OutlinedTextField(value = lngStr, onValueChange = { lngStr = it }, label = { Text("Longitude") }, modifier = Modifier.weight(1f), singleLine = true)
            }
          }
          7 -> {
            OutlinedTextField(value = bankAcc, onValueChange = { bankAcc = it }, label = { Text("Bank Account Number") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = ifsc, onValueChange = { ifsc = it.uppercase() }, label = { Text("IFSC Code") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
          }
          8 -> {
            Text("Review KYC Summary", style = MaterialTheme.typography.titleMedium)
            Text("Owner: $applicantName\nRestaurant: $restaurantName\nPAN: $panNumber\nFSSAI: $fssaiNumber\nGSTIN: ${gstinNumber.ifBlank { "Not provided" }}\nAddress: $address, $city")
          }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
          if (step > 1) {
            OutlinedButton(onClick = { step -= 1 }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Back") }
          }
          if (step < 8) {
            Button(onClick = { step += 1 }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Next") }
          } else {
            Button(
              onClick = {
                if (restaurantName.isBlank() || panNumber.length < 5) return@Button
                onSubmitKyc(
                  KycSubmission(
                    userId = profile.userId,
                    role = "PARTNER",
                    applicantName = applicantName,
                    businessName = restaurantName,
                    phoneNumber = phone.ifBlank { "+91 7657833029" },
                    panNumber = panNumber,
                    fssaiNumber = fssaiNumber,
                    gstinNumber = gstinNumber,
                    bankAccountNumber = bankAcc,
                    ifscCode = ifsc,
                    panPhotoUri = panPhotoUri,
                    fssaiPhotoUri = fssaiPhotoUri,
                    shopPhotoUri = shopPhotoUri,
                  ),
                  restaurantName,
                  cuisine,
                  address,
                  city,
                  latStr.toDoubleOrNull() ?: 30.7333,
                  lngStr.toDoubleOrNull() ?: 76.7794,
                )
              },
              modifier = Modifier.weight(1f).height(48.dp).testTag("submit_partner_kyc_button"),
            ) {
              Text("Submit KYC")
            }
          }
        }
      }
    }

    Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
      Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Default.AccountBalanceWallet, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text("Partner Payouts (Bal: ₹${"%.2f".format(profile.walletBalance)})", style = MaterialTheme.typography.titleMedium)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = withdrawAmt, onValueChange = { withdrawAmt = it }, label = { Text("Amount ₹") }, modifier = Modifier.weight(1f), singleLine = true)
          OutlinedTextField(value = withdrawUpi, onValueChange = { withdrawUpi = it }, label = { Text("UPI / Bank") }, modifier = Modifier.weight(1.3f), singleLine = true)
        }
        Button(
          onClick = {
            val amt = withdrawAmt.toDoubleOrNull() ?: 0.0
            if (amt > 0 && withdrawUpi.isNotBlank()) {
              onRequestWithdraw(amt, withdrawUpi)
              withdrawAmt = ""; withdrawUpi = ""
            }
          },
          modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
          Text("Request Withdrawal")
        }
        withdrawals.forEach { w ->
          Text("₹${"%.0f".format(w.amount)} -> ${w.upiOrBank} (${w.status})", style = MaterialTheme.typography.labelSmall)
        }
      }
    }
  }
}
