package fr.android.geopeople.frontend.map

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import fr.android.geopeople.MainActivity
import fr.android.geopeople.R
import fr.android.geopeople.backend.data.CarteApi
import fr.android.geopeople.backend.data.Test
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.osmdroid.util.GeoPoint

/** État partagé entre [MapViewModel] et le service arrière-plan. */
object ProximityBackgroundState {
    @Volatile var cards: List<Test.CardPlacement> = emptyList()
    @Volatile var lastKnownLocation: GeoPoint? = null
    @Volatile var simulatedDistanceM: Double? = null
    @Volatile var lockedUntilByKey: Map<String, Long> = emptyMap()
    @Volatile var capturedCardKeys: Set<String> = emptySet()
    @Volatile var ownedPersonalityIds: Set<Int> = emptySet()
    @Volatile var feedbackPaused: Boolean = false

    fun sync(
        cards: List<Test.CardPlacement>,
        location: GeoPoint?,
        simulatedDistanceM: Double?,
        lockedUntilByKey: Map<String, Long> = this.lockedUntilByKey,
        capturedCardKeys: Set<String> = this.capturedCardKeys,
        ownedPersonalityIds: Set<Int> = this.ownedPersonalityIds,
        feedbackPaused: Boolean = this.feedbackPaused,
    ) {
        this.cards = cards
        this.lastKnownLocation = location
        this.simulatedDistanceM = simulatedDistanceM
        this.lockedUntilByKey = lockedUntilByKey
        this.capturedCardKeys = capturedCardKeys
        this.ownedPersonalityIds = ownedPersonalityIds
        this.feedbackPaused = feedbackPaused
    }
}

/**
 * Arrière-plan : notification permanente + alerte si une carte est à moins de 200 m.
 */
class ProximityBackgroundService : Service() {

    private lateinit var locationManager: LocationManager
    private val handler = Handler(Looper.getMainLooper())
    private var lastGpsLocation: GeoPoint? = null
    private var wasInProximityZone = false
    private var lastProximityAlertAt = 0L
    private var foregroundStatus = ""

