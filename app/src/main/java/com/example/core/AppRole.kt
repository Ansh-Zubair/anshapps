package com.example.core

enum class AppRole(
  val title: String,
  val packageNameId: String,
  val subtitle: String,
  val supportPhone: String,
  val whatsappOnly: Boolean = false,
) {
  CUSTOMER(
    title = "AnshEats",
    packageNameId = "com.ansheats",
    subtitle = "Order food, live GPS & zero GST",
    supportPhone = "+91 9779502674",
  ),
  PARTNER(
    title = "AnshEats Partner",
    packageNameId = "com.ansheats.partner",
    subtitle = "Restaurant KYC, menu & kitchen orders",
    supportPhone = "+91 7657833029",
    whatsappOnly = true,
  ),
  DELIVERY(
    title = "AnshEats Delivery Partner",
    packageNameId = "com.ansheats.delivery",
    subtitle = "Book gigs, live GPS / steering bike & payouts",
    supportPhone = "+91 9779502674",
  ),
  ADMIN(
    title = "AnshEats Admin",
    packageNameId = "com.ansheatsadmin",
    subtitle = "God Mode: Users, KYC, Payments & Control",
    supportPhone = "+91 9779502674",
  );

  companion object {
    fun fromString(raw: String?): AppRole =
      entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CUSTOMER
  }
}
