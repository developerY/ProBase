package com.zoewave.probase.ashbike.features.main.service

import kotlinx.coroutines.flow.catch
import androidx.core.content.ContextCompat
import androidx.core.app.ServiceCompat
import android.content.pm.ServiceInfo
import android.content.pm.PackageManager
import android.content.ComponentName
import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.os.Binder
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.maps.model.LatLng
import com.zoewave.ashbike.data.repository.bike.BikeRepository
import com.zoewave.ashbike.data.services.RideSyncEngine
import com.zoewave.ashbike.data.services.RideTrackingEngine
import com.zoewave.ashbike.model.bike.BikeRideInfo
import com.zoewave.ashbike.model.bike.LocationEnergyLevel
import com.zoewave.ashbike.model.bike.LocationPoint
import com.zoewave.ashbike.model.bike.RideState

import com.zoewave.probase.ashbike.database.BikeRideEntity
import com.zoewave.probase.ashbike.database.BikeRideRepo
import com.zoewave.probase.ashbike.database.RideLocationEntity
import com.zoewave.probase.ashbike.database.repository.AppSettingsRepository
import com.zoewave.probase.ashbike.database.repository.UserProfileRepository
import com.zoewave.probase.ashbike.features.main.tracking.AutoPauseDetector
import com.zoewave.probase.ashbike.features.main.tracking.RideClock
import com.zoewave.probase.ashbike.features.main.tracking.RideDistanceTracker
import com.zoewave.probase.ashbike.features.main.tracking.RideRecorder
import com.zoewave.probase.ashbike.features.main.usecase.CalorieCounter
import com.zoewave.probase.ashbike.features.main.usecase.RecoverInterruptedRidesUseCase
import com.zoewave.probase.core.data.repository.sensor.heart.HeartRateRepository
import com.zoewave.probase.core.model.location.GpsFix
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Optional
import java.util.UUID
import javax.inject.Inject
import kotlin.math.max
import kotlin.random.Random

@AndroidEntryPoint
class BikeForegroundService : LifecycleService() {

    // --- Injections ---
    @Inject lateinit var repo: BikeRideRepo
    @Inject lateinit var userProfileRepository: UserProfileRepository
    @Inject lateinit var appSettingsRepository: AppSettingsRepository
    @Inject lateinit var bikeRepository: BikeRepository
    @Inject lateinit var heartRateRepository: HeartRateRepository
    @Inject lateinit var syncEngine: RideSyncEngine
    @Inject lateinit var recoverInterruptedRides: RecoverInterruptedRidesUseCase
    @Inject lateinit var notificationExtender: Optional<RideNotificationExtender>

    // --- System & Hardware ---
    @Inject lateinit var trackingEngine: RideTrackingEngine
    private lateinit var notificationManager: BikeNotificationManager
    private var wakeLock: PowerManager.WakeLock? = null
    private val binder = LocalBinder()

    // --- Data Flows ---
    private lateinit var currentEnergyLevelState: StateFlow<LocationEnergyLevel>
    private val _rideInfo = MutableStateFlow(getInitialRideInfo())
    val rideInfo = _rideInfo.asStateFlow()

    // --- Session State (Mutable) ---
    // 1. Continuous (Freeride / Passive)
    private var continuousSessionStartTimeMillis: Long = 0L
    private var continuousDistanceMeters: Float = 0f
    private var continuousCaloriesBurned: Float = 0f
    private var continuousMaxSpeedKph: Double = 0.0
    private var continuousElevationGainMeters: Double = 0.0
    private var continuousElevationLossMeters: Double = 0.0

    private val distanceTracker = RideDistanceTracker()