    // Recuperation autonome des cartes depuis l'API quand l'app est en arriere-plan.
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var lastFetchLocation: GeoPoint? = null
    @Volatile private var isFetching = false

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            lastGpsLocation = GeoPoint(location.latitude, location.longitude)
            maybeRefreshCards(lastGpsLocation!!)
            evaluateProximity()
        }

        @Deprecated("Deprecated in Java")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
    }

    private val tickRunnable = object : Runnable {
        override fun run() {
            evaluateProximity()
            handler.postDelayed(this, TICK_INTERVAL_MS)
        }
    }

    override fun onCreate() {
        super.onCreate()
        locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        createNotificationChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!hasLocationPermission()) {
            stopSelf()
            return START_NOT_STICKY
        }
        foregroundStatus = getString(R.string.proximity_foreground_text)
        startForeground(NOTIFICATION_ID_FOREGROUND, buildForegroundNotification())
        startLocationUpdates()
        handler.post(tickRunnable)
        evaluateProximity()
        return START_STICKY
    }

    override fun onDestroy() {
        serviceScope.cancel()
        handler.removeCallbacks(tickRunnable)
        stopLocationUpdates()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    /**
     * Recupere les cartes proches depuis l'API si le joueur s'est suffisamment deplace.
     * Permet au service de rester a jour meme quand l'app est fermee.
     */
    private fun maybeRefreshCards(location: GeoPoint) {
        if (isFetching) return
        val hasApiCards = ProximityBackgroundState.cards.any { it.personName != Test.DEBUG_CARD_NAME }
        if (!MapCardFetch.shouldRefetch(lastFetchLocation, location, hasApiCards)) return
        isFetching = true
        serviceScope.launch {
            val apiCartes = CarteApi.fetchCartesProches(
                lat = location.latitude,
                lon = location.longitude,
                rayon = MapCardFetch.RADIUS_M,
            )
            if (apiCartes.isNotEmpty()) {
                val debugCards = ProximityBackgroundState.cards
                    .filter { it.personName == Test.DEBUG_CARD_NAME }
                ProximityBackgroundState.cards = MapCardFetch.mergeAfterFetch(
                    apiCartes = apiCartes,
                    previous = ProximityBackgroundState.cards,
                    debugCards = debugCards,
                    capturedCardKeys = ProximityBackgroundState.capturedCardKeys,
                )
                lastFetchLocation = location
            }
            isFetching = false
        }
    }

    private fun evaluateProximity() {
        if (ProximityBackgroundState.feedbackPaused) {
            wasInProximityZone = false
            return
        }
        val now = System.currentTimeMillis()
        val acquirable = ProximityRules.filterAcquirable(
            cards = ProximityBackgroundState.cards,
            lockedUntilByKey = ProximityBackgroundState.lockedUntilByKey,
            capturedCardKeys = ProximityBackgroundState.capturedCardKeys,
            ownedPersonalityIds = ProximityBackgroundState.ownedPersonalityIds,
            nowMs = now,
        )
        if (acquirable.isEmpty()) {
            wasInProximityZone = false
            updateForegroundStatus(getString(R.string.proximity_foreground_no_cards))
            return
        }

        val simulated = ProximityBackgroundState.simulatedDistanceM
        if (simulated != null) {
            val anchor = ProximityBackgroundState.lastKnownLocation ?: lastGpsLocation
            val nearest = anchor?.let { nearestCard(it, acquirable) }
                ?: NearestCardResult(simulated, acquirable.first())
            processDistance(simulated, nearest)
            return
        }

        val player = lastGpsLocation ?: ProximityBackgroundState.lastKnownLocation
        if (player == null) {
            updateForegroundStatus(getString(R.string.proximity_foreground_waiting_gps))
            return
        }

        val nearest = nearestCard(player, acquirable) ?: return
        processDistance(nearest.distanceM, nearest)
    }

    private fun processDistance(distanceM: Double, nearest: NearestCardResult) {
        if (!canPostNotifications()) {
            updateForegroundStatus(getString(R.string.proximity_foreground_need_notif_permission))
        } else if (distanceM > PROXIMITY_FEEDBACK_RADIUS_M) {
            updateForegroundStatus(
                getString(R.string.proximity_foreground_far, nearest.card.personName, distanceM.toInt())
            )
        } else {
            updateForegroundStatus(
                getString(R.string.proximity_foreground_near, nearest.card.personName, distanceM.toInt())
            )
        }

        if (distanceM <= PROXIMITY_FEEDBACK_RADIUS_M) {
            val now = System.currentTimeMillis()
            val shouldAlert = !wasInProximityZone ||
                    (now - lastProximityAlertAt >= PROXIMITY_ALERT_COOLDOWN_MS)
            if (shouldAlert && canPostNotifications()) {
                showProximityNotification(nearest, distanceM)
                lastProximityAlertAt = now
            }
            wasInProximityZone = true
        } else {
            wasInProximityZone = false
        }
    }

    private fun updateForegroundStatus(status: String) {
        if (status == foregroundStatus) return
        foregroundStatus = status
        getSystemService(NotificationManager::class.java)
            .notify(NOTIFICATION_ID_FOREGROUND, buildForegroundNotification())
    }

    private fun startLocationUpdates() {
        if (!hasLocationPermission()) return
        locationManager.getProviders(true).forEach { provider ->
            try {
                locationManager.requestLocationUpdates(
                    provider, LOCATION_UPDATE_INTERVAL_MS, LOCATION_MIN_DISTANCE_M, locationListener
                )
            } catch (_: IllegalArgumentException) {
            }
        }
        listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER,
        ).forEach { provider ->
            locationManager.getLastKnownLocation(provider)?.let {
                lastGpsLocation = GeoPoint(it.latitude, it.longitude)
            }
        }
    }

    private fun stopLocationUpdates() {
        if (!hasLocationPermission()) return
        locationManager.removeUpdates(locationListener)
    }

    private fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java)
        NotificationChannel(
            CHANNEL_FOREGROUND,
            getString(R.string.proximity_channel_foreground_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = getString(R.string.proximity_channel_foreground_desc)
            manager.createNotificationChannel(this)
        }
        NotificationChannel(
            CHANNEL_ALERTS,
            getString(R.string.proximity_channel_alerts_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = getString(R.string.proximity_channel_alerts_desc)
            enableVibration(true)
            manager.createNotificationChannel(this)
        }
    }

    private fun buildForegroundNotification(): Notification {
        val pendingIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_FOREGROUND)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(getString(R.string.proximity_foreground_title))
            .setContentText(foregroundStatus)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(pendingIntent)
            .build()
    }

    private fun showProximityNotification(result: NearestCardResult, distanceM: Double) {
        val pendingIntent = PendingIntent.getActivity(
            this, 1, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(this, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(getString(R.string.proximity_alert_title))
            .setContentText(
                getString(R.string.proximity_alert_text, result.card.personName, distanceM.toInt())
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()
        getSystemService(NotificationManager::class.java)
            .notify(NOTIFICATION_ID_PROXIMITY, notification)
    }

    private fun canPostNotifications(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
    }

    companion object {
        private const val CHANNEL_FOREGROUND = "proximity_foreground"
        private const val CHANNEL_ALERTS = "proximity_alerts"
        private const val NOTIFICATION_ID_FOREGROUND = 1001
        private const val NOTIFICATION_ID_PROXIMITY = 1002
        private const val LOCATION_UPDATE_INTERVAL_MS = 3_000L
        private const val LOCATION_MIN_DISTANCE_M = 1f
        private const val TICK_INTERVAL_MS = 2_000L
        private const val PROXIMITY_ALERT_COOLDOWN_MS = 60_000L
        fun start(context: Context) {
            val intent = Intent(context, ProximityBackgroundService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, ProximityBackgroundService::class.java))
        }
    }
}