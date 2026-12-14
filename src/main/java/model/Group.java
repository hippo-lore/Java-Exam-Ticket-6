package model;

import java.util.ArrayList;
import java.util.List;

public class Group {
    private String name;
    private String specialty;
    private String faculty;
    private List<Student> students;
    private Leader leader;

    public Group() {
        this("", "", "", new ArrayList<>(), new Leader());
    }

    public Group(String name, String specialty, String faculty, List<Student> students, Leader leader) {
        setName(name);
        setSpecialty(specialty);
        setFaculty(faculty);
        setStudents(students);
        setLeader(leader);
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = requireText(name, "Назва групи");
    }

    public String getSpecialty() {
        return specialty;
    }

    public void setSpecialty(String specialty) {
        this.specialty = requireText(specialty, "Спеціальність");
    }

    public String getFaculty() {
        return faculty;
    }

    public void setFaculty(String faculty) {
        this.faculty = requireText(faculty, "Факультет");
    }

    public List<Student> getStudents() {
        return List.copyOf(students);
    }

    public void setStudents(List<Student> students) {
        if (students == null || students.stream().anyMatch(student -> student == null)) {
            throw new IllegalArgumentException("Список студентів не може бути null або містити null.");
        }
        this.students = new ArrayList<>(students);
    }

    public void addStudent(Student student) {
        if (student == null) {
            throw new IllegalArgumentException("Студент не може бути null.");
        }
        students.add(student);
    }

    public Leader getLeader() {
        return leader;
    }

    public void setLeader(Leader leader) {
        if (leader == null) {
            throw new IllegalArgumentException("Староста не може бути null.");
        }
        this.leader = leader;
    }

    public double calculateSuccessRate() {
        if (students.isEmpty()) {
            return 0.0;
        }
        long successfulStudents = students.stream()
                .filter(student -> student.getMathematicsGrade() >= 60
                        && student.getEnglishGrade() >= 60
                        && student.getProgrammingGrade() >= 60)
                .count();
        return successfulStudents * 100.0 / students.size();
    }

    public long countGoodAndExcellentStudents() {
        return students.stream()
                .filter(student -> student.getMathematicsGrade() >= 74
                        && student.getMathematicsGrade() <= 100
                        && student.getEnglishGrade() >= 74
                        && student.getEnglishGrade() <= 100
                        && student.getProgrammingGrade() >= 74
                        && student.getProgrammingGrade() <= 100)
                .count();
    }

    private String requireText(String value, String fieldName) {
        if (value == null) {
            throw new IllegalArgumentException(fieldName + " не може бути null.");
        }
        return value;
    }
}
