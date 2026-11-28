package com.geopeople.init

import com.geopeople.geo.SpatialGrid
import com.geopeople.service.PuissanceService
import org.slf4j.LoggerFactory
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.core.annotation.Order
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Component

@Component
@Order(2)
class PuissanceInitializer(
    private val jdbc: JdbcTemplate,
    private val puissanceService: PuissanceService,
    private val seedState: SeedState,
) : ApplicationRunner {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun run(args: ApplicationArguments) {
        if (!seedState.seedExecute) {
            log.info("Pas de nouveau seed : puissance deja persistee, recalcul ignore.")
            return
        }

        val cartes = jdbc.query(
            "SELECT id, latitude, longitude FROM carte WHERE statut = 'disponible' ORDER BY id",
        ) { rs, _ -> Triple(rs.getLong(1), rs.getDouble(2), rs.getDouble(3)) }

        if (cartes.isEmpty()) return

        val ids = LongArray(cartes.size) { cartes[it].first }
        val lats = DoubleArray(cartes.size) { cartes[it].second }
        val lons = DoubleArray(cartes.size) { cartes[it].third }

        val grid = SpatialGrid(lats, lons)

        val batch = ArrayList<Array<Any>>(cartes.size)
        for (i in cartes.indices) {
            val puissance = puissanceService.pourIsolation(grid.distancePlusProche(i))
            batch.add(arrayOf(puissance, ids[i]))
        }

        batch.chunked(1000).forEach { chunk ->
            jdbc.batchUpdate("UPDATE carte SET puissance = ? WHERE id = ?", chunk)
        }
        log.info("Puissance recalculee pour {} cartes", cartes.size)
    }
}