import model.Group;
import model.Leader;
import model.Student;
import service.StudentFileService;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class Main {
    private static final Path DATA_FILE = Path.of("students.txt");

    private final Group group;
    private final StudentFileService fileService = new StudentFileService();
    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"ПІБ", "Математика", "Англійська мова", "Програмування", "Середній бал"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JLabel resultsLabel = new JLabel();

    private Main() {
        group = createSampleGroup();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new Main().showWindow());
    }

    private void showWindow() {
        JFrame frame = new JFrame("Облік успішності студентів");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(850, 500);
        frame.setLocationRelativeTo(null);

        JLabel groupLabel = new JLabel(
                "Група: " + group.getName()
                        + " | Спеціальність: " + group.getSpecialty()
                        + " | Факультет: " + group.getFaculty()
                        + " | Староста: " + group.getLeader().getFullName());

        JTable table = new JTable(tableModel);
        JPanel buttonsPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        JButton calculateButton = new JButton("Обчислити успішність");
        JButton saveButton = new JButton("Зберегти дані");
        JButton loadButton = new JButton("Завантажити дані");
        calculateButton.addActionListener(event -> showStatistics());
        saveButton.addActionListener(event -> saveStudents());
        loadButton.addActionListener(event -> loadStudents());
        buttonsPanel.add(calculateButton);
        buttonsPanel.add(saveButton);
        buttonsPanel.add(loadButton);

        JPanel bottomPanel = new JPanel(new BorderLayout());
        bottomPanel.add(resultsLabel, BorderLayout.CENTER);
        bottomPanel.add(buttonsPanel, BorderLayout.SOUTH);

        frame.add(groupLabel, BorderLayout.NORTH);
        frame.add(new JScrollPane(table), BorderLayout.CENTER);
        frame.add(bottomPanel, BorderLayout.SOUTH);
        refreshTable();
        showStatistics();
        frame.setVisible(true);
    }

    private void refreshTable() {
        tableModel.setRowCount(0);
        for (Student student : group.getStudents()) {
            tableModel.addRow(new Object[]{
                    student.getFullName(),
                    student.getMathematicsGrade(),
                    student.getEnglishGrade(),
                    student.getProgrammingGrade(),
                    String.format("%.2f", student.calculateAverageGrade())
            });
        }
    }

    private void showStatistics() {
        resultsLabel.setText(String.format(
                "Успішність (не менше 60 з кожного предмета): %.1f%% | "
                        + "Студентів із оцінками 74–100 з усіх предметів: %d",
                group.calculateSuccessRate(),
                group.countGoodAndExcellentStudents()));
    }

    private void saveStudents() {
        try {
            fileService.saveStudents(DATA_FILE, group.getStudents());
            JOptionPane.showMessageDialog(null,
                    "Дані збережено у файлі " + DATA_FILE + ".",
                    "Збереження", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException exception) {
            showError("Не вдалося зберегти дані: " + exception.getMessage());
        }
    }

    private void loadStudents() {
        try {
            group.setStudents(fileService.loadStudents(DATA_FILE));
            refreshTable();
            showStatistics();
            JOptionPane.showMessageDialog(null,
                    "Дані завантажено з файлу " + DATA_FILE + ".",
                    "Завантаження", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException | IllegalArgumentException exception) {
            showError("Не вдалося завантажити дані: " + exception.getMessage());
        }
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(null, message, "Помилка", JOptionPane.ERROR_MESSAGE);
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
        Leader leader = new Leader();
        leader.setFullName("Марія Шевченко");
        group.setLeader(leader);
        return group;
    }
}
