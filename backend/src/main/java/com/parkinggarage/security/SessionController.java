package com.parkinggarage.security;

import com.parkinggarage.audit.AuditAction;
import com.parkinggarage.audit.AuditNotice;
import com.parkinggarage.common.ApiException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Locale;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "3. Login", description = "Login is off at first. While it is on, every call needs a signed-in user with the right role.")
public class SessionController {

    /** Refuses half of a two-part character (a lone surrogate), which cannot be stored or hashed. */
    private static final String WHOLE_CHARACTERS = "[^\\p{Cs}]*";

    /** user is null when nobody is signed in. */
    public record SessionResponse(
            @Schema(description = "true while login is on") boolean loginRequired,
            @Schema(description = "false where login is always on") boolean canBeSwitched,
            @Schema(description = "Who is signed in. Empty (null) when nobody is") UserResponse user) {}

    public record UserResponse(
            @Schema(description = "User name", example = "attendant") String username,
            @Schema(description = "attendant or admin", example = "attendant") String role) {}

    public record SignInRequest(
            @Schema(description = "User name. Capitals do not matter", example = "attendant")
            @NotBlank(message = "Enter your user name.")
            @Pattern(regexp = WHOLE_CHARACTERS, message = "This user name holds a character that is not valid.")
            @Size(max = 50, message = "This user name is too long.") String username,
            @Schema(description = "Password", example = "your password")
            @NotBlank(message = "Enter your password.")
            @Pattern(regexp = WHOLE_CHARACTERS, message = "This password holds a character that is not valid.")
            @Size(max = 200, message = "This password is too long.") String password) {

        /** Keeps the password out of logs if this object is ever printed. */
        @Override
        public String toString() {
            return "SignInRequest[hidden]";
        }
    }

    public record LoginSettingRequest(
            @Schema(description = "true switches login on, false switches it off", example = "true")
            @NotNull(message = "Say whether login is required.") Boolean required) {}

    /** Each password check needs 16 MB of memory, so a crowd at the door must not be checked all at once. */
    private static final int CHECKS_AT_ONCE = 8;
    private static final int LONGEST_WAIT_SECONDS = 2;

    private final Semaphore checks = new Semaphore(CHECKS_AT_ONCE, true); // First come, first served.

    private final LoginSwitch login;
    private final RateLimiter limiter;
    private final AuthenticationManager signInCheck;
    private final AppUserRepository users;
    private final SecurityContextRepository contexts;
    private final SessionAuthenticationStrategy atSignIn;
    private final ApplicationEventPublisher events;

    SessionController(LoginSwitch login, RateLimiter limiter, AuthenticationManager signInCheck,
            AppUserRepository users, SecurityContextRepository contexts, SessionAuthenticationStrategy atSignIn,
            ApplicationEventPublisher events) {
        this.login = login;
        this.limiter = limiter;
        this.signInCheck = signInCheck;
        this.users = users;
        this.contexts = contexts;
        this.atSignIn = atSignIn;
        this.events = events;
    }

    /** Tells the website whether to ask for a sign-in, and who is signed in. */
    @GetMapping("/session")
    @Operation(summary = "See whether login is on, and who is signed in", description = """
            Open to everyone. Call it first: `loginRequired` says whether the other calls need a sign-in.""")
    @ApiResponse(responseCode = "200", description = "The login state")
    SessionResponse session() {
        return new SessionResponse(login.isOn(), login.canBeSwitched(), CurrentUser.get()
                .map(u -> new UserResponse(u.username(), u.role().name().toLowerCase(Locale.ROOT))).orElse(null));
    }

    @PostMapping("/session")
    @Operation(summary = "Sign in", description = """
            Starts a session and sends it as a cookie, which the browser returns with every call. It ends after 30 minutes\nwithout use. At most 5 tries a minute for one user name.""")
    @ApiResponse(responseCode = "200", description = "Signed in. The answer says who and with which role")
    @ApiResponse(responseCode = "401", description = "The user name or password is not right (`wrong_sign_in`)")
    @ApiResponse(responseCode = "409", description = "Login is off, so there is no need to sign in (`login_is_off`)")
    SessionResponse signIn(@Valid @RequestBody SignInRequest body, HttpServletRequest request,
            HttpServletResponse response) {
        if (!login.isOn()) {
            throw ApiException.conflict("login_is_off", "Login is switched off, so there is no need to sign in.");
        }
        String username = body.username().strip().toLowerCase(Locale.ROOT);
        limiter.countSignIn(username);

        Authentication user;
        try {
            user = check(username, body.password());
        } catch (BadCredentialsException e) {
            // People sometimes type a password in the name field, so only known names are recorded.
            events.publishEvent(new AuditNotice(AuditAction.SIGN_IN_FAILED,
                    users.existsByUsername(username) ? "User " + username : "Unknown user name"));
            throw e;
        }

        atSignIn.onAuthentication(user, request, response);
        // Reading the new token sends it with this answer, so the next change can use it at once.
        ((CsrfToken) request.getAttribute(CsrfToken.class.getName())).getToken();

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(user);
        SecurityContextHolder.setContext(context);
        contexts.saveContext(context, request, response);
        events.publishEvent(new AuditNotice(AuditAction.SIGNED_IN));
        return session();
    }

    /** Known and unknown names wait in the same line, so waiting does not tell which names exist. */
    private Authentication check(String username, String password) {
        try {
            if (!checks.tryAcquire(LONGEST_WAIT_SECONDS, TimeUnit.SECONDS)) {
                throw tooManyAtOnce();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw tooManyAtOnce();
        }
        try {
            return signInCheck.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(username, password));
        } finally {
            checks.release();
        }
    }

    private static ApiException tooManyAtOnce() {
        return ApiException.unavailable("too_busy", "Many people are signing in right now. Try again in a moment.");
    }

    @DeleteMapping("/session")
    @Operation(summary = "Sign out", description = """
            Ends the session at once. Without a session it does nothing.""")
    @ApiResponse(responseCode = "204", description = "Signed out. The answer is empty")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void signOut(HttpServletRequest request, HttpServletResponse response) {
        if (CurrentUser.get().isPresent()) {
            events.publishEvent(new AuditNotice(AuditAction.SIGNED_OUT));
            endSession(request, response);
        }
    }

    @PutMapping("/login-setting")
    @Operation(summary = "Switch login on or off for everyone", description = """
            While login is off, anyone can switch it on. While it is on, only an admin can switch it off.\nEither way, your own session ends.""")
    @ApiResponse(responseCode = "200", description = "The new login state")
    @ApiResponse(responseCode = "409", description = "Login is always on here (`login_always_on`)")
    SessionResponse changeLogin(@Valid @RequestBody LoginSettingRequest body, HttpServletRequest request,
            HttpServletResponse response) {
        login.set(body.required());
        // Whoever switches login on or off starts again from a clean session.
        endSession(request, response);
        return session();
    }

    private void endSession(HttpServletRequest request, HttpServletResponse response) {
        new SecurityContextLogoutHandler().logout(request, response,
                SecurityContextHolder.getContext().getAuthentication());
    }
}
