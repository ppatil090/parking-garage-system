package com.parkinggarage;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;

/**
 * Requests that no browser or Java client would send, written straight to the real server. The other
 * tests skip the server, so they cannot see what it does with a strange address or host name.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT, properties = {
    "spring.datasource.url=jdbc:h2:mem:raw;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "app.sample-data=false"
})
@ExtendWith(OutputCaptureExtension.class)
class RawRequestTests {

    private static final String PLATE = "ZZ92PCT";

    @LocalServerPort
    int port;

    @ParameterizedTest
    @ValueSource(strings = {"localhost", "localhost:4200", "LOCALHOST", "127.0.0.1:8080", "[::1]", "[::1]:8080"})
    void ourOwnHostNamesAreAnswered(String host) throws Exception {
        assertThat(send("GET", "/api/v1/floors", host)).startsWith("HTTP/1.1 200");
        assertThat(send("GET", "/health", host)).startsWith("HTTP/1.1 200");
        assertThat(send("GET", "/v3/api-docs", host)).startsWith("HTTP/1.1 200");
    }

    /** Another website can point its own name at this computer. The browser then sends that name. */
    @ParameterizedTest
    @ValueSource(strings = {"evil.example", "evil.example:8080", "localhost.evil.example", "127.0.0.1.evil.example",
        "[::2]", "0.0.0.0"})
    void anyOtherHostNameIsRefused(String host) throws Exception {
        for (String path : new String[] {"/api/v1/floors", "/health", "/v3/api-docs", "/error"}) {
            String answer = send("GET", path, host);
            assertThat(answer).startsWith("HTTP/1.1 400");
            assertOurShape(answer);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/v1/floors;x=1", "//api/v1/floors", "//", "/api/v1/%252e%252e/floors"})
    void strangeAddressesAreRefusedInOurShape(String path) throws Exception {
        String answer = send("GET", path, "localhost");
        assertThat(answer).startsWith("HTTP/1.1 400");
        assertOurShape(answer);
        assertThat(answer).doesNotContain(";x", "%252e");
    }

    @Test
    void anUnknownMethodIsRefusedInOurShape() throws Exception {
        String answer = send("BREW", "/api/v1/floors", "localhost");
        assertThat(answer).startsWith("HTTP/1.1 400");
        assertOurShape(answer);
    }

    @Test
    void theErrorAddressIsNothingSpecial() throws Exception {
        String answer = send("GET", "/error", "localhost");
        assertThat(answer).startsWith("HTTP/1.1 404").contains("\"code\":\"not_found\"");
        assertOurShape(answer);
    }

    @ParameterizedTest
    @ValueSource(strings = {"%zz", "%ff", "%", "|", "%00", "%0a"})
    void aBrokenPlateSearchNeverReachesTheLog(String broken, CapturedOutput output) throws Exception {
        String answer = send("GET", "/api/v1/parking-records?plate=" + PLATE + broken, "localhost");
        assertThat(answer).startsWith("HTTP/1.1 " + (broken.startsWith("%0") ? "200" : "400"));
        assertThat(answer).doesNotContain(PLATE);
        assertThat(output.getAll()).doesNotContain(PLATE);
    }

    /** Every program on this computer shares its cookies with us, so a broken one can hold anything. */
    @Test
    void aBrokenCookieNeverReachesTheLog(CapturedOutput output) throws Exception {
        assertThat(send("GET", "/health", "localhost\r\nCookie: a=" + PLATE + "\"{")).startsWith("HTTP/1.1 200");
        assertThat(output.getAll()).doesNotContain(PLATE);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/spots?status=%zz", "/floors?page=%zz", "/floors?%zz=1", "/payments?x=%ff"})
    void brokenPercentSignsAreRefusedInOurShape(String path) throws Exception {
        String answer = send("GET", "/api/v1" + path, "localhost");
        assertThat(answer).startsWith("HTTP/1.1 400");
        assertOurShape(answer);
    }

    /** The API takes no files, so it must not try to read one. */
    @Test
    void aFileUploadIsRefusedAsTheWrongType() throws Exception {
        try (HttpClient client = HttpClient.newHttpClient()) {
            var answer = client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/v1/floors"))
                    .header("Content-Type", "multipart/form-data").POST(BodyPublishers.ofString("x")).build(),
                    BodyHandlers.ofString());
            assertThat(answer.statusCode()).isEqualTo(415);
        }
    }

    private static void assertOurShape(String answer) {
        assertThat(answer).contains("application/problem+json", "\"code\":\"", "\"detail\":\"")
                .doesNotContain("\"timestamp\"", "\"path\"");
    }

    private String send(String method, String path, String host) throws IOException {
        try (Socket socket = new Socket("127.0.0.1", port)) {
            socket.setSoTimeout(10_000);
            socket.getOutputStream().write("%s %s HTTP/1.1\r\nHost: %s\r\nConnection: close\r\n\r\n"
                    .formatted(method, path, host).getBytes(StandardCharsets.ISO_8859_1));
            return new String(socket.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
