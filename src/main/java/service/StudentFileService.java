package service;

import model.Student;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class StudentFileService {
    public void saveStudents(Path file, List<Student> students) throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            for (Student student : students) {
                writer.write(student.getFullName());
                writer.write(';');
                writer.write(Integer.toString(student.getMathematicsGrade()));
                writer.write(';');
                writer.write(Integer.toString(student.getEnglishGrade()));
                writer.write(';');
                writer.write(Integer.toString(student.getProgrammingGrade()));
                writer.newLine();
            }
        }
    }

    public List<Student> loadStudents(Path file) throws IOException {
        List<Student> students = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                String[] fields = line.split(";", -1);
                if (fields.length != 4) {
                    throw new IOException("Некоректний формат у рядку " + lineNumber + ".");
                }
                try {
                    students.add(new Student(
                            fields[0],
                            Integer.parseInt(fields[1]),
                            Integer.parseInt(fields[2]),
                            Integer.parseInt(fields[3])));
                } catch (IllegalArgumentException exception) {
                    throw new IOException("Некоректні дані у рядку " + lineNumber + ".", exception);
                }
            }
        }
        return students;
    }
}
