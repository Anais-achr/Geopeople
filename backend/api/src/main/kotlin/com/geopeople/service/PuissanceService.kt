package com.geopeople.service

import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import kotlin.math.round

/**
 * Puissance intrinseque d'une carte : proportionnelle a son isolement
 * (distance a la carte la plus proche). 2x plus isolee => 2x plus puissante.
 */
@Service
class PuissanceService(
    @Value("\${geopeople.puissance.facteur-par-km:1.0}") private val facteurParKm: Double,
    @Value("\${geopeople.puissance.min:0.10}") private val min: Double,
    @Value("\${geopeople.puissance.max:50.0}") private val max: Double,
) {
    fun pourIsolation(distanceMetresPlusProche: Double): Double {
        if (distanceMetresPlusProche.isInfinite()) return max // carte totalement isolee
        val brute = facteurParKm * (distanceMetresPlusProche / 1000.0)
        return round(brute.coerceIn(min, max) * 100.0) / 100.0
    }
}