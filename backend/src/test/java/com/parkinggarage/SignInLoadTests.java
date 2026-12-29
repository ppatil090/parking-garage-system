package com.parkinggarage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

/** Each password check needs 16 MB, so a crowd that signs in at once must not all be checked at once. */
@TestPropertySource(properties = {
    "spring.datasource.url=jdbc:h2:mem:crowd;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "app.login.always-on=true"
})
class SignInLoadTests extends ApiTest {

    @MockitoBean
    AuthenticationManager signInCheck;

    @Test
    void onlyAFewPasswordsAreCheckedAtOnceAndTheRestAreAskedToWait() throws Exception {
        AtomicInteger busy = new AtomicInteger();
        CountDownLatch finish = new CountDownLatch(1);
        when(signInCheck.authenticate(any())).thenAnswer(call -> {
            busy.incrementAndGet();
            finish.await();
            throw new BadCredentialsException("wrong");
        });

        List<Future<MockHttpServletResponse>> crowd = new ArrayList<>();
        try (var threads = Executors.newVirtualThreadPerTaskExecutor()) {
            try {
                for (int i = 0; i < 12; i++) {
                    String name = "person" + i;
                    crowd.add(threads.submit(() -> signIn(name)));
                }
                Thread.sleep(3000); // Longer than anyone is kept waiting.
                assertThat(busy).hasValue(8);
            } finally {
                finish.countDown();
            }
        }

        List<Integer> answers = new ArrayList<>();
        for (Future<MockHttpServletResponse> one : crowd) {
            MockHttpServletResponse answer = one.get();
            answers.add(answer.getStatus());
            if (answer.getStatus() == 503) {
                assertThat(answer.getHeader("Retry-After")).isEqualTo("2");
                assertThat(answer.getContentAsString()).contains("\"code\":\"too_busy\"");
            }
        }
        assertThat(answers).containsOnly(401, 503).filteredOn(a -> a == 503).hasSize(4);

        // Every place was given back, although every check failed.
        for (int i = 0; i < 9; i++) {
            assertThat(signIn("later").getStatus()).isEqualTo(401);
        }
    }

    private MockHttpServletResponse signIn(String name) throws Exception {
        return http.perform(MockMvcRequestBuilders.post("/api/v1/session").with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"%s\",\"password\":\"x\"}".formatted(name))).andReturn().getResponse();
    }
}
