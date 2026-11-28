package com.geopeople.geo

import kotlin.math.cos
import kotlin.math.sqrt

/** Distance equirectangulaire en metres (meme formule que la requete SQL des cartes proches). */
object Geo {
    private const val METRES_PAR_DEGRE_LAT = 111_320.0

    fun distanceMetres(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = lat1 - lat2
        val dLon = (lon1 - lon2) * cos(Math.toRadians((lat1 + lat2) / 2.0))
        return METRES_PAR_DEGRE_LAT * sqrt(dLat * dLat + dLon * dLon)
    }
}