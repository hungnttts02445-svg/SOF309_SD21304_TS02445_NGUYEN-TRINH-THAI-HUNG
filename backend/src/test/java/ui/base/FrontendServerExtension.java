package ui.base;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.concurrent.Executors;

/**
 * Tu dong phuc vu thu muc {@code frontend/} tai {@code http://localhost:5500}
 * neu cong 5500 chua co server nao chay.
 *
 * <p>Muc dich: bo test Selenium co the tu chay ma khong can bat Live Server
 * thu cong. Neu ban da mo website bang Live Server (hoac server khac) tren
 * cong 5500, extension se phat hien va khong khoi dong them.</p>
 *
 * <p>Thu muc goc duoc tim bang cach di nguoc tu {@code user.dir} len tren cho
 * toi khi gap {@code frontend/index.html}. Co the chi dinh truc tiep bang
 * {@code -Dfrontend.root=C:\duong\dan\project}.</p>
 */
public final class FrontendServerExtension implements BeforeAllCallback {

    public static final int PORT = 5500;

    private static final Object LOCK = new Object();
    private static boolean initialized;

    @Override
    public void beforeAll(ExtensionContext context) {
        synchronized (LOCK) {
            if (initialized) {
                return;
            }

            if (isPortInUse()) {
                initialized = true;
                return;
            }

            try {
                startServer(findProjectRoot());
                initialized = true;
            } catch (IOException e) {
                throw new IllegalStateException(
                        "Khong the khoi dong static server cho frontend tai cong " + PORT, e);
            }
        }
    }

    private static boolean isPortInUse() {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress("localhost", PORT), 500);
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    private static Path findProjectRoot() {
        String configured = System.getProperty("frontend.root");
        if (configured != null && !configured.isBlank()) {
            return Path.of(configured).toAbsolutePath().normalize();
        }

        Path current = Path.of(System.getProperty("user.dir")).toAbsolutePath().normalize();
        for (Path candidate = current; candidate != null; candidate = candidate.getParent()) {
            if (Files.isRegularFile(candidate.resolve("frontend").resolve("index.html"))) {
                return candidate;
            }
        }
        throw new IllegalStateException(
                "Khong tim thay thu muc frontend/. Hay chay test tu project root "
                        + "hoac truyen -Dfrontend.root=...");
    }

    private static void startServer(Path projectRoot) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("localhost", PORT), 0);
        server.createContext("/", exchange -> serve(projectRoot, exchange));
        server.setExecutor(Executors.newCachedThreadPool(runnable -> {
            Thread thread = new Thread(runnable, "devclimb-frontend-server");
            thread.setDaemon(true);
            return thread;
        }));
        server.start();
        Runtime.getRuntime().addShutdownHook(new Thread(() -> server.stop(0), "devclimb-frontend-stop"));
    }

    private static void serve(Path projectRoot, HttpExchange exchange) throws IOException {
        try {
            String method = exchange.getRequestMethod();
            if (!"GET".equalsIgnoreCase(method) && !"HEAD".equalsIgnoreCase(method)) {
                exchange.sendResponseHeaders(405, -1);
                return;
            }

            String requestPath = exchange.getRequestURI().getPath();
            if (requestPath == null || requestPath.isEmpty() || "/".equals(requestPath)) {
                requestPath = "/frontend/index.html";
            }

            Path file = projectRoot.resolve(requestPath.substring(1)).normalize();
            if (!file.startsWith(projectRoot) || !Files.isRegularFile(file)) {
                exchange.sendResponseHeaders(404, -1);
                return;
            }

            byte[] body = Files.readAllBytes(file);
            exchange.getResponseHeaders().set("Content-Type", contentType(file));
            exchange.getResponseHeaders().set("Cache-Control", "no-store");

            if ("HEAD".equalsIgnoreCase(method)) {
                exchange.sendResponseHeaders(200, -1);
                return;
            }

            exchange.sendResponseHeaders(200, body.length == 0 ? -1 : body.length);
            try (OutputStream output = exchange.getResponseBody()) {
                output.write(body);
            }
        } finally {
            exchange.close();
        }
    }

    private static String contentType(Path file) {
        String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
        int dot = name.lastIndexOf('.');
        String extension = dot >= 0 ? name.substring(dot + 1) : "";

        return switch (extension) {
            case "html", "htm" -> "text/html; charset=UTF-8";
            case "css" -> "text/css; charset=UTF-8";
            case "js", "mjs" -> "text/javascript; charset=UTF-8";
            case "json" -> "application/json; charset=UTF-8";
            case "svg" -> "image/svg+xml";
            case "png" -> "image/png";
            case "jpg", "jpeg" -> "image/jpeg";
            case "gif" -> "image/gif";
            case "ico" -> "image/x-icon";
            case "woff" -> "font/woff";
            case "woff2" -> "font/woff2";
            case "ttf" -> "font/ttf";
            case "map" -> "application/json";
            default -> "application/octet-stream";
        };
    }
}
