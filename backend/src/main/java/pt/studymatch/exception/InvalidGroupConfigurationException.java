package pt.studymatch.exception;

public class InvalidGroupConfigurationException extends RuntimeException {

    public InvalidGroupConfigurationException(int studentCount) {
        super("Cannot split " + studentCount + " students into groups of 4 or 5");
    }
}
