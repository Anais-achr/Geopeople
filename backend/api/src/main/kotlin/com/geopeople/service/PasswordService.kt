package com.geopeople.service

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.stereotype.Service

@Service
class PasswordService {
    private val encoder = BCryptPasswordEncoder()

    fun encode(raw: String): String = encoder.encode(raw)

    fun matches(raw: String, encoded: String): Boolean = encoder.matches(raw, encoded)
}
