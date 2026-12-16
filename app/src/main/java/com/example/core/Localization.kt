package com.example.core

enum class AppLanguage(val code: String, val label: String) {
  EN("EN", "English"),
  HI("HI", "हिन्दी"),
  PA("PA", "ਪੰਜਾਬੀ");

  companion object {
    fun fromCode(code: String?): AppLanguage =
      entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: EN
  }
}

data class LocalizedStrings(
  val appName: String,
  val browseRestaurants: String,
  val searchHint: String,
  val cart: String,
  val liveTracking: String,
  val orders: String,
  val wallet: String,
  val support: String,
  val checkout: String,
  val placeOrder: String,
  val noGstNote: String,
  val freeDeliveryNote: String,
  val platformFee: String,
  val donateFee: String,
  val supplyFee: String,
  val deliveryFee: String,
  val totalPayable: String,
  val codOption: String,
  val onlineOption: String,
  val anshEatsMoneyOption: String,
  val callRestaurant: String,
  val callDelivery: String,
  val callCustomer: String,
  val freeVirtualCall: String,
  val languageLabel: String,
  val logout: String,
)

object AppStrings {
  fun get(lang: AppLanguage): LocalizedStrings =
    when (lang) {
      AppLanguage.EN ->
        LocalizedStrings(
          appName = "AnshEats",
          browseRestaurants = "Explore",
          searchHint = "Search dishes or restaurants...",
          cart = "Cart",
          liveTracking = "Track",
          orders = "Orders",
          wallet = "Wallet",
          support = "Help",
          checkout = "Checkout",
          placeOrder = "Place Order",
          noGstNote = "0% GST • Transparent Fees Only",
          freeDeliveryNote = "Free Delivery up to 7 km",
          platformFee = "Platform Fee",
          donateFee = "Donate Fee",
          supplyFee = "Supply Fee",
          deliveryFee = "Delivery Fee",
          totalPayable = "Total Payable",
          codOption = "Cash on Delivery (COD)",
          onlineOption = "Online UPI / Bank (Manual Verify)",
          anshEatsMoneyOption = "AnshEats Money",
          callRestaurant = "Call Restaurant",
          callDelivery = "Call Delivery",
          callCustomer = "Call Customer",
          freeVirtualCall = "Free Call (Masked Virtual Number)",
          languageLabel = "Language",
          logout = "Sign Out",
        )
      AppLanguage.HI ->
        LocalizedStrings(
          appName = "AnshEats",
          browseRestaurants = "रेस्टोरेंट",
          searchHint = "डिश या रेस्टोरेंट खोजें...",
          cart = "कार्ट",
          liveTracking = "लाइव ट्रैक",
          orders = "ऑर्डर",
          wallet = "वॉलेट",
          support = "सहायता",
          checkout = "चेकआउट",
          placeOrder = "ऑर्डर करें",
          noGstNote = "0% GST • कोई अतिरिक्त टैक्स नहीं",
          freeDeliveryNote = "7 किमी तक मुफ्त डिलीवरी",
          platformFee = "प्लेटफ़ॉर्म शुल्क",
          donateFee = "डोनेट शुल्क",
          supplyFee = "सप्लाई शुल्क",
          deliveryFee = "डिलीवरी शुल्क",
          totalPayable = "कुल राशि",
          codOption = "कैश ऑन डिलीवरी (COD)",
          onlineOption = "ऑनलाइन UPI (मैनुअल सत्यापन)",
          anshEatsMoneyOption = "AnshEats मनी वॉलेट",
          callRestaurant = "रेस्टोरेंट को कॉल करें",
          callDelivery = "डिलीवरी पार्टनर को कॉल करें",
          callCustomer = "ग्राहक को कॉल करें",
          freeVirtualCall = "मुफ्त वर्चुअल नंबर कॉल",
          languageLabel = "भाषा",
          logout = "लॉग आउट",
        )
      AppLanguage.PA ->
        LocalizedStrings(
          appName = "AnshEats",
          browseRestaurants = "ਰੈਸਟੋਰੈਂਟ",
          searchHint = "ਡਿਸ਼ ਜਾਂ ਰੈਸਟੋਰੈਂਟ ਖੋਜੋ...",
          cart = "ਕਾਰਟ",
          liveTracking = "ਲਾਈਵ ਟਰੈਕ",
          orders = "ਆਰਡਰ",
          wallet = "ਵਾਲਿਟ",
          support = "ਮਦਦ",
          checkout = "ਚੈੱਕਆਉਟ",
          placeOrder = "ਆਰਡਰ ਕਰੋ",
          noGstNote = "0% GST • ਕੋਈ ਵਾਧੂ ਟੈਕਸ ਨਹੀਂ",
          freeDeliveryNote = "7 ਕਿ.ਮੀ. ਤੱਕ ਮੁਫ਼ਤ ਡਿਲੀਵਰੀ",
          platformFee = "ਪਲੇਟਫਾਰਮ ਫੀਸ",
          donateFee = "ਦਾਨ ਫੀਸ",
          supplyFee = "ਸਪਲਾਈ ਫੀਸ",
          deliveryFee = "ਡਿਲੀਵਰੀ ਫੀਸ",
          totalPayable = "ਕੁੱਲ ਰਕਮ",
          codOption = "ਕੈਸ਼ ਆਨ ਡਿਲੀਵਰੀ (COD)",
          onlineOption = "ਆਨਲਾਈਨ UPI (ਮੈਨੁਅਲ ਜਾਂਚ)",
          anshEatsMoneyOption = "AnshEats ਮਨੀ",
          callRestaurant = "ਰੈਸਟੋਰੈਂਟ ਨੂੰ ਕਾਲ ਕਰੋ",
          callDelivery = "ਡਿਲੀਵਰੀ ਨੂੰ ਕਾਲ ਕਰੋ",
          callCustomer = "ਗਾਹਕ ਨੂੰ ਕਾਲ ਕਰੋ",
          freeVirtualCall = "ਮੁਫ਼ਤ ਵਰਚੁਅਲ ਨੰਬਰ ਕਾਲ",
          languageLabel = "ਭਾਸ਼ਾ",
          logout = "ਲੌਗ ਆਉਟ",
        )
    }
}
