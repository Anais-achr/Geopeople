package com.geopeople.repository

import com.geopeople.dto.CarteDto
import com.geopeople.dto.CarteInventaireDto
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Repository
import java.time.OffsetDateTime

data class CarteAcquisition(val statut: String, val idPersonnage: Long)

@Repository
class CarteRepository(private val jdbc: JdbcTemplate) {
    private fun mapCarte(rs: java.sql.ResultSet): CarteDto =
        CarteDto(
            id = rs.getLong("id"),
            idPersonnage = rs.getLong("id_personnage"),
            prenomPersonnage = rs.getString("prenom"),
            nomPersonnage = rs.getString("nom"),
            puissance = rs.getDouble("puissance"),
            nomRelation = rs.getString("type_lien"),
            nomLieu = rs.getString("nom_lieu"),
            latitude = rs.getDouble("latitude"),
            longitude = rs.getDouble("longitude"),
        )

    fun findProches(lat: Double, lon: Double, rayonMetres: Int): List<CarteDto> {
        val deltaLat = rayonMetres / 111_320.0
        val deltaLon = rayonMetres / (111_320.0 * kotlin.math.cos(Math.toRadians(lat)).coerceAtLeast(0.1))
        val minLat = lat - deltaLat
        val maxLat = lat + deltaLat
        val minLon = lon - deltaLon
        val maxLon = lon + deltaLon

        return jdbc.query(
            """
            WITH cartes_distance AS (
                SELECT
                    c.id,
                    c.id_personnage,
                    p.prenom,
                    p.nom,
                    c.latitude,
                    c.longitude,
                    c.puissance,
                    pl.type_lien,
                    l.nom AS nom_lieu,
                    (
                        111320.0 * SQRT(
                            POWER(c.latitude - ?, 2)
                            + POWER(
                                (c.longitude - ?) * COS(RADIANS((c.latitude + ?) / 2.0)),
                                2
                            )
                        )
                    ) AS distance,
                    ROW_NUMBER() OVER (
                        PARTITION BY c.id_personnage
                        ORDER BY
                            111320.0 * SQRT(
                                POWER(c.latitude - ?, 2)
                                + POWER(
                                    (c.longitude - ?) * COS(RADIANS((c.latitude + ?) / 2.0)),
                                    2
                                )
                            )
                    ) AS rang
                FROM carte c
                JOIN personnage p ON p.id = c.id_personnage
                LEFT JOIN lieu l ON l.id = c.id_lieu
                LEFT JOIN personnage_lieu pl
                    ON pl.id_personnage = c.id_personnage AND pl.id_lieu = c.id_lieu
                WHERE c.statut = 'disponible'
                  AND c.latitude BETWEEN ? AND ?
                  AND c.longitude BETWEEN ? AND ?
            )
            SELECT id, id_personnage, prenom, nom, latitude, longitude, puissance, type_lien, nom_lieu
            FROM cartes_distance
            WHERE rang = 1
              AND distance <= ?
            ORDER BY distance
            LIMIT 50
            """.trimIndent(),
            { rs, _ -> mapCarte(rs) },
            lat, lon, lat, lat, lon, lat, minLat, maxLat, minLon, maxLon, rayonMetres,
        )
    }

    fun findById(id: Long): CarteDto? =
        jdbc.query(
            """
            SELECT
                c.id, c.id_personnage, p.prenom, p.nom,
                c.latitude, c.longitude, c.puissance,
                (
                    SELECT pl.type_lien FROM personnage_lieu pl
                    WHERE pl.id_personnage = c.id_personnage AND pl.id_lieu = c.id_lieu
                    LIMIT 1
                ) AS type_lien,
                l.nom AS nom_lieu
            FROM carte c
            JOIN personnage p ON p.id = c.id_personnage
            LEFT JOIN lieu l ON l.id = c.id_lieu
            WHERE c.id = ?
            """.trimIndent(),
            { rs, _ -> mapCarte(rs) },
            id,
        ).firstOrNull()

