package com.example.apps.admin

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeliveryDining
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.MenuItem
import com.example.core.Order
import com.example.core.Restaurant
import com.example.core.UserProfile
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.EmeraldPartner
import com.example.ui.theme.IndigoAdmin

@Composable
fun AdminEditUserDialog(
  target: UserProfile,
  onDismiss: () -> Unit,
  onSave: (
    name: String,
    phone: String,
    role: String,
    wallet: Double,
    acctStatus: String,
    kycStatus: String,
    newPassword: String,
  ) -> Unit,
) {
  var name by remember(target.userId) { mutableStateOf(target.displayName) }
  var phone by remember(target.userId) { mutableStateOf(target.phoneNumber) }
  var role by remember(target.userId) { mutableStateOf(target.role) }
  var wallet by remember(target.userId) { mutableStateOf(target.walletBalance.toString()) }
  var acctStatus by remember(target.userId) { mutableStateOf(target.accountStatus) }
  var kycStatus by remember(target.userId) { mutableStateOf(target.kycStatus) }
  var newPass by remember(target.userId) { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Column {
        Text("God Edit User", style = MaterialTheme.typography.titleLarge)
        Text(target.email.ifBlank { target.userId }, style = MaterialTheme.typography.labelSmall, color = IndigoAdmin)
      }
    },
    text = {
      Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.verticalScroll(rememberScrollState()),
      ) {
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Display Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = wallet, onValueChange = { wallet = it }, label = { Text("AnshEats Wallet ₹") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = newPass, onValueChange = { newPass = it }, label = { Text("Reset Gate Password (Optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

        Text("Role & Privileges", style = MaterialTheme.typography.labelLarge)
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf("CUSTOMER", "PARTNER", "DELIVERY", "ADMIN").forEach { r ->
            FilterChip(selected = role == r, onClick = { role = r }, label = { Text(r) })
          }
        }

        Text("Account Access", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf("ACTIVE", "SUSPENDED").forEach { s ->
            FilterChip(selected = acctStatus == s, onClick = { acctStatus = s }, label = { Text(s) })
          }
        }

        Text("KYC Status", style = MaterialTheme.typography.labelLarge)
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf("NONE", "PENDING", "APPROVED", "REJECTED").forEach { k ->
            FilterChip(selected = kycStatus == k, onClick = { kycStatus = k }, label = { Text(k) })
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(name, phone, role, wallet.toDoubleOrNull() ?: 0.0, acctStatus, kycStatus, newPass) },
        modifier = Modifier.height(48.dp).testTag("admin_save_user_button"),
      ) {
        Text("Apply Changes")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) { Text("Cancel") }
    },
  )
}

@Composable
fun AdminEditRestaurantDialog(
  restaurant: Restaurant,
  onDismiss: () -> Unit,
  onSave: (name: String, cuisine: String, address: String, city: String, kycApproved: Boolean, listingActive: Boolean, virtualNum: String) -> Unit,
  onDelete: () -> Unit,
) {
  var name by remember(restaurant.id) { mutableStateOf(restaurant.name) }
  var cuisine by remember(restaurant.id) { mutableStateOf(restaurant.cuisine) }
  var address by remember(restaurant.id) { mutableStateOf(restaurant.address) }
  var city by remember(restaurant.id) { mutableStateOf(restaurant.city) }
  var virtualNum by remember(restaurant.id) { mutableStateOf(restaurant.virtualNumber) }
  var kycApproved by remember(restaurant.id) { mutableStateOf(restaurant.kycApproved) }
  var listingActive by remember(restaurant.id) { mutableStateOf(restaurant.listingActive) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Edit Store: ${restaurant.name}") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Restaurant Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = cuisine, onValueChange = { cuisine = it }, label = { Text("Cuisine") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = virtualNum, onValueChange = { virtualNum = it }, label = { Text("Masked Virtual # (+91 44/22/80)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Text("KYC Approved")
          Switch(checked = kycApproved, onCheckedChange = { kycApproved = it })
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Text("Live Storefront")
          Switch(checked = listingActive, onCheckedChange = { listingActive = it })
        }
        OutlinedButton(
          onClick = onDelete,
          colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonPrimary),
          modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
          Icon(Icons.Default.Delete, contentDescription = "Delete Restaurant")
          Spacer(Modifier.size(6.dp))
          Text("Delete Restaurant")
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(name, cuisine, address, city, kycApproved, listingActive, virtualNum) },
        modifier = Modifier.height(48.dp),
      ) { Text("Save Store") }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) { Text("Cancel") }
    },
  )
}

