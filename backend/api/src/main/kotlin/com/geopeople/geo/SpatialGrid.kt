package com.geopeople.geo

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max

/**
 * Index spatial simple par cellules (en degres) permettant de trouver le plus
 * proche voisin sans comparer chaque point a tous les autres (O(N) en pratique).
 */
class SpatialGrid(
    private val lats: DoubleArray,
    private val lons: DoubleArray,
    private val cellDeg: Double = 0.5,
) {
    private val cells = HashMap<Long, MutableList<Int>>()

    init {
        require(lats.size == lons.size) { "lats et lons doivent avoir la meme taille" }
        for (i in lats.indices) {
            cells.getOrPut(key(cellOf(lats[i]), cellOf(lons[i]))) { ArrayList() }.add(i)
        }
    }

    private fun cellOf(v: Double): Int = floor(v / cellDeg).toInt()

    private fun key(cx: Int, cy: Int): Long =
        ((cx.toLong() and 0xffffffffL) shl 32) or (cy.toLong() and 0xffffffffL)

    /** Distance au plus proche voisin de l'element i (POSITIVE_INFINITY s'il est seul). */
    fun distancePlusProche(i: Int): Double {
        val cx = cellOf(lats[i])
        val cy = cellOf(lons[i])
        // Borne basse conservatrice des metres "garantis" par anneau (axe le plus etroit).
        val minAxe = cellDeg * 111_320.0 * max(cos(Math.toRadians(lats[i])), 0.01)

        var best = Double.POSITIVE_INFINITY
        val maxAnneaux = 720
        var r = 0
        while (r <= maxAnneaux) {
            for (dx in -r..r) {
                for (dy in -r..r) {
                    if (max(abs(dx), abs(dy)) != r) continue // uniquement l'anneau courant
                    val bucket = cells[key(cx + dx, cy + dy)] ?: continue
                    for (j in bucket) {
                        if (j == i) continue
                        val d = Geo.distanceMetres(lats[i], lons[i], lats[j], lons[j])
                        if (d < best) best = d
                    }
                }
            }
            // Tout point non encore explore est a >= r * minAxe : on peut s'arreter.
            if (best.isFinite() && best <= r * minAxe) break
            r++
        }
        return best
    }
}