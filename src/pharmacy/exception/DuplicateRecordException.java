package pharmacy.exception;

// Thrown when trying to insert a record that already exists (username, email, phone, batch no).
public class DuplicateRecordException extends Exception {
    public DuplicateRecordException(String message) {
        super(message);
    }
}
