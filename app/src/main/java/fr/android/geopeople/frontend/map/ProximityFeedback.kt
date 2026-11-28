package fr.android.geopeople.frontend.map

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import fr.android.geopeople.backend.data.Test
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import org.osmdroid.util.GeoPoint

/** Zone active : de 0 à 200 m — bleu pastel à l'entrée, orange à 100 m, rouge à 50 m. */
const val PROXIMITY_FEEDBACK_RADIUS_M = 200.0

private const val DISTANCE_ORANGE_M = 100.0
private const val DISTANCE_RED_M = 50.0
private const val AUTO_APPROACH_STEP_M = 25.0
private const val AUTO_APPROACH_DELAY_MS = 1_500L
private val FALLBACK_LOCATION = 48.8544 to 2.6024

private val COLOR_FAR = Color(0xFF90CAF9)
private val COLOR_MID = Color(0xFFFFCC80)
private val COLOR_NEAR = Color(0xFFEF9A9A)

data class NearestCardResult(
    val distanceM: Double,
    val card: Test.CardPlacement,
)

fun nearestCard(location: GeoPoint, cards: List<Test.CardPlacement>): NearestCardResult? {
    if (cards.isEmpty()) return null
    var minDistance = Double.MAX_VALUE
    var nearest = cards.first()
    cards.forEach { card ->
        val distance = location.distanceToAsDouble(GeoPoint(card.latitude, card.longitude))
        if (distance < minDistance) {
            minDistance = distance
            nearest = card
        }
    }
    return NearestCardResult(minDistance, nearest)
}

// --- Barre + son + vibreur ---

private fun proximityFactor(distanceM: Double): Double =
    (1.0 - distanceM / PROXIMITY_FEEDBACK_RADIUS_M).coerceIn(0.0, 1.0)

private fun pulseIntervalMs(distanceM: Double): Long {
    val urgency = proximityFactor(distanceM)
    return (1_400 - urgency * 1_200).toLong().coerceIn(200L, 1_400L)
}

@Composable
fun ProximityFeedback(
    distanceM: Double?,
    enabled: Boolean,
) {
    val context = LocalContext.current
    val engine = remember { ProximityAlertEngine(context.applicationContext) }
    val latestDistance by rememberUpdatedState(distanceM)
    val latestEnabled by rememberUpdatedState(enabled)

    DisposableEffect(engine) {
        onDispose { engine.stop() }
    }

    LaunchedEffect(enabled) {
        if (!enabled) {
            engine.stop()
            return@LaunchedEffect
        }
        while (isActive) {
            if (!latestEnabled) break
            val d = latestDistance
            if (d == null || d > PROXIMITY_FEEDBACK_RADIUS_M) {
                engine.stop()
                delay(300)
                continue
            }
            engine.pulse(d)
            delay(pulseIntervalMs(d))
        }
        engine.stop()
    }

    if (enabled && distanceM != null && distanceM <= PROXIMITY_FEEDBACK_RADIUS_M) {
        ProximityBar(distanceM = distanceM)
    }
}

private class ProximityAlertEngine(private val appContext: Context) {
    private val vibrator = getVibrator(appContext)
    private var toneGenerator: ToneGenerator? = null

    fun pulse(distanceM: Double) {
        if (ContextCompat.checkSelfPermission(appContext, Manifest.permission.VIBRATE)
            == PackageManager.PERMISSION_GRANTED
        ) {
            vibrator?.takeIf { it.hasVibrator() }?.let { v ->
                val factor = proximityFactor(distanceM)
                val durationMs = (80 + factor * 200).toLong()
                val amplitude = (80 + factor * 120).toInt().coerceIn(1, 255)
                vibrate(v, durationMs, amplitude)
            }
        }
        playBeep(proximityFactor(distanceM))
    }

    fun stop() {
        vibrator?.cancel()
        toneGenerator?.let {
            try {
                it.stopTone()
                it.release()
            } catch (_: Exception) {
            }
        }
        toneGenerator = null
    }

