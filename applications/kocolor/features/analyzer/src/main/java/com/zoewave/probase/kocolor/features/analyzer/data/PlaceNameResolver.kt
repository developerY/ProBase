package com.zoewave.probase.kocolor.features.analyzer.data

import android.content.Context
import android.location.Address
import android.location.Geocoder
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlin.math.roundToInt

/** Turns device coordinates into a city or region name, so exact coordinates never reach an AI prompt. */
class PlaceNameResolver @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    /** Returns a name such as "Austin, United States", or null if the lookup fails or times out. */
    suspend fun resolve(latitude: Double, longitude: Double): String? {
        if (!Geocoder.isPresent()) return null
        return withTimeoutOrNull(LOOKUP_TIMEOUT_MS) {
            suspendCancellableCoroutine { continuation ->
                Geocoder(context).getFromLocation(
                    coarsen(latitude), coarsen(longitude), 1,
                    object : Geocoder.GeocodeListener {
                        override fun onGeocode(addresses: MutableList<Address>) {
                            val address = addresses.firstOrNull()
                            continuation.resume(
                                formatPlaceName(
                                    city = address?.locality,
                                    county = address?.subAdminArea,
                                    region = address?.adminArea,
                                    country = address?.countryName
                                )
                            )
                        }

                        override fun onError(errorMessage: String?) = continuation.resume(null)
                    }
                )
            }
        }
    }

    internal companion object {
        private const val LOOKUP_TIMEOUT_MS = 5_000L

        /** Rounds to about 1 km, which is enough to find a city. */
        fun coarsen(coordinate: Double): Double = (coordinate * 100).roundToInt() / 100.0

        /** Uses the most specific area available, but nothing finer than a city. */
        fun formatPlaceName(city: String?, county: String?, region: String?, country: String?): String? {
            val area = listOf(city, county, region).firstOrNull { !it.isNullOrBlank() }
            return listOfNotNull(area, country?.takeIf { it.isNotBlank() })
                .distinct()
                .joinToString(", ")
                .ifEmpty { null }
        }
    }
}
