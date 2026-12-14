package model;

public class Student {
    private String fullName;
    private int mathematicsGrade;
    private int englishGrade;
    private int programmingGrade;

    public Student() {
        this("", 0, 0, 0);
    }

    public Student(String fullName, int mathematicsGrade, int englishGrade, int programmingGrade) {
        setFullName(fullName);
        setMathematicsGrade(mathematicsGrade);
        setEnglishGrade(englishGrade);
        setProgrammingGrade(programmingGrade);
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        if (fullName == null) {
            throw new IllegalArgumentException("ПІБ не може бути null.");
        }
        this.fullName = fullName;
    }

    public int getMathematicsGrade() {
        return mathematicsGrade;
    }

    public void setMathematicsGrade(int mathematicsGrade) {
        this.mathematicsGrade = validateGrade(mathematicsGrade);
    }

    public int getEnglishGrade() {
        return englishGrade;
    }

    public void setEnglishGrade(int englishGrade) {
        this.englishGrade = validateGrade(englishGrade);
    }

    public int getProgrammingGrade() {
        return programmingGrade;
    }

    public void setProgrammingGrade(int programmingGrade) {
        this.programmingGrade = validateGrade(programmingGrade);
    }

    public double calculateAverageGrade() {
        return (mathematicsGrade + englishGrade + programmingGrade) / 3.0;
    }

    private int validateGrade(int grade) {
        if (grade < 0 || grade > 100) {
            throw new IllegalArgumentException("Оцінка має бути від 0 до 100.");
        }
        return grade;
    }
}
