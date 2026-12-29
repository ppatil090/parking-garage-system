package com.parkinggarage.common;

import com.parkinggarage.audit.AuditAction;
import com.parkinggarage.audit.AuditNotice;
import com.parkinggarage.security.CurrentUser;
import com.parkinggarage.security.TooManyRequestsException;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.apache.tomcat.util.http.InvalidParameterException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.security.web.firewall.RequestRejectedException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.transaction.TransactionTimedOutException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Turns every failure into the same JSON shape (RFC 9457), without internal details. */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    public record FieldProblem(String field, String message) {}

    private final ApplicationEventPublisher events;

    ApiExceptionHandler(ApplicationEventPublisher events) {
        this.events = events;
    }

    @ExceptionHandler(ApiException.class)
    ResponseEntity<ProblemDetail> refused(ApiException e) {
        ProblemDetail body = problem(e.status(), e.code(), e.getMessage());
        e.details().forEach(body::setProperty);
        var answer = ResponseEntity.status(e.status());
        if (e.status() == HttpStatus.SERVICE_UNAVAILABLE) {
            answer.header(HttpHeaders.RETRY_AFTER, "2");
        }
        return answer.body(body);
    }

    /** Two people acted at the same moment. The database let one through and stopped this one. */
    @ExceptionHandler({OptimisticLockingFailureException.class, DataIntegrityViolationException.class})
    ProblemDetail lostTheRace(Exception e) {
        return problem(HttpStatus.CONFLICT, "changed_by_someone_else",
                "Someone else changed this at the same moment. Refresh and try again.");
    }

    /** The database is busy or away. Nothing was saved, so trying again is safe. */
    @ExceptionHandler({PessimisticLockingFailureException.class, QueryTimeoutException.class,
        TransactionTimedOutException.class, CannotCreateTransactionException.class,
        DataAccessResourceFailureException.class, InternalAuthenticationServiceException.class})
    ResponseEntity<ProblemDetail> tookTooLong(Exception e) {
        log.warn("The database did not answer in time: {}", e.getClass().getSimpleName());
        return retryLater(HttpStatus.SERVICE_UNAVAILABLE, 2, "too_busy",
                "The parking service is busy. Nothing was saved. Try again in a moment.");
    }

    @ExceptionHandler(TooManyRequestsException.class)
    ResponseEntity<ProblemDetail> tooMany(TooManyRequestsException e) {
        return retryLater(HttpStatus.TOO_MANY_REQUESTS, e.retryAfterSeconds(), "too_many_requests", e.getMessage());
    }

    /** The same answer for a wrong name and a wrong password, so that names cannot be guessed. */
    @ExceptionHandler(BadCredentialsException.class)
    ProblemDetail wrongSignIn(BadCredentialsException e) {
        return problem(HttpStatus.UNAUTHORIZED, "wrong_sign_in", "The user name or password is not right.");
    }

    @ExceptionHandler(AuthenticationException.class)
    ProblemDetail notSignedIn(AuthenticationException e) {
        return problem(HttpStatus.UNAUTHORIZED, "sign_in_required", "Sign in to continue.");
    }

    @ExceptionHandler(CsrfException.class)
    ProblemDetail oldPage(CsrfException e) {
        return problem(HttpStatus.FORBIDDEN, "page_out_of_date", "This page is out of date. Refresh it and try again.");
    }

    @ExceptionHandler(AccessDeniedException.class)
    ProblemDetail notAllowed(AccessDeniedException e, HttpServletRequest request) {
        if (CurrentUser.get().isEmpty()) {
            return problem(HttpStatus.UNAUTHORIZED, "sign_in_required", "Sign in to continue.");
        }
        String address = request.getMethod() + " " + request.getRequestURI();
        events.publishEvent(new AuditNotice(AuditAction.ACCESS_REFUSED,
                address.substring(0, Math.min(address.length(), 200))));
        return problem(HttpStatus.FORBIDDEN, "not_allowed", "Your role does not allow this.");
    }

    /**
     * Refused by Spring's firewall, or unreadable for the server, such as %zz. The exception repeats what was
     * sent, which can be a plate, so its message is neither logged nor returned.
     */
    @ExceptionHandler({RequestRejectedException.class, InvalidParameterException.class})
    ProblemDetail unreadable(Exception e) {
        return problem(HttpStatus.BAD_REQUEST, "invalid_request",
                "The address, the host name or a value in this request is not valid.");
    }

    @ExceptionHandler(Exception.class)
    ProblemDetail unexpected(Exception e) {
        log.error("Unexpected error: {}", withoutMessages(e));
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "internal_error",
                "Something went wrong on our side. Try again.");
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException e,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<FieldProblem> fields = e.getBindingResult().getFieldErrors().stream()
                .map(f -> new FieldProblem(f.getField(), f.getDefaultMessage())).toList();
        ProblemDetail body = problem(HttpStatus.BAD_REQUEST, "invalid_input",
                fields.isEmpty() ? "The request is not valid." : fields.getFirst().message());
        body.setProperty("errors", fields);
        return handleExceptionInternal(e, body, headers, status, request);
    }

    /** Spring's own message repeats the value and names Java types. This one helps the caller. */
    @Override
    protected ResponseEntity<Object> handleTypeMismatch(TypeMismatchException e, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        String field = e.getPropertyName();
        return handleExceptionInternal(e, problem(HttpStatus.BAD_REQUEST, "invalid_request",
                field == null ? "A value is not valid." : "The value for " + field + " is not valid."),
                headers, status, request);
    }

    /** Gives Spring's own refusals (bad JSON, unknown path, wrong method) a code as well. */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception e, Object body, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        ResponseEntity<Object> response = super.handleExceptionInternal(e, body, headers, status, request);
        if (response != null && response.getBody() instanceof ProblemDetail p
                && (p.getProperties() == null || !p.getProperties().containsKey("code"))) {
            p.setProperty("code", status.value() == 404 ? "not_found" : "invalid_request");
        }
        return response;
    }

    /** What failed and where. Messages are left out, because they can repeat input, such as a plate. */
    private static String withoutMessages(Throwable e) {
        StringBuilder text = new StringBuilder();
        for (Throwable t = e; t != null; t = t.getCause()) {
            text.append(t.getClass().getName());
            for (StackTraceElement place : t.getStackTrace()) {
                text.append("\n\tat ").append(place);
            }
            text.append("\ncaused by: ");
        }
        return text.append("nothing further").toString();
    }

    private static ResponseEntity<ProblemDetail> retryLater(HttpStatus status, long seconds, String code,
            String message) {
        return ResponseEntity.status(status).header(HttpHeaders.RETRY_AFTER, String.valueOf(seconds))
                .body(problem(status, code, message));
    }

    static ProblemDetail problem(HttpStatusCode status, String code, String message) {
        ProblemDetail p = ProblemDetail.forStatusAndDetail(status, message);
        p.setProperty("code", code);
        return p;
    }
}
