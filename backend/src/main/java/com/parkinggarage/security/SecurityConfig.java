package com.parkinggarage.security;

import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.PATCH;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;

import com.parkinggarage.common.FailureFilter;
import jakarta.servlet.DispatcherType;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.authorization.AuthorityAuthorizationManager;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.authentication.session.CompositeSessionAuthenticationStrategy;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextHolderFilter;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfAuthenticationStrategy;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.firewall.HttpFirewall;
import org.springframework.security.web.firewall.RequestRejectedHandler;
import org.springframework.security.web.firewall.StrictHttpFirewall;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;
import org.springframework.web.servlet.HandlerExceptionResolver;

/** Who may do what. The rules apply only while login is on; see {@link LoginSwitch}. */
@Configuration
public class SecurityConfig {

    private static final String API = "/api/v1";

    @Bean
    SecurityFilterChain rules(HttpSecurity http, LoginSwitch login, RateLimiter limiter,
            SecurityContextRepository contexts, CookieCsrfTokenRepository csrfTokens,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver failures) throws Exception {
        http.authorizeHttpRequests(r -> r
                .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                .requestMatchers("/health", "/api-docs", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                .requestMatchers(API + "/session").permitAll()

                // Without login nobody is known, so the audit log stays closed even while login is off.
                .requestMatchers(API + "/audit-events").hasRole(Role.ADMIN.name())
                .requestMatchers(PUT, API + "/payment-setting").access(needs(login, Role.ADMIN))
                .requestMatchers(PUT, API + "/login-setting").access(needs(login, Role.ADMIN))

                .requestMatchers(POST, API + "/floors/**", API + "/bays/**").access(needs(login, Role.ADMIN))
                .requestMatchers(PATCH, API + "/floors/**", API + "/bays/**").access(needs(login, Role.ADMIN))
                .requestMatchers(DELETE, API + "/floors/**", API + "/bays/**", API + "/spots/**")
                .access(needs(login, Role.ADMIN))

                // Changing a spot's number also needs an admin: see LayoutController.changeSpot.
                .requestMatchers(PATCH, API + "/spots/**").access(needs(login, Role.ATTENDANT))
                .requestMatchers(POST, API + "/check-ins", API + "/check-outs").access(needs(login, Role.ATTENDANT))
                .requestMatchers(GET, API + "/**").access(needs(login, Role.ATTENDANT))

                // Anything not listed above needs the highest role, so a forgotten rule fails safe.
                .anyRequest().access(needs(login, Role.ADMIN)));

        // Protects the cookie from being used by other websites. Without login there is no cookie to
        // protect, and other programs can call the API without fetching a token first.
        http.csrf(c -> c.spa().csrfTokenRepository(csrfTokens)
                .requireCsrfProtectionMatcher(r -> CsrfFilter.DEFAULT_CSRF_MATCHER.matches(r) && login.isOn()));

        http.securityContext(c -> c.securityContextRepository(contexts));
        // A plate search is part of the web address, so the browser must not pass the address on.
        http.headers(h -> h.referrerPolicy(r -> r.policy(ReferrerPolicy.NO_REFERRER)));
        http.requestCache(c -> c.disable());
        http.logout(c -> c.disable()); // SessionController signs out.
        http.exceptionHandling(e -> e
                .authenticationEntryPoint((request, response, x) -> failures.resolveException(request, response, null, x))
                .accessDeniedHandler((request, response, x) -> failures.resolveException(request, response, null, x)));

        http.addFilterBefore(new FailureFilter(failures), SecurityContextHolderFilter.class);
        http.addFilterAfter(new RateLimitFilter(limiter), SecurityContextHolderFilter.class);
        return http.build();
    }

    /**
     * Another website can point its own name at this computer, and the browser then treats our answers as that
     * website's own (DNS rebinding). The request still carries the other name, so only our own names are answered.
     */
    @Bean
    HttpFirewall firewall(@Value("${app.allowed-hosts}") Set<String> allowedHosts) {
        StrictHttpFirewall firewall = new StrictHttpFirewall();
        firewall.setAllowedHostnames(name -> allowedHosts.contains(name.toLowerCase(Locale.ROOT)));
        return firewall;
    }

    /** What the firewall refuses gets the same error shape as everything else. */
    @Bean
    RequestRejectedHandler refusals(@Qualifier("handlerExceptionResolver") HandlerExceptionResolver failures) {
        return (request, response, e) -> failures.resolveException(request, response, null, e);
    }

    /** Allows everyone while login is off. While it is on, asks for this role or a higher one. */
    private static AuthorizationManager<RequestAuthorizationContext> needs(LoginSwitch login, Role lowest) {
        String[] enough = List.of(Role.values()).stream()
                .filter(r -> r.compareTo(lowest) >= 0).map(Role::name).toArray(String[]::new);
        var roleCheck = AuthorityAuthorizationManager.<RequestAuthorizationContext>hasAnyRole(enough);
        return (user, request) -> login.isOn() ? roleCheck.authorize(user, request) : new AuthorizationDecision(true);
    }

    @Bean
    UserDetailsService accounts(AppUserRepository users) {
        return name -> users.findByUsername(name)
                .map(u -> User.withUsername(u.getUsername()).password(u.getPasswordHash())
                        .roles(u.getRole().name()).build())
                .orElseThrow(() -> new UsernameNotFoundException("Unknown user"));
    }

    @Bean
    PasswordEncoder passwords() {
        return Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8(); // Argon2id
    }

    @Bean
    AuthenticationManager signInCheck(UserDetailsService accounts, PasswordEncoder passwords) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(accounts);
        provider.setPasswordEncoder(passwords);
        return new ProviderManager(provider);
    }

    @Bean
    SecurityContextRepository contexts() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    CookieCsrfTokenRepository csrfTokens() {
        CookieCsrfTokenRepository tokens = CookieCsrfTokenRepository.withHttpOnlyFalse();
        tokens.setCookieCustomizer(c -> c.sameSite("Strict"));
        return tokens;
    }

    /** At sign-in the session gets a new number and a new token, so an old, stolen one is worthless. */
    @Bean
    SessionAuthenticationStrategy atSignIn(CookieCsrfTokenRepository csrfTokens) {
        return new CompositeSessionAuthenticationStrategy(
                List.of(new ChangeSessionIdAuthenticationStrategy(), new CsrfAuthenticationStrategy(csrfTokens)));
    }
}
