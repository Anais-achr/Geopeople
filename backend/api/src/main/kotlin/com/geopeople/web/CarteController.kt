package com.geopeople.web

import com.geopeople.dto.CaptureRequestDto
import com.geopeople.dto.CaptureResultDto
import com.geopeople.dto.CarteDto
import com.geopeople.repository.CarteRepository
import com.geopeople.service.CaptureService
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException

@RestController
@RequestMapping("/api/cartes")
class CarteController(
    private val repository: CarteRepository,
    private val captureService: CaptureService,
) {

    @GetMapping("/all")
    fun allCartes() : List<CarteDto> = repository.findAll()

    @GetMapping("/proches")
    fun proches(
        @RequestParam lat: Double,
        @RequestParam lon: Double,
        @RequestParam(defaultValue = "500") rayon: Int,
    ): List<CarteDto> = repository.findProches(lat, lon, rayon)

    @GetMapping("/{id}")
    fun carte(@PathVariable id: Long): CarteDto =
        repository.findById(id)
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "Carte introuvable")

    @PostMapping("/{id}/capture")
    fun capturer(
        @PathVariable id: Long,
        @RequestBody request: CaptureRequestDto,
    ): CaptureResultDto = captureService.capturer(
        id,
        request.joueurId,
        request.latitude,
        request.longitude,
    )

    @PostMapping("/{id}/release")
    fun liberer(
        @PathVariable id: Long,
        @RequestBody request: CaptureRequestDto,
    ): ResponseEntity<Void> {
        captureService.liberer(id, request.joueurId)
        return ResponseEntity.noContent().build()
    }
}
