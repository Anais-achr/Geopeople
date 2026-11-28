package com.geopeople.dto

import java.time.Instant

data class CarteInventaireDto(
    val id: Long,
    val idPersonnage: Long,
    val nomPersonnage: String,
    val prenom: String? = null,
    val nom: String? = null,
    val dateNaissance: String? = null,
    val dateDeces: String? = null,
    val puissance: Double,
    val latitude: Double,
    val longitude: Double,
    val nomRelation: String? = null,
    val nomLieu: String? = null,
    val dateObtention: Instant?,
    val modeObtention: String?,
)