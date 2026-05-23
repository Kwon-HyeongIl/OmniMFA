package com.khi.apigatewayservice.body.filter

import com.khi.apigatewayservice.body.repository.RedisRepository
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.cloud.gateway.filter.GatewayFilterChain
import org.springframework.cloud.gateway.filter.GlobalFilter
import org.springframework.http.HttpMethod
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.stereotype.Component
import org.springframework.web.reactive.function.client.WebClient
import org.springframework.web.server.ServerWebExchange
import reactor.core.publisher.Mono

@Component
class ProductValidateFilter(
    private val redisRepository: RedisRepository,
    private val bCryptPasswordEncoder: BCryptPasswordEncoder,
    private val webClientBuilder: WebClient.Builder,
    @Value("\${onboarding.service.url}") private val onboardingServiceUrl: String
) : GlobalFilter {

    private val log = LoggerFactory.getLogger(javaClass)

    companion object {
        private val VALIDATE_PATHS = mapOf(
            "/totp/setup" to setOf(HttpMethod.POST),
            "/totp/verify" to setOf(HttpMethod.POST),

            "/totp/test/rest/setup" to setOf(HttpMethod.POST),
            "/totp/test/grpc/setup" to setOf(HttpMethod.POST)
        )
    }

    override fun filter(exchange: ServerWebExchange, chain: GatewayFilterChain): Mono<Void> {
        val path = exchange.request.uri.rawPath
        val method = exchange.request.method

        if (!isValidationRequired(path, method)) {
            log.info("ProductValidateFilter - 허용된 URL: {} {}", method, path)
            return chain.filter(exchange)
        }

        log.info("ProductValidateFilter 실행")

        // 헤더에서 제품 인증 정보 추출
        val productId = exchange.request.headers.getFirst("Product-Id")
        val productSecret = exchange.request.headers.getFirst("Product-Secret")

        if (productId == null || productSecret == null) {
            throw RuntimeException("제품 인증 정보가 비었습니다.")
        }

        // Redis에서 제품 ID에 따른 해시된 제품 키 조회 (캐시 미스 시 onboarding-service에서 조회)
        return getHashedSecretWithFallback(productId)
            .switchIfEmpty(Mono.error(RuntimeException("일치하는 제품 ID가 존재하지 않습니다.")))
            .flatMap { hashedSecret ->
                if (bCryptPasswordEncoder.matches(productSecret, hashedSecret)) {
                    log.info("제품 인증 성공, 제품 아이디: {}", productId)
                    chain.filter(exchange)
                } else {
                    log.info("제품 인증 실패, 제품 아이디: {}", productId)
                    Mono.error(RuntimeException("제품 Secret이 일치하지 않습니다."))
                }
            }
    }

    // Redis에서 해시된 제품 시크릿을 조회하고, 캐시 미스 시 onboarding-service에서 조회하여 Redis에 저장
    private fun getHashedSecretWithFallback(productId: String): Mono<String> =
        redisRepository.getHashedSecretByProductId(productId)
            .doOnNext { log.info("Redis 캐시 히트, productId: {}", productId) }
            .switchIfEmpty(
                Mono.defer {
                    fetchFromOnboardingService(productId)
                        .doOnNext { log.info("onboarding-service에서 조회 성공, productId: {}", productId) }
                        .flatMap { secret ->
                            redisRepository.saveHashedSecretByProductId(productId, secret)
                                .doOnNext { log.info("Redis에 캐시 저장 완료, productId: {}", productId) }
                                .thenReturn(secret)
                        }
                }
            )

    // onboarding-service에서 해시된 제품 시크릿 조회
    private fun fetchFromOnboardingService(productId: String): Mono<String> {
        log.info("Redis 캐시 미스, onboarding-service에서 조회, productId: {}", productId)

        return webClientBuilder.build()
            .get()
            .uri("$onboardingServiceUrl/onboarding/product/internal/{productId}/secret", productId)
            .retrieve()
            .bodyToMono(String::class.java)
            .onErrorResume { e ->
                log.error("onboarding-service 조회 실패, productId: {}, error: {}", productId, e.message)
                Mono.empty()
            }
    }

    private fun isValidationRequired(path: String, method: HttpMethod): Boolean =
        VALIDATE_PATHS[path]?.contains(method) == true
}
