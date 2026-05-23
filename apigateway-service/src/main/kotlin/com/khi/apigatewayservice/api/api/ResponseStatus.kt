package com.khi.apigatewayservice.api.api

import com.fasterxml.jackson.annotation.JsonValue

enum class ResponseStatus(@JsonValue val code: String) {

    SUCCESS("success"),
    FAILURE("failure"),
    ERROR("error")
}
