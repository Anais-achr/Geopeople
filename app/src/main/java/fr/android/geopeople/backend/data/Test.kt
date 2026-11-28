package fr.android.geopeople.backend.data

import org.json.JSONArray
import org.json.JSONObject

object Test {
    const val DEBUG_CARD_NAME = "__debug_proximity__"
    const val DEBUG_CARTE_ID = -1L

    data class CardPlacement(
        val personName: String,
        val relationName: String,
        val latitude: Double,
        val longitude: Double,
        val carteId: Long = 0L,
        val idPersonnage: Long = 0L,
        val puissance: Double = 0.0,
        val lieu: String? = null,
    )

    /** Réponse du serveur pour une carte proche. */
    data class ApiCarte(
        val id: Long,
        val idPersonnage: Long,
        val prenomPersonnage: String? = null,
        val nomPersonnage: String,
        val puissance: Double,
        val nomRelation: String? = null,
        val nomLieu: String? = null,
        val latitude: Double,
        val longitude: Double,
    )

    data class ApiJoueur(
        val id: Long,
        val pseudo: String,
        val email: String,
        val score: Int = 0,
    )

    data class ApiInventaireCarte(
        val id: Long,
        val idPersonnage: Long,
        val nomPersonnage: String,
        val prenom: String? = null,
        val nom: String? = null,
        val dateNaissance: String? = null,
        val dateDeces: String? = null,
        val puissance: Double,
        val latitude: Double = 0.0,
        val longitude: Double = 0.0,
        val nomRelation: String? = null,
        val nomLieu: String? = null,
        val dateObtention: String? = null,
        val modeObtention: String? = null,
    )

    fun joueurDepuisJson(texte: String): ApiJoueur {
        val json = JSONObject(texte)
        return ApiJoueur(
            id = json.getLong("id"),
            pseudo = json.getString("pseudo"),
            email = json.getString("email"),
            score = json.optInt("score", 0),
        )
    }

    fun cartesDepuisJson(texte: String): List<ApiCarte> {
        val tableau = JSONArray(texte)
        val liste = ArrayList<ApiCarte>(tableau.length())
        for (i in 0 until tableau.length()) {
            val json = tableau.getJSONObject(i)
            liste.add(
                ApiCarte(
                    id = json.getLong("id"),
                    idPersonnage = json.getLong("idPersonnage"),
                    prenomPersonnage = json.optString("prenomPersonnage").ifBlank { null },
                    nomPersonnage = json.getString("nomPersonnage"),
                    puissance = json.getDouble("puissance"),
                    nomRelation = json.optString("nomRelation").ifBlank { null },
                    nomLieu = json.optString("nomLieu").ifBlank { null },
                    latitude = json.getDouble("latitude"),
                    longitude = json.getDouble("longitude"),
                ),
            )
        }
        return liste
    }

    fun inventaireDepuisJson(texte: String): List<ApiInventaireCarte> {
        val tableau = JSONArray(texte)
        val liste = ArrayList<ApiInventaireCarte>(tableau.length())
        for (i in 0 until tableau.length()) {
            val json = tableau.getJSONObject(i)
            liste.add(
                ApiInventaireCarte(
                    id = json.getLong("id"),
                    idPersonnage = json.getLong("idPersonnage"),
                    nomPersonnage = json.getString("nomPersonnage"),
                    prenom = json.optString("prenom").ifBlank { null },
                    nom = json.optString("nom").ifBlank { null },
                    dateNaissance = json.optString("dateNaissance").ifBlank { null },
                    dateDeces = json.optString("dateDeces").ifBlank { null },
                    puissance = json.getDouble("puissance"),
                    latitude = json.optDouble("latitude", 0.0),
                    longitude = json.optDouble("longitude", 0.0),
                    nomRelation = json.optString("nomRelation").ifBlank { null },
                    nomLieu = json.optString("nomLieu").ifBlank { null },
                    dateObtention = json.optString("dateObtention").ifBlank { null },
                    modeObtention = json.optString("modeObtention").ifBlank { null },
                ),
            )
        }
        return liste
    }

    fun fromApiCartes(apiCartes: List<ApiCarte>): List<CardPlacement> {
        return apiCartes.map { carte ->
            val fullName = listOfNotNull(carte.prenomPersonnage, carte.nomPersonnage)
                .joinToString(" ")
            CardPlacement(
                personName = fullName,
                relationName = carte.nomRelation?.takeIf { it.isNotBlank() } ?: "autre",
                latitude = carte.latitude,
                longitude = carte.longitude,
                carteId = carte.id,
                idPersonnage = carte.idPersonnage,
                puissance = carte.puissance,
                lieu = carte.nomLieu,
            )
        }
    }

    fun debugCardNearPlayer(
        latitude: Double,
        longitude: Double,
        offsetMeters: Double = 200.0,
    ): CardPlacement {
        val offsetDeg = offsetMeters / 111_320.0
        return CardPlacement(
            personName = DEBUG_CARD_NAME,
            relationName = "carte de test (~${offsetMeters.toInt()} m)",
            latitude = latitude + offsetDeg,
            longitude = longitude,
            carteId = DEBUG_CARTE_ID,
        )
    }
}
