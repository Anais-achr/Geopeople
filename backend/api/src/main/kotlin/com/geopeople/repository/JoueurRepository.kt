package com.geopeople.repository

import com.geopeople.dto.JoueurDto
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jdbc.support.GeneratedKeyHolder
import org.springframework.stereotype.Repository

data class JoueurCredentials(
    val id: Long,
    val pseudo: String,
    val email: String,
    val score: Int,
    val motDePasse: String?,
)

@Repository
class JoueurRepository(private val jdbc: JdbcTemplate) {
    private fun mapJoueur(rs: java.sql.ResultSet): JoueurDto =
        JoueurDto(
            id = rs.getLong("id"),
            pseudo = rs.getString("pseudo"),
            email = rs.getString("email"),
            score = rs.getInt("score"),
        )

    private fun mapCredentials(rs: java.sql.ResultSet): JoueurCredentials =
        JoueurCredentials(
            id = rs.getLong("id"),
            pseudo = rs.getString("pseudo"),
            email = rs.getString("email"),
            score = rs.getInt("score"),
            motDePasse = rs.getString("mot_de_passe"),
        )

    fun create(pseudo: String, email: String, motDePasseHash: String): JoueurDto {
        val keyHolder = GeneratedKeyHolder()

        jdbc.update(
            { connection ->
                val statement = connection.prepareStatement(
                    """
                    INSERT INTO joueur (pseudo, email, mot_de_passe)
                    VALUES (?, ?, ?)
                    """.trimIndent(),
                    arrayOf("id"),
                )
                statement.setString(1, pseudo)
                statement.setString(2, email)
                statement.setString(3, motDePasseHash)
                statement
            },
            keyHolder,
        )

        val id = keyHolder.key?.toLong()
            ?: throw IllegalStateException("Creation du joueur impossible (id non genere)")
        return findById(id)
            ?: throw IllegalStateException("Creation du joueur impossible (joueur introuvable)")
    }

    fun findById(id: Long): JoueurDto? =
        jdbc.query(
            "SELECT id, pseudo, email, score FROM joueur WHERE id = ?",
            { rs, _ -> mapJoueur(rs) },
            id,
        ).firstOrNull()

    fun findCredentialsByIdentifiant(identifiant: String): JoueurCredentials? =
        jdbc.query(
            """
            SELECT id, pseudo, email, score, mot_de_passe
            FROM joueur
            WHERE LOWER(email) = LOWER(?) OR LOWER(pseudo) = LOWER(?)
            """.trimIndent(),
            { rs, _ -> mapCredentials(rs) },
            identifiant,
            identifiant,
        ).firstOrNull()

    fun existsById(id: Long): Boolean =
        jdbc.queryForObject(
            "SELECT COUNT(*) FROM joueur WHERE id = ?",
            Int::class.java,
            id,
        )!! > 0
}
