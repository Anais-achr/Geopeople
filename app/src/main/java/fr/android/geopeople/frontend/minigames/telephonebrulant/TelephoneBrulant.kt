package fr.android.geopeople.frontend.minigames.telephonebrulant

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun TelephoneBrulantScreen(
    capturePersonName: String? = null,
    onResult: (won: Boolean) -> Unit = {},
    onExit: () -> Unit = {},
) {
    val context = LocalContext.current
    val viewModel: GameViewModel = viewModel()
    var resultHandled by remember { mutableStateOf(false) }

    val shakeDetector = remember {
        ShakeDetector(context) { x, y, z ->
            viewModel.onShake(x, y, z)
        }
    }

    DisposableEffect(Unit) {
        shakeDetector.start()
        onDispose {
            shakeDetector.stop()
            if (!resultHandled) onExit()
        }
    }

    GameScreen(
        viewModel = viewModel,
        capturePersonName = capturePersonName,
        onCollectReward = {
            if (resultHandled) return@GameScreen
            resultHandled = true
            onResult(true)
        },
        onGiveUp = {
            if (resultHandled) return@GameScreen
            resultHandled = true
            onResult(false)
        },
    )
}
