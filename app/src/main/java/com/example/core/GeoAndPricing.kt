package com.example.core

import java.security.MessageDigest
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.asin
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

data class FeeBreakdown(
  val subtotal: Double,
  val platformFee: Double,
  val donateFee: Double,
  val supplyFee: Double,
  val deliveryFee: Double,
  val distanceKm: Double,
  val totalAmount: Double,
)

data class GigSlotTemplate(
  val id: String,
  val label: String,
  val startHourIst: Int,
  val endHourIst: Int,
) {
  val isNightFare: Boolean
    get() = startHourIst >= 22 || startHourIst < 5
}

object GeoAndPricing {
  val standardGigSlots =
    listOf(
      GigSlotTemplate("slot_06_08", "6:00 AM - 8:00 AM", 6, 8),
      GigSlotTemplate("slot_08_10", "8:00 AM - 10:00 AM", 8, 10),
      GigSlotTemplate("slot_10_12", "10:00 AM - 12:00 PM", 10, 12),
      GigSlotTemplate("slot_12_14", "12:00 PM - 2:00 PM", 12, 14),
      GigSlotTemplate("slot_14_16", "2:00 PM - 4:00 PM", 14, 16),
      GigSlotTemplate("slot_16_18", "4:00 PM - 6:00 PM", 16, 18),
      GigSlotTemplate("slot_18_20", "6:00 PM - 8:00 PM", 18, 20),
      GigSlotTemplate("slot_20_22", "8:00 PM - 10:00 PM", 20, 22),
      GigSlotTemplate("slot_22_24", "10:00 PM - 12:00 AM", 22, 24),
      GigSlotTemplate("slot_00_02", "12:00 AM - 2:00 AM", 0, 2),
    )

  fun haversineKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    val earthRadiusKm = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLng = Math.toRadians(lng2 - lng1)
    val a =
      sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2) * sin(dLng / 2)
    val c = 2 * asin(sqrt(a.coerceIn(0.0, 1.0)))
    return ((earthRadiusKm * c) * 100.0).roundToInt() / 100.0
  }

  fun stepCoordinateByHeading(
    lat: Double,
    lng: Double,
    headingDeg: Double,
    meters: Double = 45.0,
  ): Pair<Double, Double> {
    val rad = Math.toRadians(headingDeg)
    val dLat = (meters * cos(rad)) / 111320.0
    val cosLat = cos(Math.toRadians(lat)).coerceAtLeast(0.1)
    val dLng = (meters * sin(rad)) / (111320.0 * cosLat)
    return (lat + dLat) to (lng + dLng)
  }

  /**
   * Zero-GST pricing:
   * - Free delivery strictly below 7.0 km (0.0)
   * - Distance fee applies at 7.0 km or above
   * - Includes Platform fee, Donate fee, Supply fee, and ZERO GST
   */
  fun calculateOrderFees(
    subtotal: Double,
    distanceKm: Double,
    settings: PlatformSettings,
  ): FeeBreakdown {
    val deliveryFee =
      if (distanceKm < settings.freeDeliveryRadiusKm) {
        0.0
      } else {
        val chargeableKm = ceil((distanceKm - settings.freeDeliveryRadiusKm).coerceAtLeast(1.0))
        (chargeableKm * settings.perKmFeeAboveFree).coerceAtLeast(settings.perKmFeeAboveFree)
      }
    val total = subtotal + settings.platformFee + settings.donateFee + settings.supplyFee + deliveryFee
    return FeeBreakdown(
      subtotal = subtotal,
      platformFee = settings.platformFee,
      donateFee = settings.donateFee,
      supplyFee = settings.supplyFee,
      deliveryFee = deliveryFee,
      distanceKm = distanceKm,
      totalAmount = total,
    )
  }

  fun currentIstCalendar(): Calendar = Calendar.getInstance(TimeZone.getTimeZone("Asia/Kolkata"))

  fun currentIstHour(): Int = currentIstCalendar().get(Calendar.HOUR_OF_DAY)

  fun currentIstDateIso(): String {
    val cal = currentIstCalendar()
    val year = cal.get(Calendar.YEAR)
    val month = cal.get(Calendar.MONTH) + 1
    val day = cal.get(Calendar.DAY_OF_MONTH)
    return "%04d-%02d-%02d".format(year, month, day)
  }

  fun currentIstTimeLabel(): String {
    val cal = currentIstCalendar()
    return "%02d:%02d IST".format(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
  }

  fun isNightFareActiveIst(startHourIst: Int = 22): Boolean {
    val h = currentIstHour()
    return h >= startHourIst || h < 5
  }

  fun isGigActiveNow(gig: GigBooking): Boolean {
    if (gig.status == "CANCELLED" || gig.status == "COMPLETED") return false
    val today = currentIstDateIso()
    if (gig.dateIso != today) return false
    val h = currentIstHour()
    return h >= gig.startHourIst && h < gig.endHourIst
  }

  fun isGigExpired(gig: GigBooking): Boolean {
    val today = currentIstDateIso()
    if (gig.dateIso < today) return true
    if (gig.dateIso > today) return false
    val h = currentIstHour()
    return h >= gig.endHourIst
  }

  fun calculateDriverPayout(distanceKm: Double, settings: PlatformSettings): Triple<Double, Double, Double> {
    val basePay = 35.0 + (distanceKm * 6.0).roundToInt()
    val distanceBonus =
      if (distanceKm < settings.quickDropBonusKm) settings.quickDropBonusAmount
      else if (distanceKm >= settings.freeDeliveryRadiusKm) settings.longDistanceBonusAmount
      else 10.0
    val nightBonus =
      if (isNightFareActiveIst(settings.nightFareStartHourIst.toInt())) settings.nightFareBonus else 0.0
    return Triple(basePay.toDouble(), distanceBonus, nightBonus)
  }

  fun generateVirtualNumber(seed: String = ""): String {
    val prefixes = listOf("+91 44", "+91 22", "+91 80")
    val hash = if (seed.isNotBlank()) kotlin.math.abs(seed.hashCode()) else Random.nextInt(100000)
    val prefix = prefixes[hash % prefixes.size]
    val p1 = 4000 + ((hash / 3) % 5000)
    val p2 = 1000 + (Random.nextInt(8999))
    return "$prefix $p1 $p2"
  }

  fun generatePickupOtp(): String = (1000 + Random.nextInt(9000)).toString()

  fun sha256(input: String): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
    return digest.joinToString("") { "%02x".format(it) }
  }
}
