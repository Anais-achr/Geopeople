package com.geopeople.location

import org.springframework.beans.factory.annotation.Value
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import java.time.Duration
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap

/**
 * Stockage en RAM des positions des joueurs (jamais sur disque, conformite RGPD).
 * Conservation courte (TTL configurable, defaut 120 min) + balayage periodique.
 */
@Component
class PositionStore(
    @Value("\${geopeople.position.ttl-minutes:120}") private val ttlMinutes: Long,
) {
    data class Position(val latitude: Double, val longitude: Double, val instant: Instant)

    private val positions = ConcurrentHashMap<Long, Position>()

    fun mettreAJour(joueurId: Long, latitude: Double, longitude: Double) {
        positions[joueurId] = Position(latitude, longitude, Instant.now())
    }

    fun position(joueurId: Long): Position? {
        val p = positions[joueurId] ?: return null
        if (estExpiree(p)) {
            positions.remove(joueurId)
            return null
        }
        return p
    }

    fun oublier(joueurId: Long) {
        positions.remove(joueurId)
    }

    private fun estExpiree(p: Position): Boolean =
        Duration.between(p.instant, Instant.now()).toMinutes() >= ttlMinutes

    @Scheduled(fixedDelayString = "\${geopeople.position.balayage-ms:300000}")
    fun nettoyer() {
        positions.entries.removeIf { estExpiree(it.value) }
    }
}