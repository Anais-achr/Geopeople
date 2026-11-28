package fr.android.geopeople.backend.data

import android.content.Context
import android.os.Build
import android.util.Log
import fr.android.geopeople.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Appels au serveur Spring Boot.
 * login(), register(), fetchCartesProches(), etc. font du réseau :
 * toujours les appeler depuis une coroutine (scope.launch { ... }).
 */
object CarteApi {

    private const val TAG = "CarteApi"
    private const val PORT = 8080

    // Joueur connecté. null = personne n'est connecté.
    var joueurConnecte: Test.ApiJoueur? = null
        private set

    private var prefs: android.content.SharedPreferences? = null

    /** A appeler une fois au démarrage (dans AppNavigation). */
    fun init(context: Context) {
        prefs = context.applicationContext.getSharedPreferences("geopeople", Context.MODE_PRIVATE)
        val id = prefs!!.getLong("joueur_id", -1)
        if (id > 0) {
            joueurConnecte = Test.ApiJoueur(
                id = id,
                pseudo = prefs!!.getString("pseudo", "").orEmpty(),
                email = prefs!!.getString("email", "").orEmpty(),
            )
        }
    }

    fun estConnecte(): Boolean = joueurConnecte != null

    /** Retourne null si OK, sinon le message d'erreur. */
    suspend fun login(identifiant: String, motDePasse: String): String? = withContext(Dispatchers.IO) {
        if (identifiant.isBlank() || motDePasse.isBlank()) {
            return@withContext "Remplis tous les champs"
        }
        val body = JSONObject()
            .put("identifiant", identifiant.trim())
            .put("motDePasse", motDePasse)
            .toString()
        val reponse = envoyerPost("/api/joueurs/login", body)
        if (reponse == null) {
            return@withContext "Identifiants incorrects"
        }
        enregistrerJoueur(Test.joueurDepuisJson(reponse))
        null
    }

    /** Retourne null si OK, sinon le message d'erreur. */
    suspend fun register(pseudo: String, email: String, motDePasse: String): String? = withContext(Dispatchers.IO) {
        if (pseudo.isBlank() || email.isBlank() || motDePasse.isBlank()) {
            return@withContext "Remplis tous les champs"
        }
        if (motDePasse.length < 4) {
            return@withContext "Mot de passe : 4 caractères minimum"
        }
        val body = JSONObject()
            .put("pseudo", pseudo.trim())
            .put("email", email.trim())
            .put("motDePasse", motDePasse)
            .toString()
        val reponse = envoyerPost("/api/joueurs", body)
        if (reponse == null) {
            return@withContext "Inscription impossible"
        }
        enregistrerJoueur(Test.joueurDepuisJson(reponse))
        null
    }

    suspend fun fetchCartesProches(lat: Double, lon: Double, rayon: Int = 2000): List<Test.ApiCarte> =
        withContext(Dispatchers.IO) {
            val reponse = envoyerGet("/api/cartes/proches?lat=$lat&lon=$lon&rayon=$rayon")
            if (reponse == null) {
                emptyList()
            } else {
                Test.cartesDepuisJson(reponse)
            }
        }

    suspend fun fetchInventaire(): List<Test.ApiInventaireCarte> = withContext(Dispatchers.IO) {
        val joueur = joueurConnecte ?: return@withContext emptyList()
        val reponse = envoyerGet("/api/joueurs/${joueur.id}/cartes")
        if (reponse == null) {
            emptyList()
        } else {
            Test.inventaireDepuisJson(reponse)
        }
    }

    suspend fun captureCarte(carteId: Long, latitude: Double, longitude: Double): Boolean =
        withContext(Dispatchers.IO) {
            val joueur = joueurConnecte ?: return@withContext false
            val body = JSONObject()
                .put("joueurId", joueur.id)
                .put("latitude", latitude)
                .put("longitude", longitude)
                .toString()
            envoyerPost("/api/cartes/$carteId/capture", body) != null
        }

    suspend fun releaseCarte(carteId: Long): Boolean = withContext(Dispatchers.IO) {
        val joueur = joueurConnecte ?: return@withContext false
        val body = JSONObject().put("joueurId", joueur.id).toString()
        envoyerPost("/api/cartes/$carteId/release", body) != null
    }

    private fun enregistrerJoueur(joueur: Test.ApiJoueur) {
        joueurConnecte = joueur
        prefs?.edit()
            ?.putLong("joueur_id", joueur.id)
            ?.putString("pseudo", joueur.pseudo)
            ?.putString("email", joueur.email)
            ?.apply()
    }

    private fun adresseServeur(): String {
        val ip = if (estEmulateur()) "10.0.2.2" else BuildConfig.API_HOST
        return "http://$ip:$PORT"
    }

    private fun envoyerGet(chemin: String): String? {
        Log.i(TAG, "GET ${adresseServeur()}$chemin")
        return envoyerRequete("GET", chemin, null)
    }

    private fun envoyerPost(chemin: String, corpsJson: String): String? {
        Log.i(TAG, "POST ${adresseServeur()}$chemin")
        return envoyerRequete("POST", chemin, corpsJson)
    }

    private fun envoyerRequete(methode: String, chemin: String, corpsJson: String?): String? {
        val connexion = URL("${adresseServeur()}$chemin").openConnection() as HttpURLConnection
        try {
            connexion.requestMethod = methode
            connexion.connectTimeout = 3000
            connexion.readTimeout = 8000
            connexion.setRequestProperty("Content-Type", "application/json; charset=utf-8")

            if (corpsJson != null) {
                connexion.doOutput = true
                connexion.outputStream.use { it.write(corpsJson.toByteArray(Charsets.UTF_8)) }
            }

            val code = connexion.responseCode
            val texte = if (code in 200..299) {
                if (code == HttpURLConnection.HTTP_NO_CONTENT) {
                    ""
                } else {
                    connexion.inputStream.bufferedReader().readText()
                }
            } else {
                connexion.errorStream?.bufferedReader()?.readText().orEmpty()
            }

            if (code !in 200..299) {
                Log.i(TAG, "Erreur HTTP $code : $texte")
                return null
            }
            return texte
        } catch (e: Exception) {
            Log.i(TAG, "Erreur réseau : ${e.message}")
            return null
        } finally {
            connexion.disconnect()
        }
    }

    private fun estEmulateur(): Boolean {
        return Build.FINGERPRINT.startsWith("generic")
            || Build.FINGERPRINT.startsWith("unknown")
            || Build.MODEL.contains("Emulator", ignoreCase = true)
            || Build.MODEL.contains("Android SDK built for", ignoreCase = true)
            || Build.MANUFACTURER.contains("Genymotion", ignoreCase = true)
            || Build.HARDWARE.contains("goldfish")
            || Build.HARDWARE.contains("ranchu")
    }
}
