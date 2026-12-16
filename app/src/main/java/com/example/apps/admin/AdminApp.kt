package com.example.apps.admin

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.AppRole
import com.example.core.Order
import com.example.core.PlatformSettings
import com.example.core.Restaurant
import com.example.core.UserProfile
import com.example.ui.MainViewModel
import com.example.ui.UiState
import com.example.ui.components.KycPhotoPreview
import com.example.ui.components.LeafletRouteMapView
import com.example.ui.components.OrderDeepTimelineCard
import com.example.ui.components.StatPill
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.ElectricBlueRoute
import com.example.ui.theme.EmeraldPartner
import com.example.ui.theme.IndigoAdmin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminAppScreen(
  viewModel: MainViewModel,
  profile: UserProfile,
  onSignOut: () -> Unit,
) {
  val snackbarHostState = remember { SnackbarHostState() }
  val usersState by viewModel.adminUsers.collectAsStateWithLifecycle()
  val restaurantsState by viewModel.adminRestaurants.collectAsStateWithLifecycle()
  val ordersState by viewModel.adminOrders.collectAsStateWithLifecycle()
  val kycState by viewModel.adminKycList.collectAsStateWithLifecycle()
  val paymentsState by viewModel.adminPayments.collectAsStateWithLifecycle()
  val withdrawalsState by viewModel.adminWithdrawals.collectAsStateWithLifecycle()
  val ticketsState by viewModel.adminTickets.collectAsStateWithLifecycle()
  val callsState by viewModel.adminCallSessions.collectAsStateWithLifecycle()
  val gigsState by viewModel.adminGigs.collectAsStateWithLifecycle()
  val inspectedMenu by viewModel.adminInspectedMenu.collectAsStateWithLifecycle()
  val settings by viewModel.platformSettings.collectAsStateWithLifecycle()
  val banner by viewModel.bannerMessage.collectAsStateWithLifecycle()

  var activeTab by remember { mutableIntStateOf(0) }
  var editingUser by remember { mutableStateOf<UserProfile?>(null) }
  var editingRestaurant by remember { mutableStateOf<Restaurant?>(null) }
  var inspectingMenuRestaurant by remember { mutableStateOf<Restaurant?>(null) }
  var controllingOrder by remember { mutableStateOf<Order?>(null) }

  LaunchedEffect(banner) {
    val msg = banner ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(msg)
    viewModel.clearBanner()
  }

  val users = (usersState as? UiState.Success)?.data ?: emptyList()
  val restaurants = (restaurantsState as? UiState.Success)?.data ?: emptyList()
  val orders = (ordersState as? UiState.Success)?.data ?: emptyList()
  val kycs = (kycState as? UiState.Success)?.data ?: emptyList()
  val payments = (paymentsState as? UiState.Success)?.data ?: emptyList()
  val withdrawals = (withdrawalsState as? UiState.Success)?.data ?: emptyList()
  val tickets = (ticketsState as? UiState.Success)?.data ?: emptyList()
  val calls = (callsState as? UiState.Success)?.data ?: emptyList()
  val gigs = (gigsState as? UiState.Success)?.data ?: emptyList()

  val pendingOpsCount =
    kycs.count { it.status == "PENDING" } +
      payments.count { it.status == "PENDING" } +
      withdrawals.count { it.status == "PENDING" } +
      tickets.count { it.status != "RESOLVED" }

  Scaffold(
    snackbarHost = { SnackbarHost(snackbarHostState) },
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.surface,
        ),
        title = {
          Column {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Text("AnshEats Admin", style = MaterialTheme.typography.titleLarge)
              Surface(color = IndigoAdmin, shape = RoundedCornerShape(50)) {
                Text(
                  text = "GOD PROMAX",
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
              }
            }
            Text(
              "${AppRole.ADMIN.packageNameId} • ${profile.email} • Alerts: $pendingOpsCount",
              style = MaterialTheme.typography.labelSmall,
              color = IndigoAdmin,
            )
          }
        },
        actions = {
          IconButton(onClick = onSignOut, modifier = Modifier.testTag("admin_sign_out_button")) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign Out")
          }
        },
      )
    },
    bottomBar = {
      NavigationBar {
        NavigationBarItem(selected = activeTab == 0, onClick = { activeTab = 0 }, icon = { Icon(Icons.Default.AdminPanelSettings, "Command") }, label = { Text("Command") })
        NavigationBarItem(selected = activeTab == 1, onClick = { activeTab = 1 }, icon = { Icon(Icons.Default.People, "Users") }, label = { Text("Users") })
        NavigationBarItem(selected = activeTab == 2, onClick = { activeTab = 2 }, icon = { Icon(Icons.Default.Storefront, "Stores") }, label = { Text("Stores") })
        NavigationBarItem(selected = activeTab == 3, onClick = { activeTab = 3 }, icon = { Icon(Icons.Default.ReceiptLong, "Orders") }, label = { Text("Orders") })
        NavigationBarItem(selected = activeTab == 4, onClick = { activeTab = 4 }, icon = { Icon(Icons.Default.Analytics, "Ops Hub") }, label = { Text("Ops ($pendingOpsCount)") })
      }
    },
  ) { innerPadding ->
    Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
      when (activeTab) {
        // 0: GOD COMMAND DECK (KPIs + Live Fleet Radar + Zero-GST Fee & Bonus Config)
        0 -> {
          val totalGmv = orders.filter { it.status != "CANCELLED" }.sumOf { it.totalAmount }
          val activeOrders = orders.filter { it.status !in listOf("DELIVERED", "CANCELLED") }
          val onlineDrivers = users.count { it.role == "DELIVERY" && it.onlineActive }
          val callMinutes = calls.sumOf { it.durationSeconds } / 60
          var selectedRadarOrderId by remember(activeOrders) { mutableStateOf(activeOrders.firstOrNull()?.id ?: orders.firstOrNull()?.id) }
          val radarOrder = orders.firstOrNull { it.id == selectedRadarOrderId } ?: activeOrders.firstOrNull()

          var pFee by remember(settings) { mutableStateOf(settings.platformFee.toString()) }
          var dFee by remember(settings) { mutableStateOf(settings.donateFee.toString()) }
          var sFee by remember(settings) { mutableStateOf(settings.supplyFee.toString()) }
          var freeKm by remember(settings) { mutableStateOf(settings.freeDeliveryRadiusKm.toString()) }
          var perKm by remember(settings) { mutableStateOf(settings.perKmFeeAboveFree.toString()) }
          var nightStart by remember(settings) { mutableStateOf(settings.nightFareStartHourIst.toString()) }
          var nightBonus by remember(settings) { mutableStateOf(settings.nightFareBonus.toString()) }
          var quickKm by remember(settings) { mutableStateOf(settings.quickDropBonusKm.toString()) }
          var quickAmt by remember(settings) { mutableStateOf(settings.quickDropBonusAmount.toString()) }
          var longAmt by remember(settings) { mutableStateOf(settings.longDistanceBonusAmount.toString()) }

          Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            // God KPI Hero Banner
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.linearGradient(listOf(IndigoAdmin, ElectricBlueRoute)))
                .padding(18.dp),
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("AnshEats Ultra ProMax Telemetry", style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  GodKpiItem("GMV (0% GST)", "₹${totalGmv.toInt()}")
                  GodKpiItem("Active Orders", "${activeOrders.size}")
                  GodKpiItem("Online Fleet", "$onlineDrivers")
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  GodKpiItem("Total Users", "${users.size}")
                  GodKpiItem("Live Stores", "${restaurants.count { it.listingActive }}/${restaurants.size}")
                  GodKpiItem("WebRTC Calls", "${calls.size} (${callMinutes}m)")
                }
              }
            }

            // Live Fleet Radar
            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  Icon(Icons.Default.Map, contentDescription = null, tint = ElectricBlueRoute)
                  Text("Live GPS Fleet Radar", style = MaterialTheme.typography.titleMedium)
                }
                if (radarOrder == null) {
                  Text("No orders placed yet. Live Leaflet GPS tracks will stream here in real time.", style = MaterialTheme.typography.bodyMedium)
                } else {
                  if (activeOrders.size > 1) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                      activeOrders.forEach { o ->
                        FilterChip(
                          selected = o.id == radarOrder.id,
                          onClick = { selectedRadarOrderId = o.id },
                          label = { Text("#${o.id.take(5)} • ${o.restaurantName}") },
                        )
                      }
                    }
                  }
                  LeafletRouteMapView(
                    restaurantLat = radarOrder.restaurantLat,
                    restaurantLng = radarOrder.restaurantLng,
                    customerLat = radarOrder.customerLat,
                    customerLng = radarOrder.customerLng,
                    driverLat = radarOrder.driverLat,
                    driverLng = radarOrder.driverLng,
                    driverHeadingDeg = radarOrder.driverHeadingDeg,
                    restaurantName = radarOrder.restaurantName,
                    modifier = Modifier.fillMaxWidth().height(210.dp),
                  )
                  Text(
                    "#${radarOrder.id.take(6)} • ${radarOrder.status} • Rider: ${radarOrder.driverName.ifBlank { "Unassigned" }} (${radarOrder.trackingMode})",
                    style = MaterialTheme.typography.labelLarge,
                    color = ElectricBlueRoute,
                  )
                }
              }
            }

            // Zero-GST Fee & Bonus Configuration
            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
              Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  Icon(Icons.Default.Tune, contentDescription = null, tint = IndigoAdmin)
                  Text("Global Zero-GST Fees, Radius & Bonus Rules", style = MaterialTheme.typography.titleMedium)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  OutlinedTextField(value = pFee, onValueChange = { pFee = it }, label = { Text("Platform Fee ₹") }, modifier = Modifier.weight(1f), singleLine = true)
                  OutlinedTextField(value = dFee, onValueChange = { dFee = it }, label = { Text("Donate Fee ₹") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  OutlinedTextField(value = sFee, onValueChange = { sFee = it }, label = { Text("Supply Fee ₹") }, modifier = Modifier.weight(1f), singleLine = true)
                  OutlinedTextField(value = freeKm, onValueChange = { freeKm = it }, label = { Text("Free Radius km (<)") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  OutlinedTextField(value = perKm, onValueChange = { perKm = it }, label = { Text("Distance ₹/km >=7") }, modifier = Modifier.weight(1f), singleLine = true)
                  OutlinedTextField(value = nightStart, onValueChange = { nightStart = it }, label = { Text("Night Hr IST (22)") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  OutlinedTextField(value = nightBonus, onValueChange = { nightBonus = it }, label = { Text("Night Bonus ₹") }, modifier = Modifier.weight(1f), singleLine = true)
                  OutlinedTextField(value = quickKm, onValueChange = { quickKm = it }, label = { Text("Below km Bonus <=km") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  OutlinedTextField(value = quickAmt, onValueChange = { quickAmt = it }, label = { Text("Below-km Bonus ₹") }, modifier = Modifier.weight(1f), singleLine = true)
                  OutlinedTextField(value = longAmt, onValueChange = { longAmt = it }, label = { Text("Above-km Bonus ₹") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Button(
                  onClick = {
                    viewModel.adminSaveSettings(
                      PlatformSettings(
                        platformFee = pFee.toDoubleOrNull() ?: 5.0,
                        donateFee = dFee.toDoubleOrNull() ?: 2.0,
                        supplyFee = sFee.toDoubleOrNull() ?: 3.0,
                        freeDeliveryRadiusKm = freeKm.toDoubleOrNull() ?: 7.0,
                        perKmFeeAboveFree = perKm.toDoubleOrNull() ?: 12.0,
                        nightFareStartHourIst = nightStart.toLongOrNull()?.coerceIn(0L, 23L) ?: 22L,
                        nightFareBonus = nightBonus.toDoubleOrNull() ?: 25.0,
                        quickDropBonusKm = quickKm.toDoubleOrNull() ?: 3.0,
                        quickDropBonusAmount = quickAmt.toDoubleOrNull() ?: 15.0,
                        longDistanceBonusAmount = longAmt.toDoubleOrNull() ?: 30.0,
                      )
                    )
                  },
                  modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_global_rules_button"),
                ) {
                  Text("Deploy Global Fee & Bonus Rules")
                }
              }
            }
          }
        }

        // 1: GOD USER CONTROL
        1 -> {
          var searchQuery by remember { mutableStateOf("") }
          var roleFilter by remember { mutableStateOf("ALL") }
          val filteredUsers = users.filter { u ->
            val roleOk = roleFilter == "ALL" || u.role == roleFilter
            val q = searchQuery.trim()
            val qOk = q.isBlank() ||
              u.displayName.contains(q, ignoreCase = true) ||
              u.email.contains(q, ignoreCase = true) ||
              u.phoneNumber.contains(q, ignoreCase = true) ||
              u.userId.contains(q, ignoreCase = true)
            roleOk && qOk
          }

          Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
              value = searchQuery,
              onValueChange = { searchQuery = it },
              label = { Text("Search user name, email, phone, UID") },
              leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              listOf("ALL", "CUSTOMER", "PARTNER", "DELIVERY", "ADMIN").forEach { rf ->
                FilterChip(selected = roleFilter == rf, onClick = { roleFilter = rf }, label = { Text("$rf (${if (rf == "ALL") users.size else users.count { it.role == rf }})") })
              }
            }
            LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              items(filteredUsers, key = { it.userId }) { u ->
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                  Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text("${u.displayName} (${u.role})", style = MaterialTheme.typography.titleMedium)
                        Text("${u.email} • ${u.phoneNumber.ifBlank { "No Phone" }}", style = MaterialTheme.typography.bodySmall)
                      }
                      Text("₹${"%.2f".format(u.walletBalance)}", style = MaterialTheme.typography.titleMedium, color = EmeraldPartner)
                    }
                    Text(
                      "KYC: ${u.kycStatus} • Account: ${u.accountStatus} • Online: ${u.onlineActive} ${if (u.activeGigSlot.isNotBlank()) "• ${u.activeGigSlot}" else ""}",
                      style = MaterialTheme.typography.labelSmall,
                      color = if (u.accountStatus == "SUSPENDED") CrimsonPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                      OutlinedButton(onClick = { viewModel.adminAdjustWallet(u, 100.0) }, modifier = Modifier.height(48.dp)) { Text("+₹100") }
                      OutlinedButton(onClick = { viewModel.adminAdjustWallet(u, -100.0) }, modifier = Modifier.height(48.dp)) { Text("-₹100") }
                      OutlinedButton(
                        onClick = {
                          val nextAcct = if (u.accountStatus == "ACTIVE") "SUSPENDED" else "ACTIVE"
                          viewModel.adminSaveUser(u.userId, u.displayName, u.phoneNumber, u.role, u.walletBalance, nextAcct, u.kycStatus)
                        },
                        modifier = Modifier.height(48.dp),
                      ) {
                        Text(if (u.accountStatus == "ACTIVE") "Ban" else "Unban", color = if (u.accountStatus == "ACTIVE") CrimsonPrimary else EmeraldPartner)
                      }
                      Button(onClick = { editingUser = u }, modifier = Modifier.weight(1f).height(48.dp)) {
                        Text("God Edit")
                      }
                    }
                  }
                }
              }
            }
          }
        }

        // 2: STORES & MENU GOD CONTROL
        2 -> {
          var storeQuery by remember { mutableStateOf("") }
          var storeFilter by remember { mutableStateOf("ALL") }
          val filteredStores = restaurants.filter { r ->
            val fOk = when (storeFilter) {
              "LIVE" -> r.listingActive
              "PENDING" -> !r.kycApproved
              else -> true
            }
            val q = storeQuery.trim()
            val qOk = q.isBlank() || r.name.contains(q, true) || r.city.contains(q, true) || r.cuisine.contains(q, true)
            fOk && qOk
          }

          Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
              value = storeQuery,
              onValueChange = { storeQuery = it },
              label = { Text("Search restaurant, city, cuisine") },
              leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              listOf("ALL", "LIVE", "PENDING").forEach { sf ->
                FilterChip(selected = storeFilter == sf, onClick = { storeFilter = sf }, label = { Text(sf) })
              }
            }
            LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              items(filteredStores, key = { it.id }) { rest ->
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                  Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                      Column(modifier = Modifier.weight(1f)) {
                        Text(rest.name, style = MaterialTheme.typography.titleMedium)
                        Text("${rest.cuisine} • ${rest.address}, ${rest.city}", style = MaterialTheme.typography.bodySmall)
                        Text("FSSAI: ${rest.fssaiNumber.ifBlank { "N/A" }} • Virtual: ${rest.virtualNumber}", style = MaterialTheme.typography.labelSmall, color = IndigoAdmin)
                      }
                      Switch(
                        checked = rest.listingActive,
                        onCheckedChange = { active ->
                          viewModel.adminSaveRestaurant(rest.id, rest.name, rest.cuisine, rest.address, rest.city, rest.kycApproved || active, active, rest.virtualNumber)
                        },
                      )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                      OutlinedButton(
                        onClick = { editingRestaurant = rest },
                        modifier = Modifier.weight(1f).height(48.dp),
                      ) {
                        Icon(Icons.Default.Edit, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Edit Store")
                      }
                      Button(
                        onClick = {
                          viewModel.adminInspectRestaurantMenu(rest.id)
                          inspectingMenuRestaurant = rest
                        },
                        modifier = Modifier.weight(1f).height(48.dp),
                      ) {
                        Icon(Icons.Default.RestaurantMenu, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Menu Control")
                      }
                    }
                  }
                }
              }
            }
          }
        }

        // 3: ORDERS & FLEET GOD CONTROL
        3 -> {
          var orderFilter by remember { mutableStateOf("ALL") }
          val filteredOrders =
            orders.sortedByDescending { it.createdAt?.seconds ?: 0L }.filter { o ->
              when (orderFilter) {
                "ACTIVE" -> o.status !in listOf("DELIVERED", "CANCELLED")
                "DELIVERED" -> o.status == "DELIVERED"
                "CANCELLED" -> o.status == "CANCELLED"
                else -> true
              }
            }

          Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              listOf("ALL", "ACTIVE", "DELIVERED", "CANCELLED").forEach { of ->
                FilterChip(selected = orderFilter == of, onClick = { orderFilter = of }, label = { Text(of) })
              }
            }
            LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
              items(filteredOrders, key = { it.id }) { order ->
                var showMap by remember(order.id) { mutableStateOf(false) }
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                  Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                      Text("#${order.id.take(6)} • ${order.restaurantName}", style = MaterialTheme.typography.titleMedium)
                      Text("₹${"%.2f".format(order.totalAmount)} (0% GST)", style = MaterialTheme.typography.titleSmall, color = EmeraldPartner)
                    }
                    Text("Customer: ${order.customerName} • Driver: ${order.driverName.ifBlank { "Unassigned" }}", style = MaterialTheme.typography.bodyMedium)
                    Text("Pay: ${order.paymentMethod} (${order.paymentStatus}) • OTP: ${order.pickupOtp} • ${order.distanceKm} km", style = MaterialTheme.typography.labelSmall, color = IndigoAdmin)

                    if (showMap) {
                      LeafletRouteMapView(
                        restaurantLat = order.restaurantLat,
                        restaurantLng = order.restaurantLng,
                        customerLat = order.customerLat,
                        customerLng = order.customerLng,
                        driverLat = order.driverLat,
                        driverLng = order.driverLng,
                        driverHeadingDeg = order.driverHeadingDeg,
                        restaurantName = order.restaurantName,
                        modifier = Modifier.fillMaxWidth().height(180.dp),
                      )
                    }

                    OrderDeepTimelineCard(timeline = order.timeline, currentStatus = order.status, pickupOtp = order.pickupOtp)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                      OutlinedButton(onClick = { showMap = !showMap }, modifier = Modifier.height(48.dp)) {
                        Text(if (showMap) "Hide Map" else "Live Map")
                      }
                      Button(
                        onClick = { controllingOrder = order },
                        modifier = Modifier.weight(1f).height(48.dp),
                      ) {
                        Text("God Override / Assign Rider")
                      }
                    }
                  }
                }
              }
            }
          }
        }

        // 4: OPS HUB (KYC Photos, Manual UTR, Withdrawals, Gigs, Tickets, Call Analytics)
        4 -> {
          var opsTab by remember { mutableIntStateOf(0) }
          val opsLabels = listOf(
            "KYC (${kycs.count { it.status == "PENDING" }})",
            "UTR Pay (${payments.count { it.status == "PENDING" }})",
            "Payouts (${withdrawals.count { it.status == "PENDING" }})",
            "Gigs (${gigs.size})",
            "Tickets (${tickets.count { it.status != "RESOLVED" }})",
            "Calls (${calls.size})",
          )

          Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              opsLabels.forEachIndexed { idx, label ->
                FilterChip(selected = opsTab == idx, onClick = { opsTab = idx }, label = { Text(label) })
              }
            }

            LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
              when (opsTab) {
                0 -> items(kycs, key = { it.id }) { k ->
                  var remarks by remember(k.id) { mutableStateOf(k.adminRemarks) }
                  Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                      Text("${k.role} KYC • ${k.applicantName} (${k.status})", style = MaterialTheme.typography.titleMedium)
                      Text("Business: ${k.businessName.ifBlank { "Individual" }} • Phone: ${k.phoneNumber}", style = MaterialTheme.typography.bodyMedium)
                      Text("PAN: ${k.panNumber} • FSSAI: ${k.fssaiNumber.ifBlank { "-" }} • GSTIN: ${k.gstinNumber.ifBlank { "None" }}", style = MaterialTheme.typography.bodySmall)
                      if (k.dlOrAadharNumber.isNotBlank() || k.vehicleNumber.isNotBlank()) {
                        Text("DL/Aadhar: ${k.dlOrAadharNumber} • Vehicle: ${k.vehicleNumber}", style = MaterialTheme.typography.bodySmall)
                      }
                      Text("Bank: ${k.bankAccountNumber} • IFSC: ${k.ifscCode}", style = MaterialTheme.typography.labelSmall)

                      val docPhotos = listOfNotNull(
                        k.panPhotoUri.takeIf { it.isNotBlank() }?.let { "PAN" to it },
                        k.fssaiPhotoUri.takeIf { it.isNotBlank() }?.let { "FSSAI" to it },
                        k.shopPhotoUri.takeIf { it.isNotBlank() }?.let { "Shop/Bike" to it },
                        k.selfiePhotoUri.takeIf { it.isNotBlank() }?.let { "Selfie" to it },
                      )
                      if (docPhotos.isNotEmpty()) {
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                          docPhotos.forEach { (label, uri) ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                              KycPhotoPreview(
                                uriOrDataUri = uri,
                                contentDescription = "$label document",
                                modifier = Modifier.size(72.dp).clip(RoundedCornerShape(10.dp)),
                              )
                              Text(label, style = MaterialTheme.typography.labelSmall)
                            }
                          }
                        }
                      }

                      OutlinedTextField(value = remarks, onValueChange = { remarks = it }, label = { Text("Admin Remarks") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { viewModel.adminReviewKyc(k, true, remarks.ifBlank { "Verified by Admin" }) }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Approve") }
                        OutlinedButton(onClick = { viewModel.adminReviewKyc(k, false, remarks.ifBlank { "Document mismatch" }) }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Reject") }
                      }
                    }
                  }
                }

                1 -> items(payments, key = { it.id }) { pv ->
                  var note by remember(pv.id) { mutableStateOf(pv.adminNote) }
                  Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                      Text("${pv.purpose}: ₹${"%.2f".format(pv.amount)} (${pv.status})", style = MaterialTheme.typography.titleMedium)
                      Text("User: ${pv.userName} • UTR: ${pv.utrReference} • Order: ${pv.orderId.take(6)}", style = MaterialTheme.typography.bodyMedium)
                      if (pv.status == "PENDING") {
                        OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Verification Note") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                          Button(onClick = { viewModel.adminVerifyPayment(pv, true, note.ifBlank { "UTR Verified" }) }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Verify & Credit") }
                          OutlinedButton(onClick = { viewModel.adminVerifyPayment(pv, false, note.ifBlank { "UTR Invalid" }) }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Reject") }
                        }
                      }
                    }
                  }
                }

                2 -> items(withdrawals, key = { it.id }) { w ->
                  var note by remember(w.id) { mutableStateOf(w.adminNote) }
                  Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                      Text("${w.userName} (${w.role}) • ₹${"%.2f".format(w.amount)} (${w.status})", style = MaterialTheme.typography.titleMedium)
                      Text("UPI/Bank: ${w.upiOrBank} • Bonus included: ₹${"%.0f".format(w.bonusIncluded)}", style = MaterialTheme.typography.bodyMedium)
                      if (w.status == "PENDING" || w.status == "APPROVED") {
                        OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Payout Ref / Note") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                          Button(onClick = { viewModel.adminResolveWithdrawal(w, "PAID", note.ifBlank { "Paid via IMPS/UPI" }) }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Mark Paid") }
                          OutlinedButton(onClick = { viewModel.adminResolveWithdrawal(w, "REJECTED", note.ifBlank { "Refunded to wallet" }) }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Reject & Refund") }
                        }
                      }
                    }
                  }
                }

                3 -> items(gigs, key = { it.id }) { g ->
                  Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                      Text("${g.driverName} • ${g.slotLabel} (${g.status})", style = MaterialTheme.typography.titleMedium)
                      Text("Date: ${g.dateIso} • Night Fare 10PM+: ${g.nightFareSlot}", style = MaterialTheme.typography.bodySmall)
                      if (g.status in listOf("BOOKED", "ACTIVE")) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                          Button(onClick = { viewModel.adminSetGigStatus(g.id, "COMPLETED") }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Complete") }
                          OutlinedButton(onClick = { viewModel.adminSetGigStatus(g.id, "CANCELLED") }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Cancel Gig") }
                        }
                      }
                    }
                  }
                }

                4 -> items(tickets, key = { it.id }) { t ->
                  var reply by remember(t.id) { mutableStateOf(t.adminReply) }
                  Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                      Text("${t.subject} (${t.userRole} • ${t.status})", style = MaterialTheme.typography.titleMedium)
                      Text("${t.userName} (${t.supportPhone}): ${t.message}", style = MaterialTheme.typography.bodyMedium)
                      OutlinedTextField(value = reply, onValueChange = { reply = it }, label = { Text("Admin Reply") }, modifier = Modifier.fillMaxWidth())
                      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { viewModel.adminReplyTicket(t.id, "IN_PROGRESS", reply) }, modifier = Modifier.weight(1f).height(48.dp)) { Text("In Progress") }
                        Button(onClick = { viewModel.adminReplyTicket(t.id, "RESOLVED", reply) }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Resolve") }
                      }
                    }
                  }
                }

                5 -> {
                  item {
                    val answered = calls.count { it.status == "ACCEPTED" || it.status == "ENDED" }
                    val recorded = calls.count { it.recordingSaved }
                    val rate = if (calls.isEmpty()) 0 else (answered * 100) / calls.size
                    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                      Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                        StatPill("Total Calls", "${calls.size}")
                        StatPill("Answer Rate", "$rate%")
                        StatPill("Talk Secs", "${calls.sumOf { it.durationSeconds }}s")
                        StatPill("Recorded", "$recorded")
                      }
                    }
                  }
                  items(calls, key = { it.id }) { c ->
                    Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                      Column(modifier = Modifier.padding(12.dp)) {
                        Text("${c.callerName} (${c.callerRole}) -> ${c.calleeName} (${c.calleeRole})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Text("Masked Line: ${c.virtualNumber} • ${c.status} • ${c.durationSeconds}s • Recorded: ${c.recordingSaved}", style = MaterialTheme.typography.labelSmall)
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  editingUser?.let { target ->
    AdminEditUserDialog(
      target = target,
      onDismiss = { editingUser = null },
      onSave = { name, phone, role, wallet, acctStatus, kycStatus, newPass ->
        viewModel.adminSaveUser(target.userId, name, phone, role, wallet, acctStatus, kycStatus, newPass)
        editingUser = null
      },
    )
  }

  editingRestaurant?.let { rest ->
    AdminEditRestaurantDialog(
      restaurant = rest,
      onDismiss = { editingRestaurant = null },
      onSave = { name, cuisine, address, city, kycApproved, listingActive, virtualNum ->
        viewModel.adminSaveRestaurant(rest.id, name, cuisine, address, city, kycApproved, listingActive, virtualNum)
        editingRestaurant = null
      },
      onDelete = {
        viewModel.adminRemoveRestaurant(rest.id)
        editingRestaurant = null
      },
    )
  }

  inspectingMenuRestaurant?.let { rest ->
    AdminInspectMenuDialog(
      restaurant = rest,
      menuItems = inspectedMenu,
      onDismiss = { inspectingMenuRestaurant = null },
      onAddDish = { name, desc, cat, price, veg -> viewModel.adminAddDishForRestaurant(rest, name, desc, cat, price, veg) },
      onToggleDish = { itemId, avail -> viewModel.toggleDish(rest.id, itemId, avail) },
      onDeleteDish = { itemId -> viewModel.adminDeleteDish(rest.id, itemId) },
    )
  }

  controllingOrder?.let { order ->
    val drivers = users.filter { it.role == "DELIVERY" }
    AdminOrderControlDialog(
      order = order,
      drivers = drivers,
      onDismiss = { controllingOrder = null },
      onAssignDriver = { driver -> viewModel.adminAssignDriver(order, driver) },
      onOverrideOrder = { st, ps -> viewModel.adminForceOrder(order, st, ps, "God Panel Override ($st)") },
    )
  }
}

@Composable
private fun GodKpiItem(label: String, value: String) {
  Column {
    Text(value, style = MaterialTheme.typography.titleLarge, color = Color.White, fontWeight = FontWeight.Bold)
    Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
  }
}
