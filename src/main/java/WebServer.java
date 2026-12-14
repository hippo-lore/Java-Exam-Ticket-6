import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import model.Group;
import model.Leader;
import model.Student;
import service.StudentFileService;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class WebServer implements AutoCloseable {
    private static final int MAX_REQUEST_BYTES = 1_000_000;

    private final HttpServer server;
    private final ExecutorService executor = Executors.newFixedThreadPool(8);
    private final Group group = createSampleGroup();
    private final StudentFileService fileService = new StudentFileService();
    private final Path dataFile;

    public WebServer(int port, Path dataFile) throws IOException {
        this.dataFile = dataFile.toAbsolutePath();
        server = HttpServer.create(new InetSocketAddress("0.0.0.0", port), 0);
        server.createContext("/", this::handle);
        server.setExecutor(executor);
        if (Files.exists(this.dataFile)) {
            group.setStudents(fileService.loadStudents(this.dataFile));
        }
    }

    public void start() {
        server.start();
    }

    public int getPort() {
        return server.getAddress().getPort();
    }

    @Override
    public void close() {
        server.stop(0);
        executor.shutdownNow();
    }

    public static void main(String[] args) throws IOException {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        Path dataFile = Path.of(System.getenv().getOrDefault("STUDENTS_FILE", "students.txt"));
        WebServer webServer = new WebServer(port, dataFile);
        Runtime.getRuntime().addShutdownHook(new Thread(webServer::close));
        webServer.start();
        System.out.println("Вебсервер запущено на 0.0.0.0:" + port);
    }

    private void handle(HttpExchange exchange) throws IOException {
        try {
            String path = exchange.getRequestURI().getPath();
            String method = exchange.getRequestMethod();
            if (path.equals("/") && method.equals("GET")) {
                serveResource(exchange, "/web/index.html", "text/html; charset=utf-8");
            } else if (path.equals("/app.css") && method.equals("GET")) {
                serveResource(exchange, "/web/app.css", "text/css; charset=utf-8");
            } else if (path.equals("/app.js") && method.equals("GET")) {
                serveResource(exchange, "/web/app.js", "text/javascript; charset=utf-8");
            } else if (path.equals("/api/students") && method.equals("GET")) {
                sendJson(exchange, 200, studentsJson());
            } else if (path.startsWith("/api/students/") && method.equals("PUT")) {
                updateStudent(exchange, path.substring("/api/students/".length()));
            } else if (path.equals("/api/save") && method.equals("POST")) {
                saveStudents(exchange);
            } else if (path.equals("/api/load") && method.equals("POST")) {
                loadStudents(exchange);
            } else if (path.equals("/api/download") && method.equals("GET")) {
                downloadStudents(exchange);
            } else if (path.equals("/api/upload") && method.equals("POST")) {
                uploadStudents(exchange);
            } else {
                sendJson(exchange, 404, "{\"error\":\"Сторінку не знайдено.\"}");
            }
        } catch (IllegalArgumentException exception) {
            sendJson(exchange, 400, jsonStringField("error", exception.getMessage()));
        } catch (IOException exception) {
            sendJson(exchange, 500, jsonStringField("error", "Помилка роботи з файлом: " + exception.getMessage()));
        } finally {
            exchange.close();
        }
    }

    private String studentsJson() {
        synchronized (group) {
            List<Student> students = group.getStudents();
            long excellent = students.stream().filter(student ->
                    student.getMathematicsGrade() >= 90
                            && student.getEnglishGrade() >= 90
                            && student.getProgrammingGrade() >= 90).count();
            long good = students.stream().filter(student ->
                    student.getMathematicsGrade() >= 74
                            && student.getEnglishGrade() >= 74
                            && student.getProgrammingGrade() >= 74
                            && (student.getMathematicsGrade() < 90
                            || student.getEnglishGrade() < 90
                            || student.getProgrammingGrade() < 90)).count();
            double average = students.stream()
                    .mapToDouble(Student::calculateAverageGrade)
                    .average()
                    .orElse(0.0);

            StringBuilder json = new StringBuilder("{\"students\":[");
            for (int i = 0; i < students.size(); i++) {
                if (i > 0) {
                    json.append(',');
                }
                Student student = students.get(i);
                json.append("{\"index\":").append(i)
                        .append(",\"name\":").append(jsonString(student.getFullName()))
                        .append(",\"mathematics\":").append(student.getMathematicsGrade())
                        .append(",\"english\":").append(student.getEnglishGrade())
                        .append(",\"programming\":").append(student.getProgrammingGrade())
                        .append(",\"average\":").append(student.calculateAverageGrade())
                        .append('}');
            }
            return json.append("],\"stats\":{\"average\":").append(average)
                    .append(",\"successRate\":").append(group.calculateSuccessRate())
                    .append(",\"good\":").append(good)
                    .append(",\"excellent\":").append(excellent)
                    .append("}}").toString();
        }
    }

    private void updateStudent(HttpExchange exchange, String indexText) throws IOException {
        int index;
        try {
            index = Integer.parseInt(indexText);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Некоректний номер студента.");
        }

        String body = new String(readBody(exchange), StandardCharsets.UTF_8);
        java.util.Map<String, String> fields = parseForm(body);
        try {
            int mathematics = Integer.parseInt(requiredField(fields, "mathematics"));
            int english = Integer.parseInt(requiredField(fields, "english"));
            int programming = Integer.parseInt(requiredField(fields, "programming"));
            synchronized (group) {
                List<Student> students = new ArrayList<>(group.getStudents());
                if (index < 0 || index >= students.size()) {
                    sendJson(exchange, 404, "{\"error\":\"Студента не знайдено.\"}");
                    return;
                }
                Student current = students.get(index);
                students.set(index, new Student(current.getFullName(), mathematics, english, programming));
                persistStudents(students);
                group.setStudents(students);
            }
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Оцінки мають бути цілими числами від 0 до 100.");
        }
        sendJson(exchange, 200, studentsJson());
    }

    private void saveStudents(HttpExchange exchange) throws IOException {
        synchronized (group) {
            persistStudents(group.getStudents());
        }
        sendJson(exchange, 200, "{\"message\":\"Дані збережено.\"}");
    }

    private void loadStudents(HttpExchange exchange) throws IOException {
        if (!Files.exists(dataFile)) {
            sendJson(exchange, 404, "{\"error\":\"Файл із даними ще не створено.\"}");
            return;
        }
        List<Student> students = fileService.loadStudents(dataFile);
        synchronized (group) {
            group.setStudents(students);
        }
        sendJson(exchange, 200, studentsJson());
    }

    private void downloadStudents(HttpExchange exchange) throws IOException {
        synchronized (group) {
            Path temporaryFile = Files.createTempFile("students-download-", ".txt");
            try {
                fileService.saveStudents(temporaryFile, group.getStudents());
                byte[] contents = Files.readAllBytes(temporaryFile);
                exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
                exchange.getResponseHeaders().set("Content-Disposition", "attachment; filename=\"students.txt\"");
                exchange.sendResponseHeaders(200, contents.length);
                exchange.getResponseBody().write(contents);
            } finally {
                Files.deleteIfExists(temporaryFile);
            }
        }
    }

    private void uploadStudents(HttpExchange exchange) throws IOException {
        byte[] contents = readBody(exchange);
        Path temporaryFile = Files.createTempFile("students-upload-", ".txt");
        List<Student> students;
        try {
            Files.write(temporaryFile, contents);
            students = fileService.loadStudents(temporaryFile);
        } finally {
            Files.deleteIfExists(temporaryFile);
        }
        synchronized (group) {
            persistStudents(students);
            group.setStudents(students);
        }
        sendJson(exchange, 200, studentsJson());
    }

    private void persistStudents(List<Student> students) throws IOException {
        Path parent = dataFile.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        fileService.saveStudents(dataFile, students);
    }

    private static java.util.Map<String, String> parseForm(String body) {
        java.util.Map<String, String> fields = new java.util.HashMap<>();
        for (String pair : body.split("&")) {
            String[] parts = pair.split("=", 2);
            String key = URLDecoder.decode(parts[0], StandardCharsets.UTF_8);
            String value = parts.length == 2 ? URLDecoder.decode(parts[1], StandardCharsets.UTF_8) : "";
            fields.put(key, value);
        }
        return fields;
    }

    private static String requiredField(java.util.Map<String, String> fields, String name) {
        String value = fields.get(name);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Не вказано оцінку з предмета " + name + ".");
        }
        return value;
    }

    private static byte[] readBody(HttpExchange exchange) throws IOException {
        try (InputStream input = exchange.getRequestBody();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int total = 0;
            int read;
            while ((read = input.read(buffer)) != -1) {
                total += read;
                if (total > MAX_REQUEST_BYTES) {
                    throw new IllegalArgumentException("Розмір файлу перевищує 1 МБ.");
                }
                output.write(buffer, 0, read);
            }
            return output.toByteArray();
        }
    }

    private static void serveResource(HttpExchange exchange, String resource, String contentType) throws IOException {
        try (InputStream input = WebServer.class.getResourceAsStream(resource)) {
            if (input == null) {
                sendJson(exchange, 500, "{\"error\":\"Вебресурс не знайдено.\"}");
                return;
            }
            byte[] contents = input.readAllBytes();
            exchange.getResponseHeaders().set("Content-Type", contentType);
            exchange.sendResponseHeaders(200, contents.length);
            exchange.getResponseBody().write(contents);
        }
    }

    private static void sendJson(HttpExchange exchange, int status, String json) throws IOException {
        byte[] contents = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        exchange.sendResponseHeaders(status, contents.length);
        exchange.getResponseBody().write(contents);
    }

    private static String jsonStringField(String name, String value) {
        return "{\"" + name + "\":" + jsonString(value == null ? "Помилка запиту." : value) + "}";
    }

    private static String jsonString(String value) {
        StringBuilder json = new StringBuilder("\"");
        for (int i = 0; i < value.length(); i++) {
            char character = value.charAt(i);
            switch (character) {
                case '"' -> json.append("\\\"");
                case '\\' -> json.append("\\\\");
                case '\b' -> json.append("\\b");
                case '\f' -> json.append("\\f");
                case '\n' -> json.append("\\n");
                case '\r' -> json.append("\\r");
                case '\t' -> json.append("\\t");
                default -> {
                    if (character < 0x20) {
                        json.append(String.format("\\u%04x", (int) character));
                    } else {
                        json.append(character);
                    }
                }
            }
        }
        return json.append('"').toString();
    }

    private static Group createSampleGroup() {
        List<Student> students = new ArrayList<>(List.of(
                new Student("Андрій Коваленко", 95, 88, 91),
                new Student("Марія Шевченко", 82, 94, 86),
                new Student("Олександр Бондаренко", 67, 72, 81),
                new Student("Софія Ткаченко", 100, 98, 96),
                new Student("Дмитро Кравченко", 58, 76, 69),
                new Student("Анастасія Мельник", 74, 79, 84),
                new Student("Максим Савченко", 63, 55, 78),
                new Student("Вікторія Мороз", 91, 87, 93),
                new Student("Богдан Лисенко", 76, 68, 74),
                new Student("Катерина Павленко", 88, 90, 85)
        ));
        Group group = new Group();
        group.setName("ІПЗ-21");
        group.setSpecialty("Інженерія програмного забезпечення");
        group.setFaculty("Факультет інформаційних технологій");
        group.setStudents(students);
        group.setLeader(new Leader("Марія Шевченко"));
        return group;
    }
}
