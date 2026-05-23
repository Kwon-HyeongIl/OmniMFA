package com.khi.apigatewayservice.api.api

import org.springframework.validation.BindingResult
import org.springframework.validation.FieldError

data class ApiResponse<T>(
    val status: ResponseStatus,
    val message: String,
    val data: T?
) {
    companion object {

        /* 데이터가 있는 성공 응답 */
        fun <T> success(data: T): ApiResponse<T> =
            ApiResponse(ResponseStatus.SUCCESS, "요청이 정상적으로 처리되었습니다.", data)

        /* 데이터가 없는 성공 응답 */
        fun success(): ApiResponse<*> =
            ApiResponse(ResponseStatus.SUCCESS, "요청이 정상적으로 처리되었습니다.", null)

        /* 검증 실패 응답 */
        fun failure(bindingResult: BindingResult): ApiResponse<*> {
            val errors = bindingResult.allErrors.associate { error ->
                when (error) {
                    is FieldError -> error.field to error.defaultMessage
                    else -> error.objectName to error.defaultMessage
                }
            }
            return ApiResponse(ResponseStatus.FAILURE, "요청 값이 유효하지 않습니다.", errors)
        }

        /* 예외·비즈니스 오류 응답 */
        fun error(message: String): ApiResponse<*> =
            ApiResponse(ResponseStatus.ERROR, message, null)
    }
}
