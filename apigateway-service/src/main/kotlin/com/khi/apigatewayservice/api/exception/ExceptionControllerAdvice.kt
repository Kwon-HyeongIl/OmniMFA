package com.khi.apigatewayservice.api.exception

import com.khi.apigatewayservice.api.api.ApiResponse
import com.khi.apigatewayservice.api.exception.type.JwtException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

@RestControllerAdvice
class ExceptionControllerAdvice {

    @ExceptionHandler(JwtException::class)
    fun handleJwtException(exception: JwtException): ResponseEntity<ApiResponse<*>> =
        ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(ApiResponse.error(exception.message ?: ""))

    @ExceptionHandler(Exception::class)
    fun handleException(exception: Exception): ResponseEntity<ApiResponse<*>> =
        ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(ApiResponse.error(exception.message ?: ""))
}
