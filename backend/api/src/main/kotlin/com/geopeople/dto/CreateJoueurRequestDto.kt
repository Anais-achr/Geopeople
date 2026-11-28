package com.geopeople.dto

data class CreateJoueurRequestDto(
    val pseudo: String,
    val email: String,
    val motDePasse: String,
)
