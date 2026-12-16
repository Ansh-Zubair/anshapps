package com.example.ui.components

import android.annotation.SuppressLint
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.core.GeoAndPricing

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun LeafletRouteMapView(
  restaurantLat: Double,
  restaurantLng: Double,
  customerLat: Double,
  customerLng: Double,
  driverLat: Double,
  driverLng: Double,
  driverHeadingDeg: Double = 0.0,
  restaurantName: String = "Restaurant",
  modifier: Modifier = Modifier,
) {
  var pageLoaded by remember { mutableStateOf(false) }
  val kmRemaining = remember(driverLat, driverLng, customerLat, customerLng) {
    GeoAndPricing.haversineKm(driverLat, driverLng, customerLat, customerLng)
  }

  val html = remember(restaurantLat, restaurantLng, customerLat, customerLng) {
    """
    <!DOCTYPE html>
    <html>
    <head>
      <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
      <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css" />
      <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
      <style>
        html, body, #map { height: 100%; width: 100%; margin: 0; padding: 0; background: #eef3f8; }
        .bike-arrow { font-size: 22px; transform-origin: center center; display: inline-block; filter: drop-shadow(0 2px 4px rgba(0,0,0,0.4)); }
      </style>
    </head>
    <body>
      <div id="map"></div>
      <script>
        var map = L.map('map', { zoomControl: false }).setView([$driverLat, $driverLng], 14);
        L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
          maxZoom: 19,
          attribution: 'AnshEats GPS'
        }).addTo(map);

        var restMarker = L.circleMarker([$restaurantLat, $restaurantLng], {
          radius: 9, color: '#D92A39', fillColor: '#D92A39', fillOpacity: 0.95
        }).addTo(map).bindPopup("${restaurantName.replace("\"", "")}");

        var custMarker = L.circleMarker([$customerLat, $customerLng], {
          radius: 9, color: '#0F8A5F', fillColor: '#0F8A5F', fillOpacity: 0.95
        }).addTo(map).bindPopup("Customer Drop");

        var bikeIcon = L.divIcon({
          className: 'bike-wrap',
          html: '<div id="bikeEl" class="bike-arrow">🛵</div>',
          iconSize: [28, 28],
          iconAnchor: [14, 14]
        });
        var driverMarker = L.marker([$driverLat, $driverLng], { icon: bikeIcon }).addTo(map);

        var routeLine = L.polyline([
          [$restaurantLat, $restaurantLng],
          [$driverLat, $driverLng],
          [$customerLat, $customerLng]
        ], {
          color: '#1A73E8',
          weight: 5,
          opacity: 0.9,
          lineJoin: 'round'
        }).addTo(map);

        map.fitBounds(routeLine.getBounds().pad(0.25));

        window.updateDriver = function(lat, lng, deg) {
          driverMarker.setLatLng([lat, lng]);
          var el = document.getElementById('bikeEl');
          if (el) { el.style.transform = 'rotate(' + deg + 'deg)'; }
          routeLine.setLatLngs([
            [$restaurantLat, $restaurantLng],
            [lat, lng],
            [$customerLat, $customerLng]
          ]);
          map.panTo([lat, lng], { animate: true });
        };
      </script>
    </body>
    </html>
    """.trimIndent()
  }

  Box(modifier = modifier.clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
    AndroidView(
      modifier = Modifier.fillMaxSize(),
      factory = { context ->
        WebView(context).apply {
          settings.javaScriptEnabled = true
          settings.domStorageEnabled = true
          settings.cacheMode = WebSettings.LOAD_DEFAULT
          webViewClient =
            object : WebViewClient() {
              override fun onPageFinished(view: WebView?, url: String?) {
                pageLoaded = true
                view?.evaluateJavascript("window.updateDriver($driverLat, $driverLng, $driverHeadingDeg);", null)
              }
            }
          loadDataWithBaseURL("https://unpkg.com", html, "text/html", "UTF-8", null)
        }
      },
      update = { webView ->
        if (pageLoaded) {
          webView.evaluateJavascript("window.updateDriver($driverLat, $driverLng, $driverHeadingDeg);", null)
        }
      },
    )

    Surface(
      shape = RoundedCornerShape(50),
      color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
      tonalElevation = 4.dp,
      modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
    ) {
      Text(
        text = "Leaflet GPS • $kmRemaining km left • ${driverHeadingDeg.toInt()}°",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.tertiary,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
      )
    }
  }
}
