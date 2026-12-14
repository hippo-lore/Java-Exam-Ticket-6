import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class WebServerTest {
    public static void main(String[] args) throws Exception {
        Path directory = Files.createTempDirectory("java-ticket-6-web-test");
        Path dataFile = directory.resolve("students.txt");
        try (WebServer server = new WebServer(0, dataFile)) {
            server.start();
            HttpClient client = HttpClient.newHttpClient();
            String base = "http://127.0.0.1:" + server.getPort();

            HttpResponse<String> page = client.send(
                    HttpRequest.newBuilder(URI.create(base + "/")).GET().build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            assertEquals(200, page.statusCode(), "HTTP status сторінки");
            if (!page.body().contains("Успішність студентів")) {
                throw new AssertionError("Не завантажився український вебінтерфейс.");
            }

            HttpResponse<String> students = client.send(
                    HttpRequest.newBuilder(URI.create(base + "/api/students")).GET().build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            assertEquals(200, students.statusCode(), "HTTP status списку");
            if (!students.body().contains("\"students\":[") || !students.body().contains("\"good\":")) {
                throw new AssertionError("API не повернуло студентів і статистику.");
            }

            HttpResponse<String> update = client.send(
                    HttpRequest.newBuilder(URI.create(base + "/api/students/0"))
                            .header("Content-Type", "application/x-www-form-urlencoded")
                            .PUT(HttpRequest.BodyPublishers.ofString(
                                    "mathematics=80&english=81&programming=82"))
                            .build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            assertEquals(200, update.statusCode(), "HTTP status редагування");
            if (!update.body().contains("\"mathematics\":80")) {
                throw new AssertionError("Оцінку студента не оновлено.");
            }

            client.send(HttpRequest.newBuilder(URI.create(base + "/api/save")).POST(
                            HttpRequest.BodyPublishers.noBody()).build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            assertEquals(10, Files.readAllLines(dataFile, StandardCharsets.UTF_8).size(),
                    "кількість збережених студентів");

            HttpResponse<String> invalid = client.send(
                    HttpRequest.newBuilder(URI.create(base + "/api/students/0"))
                            .header("Content-Type", "application/x-www-form-urlencoded")
                            .PUT(HttpRequest.BodyPublishers.ofString(
                                    "mathematics=101&english=81&programming=82"))
                            .build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            assertEquals(400, invalid.statusCode(), "відхилення некоректної оцінки");

            HttpResponse<String> download = client.send(
                    HttpRequest.newBuilder(URI.create(base + "/api/download")).GET().build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            assertEquals(200, download.statusCode(), "HTTP status завантаження файлу");
            if (!download.body().startsWith("Андрій Коваленко;80;81;82")) {
                throw new AssertionError("Файл містить некоректні дані.");
            }

            HttpResponse<String> upload = client.send(
                    HttpRequest.newBuilder(URI.create(base + "/api/upload"))
                            .header("Content-Type", "text/plain; charset=utf-8")
                            .POST(HttpRequest.BodyPublishers.ofString(
                                    "Тест імпорту;71;82;93", StandardCharsets.UTF_8))
                            .build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            assertEquals(200, upload.statusCode(), "HTTP status імпорту файлу");
            if (!upload.body().contains("\"name\":\"Тест імпорту\"")) {
                throw new AssertionError("Імпортований студент не з'явився у списку.");
            }

            Files.writeString(dataFile, "Тест повторного завантаження;75;85;95",
                    StandardCharsets.UTF_8);
            HttpResponse<String> load = client.send(
                    HttpRequest.newBuilder(URI.create(base + "/api/load"))
                            .POST(HttpRequest.BodyPublishers.noBody()).build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            assertEquals(200, load.statusCode(), "HTTP status повторного завантаження");
            if (!load.body().contains("\"name\":\"Тест повторного завантаження\"")) {
                throw new AssertionError("Збережений файл не завантажився.");
            }
        } finally {
            Files.deleteIfExists(dataFile);
            Files.deleteIfExists(directory);
        }
        System.out.println("Перевірки вебсервера пройдено.");
    }

    private static void assertEquals(long expected, long actual, String description) {
        if (expected != actual) {
            throw new AssertionError(description + ": очікувалося " + expected + ", отримано " + actual);
        }
    }
}
