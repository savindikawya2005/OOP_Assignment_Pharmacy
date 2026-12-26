package pharmacy.exception;

// Thrown when trying to sell a medicine whose expiry date has passed.
public class ExpiredMedicineException extends Exception {
    public ExpiredMedicineException(String message) {
        super(message);
    }
}
