import java.io.*;
import java.util.ArrayList;
import java.util.List;

/**
 * StudentManager.java
 * -----------------------------------------------------
 * This class is the "brain" of the application.
 * It keeps an in-memory list (ArrayList) of all students,
 * and knows how to add, update, delete, search, and display them.
 *
 * It also saves every change to a text file (students.txt) so that
 * data is not lost when the program is closed and reopened.
 * This is the "file handling" part of the project.
 */
public class StudentManager {

    // ArrayList is used instead of a plain array because it can
    // grow and shrink automatically as students are added/removed.
    private ArrayList<Student> students = new ArrayList<>();

    // Name of the file where student data is stored, next to the
    // compiled .class files.
    private static final String FILE_NAME = "students.txt";

    // ---------- Constructor ----------
    // As soon as a StudentManager is created, try to load any
    // previously saved students from the file.
    public StudentManager() {
        loadFromFile();
    }

    // ---------- CREATE ----------
    /**
     * Adds a new student. Throws DuplicateStudentException if the
     * ID is already used by another student.
     */
    public void addStudent(Student newStudent) throws DuplicateStudentException {
        for (Student s : students) {
            if (s.getId().equalsIgnoreCase(newStudent.getId())) {
                throw new DuplicateStudentException(
                        "A student with ID '" + newStudent.getId() + "' already exists.");
            }
        }
        students.add(newStudent);
        saveToFile(); // persist the change immediately
    }

    // ---------- READ ----------
    /** Returns every student currently stored. */
    public List<Student> getAllStudents() {
        return students;
    }

    /**
     * Finds one student by exact ID.
     * Throws StudentNotFoundException if no match is found.
     */
    public Student findById(String id) throws StudentNotFoundException {
        for (Student s : students) {
            if (s.getId().equalsIgnoreCase(id)) {
                return s;
            }
        }
        throw new StudentNotFoundException("No student found with ID: " + id);
    }

    /**
     * Searches students whose ID or name CONTAINS the given text
     * (case-insensitive). Used by the search box in the UI.
     */
    public List<Student> search(String query) {
        List<Student> results = new ArrayList<>();
        String lowerQuery = query.toLowerCase().trim();

        for (Student s : students) {
            if (s.getId().toLowerCase().contains(lowerQuery)
                    || s.getName().toLowerCase().contains(lowerQuery)) {
                results.add(s);
            }
        }
        return results;
    }

    // ---------- UPDATE ----------
    /**
     * Replaces the details of an existing student (identified by ID)
     * with new details. Throws StudentNotFoundException if the ID
     * does not exist.
     */
    public void updateStudent(String id, Student updated) throws StudentNotFoundException {
        Student existing = findById(id); // reuses the search logic above

        existing.setName(updated.getName());
        existing.setEmail(updated.getEmail());
        existing.setPhone(updated.getPhone());
        existing.setCourse(updated.getCourse());
        existing.setMarks1(updated.getMarks1());
        existing.setMarks2(updated.getMarks2());
        existing.setMarks3(updated.getMarks3());

        saveToFile();
    }

    // ---------- DELETE ----------
    /**
     * Removes a student by ID. Throws StudentNotFoundException if
     * the ID does not exist, so the caller can show a friendly error.
     */
    public void deleteStudent(String id) throws StudentNotFoundException {
        Student existing = findById(id);
        students.remove(existing);
        saveToFile();
    }

    // ---------- FILE HANDLING ----------

    /**
     * Writes the entire student list to students.txt, one student per line.
     * Uses try-with-resources so the file is automatically closed even
     * if an error happens while writing.
     */
    private void saveToFile() {
        try (PrintWriter writer = new PrintWriter(new FileWriter(FILE_NAME))) {
            for (Student s : students) {
                writer.println(s.toCSV());
            }
        } catch (IOException e) {
            // We don't want the whole server to crash just because a
            // save failed, so we log it and keep running.
            System.out.println("ERROR: Could not save students to file. " + e.getMessage());
        }
    }

    /**
     * Reads students.txt (if it exists) into the ArrayList when the
     * program starts. If the file does not exist yet (first run),
     * that's fine - we just start with an empty list.
     */
    private void loadFromFile() {
        File file = new File(FILE_NAME);
        if (!file.exists()) {
            System.out.println("No existing data file found. Starting fresh.");
            return;
        }

        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.trim().isEmpty()) continue;
                try {
                    students.add(Student.fromCSV(line));
                } catch (IllegalArgumentException e) {
                    // Skip corrupted lines instead of crashing the whole app.
                    System.out.println("WARNING: Skipping bad line " + lineNumber + ": " + e.getMessage());
                }
            }
            System.out.println("Loaded " + students.size() + " student(s) from " + FILE_NAME);
        } catch (IOException e) {
            System.out.println("ERROR: Could not read students file. " + e.getMessage());
        }
    }
}