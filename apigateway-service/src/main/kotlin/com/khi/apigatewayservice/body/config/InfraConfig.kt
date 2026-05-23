package com.khi.apigatewayservice.body.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder

@Configuration
class InfraConfig {

    @Bean
    fun bCryptPasswordEncoder() = BCryptPasswordEncoder()
}
