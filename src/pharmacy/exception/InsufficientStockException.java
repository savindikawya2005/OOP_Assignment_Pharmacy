package pharmacy.exception;

// Thrown when a sale requests more quantity than available in stock.
public class InsufficientStockException extends Exception {
    public InsufficientStockException(String message) {
        super(message);
    }
}
