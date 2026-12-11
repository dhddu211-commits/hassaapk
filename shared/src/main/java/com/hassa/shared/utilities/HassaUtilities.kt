package com.hassa.shared.utilities

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.os.Build
import android.os.Looper
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.hassa.shared.core.NinevehZone
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

object HassaNetworkMonitor {
  fun observeConnectivity(context: Context): Flow<Boolean> = callbackFlow {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    fun checkNow(): Boolean {
      val network = cm.activeNetwork ?: return false
      val caps = cm.getNetworkCapabilities(network) ?: return false
      return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    trySend(checkNow())

    val callback = object : ConnectivityManager.NetworkCallback() {
      override fun onAvailable(network: Network) {
        trySend(true)
      }

      override fun onLost(network: Network) {
        trySend(checkNow())
      }
    }

    val request = NetworkRequest.Builder()
      .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
      .build()
    cm.registerNetworkCallback(request, callback)
    awaitClose { cm.unregisterNetworkCallback(callback) }
  }
}

object HassaLocationHelper {
  fun hasLocationPermission(context: Context): Boolean {
    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    return fine || coarse
  }

  suspend fun fetchCurrentCoordinates(context: Context): Pair<Double, Double>? {
    if (!hasLocationPermission(context)) return null
    return try {
      val client = LocationServices.getFusedLocationProviderClient(context)
      val cts = CancellationTokenSource()
      @Suppress("MissingPermission")
      val current = runCatching {
        client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token).await()
      }.getOrNull()
      if (current != null) {
        return current.latitude to current.longitude
      }
      @Suppress("MissingPermission")
      val last = runCatching { client.lastLocation.await() }.getOrNull()
      last?.let { it.latitude to it.longitude }
    } catch (_: Exception) {
      null
    }
  }

  fun observeLocationUpdates(
    context: Context,
    intervalMs: Long = 5_000L,
  ): Flow<Pair<Double, Double>> = callbackFlow {
    if (!hasLocationPermission(context)) {
      close()
      return@callbackFlow
    }
    val client = LocationServices.getFusedLocationProviderClient(context)
    val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, intervalMs)
      .setMinUpdateIntervalMillis((intervalMs / 2L).coerceAtLeast(2_500L))
      .build()

    val callback = object : LocationCallback() {
      override fun onLocationResult(result: LocationResult) {
        val loc = result.lastLocation ?: return
        trySend(loc.latitude to loc.longitude)
      }
    }

    @Suppress("MissingPermission")
    runCatching {
      client.lastLocation.addOnSuccessListener { loc ->
        if (loc != null) trySend(loc.latitude to loc.longitude)
      }
      client.requestLocationUpdates(request, callback, Looper.getMainLooper())
    }

    awaitClose {
      runCatching { client.removeLocationUpdates(callback) }
    }
  }

  fun zoneCenterCoordinates(zoneId: String): Pair<Double, Double> = when (zoneId) {
    NinevehZone.QAYYARAH.id -> 35.8005 to 43.2930
    NinevehZone.JADAA.id -> 35.7580 to 43.2550
    NinevehZone.SOUTH_MOSUL.id -> 36.2850 to 43.1350
    NinevehZone.NEARBY_VILLAGES.id -> 35.8250 to 43.2700
    NinevehZone.HAMMAM_AL_ALIL.id -> 36.1580 to 43.2560
    NinevehZone.AL_SHURA.id -> 35.9780 to 43.2350
    else -> 36.3489 to 43.1577
  }

  fun nearestNinevehZone(lat: Double, lng: Double): NinevehZone {
    return NinevehZone.entries.minByOrNull { zone ->
      val (zLat, zLng) = zoneCenterCoordinates(zone.id)
      distanceKm(lat, lng, zLat, zLng)
    } ?: NinevehZone.QAYYARAH
  }

  fun distanceKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    val earthRadiusKm = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLng = Math.toRadians(lng2 - lng1)
    val a = sin(dLat / 2) * sin(dLat / 2) +
      cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
      sin(dLng / 2) * sin(dLng / 2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return earthRadiusKm * c
  }

  fun estimateEtaMinutes(distanceKm: Double): Int {
    return (distanceKm / 0.5).roundToInt().coerceIn(2, 90)
  }

  suspend fun formatAreaLabelFromCoordinates(
    context: Context,
    lat: Double,
    lng: Double,
    fallbackZone: NinevehZone,
    isAr: Boolean = true,
  ): String = withContext(Dispatchers.IO) {
    val coordsTag = String.format(Locale.US, "%.4f, %.4f", lat, lng)
    val geocoded = runCatching {
      @Suppress("DEPRECATION")
      val list = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Geocoder(context, Locale(if (isAr) "ar" else "en")).getFromLocation(lat, lng, 1)
      } else {
        Geocoder(context, Locale(if (isAr) "ar" else "en")).getFromLocation(lat, lng, 1)
      }
      val addr = list?.firstOrNull()
      listOfNotNull(
        addr?.subLocality?.takeIf { it.isNotBlank() },
        addr?.thoroughfare?.takeIf { it.isNotBlank() },
        addr?.locality?.takeIf { it.isNotBlank() },
      ).distinct().joinToString(" - ")
    }.getOrNull().orEmpty()

    if (geocoded.isNotBlank()) {
      geocoded
    } else {
      val zoneTitle = if (isAr) fallbackZone.nameAr else fallbackZone.nameEn
      if (isAr) "$zoneTitle — موقع GPS ($coordsTag)" else "$zoneTitle — GPS ($coordsTag)"
    }
  }

  fun openExternalGoogleMaps(
    context: Context,
    lat: Double,
    lng: Double,
    label: String,
    navigationMode: Boolean = false,
  ) {
    val encodedLabel = Uri.encode(label)
    val primaryUri = if (navigationMode) {
      Uri.parse("google.navigation:q=$lat,$lng")
    } else {
      Uri.parse("geo:$lat,$lng?q=$lat,$lng($encodedLabel)")
    }
    val mapIntent = Intent(Intent.ACTION_VIEW, primaryUri).apply {
      setPackage("com.google.android.apps.maps")
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val startedMapsApp = runCatching {
      context.startActivity(mapIntent)
      true
    }.getOrDefault(false)
    if (!startedMapsApp) {
      val webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=$lat,$lng")
      runCatching {
        context.startActivity(
          Intent(Intent.ACTION_VIEW, webUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          },
        )
      }
    }
  }
}
