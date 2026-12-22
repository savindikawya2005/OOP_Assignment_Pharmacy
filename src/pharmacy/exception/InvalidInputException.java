package pharmacy.exception;

// Thrown when user enters empty or invalid form data.
public class InvalidInputException extends Exception {
    public InvalidInputException(String message) {
        super(message);
    }
}
