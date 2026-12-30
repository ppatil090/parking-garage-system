import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Starts the finished application for a demonstration, without Node or Maven.
 *
 * <p>It starts the API, serves the built website, and opens the home page. Calls to the API are passed on, as the
 * Angular development server does (frontend/proxy.conf.json), so the browser sees one address. Everything listens on
 * this computer only, and the data is kept in memory: closing the window forgets it.
 */
public class StartDemo {

    private static final Map<String, String> TYPES = Map.of("html", "text/html; charset=utf-8", "js",
            "text/javascript; charset=utf-8", "css", "text/css; charset=utf-8", "svg", "image/svg+xml");
    private static final List<String> API_PATHS = List.of("/api/", "/api-docs", "/swagger-ui", "/v3/api-docs", "/health");
    // These belong to one connection, so they are never passed on. Java's client sets its own.
    private static final Set<String> SKIP = Set.of("connection", "content-length", "transfer-encoding", "upgrade",
            "keep-alive", "expect", "te", "trailer", "http2-settings", "date");

    private static HttpClient client;

    public static void main(String[] args) throws Exception {
        System.setProperty("jdk.httpclient.allowRestrictedHeaders", "host");
        client = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).connectTimeout(Duration.ofSeconds(5))
                .build();
        Path folder = Path.of(args[0]).toAbsolutePath().normalize();
        InetAddress here = InetAddress.getByName("127.0.0.1");
        int apiPort = freePort(here, 0);
        int sitePort = freePort(here, 4200);
        Path log = Files.createTempFile("parking-garage-demo-", ".log");

        System.out.println("Starting the parking garage. This takes about 10 seconds...");
        Process api = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(), "-jar",
                folder.resolve("parking-garage-api.jar").toString(), "--server.port=" + apiPort,
                "--spring.datasource.url=jdbc:h2:mem:demo;MODE=PostgreSQL;LOCK_TIMEOUT=2000;DB_CLOSE_DELAY=-1")
                .redirectErrorStream(true).redirectOutput(log.toFile()).start();
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            api.destroy();
            try {
                if (!api.waitFor(5, TimeUnit.SECONDS)) {
                    api.destroyForcibly();
                }
            } catch (InterruptedException e) {
                api.destroyForcibly();
            }
        }));

        if (!isReady(api, URI.create("http://127.0.0.1:" + apiPort + "/health"))) {
            System.out.println("The application did not start. Details are in " + log);
            System.exit(1);
        }

        HttpServer site = HttpServer.create(new InetSocketAddress(here, sitePort), 0);
        site.setExecutor(Executors.newCachedThreadPool());
        site.createContext("/", exchange -> answer(exchange, folder.resolve("website"), apiPort));
        site.start();

        String home = "http://localhost:" + sitePort;
        System.out.println();
        System.out.println("  Home page   " + home);
        System.out.println("  API guide   " + home + "/api-docs");
        System.out.println();
        System.out.println("Keep this window open while you look around. Close it, or press Ctrl+C, to stop.");
        if (args.length < 2) {
            openBrowser(home);
        }
        api.waitFor();
        System.out.println("The application stopped. Details are in " + log);
        System.exit(1);
    }

    /** The wanted port if it is free, otherwise any free one. */
    private static int freePort(InetAddress here, int wanted) throws IOException {
        try (ServerSocket socket = new ServerSocket(wanted, 1, here)) {
            return socket.getLocalPort();
        } catch (IOException taken) {
            try (ServerSocket socket = new ServerSocket(0, 1, here)) {
                return socket.getLocalPort();
            }
        }
    }

    private static boolean isReady(Process api, URI health) throws InterruptedException {
        for (int i = 0; i < 240 && api.isAlive(); i++) {
            try {
                if (client.send(HttpRequest.newBuilder(health).build(), HttpResponse.BodyHandlers.discarding())
                        .statusCode() == 200) {
                    return true;
                }
            } catch (IOException notYet) {
                // The API is still starting.
            }
            Thread.sleep(500);
        }
        return false;
    }

    private static void answer(HttpExchange exchange, Path website, int apiPort) throws IOException {
        try (exchange) {
            String path = exchange.getRequestURI().getRawPath();
            if (API_PATHS.stream().anyMatch(path::startsWith)) {
                passOn(exchange, apiPort);
            } else {
                sendFile(exchange, website, path);
            }
        }
    }

    private static void sendFile(HttpExchange exchange, Path website, String path) throws IOException {
        // Only names directly in the website folder exist. Any other address is a page of the website itself.
        String name = path.substring(1);
        Path file = name.matches("[A-Za-z0-9_-]+\\.[a-z]+") ? website.resolve(name) : website.resolve("index.html");
        if (!Files.isRegularFile(file)) {
            exchange.sendResponseHeaders(404, -1);
            return;
        }
        byte[] body = Files.readAllBytes(file);
        String ending = file.toString().substring(file.toString().lastIndexOf('.') + 1);
        exchange.getResponseHeaders().set("Content-Type", TYPES.getOrDefault(ending, "application/octet-stream"));
        exchange.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        exchange.getResponseHeaders().set("Cache-Control", "no-cache");
        exchange.sendResponseHeaders(200, body.length);
        exchange.getResponseBody().write(body);
    }

    private static void passOn(HttpExchange exchange, int apiPort) throws IOException {
        HttpResponse<InputStream> response;
        try {
            byte[] body = exchange.getRequestBody().readAllBytes();
            HttpRequest.Builder request = HttpRequest
                    .newBuilder(URI.create("http://127.0.0.1:" + apiPort + exchange.getRequestURI()))
                    .timeout(Duration.ofSeconds(30))
                    .method(exchange.getRequestMethod(), body.length == 0 ? HttpRequest.BodyPublishers.noBody()
                            : HttpRequest.BodyPublishers.ofByteArray(body));
            copy(exchange.getRequestHeaders().entrySet(), request::header);
            response = client.send(request.build(), HttpResponse.BodyHandlers.ofInputStream());
        } catch (IOException | IllegalArgumentException | InterruptedException e) {
            exchange.sendResponseHeaders(502, -1);
            return;
        }
        try (InputStream body = response.body()) {
            byte[] bytes = body.readAllBytes();
            Headers headers = exchange.getResponseHeaders();
            copy(response.headers().map().entrySet(), headers::add);
            exchange.sendResponseHeaders(response.statusCode(), bytes.length == 0 ? -1 : bytes.length);
            if (bytes.length > 0) {
                exchange.getResponseBody().write(bytes);
            }
        }
    }

    private static void copy(Set<Map.Entry<String, List<String>>> headers,
            java.util.function.BiConsumer<String, String> to) {
        headers.stream().filter(h -> !SKIP.contains(h.getKey().toLowerCase()))
                .forEach(h -> h.getValue().forEach(value -> to.accept(h.getKey(), value)));
    }

    private static void openBrowser(String address) {
        String system = System.getProperty("os.name").toLowerCase();
        List<String> command = system.contains("mac") ? List.of("open", address)
                : system.contains("win") ? List.of("rundll32", "url.dll,FileProtocolHandler", address)
                : List.of("xdg-open", address);
        try {
            new ProcessBuilder(command).start();
        } catch (IOException e) {
            System.out.println("Open " + address + " in your browser.");
        }
    }
}