    private fun playBeep(factor: Double) {
        toneGenerator?.let {
            try {
                it.stopTone()
                it.release()
            } catch (_: Exception) {
            }
        }
        toneGenerator = null
        try {
            val audio = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val stream = when {
                audio.getStreamVolume(AudioManager.STREAM_NOTIFICATION) > 0 ->
                    AudioManager.STREAM_NOTIFICATION
                audio.getStreamVolume(AudioManager.STREAM_MUSIC) > 0 ->
                    AudioManager.STREAM_MUSIC
                else -> AudioManager.STREAM_ALARM
            }
            val volume = (50 + factor * 40).toInt().coerceIn(1, 100)
            val durationMs = (80 + factor * 120).toInt()
            val tone = if (factor >= 0.7) ToneGenerator.TONE_PROP_BEEP2 else ToneGenerator.TONE_PROP_BEEP
            toneGenerator = ToneGenerator(stream, volume).also {
                it.startTone(tone, durationMs)
            }
        } catch (_: Exception) {
            toneGenerator = null
        }
    }
}

@Composable
private fun ProximityBar(distanceM: Double) {
    val targetColor = when {
        distanceM <= DISTANCE_RED_M -> COLOR_NEAR
        distanceM <= DISTANCE_ORANGE_M -> COLOR_MID
        else -> COLOR_FAR
    }
    val color by animateColorAsState(targetColor, tween(500), label = "proximityColor")
    val progress by animateFloatAsState(
        targetValue = ((PROXIMITY_FEEDBACK_RADIUS_M - distanceM) / PROXIMITY_FEEDBACK_RADIUS_M)
            .coerceIn(0.0, 1.0).toFloat(),
        tween(500),
        label = "proximityProgress",
    )
    Box(Modifier.fillMaxWidth().height(10.dp).background(Color(0x99000000))) {
        Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(color))
    }
}

private fun getVibrator(context: Context): Vibrator? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

private fun vibrate(vibrator: Vibrator, durationMs: Long, amplitude: Int) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
    } else {
        @Suppress("DEPRECATION")
        vibrator.vibrate(durationMs)
    }
}

// --- GPS (écran carte) ---

class PlayerLocationTracker(
    private val context: Context,
    private val onLocation: (GeoPoint) -> Unit,
) {
    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    private val listener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            onLocation(GeoPoint(location.latitude, location.longitude))
        }
        @Deprecated("Deprecated in Java")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
    }

    @SuppressLint("MissingPermission")
    fun start() {
        if (!hasPermission()) return
        stop()
        locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            ?: locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            ?: locationManager.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
            ?.let { onLocation(GeoPoint(it.latitude, it.longitude)) }
        locationManager.getProviders(true).forEach { provider ->
            try {
                locationManager.requestLocationUpdates(provider, 1000L, 1f, listener)
            } catch (_: IllegalArgumentException) { }
        }
    }

    fun stop() {
        if (!hasPermission()) return
        locationManager.removeUpdates(listener)
    }

    private fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
}

// --- Panneau de test (build debug) ---

