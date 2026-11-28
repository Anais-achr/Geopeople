package com.geopeople.dto

data class JoueurDto(
    val id: Long,
    val pseudo: String,
    val email: String,
    val score: Int,
)