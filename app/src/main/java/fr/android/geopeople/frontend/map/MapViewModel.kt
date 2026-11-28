package fr.android.geopeople.frontend.map

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fr.android.geopeople.backend.data.CarteApi
import fr.android.geopeople.backend.data.Test
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.osmdroid.util.GeoPoint
import kotlin.random.Random

private const val TAG = "MapViewModel"
private const val MINIGAME_TRIGGER_DISTANCE_M = 50.0
private const val PROXIMITY_RESUME_COOLDOWN_MS = 2_000L
private const val MINIGAME_WIN_COOLDOWN_MS = 8_000L
private const val APPROX_DISPLAY_OFFSET_DEG = 0.0015
private const val ACQUISITION_LOCK_BASE_MS = 30_000L
private const val ACQUISITION_LOCK_MAX_MS = 10 * 60_000L

class MapViewModel : ViewModel() {

    private val _cardPlacements = MutableStateFlow<List<Test.CardPlacement>>(emptyList())

    private val _isLoadingCards = MutableStateFlow(false)
    val isLoadingCards: StateFlow<Boolean> = _isLoadingCards.asStateFlow()

    private val _playerLocation = MutableStateFlow<GeoPoint?>(null)
    val playerLocation: StateFlow<GeoPoint?> = _playerLocation.asStateFlow()

    private val _lockedUntilMs = MutableStateFlow<Map<String, Long>>(emptyMap())

