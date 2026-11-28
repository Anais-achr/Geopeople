package fr.android.geopeople.frontend.map

import android.annotation.SuppressLint
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import fr.android.geopeople.backend.data.CarteApi
import kotlinx.coroutines.delay
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView

@SuppressLint("ClickableViewAccessibility")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(
    onNavigateToMinigame: () -> Unit,
    onNavigateToCard: (String) -> Unit,
    onNavigateToInventory: () -> Unit,
    onNavigateToCollections: () -> Unit,
    viewModel: MapViewModel = viewModel(),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val cardMarkers by viewModel.mapMarkers.collectAsState()
    val playerLocation by viewModel.playerLocation.collectAsState()
    val simulatedDistanceM by viewModel.simulatedDistanceM.collectAsState()
    val proximityDistance by viewModel.proximityDistance.collectAsState()
    val proximityPaused by viewModel.proximityFeedbackPaused.collectAsState()

    var mapViewRef by remember { mutableStateOf<MapView?>(null) }
    var mapScreenVisible by remember { mutableStateOf(false) }
    var hasInitialCenter by remember { mutableStateOf(false) }
    var showInventoryPopup by remember { mutableStateOf(false) }
    var inventoryCards by remember { mutableStateOf(emptyList<fr.android.geopeople.frontend.map.cards.PersonalityCard>()) }
    var inventoryLoading by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.navigateToMinigame.collect {
            onNavigateToMinigame()
        }
    }

    LaunchedEffect(Unit) {
        if (!CarteApi.estConnecte()) return@LaunchedEffect
        try {
            InventoryStore.loadMergedFromServer()
        } catch (_: Exception) {
            // inventaire serveur indisponible : on garde l'état local
        }
    }

    LaunchedEffect(showInventoryPopup) {
        if (!showInventoryPopup) return@LaunchedEffect
        inventoryLoading = true
        inventoryCards = InventoryStore.loadMergedFromServer()
        inventoryLoading = false
    }

    LaunchedEffect(playerLocation, mapViewRef) {
        val location = playerLocation
        val map = mapViewRef
        if (!hasInitialCenter && location != null && map != null) {
            map.applyKnownPlayerLocation(location)
            hasInitialCenter = true
        }
    }

    DisposableEffect(lifecycleOwner) {
        mapScreenVisible = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        val tracker = PlayerLocationTracker(context) { viewModel.updatePlayerLocation(it) }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    mapScreenVisible = true
                    tracker.start()
                }
                Lifecycle.Event.ON_PAUSE -> {
                    mapScreenVisible = false
                    tracker.stop()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            mapScreenVisible = false
            lifecycleOwner.lifecycle.removeObserver(observer)
            tracker.stop()
        }
    }

    LaunchedEffect(cardMarkers, mapViewRef, hasInitialCenter) {
        val map = mapViewRef ?: return@LaunchedEffect
        map.syncCardMarkers(cardMarkers, onNavigateToCard)
        if (!hasInitialCenter) {
            playerLocation?.let {
                map.applyKnownPlayerLocation(it)
                hasInitialCenter = true
            }
        }
    }

    LaunchedEffect(mapViewRef) {
        while (true) {
            mapViewRef?.readPlayerLocation()?.let { viewModel.updatePlayerLocation(it) }
            delay(1_000)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { ctx -> createConfiguredMapView(ctx).also { mapViewRef = it } },
            update = { mapView ->
                mapViewRef = mapView
                mapView.syncCardMarkers(cardMarkers, onNavigateToCard)
                mapView.readPlayerLocation()?.let { viewModel.updatePlayerLocation(it) }
                mapView.onResume()
            },
            modifier = Modifier.fillMaxSize(),
        )

        MapProximityTestPanel(
            playerLat = playerLocation?.latitude,
            playerLng = playerLocation?.longitude,
            simulatedDistanceM = simulatedDistanceM,
            onSimulatedDistanceChange = { viewModel.setSimulatedDistance(it) },
            onAddTestCard = { lat, lng ->
                viewModel.addTestCard(lat, lng)
                mapViewRef?.controller?.setCenter(GeoPoint(lat, lng))
            },
            onRemoveTestCard = { viewModel.removeTestCard() },
            onDebugCapture = { viewModel.debugCaptureNearestAcquirableCard() },
            onDebugRelease = { viewModel.debugReleaseNearestCapturedCard() },
            modifier = Modifier.align(Alignment.TopStart).statusBarsPadding().padding(12.dp),
        )

        if (mapScreenVisible && !proximityPaused) {
            Box(
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                ProximityFeedback(
                    distanceM = proximityDistance,
                    enabled = true,
                )
            }
        }

        SmallFloatingActionButton(
            onClick = { showInventoryPopup = true },
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .navigationBarsPadding()
                .padding(start = 16.dp, bottom = 16.dp),
        ) {
            Icon(Icons.Default.Collections, contentDescription = "Inventaire")
        }

        FloatingActionButton(
            onClick = { playerLocation?.let { mapViewRef?.controller?.animateTo(it) } },
            containerColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(16.dp),
        ) {
            Icon(Icons.Default.Place, contentDescription = "Recenter")
        }

        InventoryPopup(
            visible = showInventoryPopup,
            cards = inventoryCards,
            isLoading = inventoryLoading,
            onDismiss = { showInventoryPopup = false },
            onViewAll = onNavigateToInventory,
            onViewCollections = {
                showInventoryPopup = false
                onNavigateToCollections()
            },
            onCardClick = { card -> onNavigateToCard(card.personalityInfo.name) },
        )
    }
}
