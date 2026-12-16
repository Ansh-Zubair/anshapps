package com.example.apps.customer

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.AppLanguage
import com.example.core.AppRole
import com.example.core.AppStrings
import com.example.core.GeoAndPricing
import com.example.core.LocationService
import com.example.core.Order
import com.example.core.Restaurant
import com.example.core.UserProfile
import com.example.core.WebRtcCallEngine
import com.example.ui.MainViewModel
import com.example.ui.UiState
import com.example.ui.components.LeafletRouteMapView
import com.example.ui.components.OrderDeepTimelineCard
import com.example.ui.components.PendingCallTarget
import com.example.ui.components.SupportAndCallAnalyticsSection
import com.example.ui.components.VirtualCallWorkflowOverlay
import com.example.ui.theme.EmeraldPartner
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerAppScreen(
  viewModel: MainViewModel,
  profile: UserProfile,
  onSignOut: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val locationService = remember(context) { LocationService(context) }
  val callEngine = remember(context) { WebRtcCallEngine(context) }
  val snackbarHostState = remember { SnackbarHostState() }

  val lang = AppLanguage.fromCode(profile.preferredLanguage)
  val strings = AppStrings.get(lang)

  val restaurantsState by viewModel.activeRestaurants.collectAsStateWithLifecycle()
  val ordersState by viewModel.customerOrders.collectAsStateWithLifecycle()
  val menuItems by viewModel.selectedMenu.collectAsStateWithLifecycle()
  val cart by viewModel.cart.collectAsStateWithLifecycle()
  val customerCoord by viewModel.customerLocation.collectAsStateWithLifecycle()
  val settings by viewModel.platformSettings.collectAsStateWithLifecycle()
  val ticketsState by viewModel.userTickets.collectAsStateWithLifecycle()
  val incomingCallsState by viewModel.incomingCalls.collectAsStateWithLifecycle()
  val outgoingCallsState by viewModel.outgoingCalls.collectAsStateWithLifecycle()
  val banner by viewModel.bannerMessage.collectAsStateWithLifecycle()

  var activeTab by remember { mutableIntStateOf(0) }
  var browsingRestaurant by remember { mutableStateOf<Restaurant?>(null) }
  var pendingCallTarget by remember { mutableStateOf<PendingCallTarget?>(null) }
  var activeCallId by remember { mutableStateOf<String?>(null) }

  val locationLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { perms ->
      val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
        perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
      if (granted) {
        scope.launch {
          locationService.getCurrentLocation()?.let { viewModel.updateCustomerLocation(it) }
        }
      }
    }

  LaunchedEffect(Unit) {
    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    if (fine) {
      locationService.getCurrentLocation()?.let { viewModel.updateCustomerLocation(it) }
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

  if (browsingRestaurant != null) {
    BackHandler { browsingRestaurant = null }
  }

  Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
      snackbarHost = { SnackbarHost(snackbarHostState) },
      topBar = {
        TopAppBar(
          title = {
            Column {
              Text(browsingRestaurant?.name ?: strings.appName, style = MaterialTheme.typography.titleLarge)
              Text(
                text = "GPS: ${"%.4f".format(customerCoord.lat)}, ${"%.4f".format(customerCoord.lng)} • ${strings.noGstNote}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          },
          navigationIcon = {
            if (browsingRestaurant != null) {
              IconButton(onClick = { browsingRestaurant = null }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
              }
            }
          },
          actions = {
            IconButton(
              onClick = {
                val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                if (fine) {
                  scope.launch {
                    locationService.getCurrentLocation()?.let {
                      viewModel.updateCustomerLocation(it)
                      viewModel.showBanner("GPS location refreshed")
                    } ?: viewModel.showBanner("Turn on device GPS to refresh coordinates")
                  }
                } else {
                  locationLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                }
              },
            ) {
              Icon(Icons.Default.LocationOn, contentDescription = "Refresh GPS")
            }
            IconButton(onClick = onSignOut) {
              Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = strings.logout)
            }
          },
        )
      },
      bottomBar = {
        NavigationBar {
          NavigationBarItem(
            selected = activeTab == 0,
            onClick = { activeTab = 0; browsingRestaurant = null },
            icon = { Icon(Icons.Default.Explore, contentDescription = strings.browseRestaurants) },
            label = { Text(strings.browseRestaurants) },
          )
          NavigationBarItem(
            selected = activeTab == 1,
            onClick = { activeTab = 1; browsingRestaurant = null },
            icon = {
              BadgedBox(badge = { if (cart.isNotEmpty()) Badge { Text("${cart.sumOf { it.quantity }}") } }) {
                Icon(Icons.Default.ShoppingCart, contentDescription = strings.cart)
              }
            },
            label = { Text(strings.cart) },
          )
          NavigationBarItem(
            selected = activeTab == 2,
            onClick = { activeTab = 2; browsingRestaurant = null },
            icon = { Icon(Icons.Default.LocalShipping, contentDescription = strings.liveTracking) },
            label = { Text(strings.liveTracking) },
          )
          NavigationBarItem(
            selected = activeTab == 3,
            onClick = { activeTab = 3; browsingRestaurant = null },
            icon = { Icon(Icons.Default.AccountBalanceWallet, contentDescription = strings.wallet) },
            label = { Text("${strings.wallet} & ${strings.support}") },
          )
        }
      },
    ) { innerPadding ->
      Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        when {
          browsingRestaurant != null -> {
            val rest = browsingRestaurant!!
            val distKm = GeoAndPricing.haversineKm(rest.lat, rest.lng, customerCoord.lat, customerCoord.lng)
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
              Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Text(rest.cuisine, style = MaterialTheme.typography.titleMedium)
                  Text("${rest.address} • $distKm km away • ${rest.prepTimeMinutes} min prep", style = MaterialTheme.typography.bodyMedium)
                  Text(
                    if (distKm < settings.freeDeliveryRadiusKm) "Free Delivery (< ${settings.freeDeliveryRadiusKm.toInt()} km)"
                    else "Distance Delivery Fee applies (>= ${settings.freeDeliveryRadiusKm.toInt()} km)",
                    style = MaterialTheme.typography.labelLarge,
                    color = EmeraldPartner,
                  )
                }
              }
              Spacer(Modifier.height(12.dp))
              if (menuItems.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                  Text("This restaurant has not published dishes yet.", style = MaterialTheme.typography.bodyMedium)
                }
              } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                  items(menuItems, key = { it.id }) { dish ->
                    val qty = cart.firstOrNull { it.item.id == dish.id }?.quantity ?: 0
                    Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                      Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                          Text(if (dish.veg) "🟢 ${dish.name}" else "🔴 ${dish.name}", style = MaterialTheme.typography.titleMedium)
                          if (dish.description.isNotBlank()) {
                            Text(dish.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                          }
                          Text("₹${"%.0f".format(dish.price)} • ${dish.category}", style = MaterialTheme.typography.labelLarge)
                        }
                        if (!dish.available) {
                          Text("Unavailable", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                        } else if (qty == 0) {
                          Button(onClick = { viewModel.addToCart(dish) }, modifier = Modifier.height(48.dp)) {
                            Text("Add")
                          }
                        } else {
                          Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { viewModel.updateCartQty(dish.id, -1) }) {
                              Icon(Icons.Default.Remove, contentDescription = "Decrease")
                            }
                            Text("$qty", style = MaterialTheme.typography.titleMedium)
                            IconButton(onClick = { viewModel.updateCartQty(dish.id, 1) }) {
                              Icon(Icons.Default.Add, contentDescription = "Increase")
                            }
                          }
                        }
                      }
                    }
                  }
                }
              }
              if (cart.isNotEmpty()) {
                Button(
                  onClick = { browsingRestaurant = null; activeTab = 1 },
                  modifier = Modifier.fillMaxWidth().height(52.dp).padding(top = 8.dp),
                ) {
                  Text("View Cart (${cart.sumOf { it.quantity }} items) ->")
                }
              }
            }
          }

          activeTab == 0 -> {
            var search by remember { mutableStateOf("") }
            var vegFilter by remember { mutableStateOf(false) }
            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
              Box(modifier = Modifier.fillMaxWidth().height(132.dp).clip(RoundedCornerShape(18.dp))) {
                Image(
                  painter = painterResource(id = R.drawable.img_hero_banner_1797419210654),
                  contentDescription = "AnshEats Banner",
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxSize(),
                )
                Box(modifier = Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent))))
                Column(modifier = Modifier.align(Alignment.CenterStart).padding(16.dp)) {
                  Text("Zero GST. Pure Taste.", style = MaterialTheme.typography.titleLarge, color = Color.White)
                  Text(strings.freeDeliveryNote, style = MaterialTheme.typography.bodyMedium, color = Color(0xFFFDE68A))
                }
              }
              Spacer(Modifier.height(10.dp))
              OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text(strings.searchHint) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
              )
              Row(modifier = Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = vegFilter, onClick = { vegFilter = !vegFilter }, label = { Text("Pure Veg") })
                FilterChip(selected = false, onClick = { activeTab = 2 }, label = { Text(strings.liveTracking) })
              }
              when (val state = restaurantsState) {
                UiState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
                is UiState.Error -> Box(Modifier.fillMaxSize(), Alignment.Center) { Text(state.message, color = MaterialTheme.colorScheme.error) }
                is UiState.Success -> {
                  val filtered = state.data.filter { r ->
                    (search.isBlank() || r.name.contains(search, true) || r.cuisine.contains(search, true)) &&
                      (!vegFilter || r.vegOnly)
                  }
                  if (filtered.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                      Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                        Icon(Icons.Default.Restaurant, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(10.dp))
                        Text("No live verified restaurants yet", style = MaterialTheme.typography.titleMedium)
                        Text(
                          "AnshEats uses zero dummy data. Restaurants appear here as soon as a Partner completes KYC and Admin approves them.",
                          style = MaterialTheme.typography.bodyMedium,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                    }
                  } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                      items(filtered, key = { it.id }) { rest ->
                        val km = GeoAndPricing.haversineKm(rest.lat, rest.lng, customerCoord.lat, customerCoord.lng)
                        Card(
                          shape = RoundedCornerShape(16.dp),
                          modifier = Modifier.fillMaxWidth().clickable {
                            viewModel.selectRestaurantForBrowsing(rest.id, partnerMode = false)
                            browsingRestaurant = rest
                          },
                        ) {
                          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                              Text(rest.name, style = MaterialTheme.typography.titleMedium)
                              Surface(color = EmeraldPartner.copy(alpha = 0.14f), shape = RoundedCornerShape(50)) {
                                Text("★ ${rest.rating}", style = MaterialTheme.typography.labelSmall, color = EmeraldPartner, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                              }
                            }
                            Text("${rest.cuisine} • ${rest.city.ifBlank { rest.address }}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                              if (km < settings.freeDeliveryRadiusKm) "$km km • FREE Delivery (<7km) • ${rest.prepTimeMinutes}m"
                              else "$km km • Distance Fee Applies (>=7km) • ${rest.prepTimeMinutes}m",
                              style = MaterialTheme.typography.labelSmall,
                              color = MaterialTheme.colorScheme.primary,
                            )
                          }
                        }
                      }
                    }
                  }
                }
              }
            }
          }

          activeTab == 1 -> {
            val restaurants = (restaurantsState as? UiState.Success)?.data ?: emptyList()
            val cartRest = cart.firstOrNull()?.let { c -> restaurants.firstOrNull { it.id == c.item.restaurantId } }
            var selectedPayment by remember { mutableStateOf("COD") }
            var utrRef by remember { mutableStateOf("") }
            var address by remember { mutableStateOf("Current GPS Drop (${"%.4f".format(customerCoord.lat)}, ${"%.4f".format(customerCoord.lng)})") }

            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
              Text(strings.checkout, style = MaterialTheme.typography.headlineMedium)
              if (cart.isEmpty() || cartRest == null) {
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                  Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Your cart is empty", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { activeTab = 0 }) { Text("Browse Restaurants") }
                  }
                }
              } else {
                val subtotal = cart.sumOf { it.item.price * it.quantity }
                val km = GeoAndPricing.haversineKm(cartRest.lat, cartRest.lng, customerCoord.lat, customerCoord.lng)
                val fees = GeoAndPricing.calculateOrderFees(subtotal, km, settings)
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                  Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(cartRest.name, style = MaterialTheme.typography.titleMedium)
                    cart.forEach { entry ->
                      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${entry.quantity}x ${entry.item.name}", modifier = Modifier.weight(1f))
                        Text("₹${"%.0f".format(entry.item.price * entry.quantity)}")
                      }
                    }
                    HorizontalDivider()
                    FeeRow("Subtotal", "₹${"%.2f".format(fees.subtotal)}")
                    FeeRow(strings.platformFee, "₹${"%.2f".format(fees.platformFee)}")
                    FeeRow(strings.donateFee, "₹${"%.2f".format(fees.donateFee)}")
                    FeeRow(strings.supplyFee, "₹${"%.2f".format(fees.supplyFee)}")
                    FeeRow("${strings.deliveryFee} ($km km)", if (fees.deliveryFee == 0.0) "FREE (<7km)" else "₹${"%.2f".format(fees.deliveryFee)}")
                    FeeRow("GST", "₹0.00 (0% GST)")
                    HorizontalDivider()
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                      Text(strings.totalPayable, style = MaterialTheme.typography.titleMedium)
                      Text("₹${"%.2f".format(fees.totalAmount)}", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    }
                  }
                }

                OutlinedTextField(
                  value = address,
                  onValueChange = { address = it },
                  label = { Text("Delivery Address") },
                  modifier = Modifier.fillMaxWidth(),
                )

                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                  Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Payment Gateway", style = MaterialTheme.typography.titleMedium)
                    listOf(
                      "COD" to strings.codOption,
                      "ONLINE" to strings.onlineOption,
                      "ANSHEATS_MONEY" to "${strings.anshEatsMoneyOption} (Bal: ₹${"%.2f".format(profile.walletBalance)})",
                    ).forEach { (code, label) ->
                      Row(
                        modifier = Modifier.fillMaxWidth().clickable { selectedPayment = code }.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        RadioButton(selected = selectedPayment == code, onClick = { selectedPayment = code })
                        Text(label, style = MaterialTheme.typography.bodyMedium)
                      }
                    }
                    if (selectedPayment == "ONLINE") {
                      Text("Pay via UPI to AnshEats Merchant & enter UTR for manual verification:", style = MaterialTheme.typography.labelSmall)
                      OutlinedTextField(
                        value = utrRef,
                        onValueChange = { utrRef = it },
                        label = { Text("UPI Transaction / UTR Reference") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                      )
                    }
                  }
                }

                Button(
                  onClick = {
                    if (selectedPayment == "ONLINE" && utrRef.trim().length < 4) {
                      viewModel.showBanner("Enter a valid UTR / Transaction ID for manual verification")
                      return@Button
                    }
                    viewModel.placeCustomerOrder(
                      customer = profile,
                      restaurant = cartRest,
                      fees = fees,
                      paymentMethod = selectedPayment,
                      utrReference = utrRef,
                      deliveryAddress = address,
                    ) { activeTab = 2 }
                  },
                  modifier = Modifier.fillMaxWidth().height(54.dp).testTag("place_order_button"),
                ) {
                  Text("${strings.placeOrder} • ₹${"%.2f".format(fees.totalAmount)}")
                }
              }
            }
          }

          activeTab == 2 -> {
            when (val state = ordersState) {
              UiState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
              is UiState.Error -> Box(Modifier.fillMaxSize(), Alignment.Center) { Text(state.message) }
              is UiState.Success -> {
                val sorted = state.data.sortedByDescending { it.createdAt?.seconds ?: 0L }
                if (sorted.isEmpty()) {
                  Box(Modifier.fillMaxSize(), Alignment.Center) {
                    Text("No active or past orders yet.", style = MaterialTheme.typography.bodyLarge)
                  }
                } else {
                  LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                  ) {
                    items(sorted, key = { it.id }) { order: Order ->
                      Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                              Text(order.restaurantName, style = MaterialTheme.typography.titleLarge)
                              Text(order.itemsSummary, style = MaterialTheme.typography.bodyMedium)
                            }
                            Text("₹${"%.0f".format(order.totalAmount)}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                          }
                          Text(
                            "Payment: ${order.paymentMethod} (${order.paymentStatus}) • ${order.distanceKm} km",
                            style = MaterialTheme.typography.labelSmall,
                          )

                          if (order.status !in listOf("DELIVERED", "CANCELLED")) {
                            LeafletRouteMapView(
                              restaurantLat = order.restaurantLat,
                              restaurantLng = order.restaurantLng,
                              customerLat = order.customerLat,
                              customerLng = order.customerLng,
                              driverLat = order.driverLat,
                              driverLng = order.driverLng,
                              driverHeadingDeg = order.driverHeadingDeg,
                              restaurantName = order.restaurantName,
                              modifier = Modifier.fillMaxWidth().height(210.dp),
                            )
                          }

                          OrderDeepTimelineCard(timeline = order.timeline, currentStatus = order.status)

                          // 2 Free Virtual-Number WebRTC Call Options: Restaurant or Delivery
                          Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                              onClick = {
                                pendingCallTarget = PendingCallTarget(
                                  orderId = order.id,
                                  calleeId = order.restaurantOwnerId,
                                  calleeName = order.restaurantName,
                                  calleeRole = "Restaurant",
                                  virtualNumber = order.restaurantVirtualNumber,
                                )
                              },
                              modifier = Modifier.weight(1f).height(48.dp),
                            ) {
                              Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                              Spacer(Modifier.width(6.dp))
                              Text(strings.callRestaurant)
                            }
                            OutlinedButton(
                              onClick = {
                                if (order.driverId.isBlank()) {
                                  viewModel.showBanner("Delivery Partner not assigned yet")
                                } else {
                                  pendingCallTarget = PendingCallTarget(
                                    orderId = order.id,
                                    calleeId = order.driverId,
                                    calleeName = order.driverName.ifBlank { "Delivery Partner" },
                                    calleeRole = "Delivery",
                                    virtualNumber = order.driverVirtualNumber,
                                  )
                                }
                              },
                              modifier = Modifier.weight(1f).height(48.dp),
                            ) {
                              Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                              Spacer(Modifier.width(6.dp))
                              Text(strings.callDelivery)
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

          activeTab == 3 -> {
            var topupAmount by remember { mutableStateOf("") }
            var topupUtr by remember { mutableStateOf("") }
            val tickets = (ticketsState as? UiState.Success)?.data ?: emptyList()

            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
              Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  Text(strings.anshEatsMoneyOption, style = MaterialTheme.typography.titleMedium)
                  Text("₹${"%.2f".format(profile.walletBalance)}", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                      value = topupAmount,
                      onValueChange = { topupAmount = it },
                      label = { Text("Amount ₹") },
                      modifier = Modifier.weight(1f),
                      singleLine = true,
                    )
                    OutlinedTextField(
                      value = topupUtr,
                      onValueChange = { topupUtr = it },
                      label = { Text("UPI UTR Ref") },
                      modifier = Modifier.weight(1.3f),
                      singleLine = true,
                    )
                  }
                  Button(
                    onClick = {
                      val amt = topupAmount.toDoubleOrNull() ?: 0.0
                      if (amt > 0 && topupUtr.trim().length >= 4) {
                        viewModel.requestWalletTopUp(profile, amt, topupUtr)
                        topupAmount = ""
                        topupUtr = ""
                      }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                  ) {
                    Text("Submit Manual Top-Up Verification")
                  }
                }
              }

              // Language Switcher
              Card(shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  Text(strings.languageLabel, style = MaterialTheme.typography.titleMedium)
                  LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AppLanguage.entries) { l ->
                      FilterChip(
                        selected = l == lang,
                        onClick = { viewModel.setLanguage(l) },
                        label = { Text(l.label) },
                      )
                    }
                  }
                }
              }

              SupportAndCallAnalyticsSection(
                role = AppRole.CUSTOMER,
                tickets = tickets,
                calls = allMyCalls,
                callEngine = callEngine,
                onCreateTicket = { sub, msg ->
                  viewModel.createTicket(profile, "", sub, msg, AppRole.CUSTOMER.supportPhone)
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
        viewModel.updateCallSession(
          sessionId = sessionId,
          status = status,
          answerSdp = answerSdp,
          durationSeconds = durationSec,
          recordingSaved = recorded,
        )
        if (status == "ENDED" || status == "REJECTED") activeCallId = null
      },
    )
  }
}

@Composable
private fun FeeRow(label: String, value: String) {
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
  }
}
