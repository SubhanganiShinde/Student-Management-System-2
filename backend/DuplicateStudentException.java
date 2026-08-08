/**
 * DuplicateStudentException.java
 * -----------------------------------------------------
 * Thrown when someone tries to add a student whose ID
 * already exists in the system. IDs must be unique.
 */
public class DuplicateStudentException extends Exception {
    public DuplicateStudentException(String message) {
        super(message);
    }
}