@Composable
fun MapProximityTestPanel(
    playerLat: Double?,
    playerLng: Double?,
    simulatedDistanceM: Double?,
    onSimulatedDistanceChange: (Double?) -> Unit,
    onAddTestCard: (lat: Double, lng: Double) -> Unit,
    onRemoveTestCard: () -> Unit,
    onDebugCapture: () -> Unit,
    onDebugRelease: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val visible = remember(context) {
        (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    }
    var expanded by remember { mutableStateOf(false) }
    var autoApproach by remember { mutableStateOf(false) }
    if (!visible) return

    LaunchedEffect(simulatedDistanceM) {
        if (simulatedDistanceM == null) autoApproach = false
    }
    LaunchedEffect(autoApproach, simulatedDistanceM) {
        if (!autoApproach || simulatedDistanceM == null) return@LaunchedEffect
        delay(AUTO_APPROACH_DELAY_MS)
        val next = (simulatedDistanceM - AUTO_APPROACH_STEP_M).coerceAtLeast(0.0)
        onSimulatedDistanceChange(next)
        if (next <= 0.0) autoApproach = false
    }

    val isSimulating = simulatedDistanceM != null
    val displayDistance = simulatedDistanceM ?: 0.0
    val zoneColor = proximityZoneColor(displayDistance.takeIf { isSimulating })

    fun startSimulation(initialDistance: Double = PROXIMITY_FEEDBACK_RADIUS_M) {
        autoApproach = false
        val lat = playerLat ?: FALLBACK_LOCATION.first
        val lng = playerLng ?: FALLBACK_LOCATION.second
        onAddTestCard(lat, lng)
        onSimulatedDistanceChange(initialDistance)
        expanded = true
    }

    fun stopSimulation() {
        autoApproach = false
        onSimulatedDistanceChange(null)
        onRemoveTestCard()
    }

    if (!expanded) {
        FilledTonalIconButton(
            onClick = { expanded = true },
            modifier = modifier.size(40.dp),
        ) {
            Icon(Icons.Default.Science, contentDescription = "Test proximité", modifier = Modifier.size(20.dp))
        }
        return
    }

    Card(
        modifier = modifier.width(188.dp),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Test", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                IconButton(onClick = { expanded = false }, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Réduire", modifier = Modifier.size(14.dp))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = when {
                        autoApproach -> "${displayDistance.toInt()} m · auto"
                        isSimulating -> "${displayDistance.toInt()} m"
                        else -> "GPS"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isSimulating) zoneColor else MaterialTheme.colorScheme.onSurface,
                    fontSize = 16.sp,
                )
                ProximityZoneIndicator(
                    distanceM = if (isSimulating) displayDistance else null,
                    modifier = Modifier.width(36.dp).height(4.dp),
                )
            }

            if (isSimulating && !autoApproach) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    IconButton(
                        onClick = { onSimulatedDistanceChange((displayDistance - 25.0).coerceAtLeast(0.0)) },
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "−25 m", modifier = Modifier.size(14.dp))
                    }
                    Slider(
                        value = displayDistance.toFloat(),
                        onValueChange = { onSimulatedDistanceChange(it.toDouble()) },
                        valueRange = 0f..PROXIMITY_FEEDBACK_RADIUS_M.toFloat(),
                        modifier = Modifier.weight(1f).height(20.dp),
                        colors = SliderDefaults.colors(thumbColor = zoneColor, activeTrackColor = zoneColor),
                    )
                    IconButton(
                        onClick = {
                            onSimulatedDistanceChange(
                                (displayDistance + 25.0).coerceAtMost(PROXIMITY_FEEDBACK_RADIUS_M),
                            )
                        },
                        modifier = Modifier.size(28.dp),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "+25 m", modifier = Modifier.size(14.dp))
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                OutlinedButton(
                    onClick = onDebugCapture,
                    modifier = Modifier.weight(1f).height(32.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp),
                ) {
                    Text("Capturer", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = onDebugRelease,
                    modifier = Modifier.weight(1f).height(32.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp),
                ) {
                    Text("Libérer", style = MaterialTheme.typography.labelSmall)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (!isSimulating) {
                    FilledTonalButton(
                        onClick = { startSimulation() },
                        modifier = Modifier.weight(1f).height(32.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(2.dp))
                        Text("Simuler", style = MaterialTheme.typography.labelSmall)
                    }
                } else {
                    FilledTonalButton(
                        onClick = { autoApproach = !autoApproach },
                        modifier = Modifier.weight(1f).height(32.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp),
                    ) {
                        Text(if (autoApproach) "Pause" else "Auto", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = { stopSimulation() },
                        modifier = Modifier.weight(1f).height(32.dp),
                        contentPadding = PaddingValues(horizontal = 6.dp),
                    ) {
                        Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(2.dp))
                        Text("GPS", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProximityZoneIndicator(
    distanceM: Double?,
    modifier: Modifier = Modifier,
) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(2.dp))
            .background(trackColor),
    ) {
        if (distanceM != null) {
            val fraction = (distanceM / PROXIMITY_FEEDBACK_RADIUS_M).coerceIn(0.0, 1.0)
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction.toFloat())
                    .clip(RoundedCornerShape(2.dp))
                    .background(proximityZoneColor(distanceM)),
            )
        }
    }
}

private fun proximityZoneColor(distanceM: Double?): Color = when {
    distanceM == null -> Color.Gray
    distanceM > DISTANCE_ORANGE_M -> COLOR_FAR
    distanceM > DISTANCE_RED_M -> COLOR_MID
    else -> COLOR_NEAR
}

fun addProximityTestCard(
    placements: List<Test.CardPlacement>,
    playerLat: Double,
    playerLng: Double,
): List<Test.CardPlacement> {
    val withoutOld = placements.filter { it.personName != Test.DEBUG_CARD_NAME }
    return withoutOld + Test.debugCardNearPlayer(playerLat, playerLng)
}

fun removeProximityTestCard(placements: List<Test.CardPlacement>): List<Test.CardPlacement> =
    placements.filter { it.personName != Test.DEBUG_CARD_NAME }
