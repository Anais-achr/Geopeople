package com.geopeople.service

import com.geopeople.dto.CaptureResultDto
import com.geopeople.geo.Geo
import com.geopeople.repository.CarteRepository
import com.geopeople.repository.JoueurRepository
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException

@Service
class CaptureService(
    private val carteRepository: CarteRepository,
    private val joueurRepository: JoueurRepository,
    @Value("\${geopeople.capture.distance-max-m:50}") private val distanceMaxM: Double,
) {
    @Transactional
    fun capturer(carteId: Long, joueurId: Long, latitude: Double, longitude: Double): CaptureResultDto {
        if (!joueurRepository.existsById(joueurId)) {
            throw ResponseStatusException(HttpStatus.NOT_FOUND, "Joueur introuvable")
        }

        val carte = carteRepository.findById(carteId)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Carte introuvable")

        val info = carteRepository.infoAcquisition(carteId)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Carte introuvable")

        if (info.statut != "disponible") {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Carte deja capturee ou indisponible")
        }
        if (carteRepository.joueurPossedePersonnage(joueurId, info.idPersonnage)) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Personnage deja dans votre collection")
        }

        val distanceM = Geo.distanceMetres(latitude, longitude, carte.latitude, carte.longitude)
        if (distanceM > distanceMaxM) {
            throw ResponseStatusException(
                HttpStatus.CONFLICT,
                "Trop loin de la carte (${distanceM.toInt()} m, max ${distanceMaxM.toInt()} m)",
            )
        }

        val acquise = carteRepository.acquerir(carteId, joueurId)
        if (!acquise) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Carte deja capturee")
        }

        carteRepository.enregistrerHistoriqueCapture(carteId, joueurId)
        return CaptureResultDto(carteId = carteId, joueurId = joueurId, statut = "capturee")
    }

    @Transactional
    fun liberer(carteId: Long, joueurId: Long) {
        if (!joueurRepository.existsById(joueurId)) {
            throw ResponseStatusException(HttpStatus.NOT_FOUND, "Joueur introuvable")
        }
        if (!carteRepository.liberer(carteId, joueurId)) {
            throw ResponseStatusException(HttpStatus.CONFLICT, "Carte non liberable")
        }
    }
}