    fun findAll(): List<CarteDto> =
        jdbc.query(
            """
            SELECT
                c.id, c.id_personnage, p.prenom, p.nom,
                c.latitude, c.longitude, c.puissance,
                (
                    SELECT pl.type_lien FROM personnage_lieu pl
                    WHERE pl.id_personnage = c.id_personnage AND pl.id_lieu = c.id_lieu
                    LIMIT 1
                ) AS type_lien,
                l.nom AS nom_lieu
            FROM carte c
            JOIN personnage p ON p.id = c.id_personnage
            LEFT JOIN lieu l ON l.id = c.id_lieu
            ORDER BY c.id
            """.trimIndent(),
        ) { rs, _ -> mapCarte(rs) }

    // ---- acquisition simple + inventaire ----

    fun infoAcquisition(id: Long): CarteAcquisition? =
        jdbc.query(
            "SELECT statut, id_personnage FROM carte WHERE id = ?",
            { rs, _ -> CarteAcquisition(rs.getString("statut"), rs.getLong("id_personnage")) },
            id,
        ).firstOrNull()

    fun joueurPossedePersonnage(joueurId: Long, idPersonnage: Long): Boolean =
        jdbc.queryForObject(
            """
            SELECT COUNT(*) FROM carte
            WHERE id_joueur = ? AND id_personnage = ? AND statut = 'capturee'
            """.trimIndent(),
            Int::class.java, joueurId, idPersonnage,
        )!! > 0

    /** Attribue la carte au joueur si elle est encore disponible (atomique). */
    fun acquerir(carteId: Long, joueurId: Long): Boolean =
        jdbc.update(
            """
            UPDATE carte
            SET statut = 'capturee', id_joueur = ?, date_obtention = CURRENT_TIMESTAMP, mode_obtention = 'direct'
            WHERE id = ? AND statut = 'disponible'
            """.trimIndent(),
            joueurId, carteId,
        ) == 1

    fun enregistrerHistoriqueCapture(carteId: Long, joueurId: Long) {
        jdbc.update(
            """
            INSERT INTO historique_carte (id_carte, id_joueur_avant, id_joueur_apres, type_evenement)
            VALUES (?, NULL, ?, 'capture')
            """.trimIndent(),
            carteId, joueurId,
        )
    }

    fun liberer(carteId: Long, joueurId: Long): Boolean =
        jdbc.update(
            """
            UPDATE carte
            SET statut = 'disponible', id_joueur = NULL, date_obtention = NULL, mode_obtention = NULL
            WHERE id = ? AND id_joueur = ? AND statut = 'capturee'
            """.trimIndent(),
            carteId, joueurId,
        ) == 1

    fun inventaire(joueurId: Long): List<CarteInventaireDto> =
        jdbc.query(
            """
            SELECT
                c.id, c.id_personnage, p.prenom, p.nom,
                p.date_naissance, p.date_deces,
                c.puissance, c.latitude, c.longitude,
                c.date_obtention, c.mode_obtention,
                pl.type_lien,
                l.nom AS nom_lieu
            FROM carte c
            JOIN personnage p ON p.id = c.id_personnage
            LEFT JOIN lieu l ON l.id = c.id_lieu
            LEFT JOIN personnage_lieu pl
                ON pl.id_personnage = c.id_personnage AND pl.id_lieu = c.id_lieu
            WHERE c.id_joueur = ? AND c.statut = 'capturee'
            ORDER BY c.date_obtention DESC
            """.trimIndent(),
            { rs, _ ->
                val prenom = rs.getString("prenom")
                val nom = rs.getString("nom")
                val fullName = listOfNotNull(
                    prenom?.takeIf { it.isNotBlank() },
                    nom?.takeIf { it.isNotBlank() },
                ).joinToString(" ")
                CarteInventaireDto(
                    id = rs.getLong("id"),
                    idPersonnage = rs.getLong("id_personnage"),
                    nomPersonnage = fullName.ifBlank { nom },
                    prenom = prenom?.takeIf { it.isNotBlank() },
                    nom = nom?.takeIf { it.isNotBlank() },
                    dateNaissance = rs.getDate("date_naissance")?.toString(),
                    dateDeces = rs.getDate("date_deces")?.toString(),
                    puissance = rs.getDouble("puissance"),
                    latitude = rs.getDouble("latitude"),
                    longitude = rs.getDouble("longitude"),
                    nomRelation = rs.getString("type_lien"),
                    nomLieu = rs.getString("nom_lieu"),
                    dateObtention = rs.getObject("date_obtention", OffsetDateTime::class.java)?.toInstant(),
                    modeObtention = rs.getString("mode_obtention"),
                )
            },
            joueurId,
        )
}