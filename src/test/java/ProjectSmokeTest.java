import model.Group;
import model.Student;
import service.StudentFileService;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class ProjectSmokeTest {
    public static void main(String[] args) throws Exception {
        Student averageStudent = new Student("Тест Тестенко", 60, 74, 100);
        assertEquals(78.0, averageStudent.calculateAverageGrade(), "середній бал");

        Group group = new Group();
        assertEquals(0.0, group.calculateSuccessRate(), "успішність порожньої групи");
        assertEquals(0L, group.countGoodAndExcellentStudents(), "кількість у порожній групі");

        List<Student> students = List.of(
                new Student("Успішний Студент", 74, 74, 100),
                new Student("Студент На Межі", 59, 100, 100));
        group.setStudents(students);
        assertEquals(50.0, group.calculateSuccessRate(), "відсоток успішності");
        assertEquals(1L, group.countGoodAndExcellentStudents(), "кількість студентів з оцінками 74–100");

        boolean invalidGradeRejected = false;
        try {
            new Student("Некоректний Студент", 101, 80, 80);
        } catch (IllegalArgumentException expected) {
            invalidGradeRejected = true;
        }
        if (!invalidGradeRejected) {
            throw new AssertionError("Оцінка понад 100 мала бути відхилена.");
        }

        Path directory = Files.createTempDirectory("java-ticket-6-test");
        Path file = directory.resolve("students.txt");
        try {
            StudentFileService fileService = new StudentFileService();
            fileService.saveStudents(file, students);
            List<Student> loadedStudents = fileService.loadStudents(file);
            assertEquals(2L, loadedStudents.size(), "кількість завантажених студентів");
            if (!loadedStudents.get(0).getFullName().equals("Успішний Студент")
                    || loadedStudents.get(0).getProgrammingGrade() != 100) {
                throw new AssertionError("Збережені дані відрізняються від завантажених.");
            }
        } finally {
            Files.deleteIfExists(file);
            Files.deleteIfExists(directory);
        }

        System.out.println("Усі перевірки пройдено.");
    }

    private static void assertEquals(double expected, double actual, String description) {
        if (Double.compare(expected, actual) != 0) {
            throw new AssertionError(description + ": очікувалося " + expected + ", отримано " + actual);
        }
    }

    private static void assertEquals(long expected, long actual, String description) {
        if (expected != actual) {
            throw new AssertionError(description + ": очікувалося " + expected + ", отримано " + actual);
        }
    }
}
