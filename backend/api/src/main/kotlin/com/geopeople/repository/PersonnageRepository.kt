package com.geopeople.repository

import com.geopeople.dto.LieuDto
import com.geopeople.dto.PersonnageDto
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.core.RowMapper
import org.springframework.stereotype.Repository

@Repository
class PersonnageRepository(private val jdbc: JdbcTemplate) {

    private val personnageMapper = RowMapper { rs, _ ->
        PersonnageDto(
            id = rs.getLong("id"),
            idWiki = rs.getString("id_wiki"),
            prenom = rs.getString("prenom"),
            nom = rs.getString("nom"),
            dateNaissance = rs.getDate("date_naissance")?.toString(),
            dateDeces = rs.getDate("date_deces")?.toString(),
        )
    }

    fun findAll(): List<PersonnageDto> =
        jdbc.query(
            """
            SELECT id, id_wiki, prenom, nom, date_naissance, date_deces
            FROM personnage
            ORDER BY nom
            """.trimIndent(),
            personnageMapper,
        )

    fun findById(id: Long): PersonnageDto? =
        jdbc.query(
            """
            SELECT id, id_wiki, prenom, nom, date_naissance, date_deces
            FROM personnage
            WHERE id = ?
            """.trimIndent(),
            personnageMapper,
            id,
        ).firstOrNull()

    fun findLieux(idPersonnage: Long): List<LieuDto> =
        jdbc.query(
            """
            SELECT l.id, l.nom, pl.type_lien, l.latitude, l.longitude
            FROM personnage_lieu pl
            JOIN lieu l ON l.id = pl.id_lieu
            WHERE pl.id_personnage = ?
            ORDER BY pl.type_lien
            """.trimIndent(),
            { rs, _ ->
                LieuDto(
                    id = rs.getLong("id"),
                    nom = rs.getString("nom"),
                    typeLien = rs.getString("type_lien"),
                    latitude = rs.getDouble("latitude"),
                    longitude = rs.getDouble("longitude"),
                )
            },
            idPersonnage,
        )
}
