package com.geopeople.dto

data class PersonnageDto(
    val id: Long,
    val idWiki: String,
    val prenom: String?,
    val nom: String,
    val dateNaissance: String?,
    val dateDeces: String?,
)
