package pharmacy.model;

import pharmacy.util.Session;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

// Administrator account with access to every module.
public class AdminUser extends User {

    public AdminUser(String fullName, String username, String email, String passwordHash) {
        super(fullName, username, email, passwordHash, "ADMIN");
    }

    public AdminUser(int userId, String fullName, String username, String email,
                     String passwordHash, boolean active,
                     LocalDateTime createdAt, LocalDateTime lastLogin) {
        super(userId, fullName, username, email, passwordHash, "ADMIN", active, createdAt, lastLogin);
    }

    @Override
    public List<String> getAllowedModules() {
        return Arrays.asList(
                Session.USERS, Session.MEDICINES, Session.SALES,
                Session.PRESCRIPTIONS, Session.SUPPLIERS, Session.REPORTS
        );
    }

    @Override
    public String getRoleDescription() {
        return "Full system access including staff management and reports";
    }
}
