package com.example.core

import android.annotation.SuppressLint
import android.content.Context
import android.os.Looper
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

data class GpsCoordinate(
  val lat: Double,
  val lng: Double,
  val accuracyMeters: Float = 0f,
)

class LocationService(context: Context) {
  private val client: FusedLocationProviderClient =
    LocationServices.getFusedLocationProviderClient(context.applicationContext)

  @SuppressLint("MissingPermission")
  suspend fun getCurrentLocation(): GpsCoordinate? =
    try {
      val loc = client.lastLocation.await()
      if (loc != null) GpsCoordinate(loc.latitude, loc.longitude, loc.accuracy) else null
    } catch (_: Exception) {
      null
    }

  @SuppressLint("MissingPermission")
  fun observeLiveLocation(intervalMs: Long = 3000L): Flow<GpsCoordinate> = callbackFlow {
    val request =
      LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, intervalMs)
        .setMinUpdateIntervalMillis(1500L)
        .build()
    val callback =
      object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
          val loc = result.lastLocation ?: return
          trySend(GpsCoordinate(loc.latitude, loc.longitude, loc.accuracy))
        }
      }
    try {
      client.requestLocationUpdates(request, callback, Looper.getMainLooper())
    } catch (e: Exception) {
      close(e)
    }
    awaitClose { client.removeLocationUpdates(callback) }
  }
}
