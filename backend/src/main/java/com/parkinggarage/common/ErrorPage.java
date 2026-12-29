package com.parkinggarage.common;

import io.swagger.v3.oas.annotations.Hidden;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.webmvc.error.ErrorController;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Takes the place of Spring's own error answer, so that failures outside our code have the same shape too. */
@Hidden
@RestController
class ErrorPage implements ErrorController {

    @RequestMapping("/error")
    ResponseEntity<ProblemDetail> error(HttpServletRequest request) {
        // The server sets the status when it sends a failure here. Without one, somebody typed the address.
        HttpStatusCode status = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE) instanceof Integer code
                ? HttpStatusCode.valueOf(code) : HttpStatus.NOT_FOUND;
        return ResponseEntity.status(status).body(describe(status));
    }

    private static ProblemDetail describe(HttpStatusCode status) {
        if (status.value() == 404) {
            return ApiExceptionHandler.problem(status, "not_found", "There is nothing at this address.");
        }
        return status.is5xxServerError()
                ? ApiExceptionHandler.problem(status, "internal_error", "Something went wrong on our side. Try again.")
                : ApiExceptionHandler.problem(status, "invalid_request", "The request is not valid.");
    }
}
