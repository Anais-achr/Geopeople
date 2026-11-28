package fr.android.geopeople.frontend.minigames.memory

import android.os.SystemClock
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlinx.coroutines.delay

@Composable
fun Chronometer(
    startedAtMs: Long,
    modifier: Modifier = Modifier
) {
    var elapsedMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(startedAtMs) {
        while (true) {
            elapsedMs = if (startedAtMs == 0L) 0L
            else SystemClock.elapsedRealtime() - startedAtMs
            delay(100L)
        }
    }
    val seconds = elapsedMs / 1000
    val millis = (elapsedMs % 1000) / 100
    Text(
        text = "Choronomètre : %d.%ds".format(seconds, millis),
        style = MaterialTheme.typography.titleMedium,
        modifier = modifier
    )
}