    val mapMarkers: StateFlow<List<MapCardMarker>> = combine(
        _cardPlacements,
        InventoryStore.cards,
        _lockedUntilMs,
        _playerLocation,
    ) { cards, owned, locks, _ ->
        val now = System.currentTimeMillis()
        val ownedPersonalityIds = owned.map { it.personalityInfo.id }.toSet()
        cards.map { card ->
            val key = ProximityRules.cardKey(card)
            val state = when {
                card.idPersonnage.toInt() in ownedPersonalityIds || key in capturedCardKeys ->
                    CardMapState.CAPTURED
                (locks[key] ?: 0L) > now -> CardMapState.LOCKED
                else -> CardMapState.ACQUIRABLE
            }
            val (lat, lng) = approximateDisplayPosition(card)
            MapCardMarker(card = card, displayLat = lat, displayLng = lng, state = state)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private var lastFetchLocation: GeoPoint? = null
    private var isFetching = false

    private val _gpsNearestDistance = MutableStateFlow<Double?>(null)

    private val _simulatedDistanceM = MutableStateFlow<Double?>(null)
    val simulatedDistanceM: StateFlow<Double?> = _simulatedDistanceM.asStateFlow()

    private val _proximityFeedbackPaused = MutableStateFlow(false)
    val proximityFeedbackPaused: StateFlow<Boolean> = _proximityFeedbackPaused.asStateFlow()
    private val _proximityActive = MutableStateFlow(false)

    val proximityDistance: StateFlow<Double?> = combine(
        _simulatedDistanceM,
        _gpsNearestDistance,
        _proximityFeedbackPaused,
        _proximityActive,
    ) { simulated, gps, paused, active ->
        if (paused || !active) null else simulated ?: gps
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _navigateToMinigame = Channel<Unit>(Channel.CONFLATED)
    val navigateToMinigame = _navigateToMinigame.receiveAsFlow()

    private var minigameTriggered = false
    private var isGameStarted = false
    private var pendingCaptureCard: Test.CardPlacement? = null
    fun pendingCapturePersonName(): String? =
        pendingCaptureCard?.personName?.takeIf { it != Test.DEBUG_CARD_NAME }
    private var minigameCooldownUntilMs = 0L
    private var proximityResumeJob: Job? = null
    private val failedAttempts = mutableMapOf<String, Int>()
    private val capturedCardKeys = mutableSetOf<String>()

    init {
        viewModelScope.launch {
            combine(_playerLocation, _cardPlacements, _simulatedDistanceM) { location, cards, simulated ->
                Triple(location, cards, simulated)
            }.collect { (location, cards, simulated) ->
                syncProximityBackgroundState(cards, location, simulated)
                updateProximity(location, cards, simulated)
            }
        }
    }

    fun prepareInitialCards() {
        _playerLocation.value?.let { fetchCards(it) }
    }

    fun updatePlayerLocation(location: GeoPoint) {
        _playerLocation.value = location
        ProximityBackgroundState.lastKnownLocation = location
        if (!isGameStarted && _cardPlacements.value.isEmpty()) {
            fetchCards(location)
        } else if (isGameStarted) {
            maybeRefetchCards(location)
        }
    }

    fun startGame() {
        if (isGameStarted) return
        isGameStarted = true
        if (_cardPlacements.value.isEmpty()) {
            lastFetchLocation = null
            _playerLocation.value?.let { fetchCards(it) }
        }
        logCards("Partie demarree avec ${_cardPlacements.value.size} carte(s)")
    }

    private fun fetchCards(location: GeoPoint) {
        if (isFetching) return
        val hasApiCards = _cardPlacements.value.any { it.personName != Test.DEBUG_CARD_NAME }
        if (!MapCardFetch.shouldRefetch(lastFetchLocation, location, hasApiCards)) return

        isFetching = true
        _isLoadingCards.value = true
        logCards("Fetch cartes autour de (${location.latitude}, ${location.longitude})")

        viewModelScope.launch {
            try {
                val apiCartes = withContext(Dispatchers.IO) {
                    CarteApi.fetchCartesProches(
                        lat = location.latitude,
                        lon = location.longitude,
                        rayon = MapCardFetch.RADIUS_M,
                    )
                }
                if (apiCartes.isNotEmpty()) {
                    lastFetchLocation = location
                }
                val debugCards = _cardPlacements.value.filter { it.personName == Test.DEBUG_CARD_NAME }
                val placements = MapCardFetch.mergeAfterFetch(
                    apiCartes = apiCartes,
                    previous = _cardPlacements.value,
                    debugCards = debugCards,
                    capturedCardKeys = capturedCardKeys,
                )
                _cardPlacements.value = placements
                logCards("${apiCartes.size} API + ${debugCards.size} debug = ${placements.size} carte(s)")
            } finally {
                isFetching = false
                _isLoadingCards.value = false
            }
        }
    }

    fun forceRefreshCards() {
        lastFetchLocation = null
        _playerLocation.value?.let { fetchCards(it) }
    }

    private fun maybeRefetchCards(location: GeoPoint) {
        if (!isGameStarted || isFetching) return
        fetchCards(location)
    }

    fun setSimulatedDistance(distanceM: Double?) {
        _simulatedDistanceM.value = distanceM
        ProximityBackgroundState.simulatedDistanceM = distanceM
    }

    fun addTestCard(playerLat: Double, playerLng: Double) {
        _cardPlacements.update { cards ->
            addProximityTestCard(cards, playerLat, playerLng)
        }
        syncProximityBackgroundState(_cardPlacements.value, _playerLocation.value, _simulatedDistanceM.value)
    }

    fun removeTestCard() {
        _cardPlacements.update { cards ->
            removeProximityTestCard(cards)
        }
        syncProximityBackgroundState(_cardPlacements.value, _playerLocation.value, _simulatedDistanceM.value)
    }

    private fun isDebugModeActive(): Boolean =
        _simulatedDistanceM.value != null ||
            _cardPlacements.value.any { it.personName == Test.DEBUG_CARD_NAME }

    /** Coupe la simulation et retire la carte de test (ex. après échec / abandon du mini-jeu). */
    private fun resetDebugMode() {
        if (!isDebugModeActive()) return
        setSimulatedDistance(null)
        removeTestCard()
        val debugKey = "carte:${Test.DEBUG_CARTE_ID}"
        failedAttempts.remove(debugKey)
        _lockedUntilMs.update { it - debugKey }
    }

    /**
     * Coordonnées envoyées à l'API de capture.
     * En mode debug (distance simulée), le GPS réel est souvent loin de la carte :
     * on utilise la position de la carte, comme pour le bouton debug de capture.
     */
    private fun captureCoordinatesFor(
        card: Test.CardPlacement,
        wasSimulating: Boolean,
    ): Pair<Double, Double> {
        if (wasSimulating || card.carteId <= 0L) {
            return card.latitude to card.longitude
        }
        val location = _playerLocation.value
        return if (location != null) {
            location.latitude to location.longitude
        } else {
            card.latitude to card.longitude
        }
    }

    fun debugCaptureNearestAcquirableCard(): Boolean {
        val now = System.currentTimeMillis()
        val acquirable = _cardPlacements.value.filter { isAcquirable(it, now) }
        if (acquirable.isEmpty()) return false

        val player = _playerLocation.value
        val card = if (player != null) {
            nearestCard(player, acquirable)?.card
        } else {
            acquirable.firstOrNull()
        } ?: return false

        debugCaptureCard(card)
        return true
    }

    private fun debugCaptureCard(card: Test.CardPlacement) {
        val captureKey = ProximityRules.cardKey(card)
        if (card.carteId <= 0L) {
            capturedCardKeys.add(captureKey)
            failedAttempts.remove(captureKey)
            _lockedUntilMs.update { it - captureKey }
            InventoryStore.add(card.toPersonalityCard())
            ensureCardOnMap(card)
            minigameCooldownUntilMs = System.currentTimeMillis() + MINIGAME_WIN_COOLDOWN_MS
            syncProximityBackgroundState(_cardPlacements.value, _playerLocation.value, _simulatedDistanceM.value)
            logCards("Debug : carte capturee (${card.personName})")
            return
        }

        viewModelScope.launch {
            val ok = CarteApi.captureCarte(card.carteId, card.latitude, card.longitude)
            if (ok) {
                capturedCardKeys.add(captureKey)
                failedAttempts.remove(captureKey)
                _lockedUntilMs.update { it - captureKey }
                InventoryStore.add(card.toPersonalityCard())
                ensureCardOnMap(card)
                minigameCooldownUntilMs = System.currentTimeMillis() + MINIGAME_WIN_COOLDOWN_MS
                logCards("Debug : carte capturee (${card.personName})")
            } else {
                logCards("Debug : capture refusee par le serveur (${card.personName})")
            }
            syncProximityBackgroundState(_cardPlacements.value, _playerLocation.value, _simulatedDistanceM.value)
        }
    }

    fun debugReleaseNearestCapturedCard(): Boolean {
        val owned = InventoryStore.cards.value
        if (owned.isEmpty()) return false

        val player = _playerLocation.value
        val card = if (player != null) {
            owned.minByOrNull { ownedCard ->
                player.distanceToAsDouble(GeoPoint(ownedCard.latitude, ownedCard.longitude))
            }
        } else {
            owned.last()
        } ?: return false

        val captureKey = if (card.id > 0) {
            "carte:${card.id}"
        } else {
            ProximityRules.cardKey(
                Test.CardPlacement(
                    personName = Test.DEBUG_CARD_NAME,
                    relationName = card.relation,
                    latitude = card.latitude,
                    longitude = card.longitude,
                    carteId = Test.DEBUG_CARTE_ID,
                ),
            )
        }

        capturedCardKeys.remove(captureKey)
        failedAttempts.remove(captureKey)
        _lockedUntilMs.update { it - captureKey }
        InventoryStore.removeByCarteId(card.id)

        if (card.id > 0) {
            viewModelScope.launch {
                CarteApi.releaseCarte(card.id.toLong())
                forceRefreshCards()
            }
        } else {
            forceRefreshCards()
        }

        syncProximityBackgroundState(_cardPlacements.value, _playerLocation.value, _simulatedDistanceM.value)
        logCards("Debug : carte liberee (${card.personalityInfo.name})")
        return true
    }

    fun onMinigameStarted() {
        drainNavigateToMinigame()
        _proximityFeedbackPaused.value = true
        _proximityActive.value = false
        _gpsNearestDistance.value = null
        syncProximityBackgroundState(_cardPlacements.value, _playerLocation.value, _simulatedDistanceM.value)
    }

    private fun updateProximity(
        location: GeoPoint?,
        cards: List<Test.CardPlacement>,
        simulated: Double?,
    ) {
        if (!isGameStarted || _proximityFeedbackPaused.value) {
            if (_proximityFeedbackPaused.value) {
                _gpsNearestDistance.value = null
                _proximityActive.value = false
            }
            return
        }

        if (simulated != null) {
            _gpsNearestDistance.value = null
            val now = System.currentTimeMillis()
            val acquirable = cards.filter { isAcquirable(it, now) }
            _proximityActive.value =
                acquirable.isNotEmpty() && simulated <= PROXIMITY_FEEDBACK_RADIUS_M
            if (
                simulated < MINIGAME_TRIGGER_DISTANCE_M &&
                !minigameTriggered &&
                now >= minigameCooldownUntilMs
            ) {
                triggerMinigame(acquirable.firstOrNull())
            }
            return
        }

        if (location == null) {
            _gpsNearestDistance.value = null
            _proximityActive.value = false
            return
        }

        if (minigameTriggered) return

        val now = System.currentTimeMillis()
        if (now < minigameCooldownUntilMs) return

        val acquirable = cards.filter { isAcquirable(it, now) }

        val nearest = nearestCard(location, acquirable) ?: run {
            _gpsNearestDistance.value = null
            _proximityActive.value = false
            return
        }

        _proximityActive.value = nearest.distanceM <= PROXIMITY_FEEDBACK_RADIUS_M
        _gpsNearestDistance.value =
            if (nearest.distanceM <= PROXIMITY_FEEDBACK_RADIUS_M) nearest.distanceM else null

        if (nearest.distanceM < MINIGAME_TRIGGER_DISTANCE_M) {
            triggerMinigame(nearest.card)
        }
    }

    private fun isAcquirable(card: Test.CardPlacement, nowMs: Long): Boolean =
        ProximityRules.isAcquirable(
            card = card,
            lockedUntilByKey = _lockedUntilMs.value,
            capturedCardKeys = capturedCardKeys,
            ownedPersonalityIds = InventoryStore.cards.value.map { it.personalityInfo.id }.toSet(),
            nowMs = nowMs,
        )

    private fun syncProximityBackgroundState(
        cards: List<Test.CardPlacement>,
        location: GeoPoint?,
        simulated: Double?,
    ) {
        ProximityBackgroundState.sync(
            cards = cards,
            location = location,
            simulatedDistanceM = simulated,
            lockedUntilByKey = _lockedUntilMs.value,
            capturedCardKeys = capturedCardKeys,
            ownedPersonalityIds = InventoryStore.cards.value.map { it.personalityInfo.id }.toSet(),
            feedbackPaused = _proximityFeedbackPaused.value,
        )
    }

    private fun drainNavigateToMinigame() {
        while (_navigateToMinigame.tryReceive().isSuccess) { }
    }

    private fun scheduleProximityResume(delayMs: Long) {
        proximityResumeJob?.cancel()
        _proximityFeedbackPaused.value = true
        _proximityActive.value = false
        _gpsNearestDistance.value = null
        proximityResumeJob = viewModelScope.launch {
            delay(delayMs)
            _proximityFeedbackPaused.value = false
            updateProximity(
                _playerLocation.value,
                _cardPlacements.value,
                _simulatedDistanceM.value,
            )
        }
    }

    private fun triggerMinigame(targetCard: Test.CardPlacement? = null) {
        if (targetCard == null) return
        minigameTriggered = true
        pendingCaptureCard = targetCard
        _navigateToMinigame.trySend(Unit)
    }

    fun onMinigameResult(won: Boolean) {
        drainNavigateToMinigame()
        val card = pendingCaptureCard ?: run {
            minigameTriggered = false
            scheduleProximityResume(PROXIMITY_RESUME_COOLDOWN_MS)
            return
        }
        pendingCaptureCard = null
        minigameTriggered = false
        val wasSimulating = isDebugModeActive()
        resetDebugMode()

        val captureKey = ProximityRules.cardKey(card)
        var resumeDelayMs = if (won) MINIGAME_WIN_COOLDOWN_MS else PROXIMITY_RESUME_COOLDOWN_MS

        if (won) {
            minigameCooldownUntilMs = System.currentTimeMillis() + MINIGAME_WIN_COOLDOWN_MS
            if (card.carteId <= 0L) {
                capturedCardKeys.add(captureKey)
                failedAttempts.remove(captureKey)
                _lockedUntilMs.update { it - captureKey }
                InventoryStore.add(card.toPersonalityCard())
                ensureCardOnMap(card)
            } else {
                val (latitude, longitude) = captureCoordinatesFor(card, wasSimulating)
                viewModelScope.launch {
                    val ok = CarteApi.captureCarte(
                        card.carteId,
                        latitude,
                        longitude,
                    )
                    if (ok) {
                        capturedCardKeys.add(captureKey)
                        failedAttempts.remove(captureKey)
                        _lockedUntilMs.update { it - captureKey }
                        InventoryStore.add(card.toPersonalityCard())
                        ensureCardOnMap(card)
                        logCards("Carte capturee : ${card.personName}")
                    } else {
                        logCards(
                            "Capture refusee (serveur ou reseau) : ${card.personName} " +
                                "— verifiez la connexion API et que vous etes connecte",
                        )
                    }
                    syncProximityBackgroundState(
                        _cardPlacements.value,
                        _playerLocation.value,
                        _simulatedDistanceM.value,
                    )
                }
                syncProximityBackgroundState(
                    _cardPlacements.value,
                    _playerLocation.value,
                    _simulatedDistanceM.value,
                )
                scheduleProximityResume(resumeDelayMs)
                return
            }
        } else {
            val attempts = (failedAttempts[captureKey] ?: 0) + 1
            failedAttempts[captureKey] = attempts
            val lockMs = (ACQUISITION_LOCK_BASE_MS shl (attempts - 1))
                .coerceAtMost(ACQUISITION_LOCK_MAX_MS)
            val lockUntil = System.currentTimeMillis() + lockMs
            _lockedUntilMs.update { it + (captureKey to lockUntil) }
            resumeDelayMs = PROXIMITY_RESUME_COOLDOWN_MS
            logCards(
                "Echec mini-jeu : ${card.personName} verrouillee ${lockMs / 1000}s (tentative $attempts)",
            )
        }

        syncProximityBackgroundState(_cardPlacements.value, _playerLocation.value, _simulatedDistanceM.value)
        scheduleProximityResume(resumeDelayMs)
    }

    private fun ensureCardOnMap(card: Test.CardPlacement) {
        val key = ProximityRules.cardKey(card)
        _cardPlacements.update { current ->
            if (current.any { ProximityRules.cardKey(it) == key }) current else current + card
        }
    }

    private fun approximateDisplayPosition(card: Test.CardPlacement): Pair<Double, Double> {
        if (card.personName == Test.DEBUG_CARD_NAME || card.carteId <= 0L) {
            return card.latitude to card.longitude
        }
        val rnd = Random(card.carteId)
        val dLat = rnd.nextDouble(-APPROX_DISPLAY_OFFSET_DEG, APPROX_DISPLAY_OFFSET_DEG)
        val dLng = rnd.nextDouble(-APPROX_DISPLAY_OFFSET_DEG, APPROX_DISPLAY_OFFSET_DEG)
        return (card.latitude + dLat) to (card.longitude + dLng)
    }

    private fun logCards(message: String) {
        Log.i(TAG, message)
    }
}

enum class CardMapState { ACQUIRABLE, LOCKED, CAPTURED }

data class MapCardMarker(
    val card: Test.CardPlacement,
    val displayLat: Double,
    val displayLng: Double,
    val state: CardMapState,
)
