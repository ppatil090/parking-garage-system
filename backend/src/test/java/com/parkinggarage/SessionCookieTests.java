package com.parkinggarage;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.CookieManager;
import java.net.HttpCookie;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;

/** Signs in over real HTTP, with real cookies, the way a browser does. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT, properties = {
    "spring.datasource.url=jdbc:h2:mem:cookies;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "app.login.always-on=true"
})
class SessionCookieTests {

    @LocalServerPort
    int port;

    @Value("${app.sample-users.password}")
    String password;

    private final CookieManager cookies = new CookieManager();
    private final HttpClient browser = HttpClient.newBuilder().cookieHandler(cookies).build();

    @Test
    void signingInReplacesTheSessionAndTheTokenWorksAtOnce() throws Exception {
        send("GET", "/session", "");
        assertThat(signIn("attendant").statusCode()).isEqualTo(200);
        HttpCookie first = cookie("GARAGE_SESSION");
        assertThat(first.isHttpOnly()).isTrue();

        HttpResponse<String> second = signIn("admin");
        assertThat(second.statusCode()).isEqualTo(200);
        // The session and the page token.
        assertThat(second.headers().allValues("Set-Cookie")).hasSizeGreaterThanOrEqualTo(2)
                .allMatch(c -> c.contains("SameSite=Strict"));
        assertThat(cookie("GARAGE_SESSION").getValue()).isNotEqualTo(first.getValue());

        HttpResponse<String> old = HttpClient.newHttpClient().send(HttpRequest.newBuilder(address("/spots"))
                .header("Cookie", "GARAGE_SESSION=" + first.getValue()).build(), BodyHandlers.ofString());
        assertThat(old.statusCode()).isEqualTo(401);

        assertThat(send("POST", "/check-outs", "{\"licensePlate\":\"NONE1\"}").statusCode()).isEqualTo(404);
    }

    private HttpResponse<String> signIn(String username) throws Exception {
        return send("POST", "/session", "{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, password));
    }

    private HttpResponse<String> send(String method, String path, String json) throws Exception {
        HttpCookie token = cookie("XSRF-TOKEN");
        HttpRequest.Builder request = HttpRequest.newBuilder(address(path))
                .header("Content-Type", "application/json").method(method, BodyPublishers.ofString(json));
        if (token != null) {
            request.header("X-XSRF-TOKEN", token.getValue());
        }
        return browser.send(request.build(), BodyHandlers.ofString());
    }

    private HttpCookie cookie(String name) {
        return cookies.getCookieStore().getCookies().stream().filter(c -> c.getName().equals(name))
                .findFirst().orElse(null);
    }

    private URI address(String path) {
        return URI.create("http://localhost:" + port + "/api/v1" + path);
    }
}
