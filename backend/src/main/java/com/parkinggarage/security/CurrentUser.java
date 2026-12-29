package com.parkinggarage.security;

import java.util.Optional;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/** The signed-in person behind the current request, if there is one. */
public record CurrentUser(String username, Role role) {

    public static Optional<CurrentUser> get() {
        return of(SecurityContextHolder.getContext().getAuthentication());
    }

    static Optional<CurrentUser> of(Authentication a) {
        if (a == null || !a.isAuthenticated() || a instanceof AnonymousAuthenticationToken) {
            return Optional.empty();
        }
        return a.getAuthorities().stream()
                .map(authority -> authority.getAuthority())
                .filter(name -> name != null && name.startsWith("ROLE_"))
                .map(name -> new CurrentUser(a.getName(), Role.valueOf(name.substring("ROLE_".length()))))
                .findFirst();
    }
}
