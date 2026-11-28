package com.geopeople.dto

data class CarteDto(
    val id: Long,
    val idPersonnage: Long,
    val prenomPersonnage: String?,
    val nomPersonnage: String,
    val puissance: Double,
    val nomRelation: String?,
    val nomLieu: String?,
    val latitude: Double,
    val longitude: Double,
)
