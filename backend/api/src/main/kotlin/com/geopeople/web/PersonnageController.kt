package com.geopeople.web

import com.geopeople.dto.LieuDto
import com.geopeople.dto.PersonnageDto
import com.geopeople.repository.PersonnageRepository
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.server.ResponseStatusException

@RestController
@RequestMapping("/api/personnages")
class PersonnageController(private val repository: PersonnageRepository) {

    @GetMapping
    fun list(): List<PersonnageDto> = repository.findAll()

    @GetMapping("/{id}/lieux")
    fun lieux(@PathVariable id: Long): List<LieuDto> {
        if (repository.findById(id) == null) {
            throw ResponseStatusException(HttpStatus.NOT_FOUND, "Personnage introuvable")
        }
        return repository.findLieux(id)
    }
}
