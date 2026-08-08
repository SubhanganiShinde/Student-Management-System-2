/**
 * StudentNotFoundException.java
 * -----------------------------------------------------
 * A custom "checked" exception. We throw this ourselves whenever
 * someone tries to update, delete, or look up a student ID that
 * does not exist. This is an example of custom exception handling,
 * which is a common beginner Java requirement.
 */
public class StudentNotFoundException extends Exception {
    public StudentNotFoundException(String message) {
        super(message);
    }
}