@Composable
fun AdminInspectMenuDialog(
  restaurant: Restaurant,
  menuItems: List<MenuItem>,
  onDismiss: () -> Unit,
  onAddDish: (name: String, desc: String, category: String, price: Double, veg: Boolean) -> Unit,
  onToggleDish: (itemId: String, available: Boolean) -> Unit,
  onDeleteDish: (itemId: String) -> Unit,
) {
  var dishName by remember { mutableStateOf("") }
  var dishDesc by remember { mutableStateOf("") }
  var dishCategory by remember { mutableStateOf("Mains") }
  var dishPrice by remember { mutableStateOf("") }
  var isVeg by remember { mutableStateOf(true) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Menu God Control • ${restaurant.name}") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(value = dishName, onValueChange = { dishName = it }, label = { Text("Add Dish Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = dishCategory, onValueChange = { dishCategory = it }, label = { Text("Category") }, singleLine = true, modifier = Modifier.weight(1f))
          OutlinedTextField(value = dishPrice, onValueChange = { dishPrice = it }, label = { Text("Price ₹") }, singleLine = true, modifier = Modifier.weight(1f))
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = isVeg, onCheckedChange = { isVeg = it })
            Text("Pure Veg")
          }
          Button(
            onClick = {
              val p = dishPrice.toDoubleOrNull() ?: 0.0
              if (dishName.isNotBlank() && p >= 1.0) {
                onAddDish(dishName, dishDesc, dishCategory, p, isVeg)
                dishName = ""
                dishDesc = ""
                dishPrice = ""
              }
            },
            modifier = Modifier.height(48.dp),
          ) { Text("Add Dish") }
        }
        HorizontalDivider()
        if (menuItems.isEmpty()) {
          Text("No menu items found for this store yet.", style = MaterialTheme.typography.bodyMedium)
        } else {
          LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(menuItems, key = { it.id }) { item ->
              Card(shape = RoundedCornerShape(12.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text("${item.name} • ₹${item.price.toInt()}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text("${item.category} • ${if (item.veg) "Veg" else "Non-Veg"}", style = MaterialTheme.typography.labelSmall)
                  }
                  Switch(checked = item.available, onCheckedChange = { onToggleDish(item.id, it) })
                  IconButton(onClick = { onDeleteDish(item.id) }) {
                    Icon(Icons.Default.Delete, contentDescription = "Remove Dish", tint = CrimsonPrimary)
                  }
                }
              }
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) { Text("Close") }
    },
  )
}

@Composable
fun AdminOrderControlDialog(
  order: Order,
  drivers: List<UserProfile>,
  onDismiss: () -> Unit,
  onAssignDriver: (UserProfile) -> Unit,
  onOverrideOrder: (status: String, paymentStatus: String) -> Unit,
) {
  var selectedStatus by remember(order.id) { mutableStateOf(order.status) }
  var selectedPaymentStatus by remember(order.id) { mutableStateOf(order.paymentStatus) }

  val allStatuses = listOf(
    "PLACED", "CONFIRMED", "PREPARING", "READY_FOR_PICKUP",
    "RIDER_ASSIGNED", "REACHED_RESTAURANT", "PICKED_UP", "ON_THE_WAY", "DELIVERED", "CANCELLED"
  )
  val allPayStatuses = listOf("COD_DUE", "PENDING_VERIFICATION", "VERIFIED", "REJECTED")

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("God Order #${order.id.take(6)} • ${order.restaurantName}") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
        Text("Order Stage Override", style = MaterialTheme.typography.labelLarge)
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          allStatuses.forEach { st ->
            FilterChip(selected = selectedStatus == st, onClick = { selectedStatus = st }, label = { Text(st.replace('_', ' ')) })
          }
        }

        Text("Payment Status Override", style = MaterialTheme.typography.labelLarge)
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          allPayStatuses.forEach { ps ->
            FilterChip(selected = selectedPaymentStatus == ps, onClick = { selectedPaymentStatus = ps }, label = { Text(ps) })
          }
        }

        HorizontalDivider()
        Text("Assign / Reassign Delivery Partner (${drivers.size} available)", style = MaterialTheme.typography.labelLarge)
        if (drivers.isEmpty()) {
          Text("No registered DELIVERY accounts yet.", style = MaterialTheme.typography.bodySmall)
        } else {
          drivers.forEach { d ->
            OutlinedButton(
              onClick = {
                onAssignDriver(d)
                onDismiss()
              },
              modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
              Icon(Icons.Default.DeliveryDining, contentDescription = null, tint = if (d.onlineActive) EmeraldPartner else MaterialTheme.colorScheme.primary)
              Spacer(Modifier.size(8.dp))
              Text("${d.displayName} • ${if (d.onlineActive) "ONLINE" else "OFFLINE"} • ${d.phoneNumber}")
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onOverrideOrder(selectedStatus, selectedPaymentStatus)
          onDismiss()
        },
        modifier = Modifier.height(48.dp),
      ) { Text("Apply Override") }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) { Text("Cancel") }
    },
  )
}
