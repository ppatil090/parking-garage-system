package com.parkinggarage.security;

import com.parkinggarage.audit.AuditAction;
import com.parkinggarage.audit.AuditNotice;
import com.parkinggarage.common.ApiException;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Locale;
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
@Tag(name = "Login")
public class SessionController {

    /** user is null when nobody is signed in. */
    public record SessionResponse(boolean loginRequired, boolean canBeSwitched, UserResponse user) {}

    public record UserResponse(String username, String role) {}

    public record SignInRequest(
            @NotBlank(message = "Enter your user name.")
            @Size(max = 50, message = "This user name is too long.") String username,
            @NotBlank(message = "Enter your password.")
            @Size(max = 200, message = "This password is too long.") String password) {

        /** Keeps the password out of logs if this object is ever printed. */
        @Override
        public String toString() {
            return "SignInRequest[hidden]";
        }
    }

    public record LoginSettingRequest(@NotNull(message = "Say whether login is required.") Boolean required) {}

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
    SessionResponse session() {
        return new SessionResponse(login.isOn(), login.canBeSwitched(), CurrentUser.get()
                .map(u -> new UserResponse(u.username(), u.role().name().toLowerCase(Locale.ROOT))).orElse(null));
    }

    @PostMapping("/session")
    SessionResponse signIn(@Valid @RequestBody SignInRequest body, HttpServletRequest request,
            HttpServletResponse response) {
        if (!login.isOn()) {
            throw ApiException.conflict("login_is_off", "Login is switched off, so there is no need to sign in.");
        }
        String username = body.username().strip().toLowerCase(Locale.ROOT);
        limiter.countSignIn(username);

        Authentication user;
        try {
            user = signInCheck.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(username, body.password()));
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

    @DeleteMapping("/session")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void signOut(HttpServletRequest request, HttpServletResponse response) {
        if (CurrentUser.get().isPresent()) {
            events.publishEvent(new AuditNotice(AuditAction.SIGNED_OUT));
            endSession(request, response);
        }
    }

    @PutMapping("/login-setting")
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
