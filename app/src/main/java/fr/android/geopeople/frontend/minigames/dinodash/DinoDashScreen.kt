package fr.android.geopeople.frontend.minigames.dinodash

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay

private const val TARGET_STEPS = 20
private const val ROUND_SECONDS = 10

/**
 * Mini-jeu DinoDash : faut faire assez de pas (capteur podometre) avant la fin du chrono.
 * onResult(true) = gagne (on recupere la carte), onResult(false) = perdu.
 * onExit est appele quand on quitte l'ecran.
 */
@Composable
fun DinoDashScreen(
    onResult: (won: Boolean) -> Unit = {},
    onExit: () -> Unit = {},
) {
    val context = LocalContext.current

    var gameState by remember { mutableStateOf(GameState.IDLE) }
    var timeLeft by remember { mutableIntStateOf(ROUND_SECONDS) }
    var steps by remember { mutableIntStateOf(0) }
    var permissionDenied by remember { mutableStateOf(false) }
    var stepBaseline by remember { mutableIntStateOf(-1) }
    var resultHandled by remember { mutableStateOf(false) }

    val sensorManager = remember {
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    }
    val stepSensor = remember {
        sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
            ?: sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)
    }

    // Ecoute du capteur tant que l'ecran est affiche
    DisposableEffect(Unit) {
        if (stepSensor == null) {
            permissionDenied = true
        }
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                if (gameState != GameState.RUNNING || event == null) return
                when (event.sensor.type) {
                    Sensor.TYPE_STEP_COUNTER -> {
                        val total = event.values[0].toInt()
                        if (stepBaseline < 0) stepBaseline = total
                        steps = (total - stepBaseline).coerceAtLeast(0)
                    }
                    Sensor.TYPE_STEP_DETECTOR -> {
                        steps += 1
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        stepSensor?.let {
            sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI)
        }
        onDispose {
            sensorManager.unregisterListener(listener)
            if (!resultHandled) onExit()
        }
    }

    fun startRound() {
        timeLeft = ROUND_SECONDS
        steps = 0
        stepBaseline = -1
        gameState = GameState.RUNNING
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDenied = false
            startRound()
        } else {
            permissionDenied = true
        }
    }

    fun checkPermissionAndStart() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            startRound()
            return
        }
        val accordee = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACTIVITY_RECOGNITION
        ) == PackageManager.PERMISSION_GRANTED
        if (accordee) {
            startRound()
        } else {
            permissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
        }
    }

    // Chrono : a la fin, on gagne si on a fait assez de pas
    LaunchedEffect(gameState) {
        if (gameState != GameState.RUNNING) return@LaunchedEffect
        while (timeLeft > 0) {
            delay(1000)
            timeLeft--
        }
        gameState = if (steps >= TARGET_STEPS) GameState.WIN else GameState.LOSE
    }

    LaunchedEffect(gameState) {
        if (resultHandled) return@LaunchedEffect
        when (gameState) {
            GameState.WIN -> {
                resultHandled = true
                delay(1_500)
                onResult(true)
            }
            GameState.LOSE -> {
                resultHandled = true
                delay(2_000)
                onResult(false)
            }
            else -> Unit
        }
    }

    DinoDashContent(
        gameState = gameState,
        timeLeft = timeLeft,
        steps = steps,
        targetSteps = TARGET_STEPS,
        permissionDenied = permissionDenied,
        onStartClicked = { checkPermissionAndStart() },
    )
}
