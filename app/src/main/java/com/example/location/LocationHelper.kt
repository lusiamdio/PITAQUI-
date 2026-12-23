package com.example.location

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.tasks.await
import java.net.URLEncoder
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class DeviceCoordinates(
    val latitude: Double,
    val longitude: Double
)

fun hasLocationPermission(context: Context): Boolean {
    val fine = ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_FINE_LOCATION)
    val coarse = ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_COARSE_LOCATION)
    return fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED
}

@SuppressLint("MissingPermission")
suspend fun fetchCurrentCoordinates(context: Context): DeviceCoordinates? {
    if (!hasLocationPermission(context)) return null
    return try {
        val client = LocationServices.getFusedLocationProviderClient(context)
        val loc = client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null).await()
            ?: client.lastLocation.await()
        loc?.let { DeviceCoordinates(it.latitude, it.longitude) }
    } catch (_: Exception) {
        null
    }
}

/**
 * Haversine distance rounded to 1 decimal place in km.
 */
fun calculateDistanceKm(
    fromLat: Double,
    fromLng: Double,
    toLat: Double,
    toLng: Double
): Double {
    val earthRadiusKm = 6371.0
    val dLat = Math.toRadians(toLat - fromLat)
    val dLng = Math.toRadians(toLng - fromLng)
    val a = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(fromLat)) * cos(Math.toRadians(toLat)) *
        sin(dLng / 2) * sin(dLng / 2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return ((earthRadiusKm * c) * 10.0).roundToInt() / 10.0
}

fun openGoogleMapsPlace(
    context: Context,
    name: String,
    latitude: Double?,
    longitude: Double?,
    address: String = ""
) {
    val query = if (latitude != null && longitude != null) {
        "$latitude,$longitude(${URLEncoder.encode(name, "UTF-8")})"
    } else {
        URLEncoder.encode("$name $address Luanda Angola".trim(), "UTF-8")
    }
    val geoUri = if (latitude != null && longitude != null) {
        Uri.parse("geo:$latitude,$longitude?q=$query")
    } else {
        Uri.parse("geo:0,0?q=$query")
    }
    val mapsIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
        setPackage("com.google.android.apps.maps")
    }
    try {
        context.startActivity(mapsIntent)
    } catch (_: Exception) {
        val webQuery = if (latitude != null && longitude != null) {
            "$latitude,$longitude"
        } else {
            URLEncoder.encode("$name $address Luanda Angola".trim(), "UTF-8")
        }
        openExternalUrl(context, "https://www.google.com/maps/search/?api=1&query=$webQuery")
    }
}

fun openGoogleMapsDirections(
    context: Context,
    latitude: Double?,
    longitude: Double?,
    destinationLabel: String
) {
    val dest = if (latitude != null && longitude != null) {
        "$latitude,$longitude"
    } else {
        URLEncoder.encode("$destinationLabel Luanda Angola", "UTF-8")
    }
    val navUri = Uri.parse("google.navigation:q=$dest")
    val navIntent = Intent(Intent.ACTION_VIEW, navUri).apply {
        setPackage("com.google.android.apps.maps")
    }
    try {
        context.startActivity(navIntent)
    } catch (_: Exception) {
        openExternalUrl(context, "https://www.google.com/maps/dir/?api=1&destination=$dest")
    }
}

fun openExternalUrl(context: Context, url: String) {
    val safeUrl = url.trim()
    if (!safeUrl.startsWith("https://") && !safeUrl.startsWith("http://")) return
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)))
    } catch (_: Exception) {
        // Ignore if no browser/maps handler is installed
    }
}
