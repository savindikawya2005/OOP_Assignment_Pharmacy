package pharmacy.model;

import pharmacy.util.Session;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

// Pharmacist account with access to medicines, prescriptions, and suppliers.
public class PharmacistUser extends User {

    public PharmacistUser(String fullName, String username, String email, String passwordHash) {
        super(fullName, username, email, passwordHash, "PHARMACIST");
    }

    public PharmacistUser(int userId, String fullName, String username, String email,
                          String passwordHash, boolean active,
                          LocalDateTime createdAt, LocalDateTime lastLogin) {
        super(userId, fullName, username, email, passwordHash, "PHARMACIST", active, createdAt, lastLogin);
    }

    @Override
    public List<String> getAllowedModules() {
        return Arrays.asList(Session.MEDICINES, Session.PRESCRIPTIONS, Session.SUPPLIERS);
    }

    @Override
    public String getRoleDescription() {
        return "Manages medicine stock, prescriptions, and supplier orders";
    }
}
