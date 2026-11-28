package com.geopeople.web

import com.geopeople.dto.CarteInventaireDto
import com.geopeople.dto.CreateJoueurRequestDto
import com.geopeople.dto.JoueurDto
import com.geopeople.dto.LoginJoueurRequestDto
import com.geopeople.dto.UpdatePositionRequestDto
import com.geopeople.location.PositionStore
import com.geopeople.repository.CarteRepository
import com.geopeople.repository.JoueurRepository
import com.geopeople.service.PasswordService
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException

@RestController
@RequestMapping("/api/joueurs")
class JoueurController(
    private val joueurRepository: JoueurRepository,
    private val carteRepository: CarteRepository,
    private val positionStore: PositionStore,
    private val passwordService: PasswordService,
) {

    @PostMapping("/login")
    fun login(@RequestBody request: LoginJoueurRequestDto): JoueurDto {
        val identifiant = request.identifiant.trim()
        val motDePasse = request.motDePasse

        if (identifiant.isBlank() || motDePasse.isBlank()) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Identifiant et mot de passe obligatoires")
        }

        val credentials = joueurRepository.findCredentialsByIdentifiant(identifiant)
            ?: throw ResponseStatusException(HttpStatus.UNAUTHORIZED, "Identifiants incorrects")

        val hash = credentials.motDePasse
            ?: throw ResponseStatusException(HttpStatus.UNAUTHORIZED, "Identifiants incorrects")

        if (!passwordService.matches(motDePasse, hash)) {
            throw ResponseStatusException(HttpStatus.UNAUTHORIZED, "Identifiants incorrects")
        }

        return JoueurDto(
            id = credentials.id,
            pseudo = credentials.pseudo,
            email = credentials.email,
            score = credentials.score,
        )
    }

    @PostMapping
    fun create(@RequestBody request: CreateJoueurRequestDto): ResponseEntity<JoueurDto> {
        val pseudo = request.pseudo.trim()
        val email = request.email.trim()
        val motDePasse = request.motDePasse

        if (pseudo.isBlank()) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Pseudo obligatoire")
        }
        if (!email.contains("@") || !email.contains(".")) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Email invalide")
        }
        if (motDePasse.length < 4) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Mot de passe trop court (4 caracteres min)")
        }

        return try {
            val joueur = joueurRepository.create(
                pseudo = pseudo,
                email = email,
                motDePasseHash = passwordService.encode(motDePasse),
            )
            ResponseEntity.status(HttpStatus.CREATED).body(joueur)
        } catch (e: DataIntegrityViolationException) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Pseudo ou email deja utilise")
        }
    }

    @GetMapping("/{id}")
    fun joueur(@PathVariable id: Long): JoueurDto = joueurRepository.findById(id)
        ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Joueur introuvable")

    @GetMapping("/{id}/cartes")
    fun cartes(@PathVariable id: Long): List<CarteInventaireDto> {
        if (!joueurRepository.existsById(id)) {
            throw ResponseStatusException(HttpStatus.NOT_FOUND, "Joueur introuvable")
        }
        return carteRepository.inventaire(id)
    }

    @PatchMapping("/{id}/position")
    fun updatePosition(
        @PathVariable id: Long,
        @RequestBody request: UpdatePositionRequestDto,
    ): ResponseEntity<Void> {
        if (request.latitude !in -90.0..90.0) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Latitude invalide")
        }
        if (request.longitude !in -180.0..180.0) {
            throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Longitude invalide")
        }
        if (!joueurRepository.existsById(id)) {
            throw ResponseStatusException(HttpStatus.NOT_FOUND, "Joueur introuvable")
        }

        positionStore.mettreAJour(id, request.latitude, request.longitude)
        return ResponseEntity.noContent().build()
    }
}
