/**
 * Student.java
 * -----------------------------------------------------
 * This class represents ONE student.
 * It stores the student's details and can calculate
 * total marks, percentage, and grade automatically.
 *
 * Think of this class as a "blueprint" for a student object.
 * Every time we create a new student, we create a new object
 * of this class.
 */
public class Student {

    // ---------- Fields (the data every student has) ----------
    private String id;      // Unique Student ID, e.g. "S101"
    private String name;
    private String email;
    private String phone;
    private String course;
    private int marks1;     // Marks in Subject 1 (out of 100)
    private int marks2;     // Marks in Subject 2 (out of 100)
    private int marks3;     // Marks in Subject 3 (out of 100)

    // ---------- Constructor ----------
    // This runs automatically when we create a new Student object,
    // e.g. new Student("S101", "Riya", ...)
    public Student(String id, String name, String email, String phone,
                   String course, int marks1, int marks2, int marks3) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.course = course;
        this.marks1 = marks1;
        this.marks2 = marks2;
        this.marks3 = marks3;
    }

    // ---------- Getters and Setters ----------
    // These let other classes safely read/change private fields.
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getCourse() { return course; }
    public void setCourse(String course) { this.course = course; }

    public int getMarks1() { return marks1; }
    public void setMarks1(int marks1) { this.marks1 = marks1; }

    public int getMarks2() { return marks2; }
    public void setMarks2(int marks2) { this.marks2 = marks2; }

    public int getMarks3() { return marks3; }
    public void setMarks3(int marks3) { this.marks3 = marks3; }

    // ---------- Calculated values ----------
    // These are NOT stored — they are calculated every time
    // they are needed, from marks1, marks2 and marks3.

    /** Total marks out of 300 (3 subjects x 100 each). */
    public int getTotalMarks() {
        return marks1 + marks2 + marks3;
    }

    /** Percentage out of 100. */
    public double getPercentage() {
        return getTotalMarks() / 3.0;
    }

    /** Grade based on percentage. Simple if/else ladder. */
    public String getGrade() {
        double percentage = getPercentage();
        if (percentage >= 90) return "A+";
        else if (percentage >= 80) return "A";
        else if (percentage >= 70) return "B";
        else if (percentage >= 60) return "C";
        else if (percentage >= 50) return "D";
        else return "F";
    }

    // ---------- File handling helpers ----------
    // We save students to a plain text file as comma separated values (CSV).
    // Example line: S101,Riya Sharma,riya@example.com,9876543210,BCA,85,90,78

    /** Converts this student into one CSV line for saving to a file. */
    public String toCSV() {
        return id + "," + name + "," + email + "," + phone + "," + course
                + "," + marks1 + "," + marks2 + "," + marks3;
    }

    /**
     * Rebuilds a Student object from one CSV line read from the file.
     * Throws an exception if the line is badly formatted, so the caller
     * can catch it and skip the bad line instead of crashing.
     */
    public static Student fromCSV(String line) throws IllegalArgumentException {
        String[] parts = line.split(",");
        if (parts.length != 8) {
            throw new IllegalArgumentException("Malformed student line: " + line);
        }
        return new Student(
                parts[0].trim(),
                parts[1].trim(),
                parts[2].trim(),
                parts[3].trim(),
                parts[4].trim(),
                Integer.parseInt(parts[5].trim()),
                Integer.parseInt(parts[6].trim()),
                Integer.parseInt(parts[7].trim())
        );
    }

    // ---------- JSON helper ----------
    // We do NOT use any external JSON library (keeping this "Core Java").
    // Since we know exactly which fields a Student has, we can build the
    // JSON text by hand. This is what gets sent back to the web browser.

    public String toJSON() {
        return "{"
                + "\"id\":\"" + escape(id) + "\","
                + "\"name\":\"" + escape(name) + "\","
                + "\"email\":\"" + escape(email) + "\","
                + "\"phone\":\"" + escape(phone) + "\","
                + "\"course\":\"" + escape(course) + "\","
                + "\"marks1\":" + marks1 + ","
                + "\"marks2\":" + marks2 + ","
                + "\"marks3\":" + marks3 + ","
                + "\"totalMarks\":" + getTotalMarks() + ","
                + "\"percentage\":" + String.format("%.2f", getPercentage()) + ","
                + "\"grade\":\"" + getGrade() + "\""
                + "}";
    }

    // Escapes double quotes/backslashes so we don't produce broken JSON
    // if a name or email happens to contain a special character.
    private String escape(String value) {
        if (value == null) return "";
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}