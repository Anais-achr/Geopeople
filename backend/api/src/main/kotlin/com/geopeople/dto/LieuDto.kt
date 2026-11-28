package com.geopeople.dto

data class LieuDto(
    val id: Long,
    val nom: String,
    val typeLien: String,
    val latitude: Double,
    val longitude: Double,
)
