package com.khi.apigatewayservice.body.filter

import com.khi.apigatewayservice.api.exception.type.JwtException
import com.khi.apigatewayservice.body.enumeration.JwtTokenType
import com.khi.apigatewayservice.body.util.JwtUtil
import io.jsonwebtoken.ExpiredJwtException
import org.slf4j.LoggerFactory
import org.springframework.cloud.gateway.filter.GatewayFilterChain
import org.springframework.cloud.gateway.filter.GlobalFilter
import org.springframework.http.HttpMethod
import org.springframework.stereotype.Component
import org.springframework.web.server.ServerWebExchange
import reactor.core.publisher.Mono

@Component
class JwtValidateFilter(
    private val jwtUtil: JwtUtil
) : GlobalFilter {

    private val log = LoggerFactory.getLogger(javaClass)

    companion object {
        private val ALLOWED_PATHS = mapOf(
            "/security/join" to setOf(HttpMethod.POST),
            "/security/login" to setOf(HttpMethod.POST),
            "/security/logout" to setOf(HttpMethod.POST),
            "/security/jwt/reissue" to setOf(HttpMethod.POST),

            "/swagger-ui/index.html" to setOf(HttpMethod.GET),
            "/swagger-ui/swagger-ui.css" to setOf(HttpMethod.GET),
            "/swagger-ui/index.css" to setOf(HttpMethod.GET),
            "/swagger-ui/swagger-ui-bundle.js" to setOf(HttpMethod.GET),
            "/swagger-ui/swagger-ui-standalone-preset.js" to setOf(HttpMethod.GET),
            "/swagger-ui/swagger-initializer.js" to setOf(HttpMethod.GET),
            "/v3/api-docs/swagger-config" to setOf(HttpMethod.GET),
            "/v3/api-docs" to setOf(HttpMethod.GET),

            "/totp/setup" to setOf(HttpMethod.POST),
            "/totp/verify" to setOf(HttpMethod.POST),

            "/totp/test/rest/setup" to setOf(HttpMethod.POST),
            "/totp/test/grpc/setup" to setOf(HttpMethod.POST),

            "/actuator/health" to setOf(HttpMethod.GET),

            "/onboarding/test" to setOf(HttpMethod.POST)
        )
    }

    override fun filter(exchange: ServerWebExchange, chain: GatewayFilterChain): Mono<Void> {
        val path = exchange.request.uri.rawPath
        val method = exchange.request.method

        if (isAllowed(path, method)) {
            log.info("JwtValidateFilter - 허용된 URL: {} {}", method, path)
            return chain.filter(exchange)
        }

        log.info("JwtValidateFilter 실행")

        val fullToken = exchange.request.headers.getFirst("Authorization")

        // Access 토큰 존재 유무 및 형식 확인
        val accessToken = fullToken
            ?.takeIf { it.startsWith("Bearer ") }
            ?.substring(7)
            ?: throw JwtException("액세스 토큰이 존재하지 않거나 형식이 잘못 되었습니다.")

        // Access 토큰 만료 여부 확인
        try {
            jwtUtil.isExpired(accessToken)
        } catch (e: ExpiredJwtException) {
            throw JwtException("액세스 토큰이 만료되었습니다.")
        }

        // Access 토큰 타입 확인
        val tokenType = jwtUtil.getTokenType(accessToken)
        if (tokenType != JwtTokenType.ACCESS) {
            throw JwtException("토큰 타입이 액세스 타입과 일치하지 않습니다.")
        }

        log.info("Access 토큰 검증 완료")

        val uid = jwtUtil.getUid(accessToken)
        val role = jwtUtil.getRole(accessToken)

        // 인증 정보를 마이크로 서비스로 송신
        val mutatedRequest = exchange.request.mutate()
            .header("Uid", uid)
            .header("Role", role)
            .build()

        val mutatedExchange = exchange.mutate().request(mutatedRequest).build()

        return chain.filter(mutatedExchange)
    }

    private fun isAllowed(path: String, method: HttpMethod): Boolean =
        ALLOWED_PATHS[path]?.contains(method) == true
}
