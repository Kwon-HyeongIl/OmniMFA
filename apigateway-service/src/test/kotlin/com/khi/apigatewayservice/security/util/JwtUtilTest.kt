package com.khi.apigatewayservice.security.util

import com.khi.apigatewayservice.body.util.JwtUtil
import io.jsonwebtoken.Jwts
import io.jsonwebtoken.security.Keys
import org.assertj.core.api.AssertionsForClassTypes.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import java.nio.charset.StandardCharsets
import java.util.Date

class JwtUtilTest {

    private val secret = "0123456789012345678901234567890123456789"
    private lateinit var key: javax.crypto.SecretKey
    private lateinit var util: JwtUtil

    @BeforeEach
    fun setUp() {
        key = Keys.hmacShaKeyFor(secret.toByteArray(StandardCharsets.UTF_8))
        util = JwtUtil(secret)
    }

    @Test
    @DisplayName("유효한 토큰 검증 통과 여부")
    fun isExpiredTest_validToken() {
        val validToken = Jwts.builder()
            .claim("tokenType", "ACCESS")
            .claim("uid", "u-123")
            .claim("role", "ROLE_USER")
            .expiration(Date(System.currentTimeMillis() + 5_000))
            .signWith(key)
            .compact()

        assertThat(util.isExpired(validToken)).isFalse()
    }

    @Test
    @DisplayName("만료된 토큰 검증 실패 여부")
    fun isExpiredTest_expiredToken() {
        val expiredToken = Jwts.builder()
            .claim("tokenType", "ACCESS")
            .claim("uid", "u-123")
            .claim("role", "ROLE_USER")
            .expiration(Date(System.currentTimeMillis() - 1000))
            .signWith(key)
            .compact()

        assertThat(util.isExpired(expiredToken)).isTrue()
    }
}
