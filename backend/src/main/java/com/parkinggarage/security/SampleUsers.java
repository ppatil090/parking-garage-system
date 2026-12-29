package com.parkinggarage.security;

import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creates one made-up user for each role, named after it, for demonstrations. Never use these
 * accounts with real data: their password is in the project's settings.
 */
@Component
@ConditionalOnProperty("app.sample-users")
class SampleUsers implements ApplicationRunner {

    private final AppUserRepository users;
    private final PasswordEncoder passwords;
    private final String password;

    SampleUsers(AppUserRepository users, PasswordEncoder passwords,
            @Value("${app.sample-users.password}") String password) {
        this.users = users;
        this.passwords = passwords;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (users.count() == 0) {
            for (Role role : Role.values()) {
                users.save(new AppUser(role.name().toLowerCase(Locale.ROOT), passwords.encode(password), role));
            }
        }
    }
}
