package com.khi.apigatewayservice.body.util

import com.khi.apigatewayservice.body.enumeration.JwtTokenType
import io.jsonwebtoken.ExpiredJwtException
import io.jsonwebtoken.Jwts
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import java.nio.charset.StandardCharsets
import java.util.Date
import javax.crypto.spec.SecretKeySpec

@Component
class JwtUtil(@Value("\${jwt.secret}") secret: String) {

    private val secretKey = SecretKeySpec(
        secret.toByteArray(StandardCharsets.UTF_8),
        Jwts.SIG.HS256.key().build().algorithm
    )

    private fun parseClaims(token: String) =
        Jwts.parser().verifyWith(secretKey).build().parseSignedClaims(token).payload

    fun getTokenType(token: String): JwtTokenType =
        JwtTokenType.valueOf(parseClaims(token).get("tokenType", String::class.java))

    fun getUid(token: String): String =
        parseClaims(token).get("uid", String::class.java)

    fun getRole(token: String): String =
        parseClaims(token).get("role", String::class.java)

    fun isExpired(token: String): Boolean =
        try {
            parseClaims(token).expiration.before(Date())
        } catch (e: ExpiredJwtException) {
            true
        }
}
