package com.parkinggarage;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/** The setting for real use: nobody can switch login off, whatever the database says. */
@TestPropertySource(properties = {
    "spring.datasource.url=jdbc:h2:mem:always;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "app.login.always-on=true"
})
class AlwaysOnTests extends ApiTest {

    @Test
    void loginCannotBeSwitchedOff() throws Exception {
        get("/api/v1/spots").andExpect(status().isUnauthorized());
        http.perform(MockMvcRequestBuilders.put("/api/v1/login-setting").with(csrf())
                .with(user("admin").roles("ADMIN")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"required\":false}")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("login_always_on"));
    }
}
