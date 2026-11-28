package fr.android.geopeople.frontend

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import fr.android.geopeople.backend.data.CarteApi
import fr.android.geopeople.frontend.card.CardDetailScreen
import fr.android.geopeople.frontend.home.HomeScreen
import fr.android.geopeople.frontend.map.CollectionsScreen
import fr.android.geopeople.frontend.map.InventoryScreen
import fr.android.geopeople.frontend.map.MapScreen
import fr.android.geopeople.frontend.map.MapViewModel
import fr.android.geopeople.frontend.minigames.avelune.game.AveluneScreen
import fr.android.geopeople.frontend.minigames.dinodash.DinoDashScreen
import fr.android.geopeople.frontend.minigames.memory.MemoryScreen
import fr.android.geopeople.frontend.minigames.telephonebrulant.TelephoneBrulantScreen

private const val ECRAN_LOGIN = "login"
private const val ECRAN_HOME = "home"
private const val ECRAN_MAP = "map"
private const val ECRAN_INVENTORY = "inventory"
private const val ECRAN_COLLECTIONS = "collections"
private const val ECRAN_MINIGAME = "minigame"
private const val ECRAN_CARD = "card"

@Composable
fun AppNavigation() {
    val context = LocalContext.current
    val activity = context as ComponentActivity

    CarteApi.init(context)

    val navController = rememberNavController()
    val mapViewModel: MapViewModel = viewModel(activity)

    fun allerAccueil() {
        navController.navigate(ECRAN_HOME) {
            popUpTo(ECRAN_LOGIN) { inclusive = true }
        }
    }

    NavHost(navController = navController, startDestination = ECRAN_LOGIN) {

        composable(ECRAN_LOGIN) {
            if (CarteApi.estConnecte()) {
                allerAccueil()
            }
            LoginScreen(
                onLoggedIn = { allerAccueil() },
            )
        }

        composable(ECRAN_HOME) {
            HomeScreen(
                viewModel = mapViewModel,
                joueurPseudo = CarteApi.joueurConnecte?.pseudo,
                onStart = { navController.navigate(ECRAN_MAP) },
            )
        }

        composable(ECRAN_MAP) {
            MapScreen(
                viewModel = mapViewModel,
                onNavigateToMinigame = {
                    mapViewModel.onMinigameStarted()
                    navController.navigate(ECRAN_MINIGAME)
                },
                onNavigateToCard = { nom -> navController.navigate("$ECRAN_CARD/$nom") },
                onNavigateToInventory = { navController.navigate(ECRAN_INVENTORY) },
                onNavigateToCollections = { navController.navigate(ECRAN_COLLECTIONS) },
            )
        }

        composable(ECRAN_INVENTORY) {
            InventoryScreen(
                onBack = { navController.popBackStack() },
                onCardClick = { carte -> navController.navigate("$ECRAN_CARD/${carte.personalityInfo.name}") },
                onNavigateToCollections = { navController.navigate(ECRAN_COLLECTIONS) },
            )
        }

        composable(ECRAN_COLLECTIONS) {
            CollectionsScreen(
                onBack = { navController.popBackStack() },
                onCardClick = { carte -> navController.navigate("$ECRAN_CARD/${carte.personalityInfo.name}") },
            )
        }

        composable(ECRAN_MINIGAME) {
            val resultHandled = remember { mutableStateOf(false) }
            val jeu = remember { (0..3).random() }
            val capturePersonName = mapViewModel.pendingCapturePersonName()
            fun finishMinigame(won: Boolean, popScreen: Boolean) {
                if (resultHandled.value) return
                resultHandled.value = true
                mapViewModel.onMinigameResult(won)
                if (popScreen) {
                    navController.popBackStack()
                }
            }

            val onResult: (Boolean) -> Unit = { won -> finishMinigame(won, popScreen = true) }
            // Retour arrière = même traitement qu'une défaite (verrou sur la carte).
            val onExit = { finishMinigame(won = false, popScreen = false) }

            when (jeu) {
                0 -> TelephoneBrulantScreen(capturePersonName, onResult, onExit)
                1 -> AveluneScreen(onResult = onResult, onExit = onExit)
                2 -> DinoDashScreen(onResult = onResult, onExit = onExit)
                else -> MemoryScreen(onResult = onResult, onExit = onExit)
            }
        }

        composable(
            route = "$ECRAN_CARD/{nomPersonnage}",
            arguments = listOf(navArgument("nomPersonnage") { type = NavType.StringType }),
        ) { entree ->
            val nom = entree.arguments?.getString("nomPersonnage").orEmpty()
            CardDetailScreen(
                personName = nom,
                onBack = { navController.popBackStack() },
            )
        }
    }
}
