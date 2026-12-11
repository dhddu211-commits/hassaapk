package com.hassa.shared.designsystem

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.hassa.shared.core.NinevehZone
import com.hassa.shared.core.OrderStatus
import com.hassa.shared.utilities.HassaLocationHelper
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import java.util.Locale

object HassaMapConfig {
  fun hasConfiguredMapsApiKey(context: Context): Boolean {
    return runCatching {
      val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        context.packageManager.getApplicationInfo(
          context.packageName,
          PackageManager.ApplicationInfoFlags.of(PackageManager.GET_META_DATA.toLong()),
        )
      } else {
        @Suppress("DEPRECATION")
        context.packageManager.getApplicationInfo(context.packageName, PackageManager.GET_META_DATA)
      }
      val key = appInfo.metaData?.getString("com.google.android.geo.API_KEY").orEmpty().trim()
      key.isNotBlank() && !key.equals("YOUR_GOOGLE_MAPS_API_KEY", ignoreCase = true)
    }.getOrDefault(false)
  }
}

@Composable
fun HassaLiveDeliveryMapCard(
  captainLat: Double?,
  captainLng: Double?,
  customerLat: Double?,
  customerLng: Double?,
  zone: NinevehZone,
  orderStatus: OrderStatus,
  customerLabel: String,
  captainLabel: String,
  isCaptainMode: Boolean,
  isAr: Boolean,
  hasLocationPermission: Boolean = false,
  onRefreshCaptainGps: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val colors = LocalHassaColors.current
  val hasMapsKey = remember(context) { HassaMapConfig.hasConfiguredMapsApiKey(context) }

  val zoneCenter = remember(zone.id) { HassaLocationHelper.zoneCenterCoordinates(zone.id) }
  val hasExactCustomerGps = customerLat != null && customerLng != null
  val hasExactCaptainGps = captainLat != null && captainLng != null

  val resolvedCustomerLat = customerLat ?: zoneCenter.first
  val resolvedCustomerLng = customerLng ?: zoneCenter.second

  val resolvedCaptainLat = captainLat ?: (resolvedCustomerLat + 0.0085)
  val resolvedCaptainLng = captainLng ?: (resolvedCustomerLng - 0.0085)

  val customerPos = remember(resolvedCustomerLat, resolvedCustomerLng) {
    LatLng(resolvedCustomerLat, resolvedCustomerLng)
  }
  val captainPos = remember(resolvedCaptainLat, resolvedCaptainLng) {
    LatLng(resolvedCaptainLat, resolvedCaptainLng)
  }

  val distKm = remember(resolvedCaptainLat, resolvedCaptainLng, resolvedCustomerLat, resolvedCustomerLng) {
    HassaLocationHelper.distanceKm(
      resolvedCaptainLat,
      resolvedCaptainLng,
      resolvedCustomerLat,
      resolvedCustomerLng,
    )
  }
  val etaMins = remember(distKm) { HassaLocationHelper.estimateEtaMinutes(distKm) }

  val cameraPositionState = rememberCameraPositionState {
    position = CameraPosition.fromLatLngZoom(
      if (isCaptainMode) customerPos else if (hasExactCaptainGps) captainPos else customerPos,
      13.8f,
    )
  }

  val customerMarkerState = remember { MarkerState(position = customerPos) }
  val captainMarkerState = remember { MarkerState(position = captainPos) }

  LaunchedEffect(customerPos, captainPos, hasExactCaptainGps) {
    customerMarkerState.position = customerPos
    captainMarkerState.position = captainPos
    runCatching {
      if (hasExactCaptainGps) {
        val bounds = LatLngBounds.builder()
          .include(customerPos)
          .include(captainPos)
          .build()
        cameraPositionState.animate(CameraUpdateFactory.newLatLngBounds(bounds, 88))
      } else {
        cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(customerPos, 14f))
      }
    }.onFailure {
      runCatching {
        cameraPositionState.move(CameraUpdateFactory.newLatLngZoom(customerPos, 14f))
      }
    }
  }

  val isDelivered = orderStatus == OrderStatus.DELIVERED
  val isLiveCaptainActive = hasExactCaptainGps && !isDelivered

  HassaCard(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Default.Map, contentDescription = null, tint = colors.secondaryTextAccessible)
        Text(
          text = if (isCaptainMode) {
            if (isAr) "موقع الزبون على خرائط جوجل" else "Customer on Google Maps"
          } else {
            if (isAr) "تتبع الكابتن على خرائط جوجل" else "Live Captain on Google Maps"
          },
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        )
      }
      HassaLivePulseBadge(
        text = when {
          isDelivered -> if (isAr) "تم الوصول ✓" else "Arrived ✓"
          isLiveCaptainActive -> if (isAr) "مباشر الآن" else "Live Now"
          else -> if (isAr) "بانتظار الإشارة" else "Waiting GPS"
        },
        isLive = isLiveCaptainActive,
      )
    }

    Spacer(Modifier.height(HassaSpacing.sm))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      HassaStatusBadge(
        text = if (hasExactCustomerGps) {
          if (isAr) "موقع الزبون GPS دقيق" else "Exact Customer GPS"
        } else {
          if (isAr) "مركز ${zone.nameAr}" else "${zone.nameEn} Center"
        },
        tone = if (hasExactCustomerGps) BadgeTone.SUCCESS else BadgeTone.INFO,
      )
      if (hasExactCaptainGps && !isDelivered) {
        HassaStatusBadge(
          text = if (isAr) {
            String.format(Locale.US, "%.1f كم • ~%d د", distKm, etaMins)
          } else {
            String.format(Locale.US, "%.1f km • ~%d min", distKm, etaMins)
          },
          tone = BadgeTone.PRIMARY,
        )
      }
    }

    if (!hasMapsKey) {
      Spacer(Modifier.height(HassaSpacing.sm))
      Surface(
        color = colors.warning.copy(alpha = 0.14f),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = if (isAr) {
            "لعرض خرائط الشوارع كاملة داخل التطبيق، أضف MAPS_API_KEY في Secrets."
          } else {
            "Add MAPS_API_KEY in AI Studio Secrets for full embedded street tiles."
          },
          style = MaterialTheme.typography.labelSmall,
          color = colors.textPrimary,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
      }
    }

    Spacer(Modifier.height(HassaSpacing.sm))

    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(230.dp)
        .clip(RoundedCornerShape(14.dp))
        .testTag("google_map_container"),
    ) {
      GoogleMap(
        modifier = Modifier.fillMaxSize(),
        cameraPositionState = cameraPositionState,
        properties = MapProperties(isMyLocationEnabled = hasLocationPermission),
        uiSettings = MapUiSettings(
          zoomControlsEnabled = true,
          myLocationButtonEnabled = hasLocationPermission,
          mapToolbarEnabled = true,
        ),
      ) {
        Marker(
          state = customerMarkerState,
          title = customerLabel,
          snippet = if (isAr) "وجهة التسليم (${zone.nameAr})" else "Delivery Destination",
          icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_ORANGE),
        )
        if (hasExactCaptainGps) {
          Marker(
            state = captainMarkerState,
            title = captainLabel,
            snippet = if (isAr) orderStatus.labelAr else orderStatus.labelEn,
            icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE),
          )
          Polyline(
            points = listOf(captainPos, customerPos),
            color = HassaPalette.Navy,
            width = 10f,
          )
        }
      }

      Surface(
        color = HassaPalette.Navy.copy(alpha = 0.88f),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
          .align(Alignment.BottomStart)
          .padding(10.dp),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(Icons.Default.GpsFixed, contentDescription = null, tint = HassaPalette.PrimaryYellow, modifier = Modifier.size(14.dp))
          Text(
            text = when {
              hasExactCaptainGps && isCaptainMode -> String.format(
                Locale.US,
                "الزبون: %.4f, %.4f",
                resolvedCustomerLat,
                resolvedCustomerLng,
              )
              hasExactCaptainGps -> String.format(
                Locale.US,
                "الكابتن: %.4f, %.4f",
                resolvedCaptainLat,
                resolvedCaptainLng,
              )
              else -> if (isAr) "بانتظار إرسال موقع الكابتن..." else "Waiting for captain GPS..."
            },
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
          )
        }
      }
    }

    Spacer(Modifier.height(HassaSpacing.sm))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      if (isCaptainMode) {
        HassaPrimaryButton(
          text = if (isAr) "التوجه للزبون (خرائط جوجل)" else "Navigate to Customer",
          icon = Icons.Default.Navigation,
          testTag = "captain_navigate_gmaps_button",
          modifier = Modifier.weight(1f),
          onClick = {
            HassaLocationHelper.openExternalGoogleMaps(
              context = context,
              lat = resolvedCustomerLat,
              lng = resolvedCustomerLng,
              label = customerLabel,
              navigationMode = true,
            )
          },
        )
        if (onRefreshCaptainGps != null) {
          HassaSecondaryButton(
            text = if (isAr) "موقعي" else "My GPS",
            icon = Icons.Default.MyLocation,
            onClick = onRefreshCaptainGps,
          )
        }
      } else {
        HassaSecondaryButton(
          text = if (hasExactCaptainGps) {
            if (isAr) "فتح موقع الكابتن في خرائط جوجل" else "Open Captain in Google Maps"
          } else {
            if (isAr) "عرض نقطة التوصيل في خرائط جوجل" else "View Dropoff in Google Maps"
          },
          icon = Icons.Default.Directions,
          testTag = "customer_open_gmaps_button",
          modifier = Modifier.fillMaxWidth(),
          onClick = {
            HassaLocationHelper.openExternalGoogleMaps(
              context = context,
              lat = if (hasExactCaptainGps) resolvedCaptainLat else resolvedCustomerLat,
              lng = if (hasExactCaptainGps) resolvedCaptainLng else resolvedCustomerLng,
              label = if (hasExactCaptainGps) captainLabel else customerLabel,
              navigationMode = false,
            )
          },
        )
      }
    }
  }
}
