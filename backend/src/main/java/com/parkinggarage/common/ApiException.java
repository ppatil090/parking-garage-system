package com.parkinggarage.common;

import java.util.Map;
import org.springframework.http.HttpStatus;

/** A request we understood but refuse. The code is stable for programs; the message is for people. */
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;
    private final Map<String, Object> details;

    private ApiException(HttpStatus status, String code, String message, Map<String, Object> details) {
        super(message);
        this.status = status;
        this.code = code;
        this.details = details;
    }

    public static ApiException badRequest(String code, String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, code, message, Map.of());
    }

    public static ApiException notFound(String code, String message) {
        return new ApiException(HttpStatus.NOT_FOUND, code, message, Map.of());
    }

    public static ApiException conflict(String code, String message) {
        return new ApiException(HttpStatus.CONFLICT, code, message, Map.of());
    }

    public static ApiException paymentRequired(String code, String message, long amountPaise) {
        return new ApiException(HttpStatus.PAYMENT_REQUIRED, code, message, Map.of("amountPaise", amountPaise));
    }

    /** An outside service did not answer. Trying again must be safe. */
    public static ApiException unavailable(String code, String message) {
        return new ApiException(HttpStatus.SERVICE_UNAVAILABLE, code, message, Map.of());
    }

    public HttpStatus status() {
        return status;
    }

    public String code() {
        return code;
    }

    /** Extra values for programs, beside the message. */
    public Map<String, Object> details() {
        return details;
    }
}
