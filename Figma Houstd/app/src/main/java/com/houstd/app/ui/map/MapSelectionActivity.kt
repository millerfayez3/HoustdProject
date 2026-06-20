package com.houstd.app.ui.map

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.LocationManager
import android.os.Bundle
import android.view.MotionEvent
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.houstd.app.databinding.ActivityMapSelectionBinding
import org.osmdroid.config.Configuration
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import java.io.IOException
import java.util.Locale

class MapSelectionActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMapSelectionBinding
    private lateinit var map: MapView

    private var currentGeoPoint: GeoPoint? = null
    private var currentAddress: String = ""

    private var currentCity: String = ""

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        ) {
            enableMyLocation()
        } else {
            Toast.makeText(this, "Location permission is required to show your position", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Initialize OSMDroid configuration BEFORE setting content view
        Configuration.getInstance().load(applicationContext, getSharedPreferences("osmdroid", Context.MODE_PRIVATE))

        binding = ActivityMapSelectionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        map = binding.map
        map.setMultiTouchControls(true)
        map.controller.setZoom(15.0)

        // Set default location (Cairo)
        val cairo = GeoPoint(30.0444, 31.2357)
        map.controller.setCenter(cairo)
        
        checkLocationPermission()

        map.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_UP) {
                val center = map.mapCenter as GeoPoint
                currentGeoPoint = center
                getAddressFromGeoPoint(center)
            }
            false
        }

        binding.btnConfirmLocation.setOnClickListener {
            val center = map.mapCenter as GeoPoint
            currentGeoPoint = center
            if (currentGeoPoint != null) {
                val data = Intent().apply {
                    putExtra(EXTRA_LATITUDE, currentGeoPoint?.latitude)
                    putExtra(EXTRA_LONGITUDE, currentGeoPoint?.longitude)
                    putExtra(EXTRA_ADDRESS, currentAddress)
                    putExtra(EXTRA_CITY, currentCity)
                }
                setResult(Activity.RESULT_OK, data)
                finish()
            } else {
                Toast.makeText(this, "Please select a location first", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun checkLocationPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            enableMyLocation()
        } else {
            requestPermissionLauncher.launch(arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ))
        }
    }

    private fun enableMyLocation() {
        try {
            val locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val location = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                ?: locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)

            if (location != null) {
                val currentPos = GeoPoint(location.latitude, location.longitude)
                map.controller.animateTo(currentPos)
                currentGeoPoint = currentPos
                getAddressFromGeoPoint(currentPos)
            }
        } catch (e: SecurityException) {
            e.printStackTrace()
        }
    }

    private fun getAddressFromGeoPoint(geoPoint: GeoPoint) {
        val geocoder = Geocoder(this, Locale.getDefault())
        try {
            val addresses = geocoder.getFromLocation(geoPoint.latitude, geoPoint.longitude, 1)
            if (addresses != null && addresses.isNotEmpty()) {
                val address = addresses[0]
                val addressLine = address.getAddressLine(0) ?: ""
                val city = address.locality ?: address.subAdminArea ?: address.adminArea ?: ""
                currentAddress = addressLine
                currentCity = city
                binding.tvSelectedAddress.text = addressLine
            } else {
                currentAddress = "${geoPoint.latitude}, ${geoPoint.longitude}"
                currentCity = ""
                binding.tvSelectedAddress.text = "Unknown Address"
            }
        } catch (e: IOException) {
            e.printStackTrace()
            currentAddress = "${geoPoint.latitude}, ${geoPoint.longitude}"
            currentCity = ""
            binding.tvSelectedAddress.text = "Could not get address"
        } catch (e: IllegalArgumentException) {
             e.printStackTrace()
        }
    }

    override fun onResume() {
        super.onResume()
        map.onResume()
    }

    override fun onPause() {
        super.onPause()
        map.onPause()
    }

    companion object {
        const val EXTRA_LATITUDE = "extra_lat"
        const val EXTRA_LONGITUDE = "extra_lng"
        const val EXTRA_ADDRESS = "extra_address"
        const val EXTRA_CITY = "extra_city"
    }
}
