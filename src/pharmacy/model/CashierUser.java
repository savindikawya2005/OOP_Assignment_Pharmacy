package pharmacy.model;

import pharmacy.util.Session;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

// Cashier account with access to billing/sales and read-only medicine lookup.
public class CashierUser extends User {

    public CashierUser(String fullName, String username, String email, String passwordHash) {
        super(fullName, username, email, passwordHash, "CASHIER");
    }

    public CashierUser(int userId, String fullName, String username, String email,
                       String passwordHash, boolean active,
                       LocalDateTime createdAt, LocalDateTime lastLogin) {
        super(userId, fullName, username, email, passwordHash, "CASHIER", active, createdAt, lastLogin);
    }

    @Override
    public List<String> getAllowedModules() {
        return Arrays.asList(Session.SALES, Session.MEDICINES);
    }

    @Override
    public String getRoleDescription() {
        return "Handles counter billing, sales receipts, and stock checks";
    }
}