    // 2. Formal (Active Recording)
    private var currentFormalRideId: String? = null
    private var rideRecorder: RideRecorder? = null
    private var lastCheckpointMillis: Long = 0L
    private val formalRideTrackPoints = mutableListOf<GpsFix>()
    private var formalRideSegmentStartTimeMillis: Long = 0L
    private val rideClock = RideClock()
    private val autoPause = AutoPauseDetector()
    private var isAutoPauseEnabled = false
    /** An automatic pause ends by itself; one the rider asked for does not. */
    private var isPauseAutomatic = false
    private var formalRideSegmentStartOffsetDistanceMeters: Float = 0f
    private var formalRideSegmentMaxSpeedKph: Double = 0.0
    private var formalRideCaloriesBurned: Float = 0f
    private var formalRideElevationGainMeters: Double = 0.0
    private var formalRideElevationLossMeters: Double = 0.0

    private val calorieCounter = CalorieCounter()
    private var riderWeightKg = DEFAULT_WEIGHT_KG
    private var currentActualGpsIntervalMillis: Long = 0L
    private var isDemoModeActive = false

    // --- Lifecycle ---

    inner class LocalBinder : Binder() {
        fun getService(): BikeForegroundService = this@BikeForegroundService
    }

    override fun onBind(intent: Intent): IBinder {
        super.onBind(intent)
        return binder
    }

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "Creating Service...")

        notificationManager = BikeNotificationManager(this, notificationExtender.orElse(null))

        // 2. WakeLock (Prevents CPU sleep during rides)
        val powerManager = getSystemService(POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "AshBike:RecordingWakelock")

        // 3. Data Init
        continuousSessionStartTimeMillis = System.currentTimeMillis()

        currentEnergyLevelState = appSettingsRepository.gpsAccuracyFlow
            .stateIn(lifecycleScope, SharingStarted.Eagerly, LocationEnergyLevel.BALANCED)

        lifecycleScope.launch {
            userProfileRepository.weightFlow.collect { riderWeightKg = it.toFloatOrNull() ?: DEFAULT_WEIGHT_KG }
        }

        recoverRidesFromPreviousRun(startedBefore = System.currentTimeMillis())
        setupObservers()
    }

    private fun recoverRidesFromPreviousRun(startedBefore: Long) {
        lifecycleScope.launch {
            try {
                recoverInterruptedRides(startedBefore)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Could not recover interrupted rides; will retry next launch", e)
            }
        }
    }

    private fun setupObservers() {
        // Heart Rate
        lifecycleScope.launch {
            // The watch sensor flow fails when heart rate is unavailable or not permitted.
            // Riding without it must still work.
            heartRateRepository.heartRate.catch { e ->
                Log.w(TAG, "Heart rate is unavailable", e)
            }.collect { bpm ->
                if (_rideInfo.value.heartbeat != bpm) {
                    _rideInfo.value = _rideInfo.value.copy(heartbeat = bpm)
                }
            }
        }

        // GPS Accuracy Settings
        lifecycleScope.launch {
            combine(currentEnergyLevelState, appSettingsRepository.longRideEnabledFlow) { level, isLong ->
                Pair(level, isLong)
            }.collect { (level, isLongRide) ->
                if (_rideInfo.value.rideState == RideState.Riding) {
                    startLocationUpdates(level.activeRideIntervalMillis, level.activeRideMinUpdateIntervalMillis, isLongRide)
                }
            }
        }

        // Initial GPS Fix: Request location updates on startup until first fix is acquired so WaitingForGpsScreen can complete
        if (_rideInfo.value.location == null) {
            lifecycleScope.launch {
                val level = currentEnergyLevelState.first()
                startLocationUpdates(
                    level.activeRideIntervalMillis,
                    level.activeRideMinUpdateIntervalMillis,
                    appSettingsRepository.longRideEnabledFlow.first()
                )
            }
        }

        // ADD: Listen to the new Engine's GPS stream
        lifecycleScope.launch {
            trackingEngine.locationUpdates.collect { point -> updateRideInfo(point) }
        }

        lifecycleScope.launch {
            appSettingsRepository.autoPauseEnabledFlow.collect { enabled ->
                isAutoPauseEnabled = enabled
                autoPause.reset()
                // Nothing would end this pause any more.
                if (!enabled && isPauseAutomatic) resumeFormalRide()
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        intent?.action?.let { action ->
            Log.d(TAG, "Received Action: $action")
            when (action) {
                ACTION_START_RIDE -> startFormalRide()
                ACTION_PAUSE_RIDE -> pauseFormalRide()
                ACTION_RESUME_RIDE -> resumeFormalRide()
                ACTION_STOP_RIDE -> stopAndFinalizeFormalRide()
                ACTION_RESET_DASHBOARD -> resetDashboardData()
            }
        }
        // A restarted service would have no active ride and may not use location from the background.
        // The saved ride is finalized the next time the app opens instead.
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        trackingEngine.stopRide()
        wakeLock?.takeIf { it.isHeld }?.release()
    }

    // --- Core Logic ---

    @SuppressLint("MissingPermission")
    private fun startLocationUpdates(interval: Long, minInterval: Long, isLongRide: Boolean) {
        var actualInterval = if (isLongRide) interval * 2 else interval
        var actualMinInterval = if (isLongRide) minInterval * 2 else minInterval

        // Safety clamps
        actualInterval = max(actualInterval, MIN_ALLOWED_GPS_INTERVAL_MS)
        actualMinInterval = max(actualMinInterval, MIN_ALLOWED_GPS_INTERVAL_MS)
        currentActualGpsIntervalMillis = actualInterval

        try {
            trackingEngine.startRide(actualInterval, actualMinInterval)
        } catch (e: SecurityException) {
            Log.e(TAG, "Location permission missing", e)
        }
    }

    private fun updateRideInfo(point: LocationPoint) {
        val isFormalRide = _rideInfo.value.rideState == RideState.Riding
        var currentRidePath: List<GpsFix> = emptyList()

        // 1. Continuous (Freeride) Calculations
        val update = distanceTracker.onFix(point, isPaused = isFormalRide && rideClock.isPaused)
        val speedKph = update.speedMps * 3.6
        if (isFormalRide && update.accepted) applyAutoPause(update.speedMps, point.timestamp)
        // The tracker still follows a paused rider, so resuming never adds the distance in between.
        val isMeasuring = !(isFormalRide && rideClock.isPaused)
        if (isMeasuring) {
            continuousMaxSpeedKph = max(continuousMaxSpeedKph, speedKph)
            continuousDistanceMeters += update.distanceMeters
            continuousElevationGainMeters += update.climbMeters
            continuousElevationLossMeters += update.descentMeters
            if (isFormalRide) {
                formalRideElevationGainMeters += update.climbMeters
                formalRideElevationLossMeters += update.descentMeters
            }
            if (update.accepted) {
                val calories = calorieCounter.onPoint(
                    distanceKm = continuousDistanceMeters / 1000f,
                    speedKmh = speedKph.toFloat(),
                    weightKg = riderWeightKg,
                    timestampMs = point.timestamp
                )
                continuousCaloriesBurned += calories
                if (isFormalRide) formalRideCaloriesBurned += calories
            }
        }

        // 2. Determine Display Values
        val displayDistanceKm: Float
        val displayCalories: Int
        val displayDuration: String
        val displayMaxSpeed: Double
        val displayAverageSpeed: Double // ✅ We will calculate this now

        if (isFormalRide) {
            // --- ACTIVE MODE ---
            if (update.accepted && isMeasuring) recordTrackPoint(point)

            val segmentDistMeters = continuousDistanceMeters - formalRideSegmentStartOffsetDistanceMeters
            val segmentDurationMillis = activeRideMillis()
            val segmentDurationSeconds = segmentDurationMillis / 1000.0

            displayDistanceKm = segmentDistMeters / 1000f
            displayCalories = formalRideCaloriesBurned.toInt()
            displayDuration = formatDuration(segmentDurationMillis)

            if (isMeasuring) formalRideSegmentMaxSpeedKph = max(formalRideSegmentMaxSpeedKph, speedKph)
            displayMaxSpeed = formalRideSegmentMaxSpeedKph

            // Require at least 30 meters of true movement before computing average speed to prevent GPS noise divide artifacts
            displayAverageSpeed = if (segmentDurationSeconds > MIN_TIME_FOR_AVG_SPEED_SECONDS && segmentDistMeters >= 30.0) {
                (segmentDistMeters / segmentDurationSeconds) * 3.6
            } else {
                -1.0 // Code for "Show --"
            }

            // Map path for UI
            currentRidePath = formalRideTrackPoints.toList()
        } else {
            // --- PASSIVE MODE (Freeride) ---
            val sessionDurationMillis = System.currentTimeMillis() - continuousSessionStartTimeMillis
            val sessionDurationSeconds = sessionDurationMillis / 1000.0

            displayDistanceKm = continuousDistanceMeters / 1000f
            displayCalories = continuousCaloriesBurned.toInt()
            displayDuration = formatDuration(sessionDurationMillis)
            displayMaxSpeed = continuousMaxSpeedKph

            displayAverageSpeed = if (sessionDurationSeconds > MIN_TIME_FOR_AVG_SPEED_SECONDS && continuousDistanceMeters >= 30.0) {
                (continuousDistanceMeters / sessionDurationSeconds) * 3.6
            } else {
                -1.0 // Code for "Show --"
            }
        }

        // 3. Update State
        val newInfo = _rideInfo.value.copy(
            location = LatLng(point.latitude, point.longitude),
            currentSpeed = speedKph,
            averageSpeed = displayAverageSpeed,
            currentTripDistance = displayDistanceKm,
            caloriesBurned = displayCalories,
            rideDuration = displayDuration,
            maxSpeed = displayMaxSpeed,
            elevation = point.altitude?.toDouble() ?: _rideInfo.value.elevation,
            elevationGain = if(isFormalRide) formalRideElevationGainMeters else continuousElevationGainMeters,
            elevationLoss = if(isFormalRide) formalRideElevationLossMeters else continuousElevationLossMeters,
            heading = point.bearing ?: _rideInfo.value.heading,
            ridePath = currentRidePath,

            // This triggers the LaunchedEffect in your UI to flash the icon.
            lastGpsUpdateTime = System.currentTimeMillis(),
            gpsUpdateIntervalMillis = currentActualGpsIntervalMillis

        )

        val wasLocationNull = _rideInfo.value.location == null
        _rideInfo.value = newInfo

        // 4. Update External Consumers
        lifecycleScope.launch { bikeRepository.updateRideInfo(newInfo) } // Update Glass/Repository

        if (isFormalRide) {
            checkpointIfDue()
            notificationManager.updateNotification(BikeNotificationManager.NOTIFICATION_ID, newInfo, activeRideMillis())
        } else if (wasLocationNull) {
            // Once initial location fix is acquired to dismiss WaitingForGpsScreen, stop location updates until user hits Start
            Log.i(TAG, "Initial GPS fix acquired for WaitingForGpsScreen. Powering down location updates until Start Ride.")
            trackingEngine.stopRide()
        }
    }

    private fun startFormalRide() {
        if (_rideInfo.value.rideState == RideState.Riding) return

        Log.i(TAG, "Starting Active Ride")
        wakeLock?.acquire(10*60*60*1000L /*10 hours*/)

        // Reset Formal Counters
        currentFormalRideId = UUID.randomUUID().toString()
        formalRideSegmentStartTimeMillis = System.currentTimeMillis()
        calorieCounter.reset()
        rideClock.start(SystemClock.elapsedRealtime())
        autoPause.reset()
        isPauseAutomatic = false
        formalRideTrackPoints.clear()
        distanceTracker.reset()
        rideRecorder = RideRecorder(repo)
        formalRideSegmentStartOffsetDistanceMeters = continuousDistanceMeters
        formalRideSegmentMaxSpeedKph = 0.0
        formalRideCaloriesBurned = 0f
        formalRideElevationGainMeters = 0.0
        formalRideElevationLossMeters = 0.0

        val newState = _rideInfo.value.copy(
            rideState = RideState.Riding,
            isPaused = false,
            currentTripDistance = 0f,
            caloriesBurned = 0,
            rideDuration = "00:00",
            maxSpeed = 0.0,
            ridePath = emptyList()
        )

        _rideInfo.value = newState
        lifecycleScope.launch { bikeRepository.updateRideInfo(newState) }

        checkpointRide()

        // Start Notification & High Accuracy GPS
        ServiceCompat.startForeground(
            this,
            BikeNotificationManager.NOTIFICATION_ID,
            notificationManager.buildNotification(newState, activeRideMillis()),
            permittedForegroundTypes()
        )

        lifecycleScope.launch {
            val level = currentEnergyLevelState.first()
            startLocationUpdates(level.activeRideIntervalMillis, level.activeRideMinUpdateIntervalMillis, appSettingsRepository.longRideEnabledFlow.first())
        }

    }

    private fun activeRideMillis() = rideClock.activeMillis(SystemClock.elapsedRealtime())

    private fun pauseFormalRide(
        at: Long = SystemClock.elapsedRealtime(),
        automatic: Boolean = false
    ) {
        if (_rideInfo.value.rideState != RideState.Riding || rideClock.isPaused) return
        rideClock.pause(at)
        isPauseAutomatic = automatic
        onPauseChanged()
        checkpointRide()
    }

    private fun resumeFormalRide(at: Long = SystemClock.elapsedRealtime()) {
        if (_rideInfo.value.rideState != RideState.Riding || !rideClock.isPaused) return
        rideClock.resume(at)
        isPauseAutomatic = false
        autoPause.reset()
        // Starting afresh keeps the paused time out of the calorie estimate.
        calorieCounter.reset()
        onPauseChanged()
    }

    private fun onPauseChanged() {
        val info = _rideInfo.value.copy(
            isPaused = rideClock.isPaused,
            rideDuration = formatDuration(activeRideMillis())
        )
        _rideInfo.value = info
        lifecycleScope.launch { bikeRepository.updateRideInfo(info) }
        notificationManager.updateNotification(BikeNotificationManager.NOTIFICATION_ID, info, activeRideMillis())
    }

    private fun applyAutoPause(speedMps: Float, fixTimeMs: Long) {
        if (!isAutoPauseEnabled) return
        when (val event = autoPause.onSpeed(speedMps, fixTimeMs)) {
            is AutoPauseDetector.Event.Stopped -> pauseFormalRide(toElapsedRealtime(event.sinceMs), automatic = true)
            AutoPauseDetector.Event.Moving -> if (isPauseAutomatic) resumeFormalRide(toElapsedRealtime(fixTimeMs))
            null -> Unit
        }
    }

    /** Fixes carry wall-clock time and can arrive in batches, well after they were measured. */
    private fun toElapsedRealtime(wallTimeMs: Long): Long {
        val age = (System.currentTimeMillis() - wallTimeMs).coerceAtLeast(0L)
        return SystemClock.elapsedRealtime() - age
    }

    private fun recordTrackPoint(point: LocationPoint) {
        val rideId = currentFormalRideId ?: return
        formalRideTrackPoints.add(
            GpsFix(point.latitude, point.longitude, point.timestamp, point.altitude?.toDouble(), point.speed, point.accuracy)
        )
        rideRecorder?.addPoint(point.toLocationEntity(rideId))
    }

    private fun checkpointIfDue() {
        val recorder = rideRecorder ?: return
        val elapsed = SystemClock.elapsedRealtime() - lastCheckpointMillis
        if (recorder.pendingCount >= CHECKPOINT_POINTS || elapsed >= CHECKPOINT_INTERVAL_MS) {
            checkpointRide()
        }
    }

    /** Saves progress so an interrupted ride loses seconds, not everything. */
    private fun checkpointRide() {
        val recorder = rideRecorder ?: return
        val ride = buildRideEntity(currentFormalRideId ?: return)
        lastCheckpointMillis = SystemClock.elapsedRealtime()
        lifecycleScope.launch {
            try {
                recorder.checkpoint(ride)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Checkpoint failed; points stay queued for the next one", e)
            }
        }
    }

    private fun buildRideEntity(rideId: String): BikeRideEntity {
        val endTime = System.currentTimeMillis()
        val distance = continuousDistanceMeters - formalRideSegmentStartOffsetDistanceMeters
        val duration = activeRideMillis()
        val avgSpeed = if (duration > 0 && distance > 0) (distance / (duration / 1000.0)) * 3.6 else 0.0
        val first = formalRideTrackPoints.firstOrNull()
        val last = formalRideTrackPoints.lastOrNull()

        return BikeRideEntity(
            rideId = rideId,
            startTime = formalRideSegmentStartTimeMillis,
            endTime = endTime,
            totalDistance = distance,
            averageSpeed = avgSpeed.toFloat(),
            maxSpeed = formalRideSegmentMaxSpeedKph.toFloat(),
            startLat = first?.lat ?: 0.0,
            startLng = first?.lng ?: 0.0,
            endLat = last?.lat ?: 0.0,
            endLng = last?.lng ?: 0.0,
            elevationGain = formalRideElevationGainMeters.toFloat(),
            elevationLoss = formalRideElevationLossMeters.toFloat(),
            caloriesBurned = formalRideCaloriesBurned.toInt(),
            isHealthDataSynced = false,
            weatherCondition = _rideInfo.value.bikeWeatherInfo?.conditionDescription
        )
    }

    /**
     * The types this app declares, minus `health` when no health permission is granted. Android
     * throws if a type is started without one, and heart rate is optional on the watch.
     */
    private fun permittedForegroundTypes(): Int {
        val declared = packageManager.getServiceInfo(ComponentName(this, javaClass), 0).foregroundServiceType
        val hasHealthPermission = listOf(
            Manifest.permission.BODY_SENSORS,
            Manifest.permission.ACTIVITY_RECOGNITION,
            "android.permission.health.READ_HEART_RATE"
        ).any { ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED }
        return if (hasHealthPermission) declared
        else declared and ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH.inv()
    }

    private fun stopAndFinalizeFormalRide() {
        val rideId = currentFormalRideId
        val recorder = rideRecorder
        if (_rideInfo.value.rideState != RideState.Riding || rideId == null || recorder == null) return

        Log.i(TAG, "Stopping Active Ride: $rideId")

        val rideEntity = buildRideEntity(rideId)
        val locEntities = formalRideTrackPoints.map { fix ->
            RideLocationEntity(
                rideId = rideId,
                timestamp = fix.timeMs,
                lat = fix.lat,
                lng = fix.lng,
                elevation = fix.altitude?.toFloat()
            )
        }
        // Later fixes and repeated taps on Stop no longer belong to this ride.
        currentFormalRideId = null
        rideRecorder = null

        lifecycleScope.launch {
            withContext(NonCancellable) {
                try {
                    recorder.finish(rideEntity)
                    // On the watch this sends the ride to the phone. On the phone it does nothing.
                    withContext(Dispatchers.IO) { syncEngine.syncCompletedRide(rideEntity, locEntities) }
                } catch (e: Exception) {
                    Log.e(TAG, "Final save failed; the last checkpoint will be recovered next launch", e)
                }
            }
            resetDashboardData()
        }
    }

    private fun resetDashboardData() {
        Log.i(TAG, "Resetting Dashboard to Zero (Passive Mode)")

        // 1. Zero out counters
        continuousSessionStartTimeMillis = System.currentTimeMillis()
        continuousDistanceMeters = 0f
        continuousCaloriesBurned = 0f
        continuousMaxSpeedKph = 0.0
        continuousElevationGainMeters = 0.0
        continuousElevationLossMeters = 0.0

        formalRideTrackPoints.clear()
        distanceTracker.reset()
        calorieCounter.reset()

        // 2. Stop Foreground / Release WakeLock
        stopForeground(STOP_FOREGROUND_REMOVE)
        notificationManager.cancel(BikeNotificationManager.NOTIFICATION_ID)
        wakeLock?.takeIf { it.isHeld }?.release()
        stopSelf()

        // 3. Reset StateFlow (But keep location/connection)
        val resetState = getInitialRideInfo().copy(
            rideState = RideState.NotStarted,
            location = _rideInfo.value.location,
            elevation = _rideInfo.value.elevation,
            isBikeConnected = _rideInfo.value.isBikeConnected,
            heartbeat = _rideInfo.value.heartbeat,
            ridePath = emptyList()
        )

        _rideInfo.value = resetState
        lifecycleScope.launch { bikeRepository.updateRideInfo(resetState) }

        // 4. Power Down the Tracking Engine entirely
        trackingEngine.stopRide()
    }

    // --- Helpers ---

    private fun formatDuration(millis: Long): String {
        val s = (millis / 1000) % 60
        val m = (millis / (1000 * 60)) % 60
        val h = (millis / (1000 * 60 * 60))
        return if (h > 0) String.format("%02d:%02d:%02d", h, m, s) else String.format("%02d:%02d", m, s)
    }

    // --- Demo Mode ---
    fun toggleDemoMode() {
        isDemoModeActive = !isDemoModeActive
        val current = _rideInfo.value
        _rideInfo.value = current.copy(
            isBikeConnected = isDemoModeActive,
            batteryLevel = if (isDemoModeActive) Random.nextInt(20, 90) else null
        )
    }

    companion object {
        const val TAG = "BikeForegroundService"
        private const val PKG_PREFIX = "com.zoewave.probase.ashbike.features.main.service."
        const val ACTION_START_RIDE = PKG_PREFIX + "action.START_RIDE"
        const val ACTION_PAUSE_RIDE = PKG_PREFIX + "action.PAUSE_RIDE"
        const val ACTION_RESUME_RIDE = PKG_PREFIX + "action.RESUME_RIDE"
        const val ACTION_STOP_RIDE = PKG_PREFIX + "action.STOP_RIDE"
        const val ACTION_RESET_DASHBOARD = PKG_PREFIX + "action.RESET_DASHBOARD"

        private const val CHECKPOINT_POINTS = 10
        private const val CHECKPOINT_INTERVAL_MS = 15_000L
        private const val DEFAULT_WEIGHT_KG = 70f
        private const val MIN_ALLOWED_GPS_INTERVAL_MS = 1000L

        private const val MIN_TIME_FOR_AVG_SPEED_SECONDS = 5

        fun getInitialRideInfo() = BikeRideInfo(
            location = null, currentSpeed = 0.0, averageSpeed = 0.0, maxSpeed = 0.0,
            currentTripDistance = 0f, totalTripDistance = null, remainingDistance = null,
            elevationGain = 0.0, elevationLoss = 0.0, caloriesBurned = 0,
            rideDuration = "00:00", settings = persistentMapOf(), heading = 0f,
            elevation = 0.0, isBikeConnected = false, batteryLevel = null, motorPower = null,
            rideState = RideState.NotStarted, bikeWeatherInfo = null, heartbeat = null,
            gpsUpdateIntervalMillis = 0L, ridePath = emptyList()
        )
    }
}

private fun LocationPoint.toLocationEntity(rideId: String) = RideLocationEntity(
    rideId = rideId,
    timestamp = timestamp,
    lat = latitude,
    lng = longitude,
    elevation = altitude
)
