import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.*;
import java.nio.file.Files;
import java.nio.file.Path;

public class HttpFileDownloader {
    public static long download(String url, Path target) throws IOException, InterruptedException {
        try (var client = HttpClient.newHttpClient()) {
            var request = HttpRequest.newBuilder(URI.create(url)).build();
            var response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());
            try (var in = response.body()) {
                if (response.statusCode() != 200) {
                    return -1;
                }
                Files.createDirectories(target.toAbsolutePath().getParent());
                try (var out = Files.newOutputStream(target)) {
                    return in.transferTo(out);
                }
            }
        }
    }

    public static void main(String[] args) throws Exception {
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/data.bin", exchange -> {
            byte[] data = new byte[128 * 1024];
            exchange.sendResponseHeaders(200, data.length);
            try (var out = exchange.getResponseBody()) {
                out.write(data);
            }
        });
        Path dir = Files.createTempDirectory("downloads");
        Path target = dir.resolve("data.bin");
        Path missing = dir.resolve("missing.bin");
        server.start();
        try {
            String base = "http://127.0.0.1:" + server.getAddress().getPort();
            System.out.println("200 -> скачано байт: " + download(base + "/data.bin", target));
            System.out.println("404 -> " + download(base + "/missing", missing) + ", файл создан: " + Files.exists(missing));
        } finally {
            server.stop(0);
            Files.deleteIfExists(target);
            Files.deleteIfExists(missing);
            Files.delete(dir);
        }
    }
}
