package com.khi.apigatewayservice.body.repository

import org.springframework.data.redis.core.ReactiveStringRedisTemplate
import org.springframework.stereotype.Repository
import reactor.core.publisher.Mono

@Repository
class RedisRepository(
    private val reactiveRedisTemplate: ReactiveStringRedisTemplate
) {

    fun getHashedSecretByProductId(productId: String): Mono<String> =
        reactiveRedisTemplate.opsForValue().get("product:auth:$productId")

    fun saveHashedSecretByProductId(productId: String, hashedSecret: String): Mono<Boolean> =
        reactiveRedisTemplate.opsForValue().set("product:auth:$productId", hashedSecret)
}
