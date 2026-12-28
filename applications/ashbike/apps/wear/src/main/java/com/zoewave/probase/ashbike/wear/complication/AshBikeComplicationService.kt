package com.zoewave.probase.ashbike.wear.complication

import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.Icon
import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.data.LongTextComplicationData
import androidx.wear.watchface.complications.data.MonochromaticImage
import androidx.wear.watchface.complications.data.PlainComplicationText
import androidx.wear.watchface.complications.data.ShortTextComplicationData
import androidx.wear.watchface.complications.data.SmallImage
import androidx.wear.watchface.complications.data.SmallImageComplicationData
import androidx.wear.watchface.complications.data.SmallImageType
import androidx.wear.watchface.complications.datasource.ComplicationRequest
import androidx.wear.watchface.complications.datasource.SuspendingComplicationDataSourceService
import com.zoewave.ashbike.model.bike.UnitSystem
import com.zoewave.probase.ashbike.database.BikeRideRepo
import com.zoewave.probase.ashbike.database.repository.AppSettingsRepository
import com.zoewave.probase.ashbike.wear.MainActivity
import com.zoewave.probase.ashbike.wear.R
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import java.util.Locale
import javax.inject.Inject


@AndroidEntryPoint
class AshBikeComplicationService : SuspendingComplicationDataSourceService() {

    @Inject lateinit var repo: BikeRideRepo
    @Inject lateinit var settings: AppSettingsRepository

    override suspend fun onComplicationRequest(request: ComplicationRequest): ComplicationData? {
        // 1. Prepare the Click Action (Open App)
        val openAppIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        // 2. The most recent finished ride, if there is one
        val units = UnitSystem.fromSetting(settings.unitsFlow.first())
        val distance = repo.getAllRides().first().firstOrNull()
            ?.let { String.format(Locale.getDefault(), "%.1f", units.distance(it.totalDistance)) }
        val unit = units.distanceLabel
        val description = distance
            ?.let { getString(R.string.applications_ashbike_apps_wear_last_ride_distance, it, unit) }
            ?: getString(R.string.applications_ashbike_apps_wear_no_rides)

        // 3. Return the correct template based on what the Watch Face asks for
        return when (request.complicationType) {

            // A. SHORT TEXT (The small circles)
            ComplicationType.SHORT_TEXT -> ShortTextComplicationData.Builder(
                text = PlainComplicationText.Builder(distance ?: "--").build(),
                contentDescription = PlainComplicationText.Builder(description).build()
            )
                .setTitle(PlainComplicationText.Builder(unit).build()) // Shows "km" above/below
                .setMonochromaticImage(
                    MonochromaticImage.Builder(
                        Icon.createWithResource(this, R.drawable.ic_launcher_foreground) // Use a bike icon here!
                    ).build()
                )
                .setTapAction(pendingIntent)
                .build()

            // B. LONG TEXT (The wide bars)
            ComplicationType.LONG_TEXT -> LongTextComplicationData.Builder(
                text = PlainComplicationText.Builder(description).build(),
                contentDescription = PlainComplicationText.Builder(description).build()
            )
                .setMonochromaticImage(
                    MonochromaticImage.Builder(
                        Icon.createWithResource(this, R.drawable.ic_launcher_foreground)
                    ).build()
                )
                .setTapAction(pendingIntent)
                .build()

            // C. SMALL IMAGE (Just the Icon)
            ComplicationType.SMALL_IMAGE -> {
                // 1. Create the SmallImage object wrapper first
                val smallImage = SmallImage.Builder(
                    image = Icon.createWithResource(this, R.drawable.ic_bike), // Your Icon
                    type = SmallImageType.ICON
                ).build()

                // 2. Create the Complication Data using that wrapper
                SmallImageComplicationData.Builder(
                    smallImage = smallImage, // <--- Correct parameter
                    contentDescription = PlainComplicationText.Builder("Open AshBike").build()
                )
                    .setTapAction(pendingIntent)
                    .build()
            }

            else -> null // Type not supported
        }
    }

    // This data is shown in the "Picker" when the user is choosing a complication
    override fun getPreviewData(type: ComplicationType): ComplicationData? {
        return when (type) {
            ComplicationType.SHORT_TEXT -> ShortTextComplicationData.Builder(
                text = PlainComplicationText.Builder("0.0").build(),
                contentDescription = PlainComplicationText.Builder("Preview").build()
            ).setTitle(PlainComplicationText.Builder("km").build()).build()

            ComplicationType.LONG_TEXT -> LongTextComplicationData.Builder(
                text = PlainComplicationText.Builder("Ride: 0.0 km").build(),
                contentDescription = PlainComplicationText.Builder("Preview").build()
            ).build()

            else -> null
        }
    }
}