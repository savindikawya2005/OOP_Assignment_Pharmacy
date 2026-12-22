package pharmacy.exception;

// Thrown when a logged-in user tries to open a module outside their role.
public class AccessDeniedException extends Exception {
    public AccessDeniedException(String message) {
        super(message);
    }
}
