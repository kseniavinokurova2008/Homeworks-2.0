import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Duration;
import java.util.List;

import static java.nio.file.StandardOpenOption.APPEND;
import static java.nio.file.StandardOpenOption.CREATE;

public class EndpointHealthChecker {
    public static void checkAll(List<String> urls, Path logFile) throws IOException, InterruptedException {
        Duration timeout = Duration.ofSeconds(3);
        Files.createDirectories(logFile.toAbsolutePath().getParent());
        try (var client = HttpClient.newBuilder().connectTimeout(timeout).build();
             var log = Files.newBufferedWriter(logFile, StandardCharsets.UTF_8, CREATE, APPEND)) {
            for (String url : urls) {
                var request = HttpRequest.newBuilder(URI.create(url)).timeout(timeout).build();
                String status;
                try {
                    int code = client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
                    status = (code >= 200 && code < 300 ? "UP" : "DOWN") + " (" + code + ")";
                } catch (HttpTimeoutException e) {
                    status = "TIMEOUT";
                } catch (IOException e) {
                    status = "ERROR";
                }
                log.write(url + " " + status);
                log.newLine();
            }
        }
    }

    public static void main(String[] args) throws Exception {
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/ok", exchange -> {
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });
        server.createContext("/fail", exchange -> {
            exchange.sendResponseHeaders(503, -1);
            exchange.close();
        });
        server.createContext("/slow", exchange -> {
            try {
                Thread.sleep(4000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            exchange.close();
        });
        int closedPort;
        try (var socket = new ServerSocket(0)) {
            closedPort = socket.getLocalPort();
        }
        Path log = Files.createTempFile("health", ".log");
        server.start();
        try {
            String base = "http://127.0.0.1:" + server.getAddress().getPort();
            checkAll(List.of(base + "/ok", base + "/fail", base + "/slow",
                    "http://127.0.0.1:" + closedPort + "/down"), log);
            System.out.print(Files.readString(log));
        } finally {
            server.stop(0);
            Files.deleteIfExists(log);
        }
    }
}
