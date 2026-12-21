package pharmacy.util;

import pharmacy.exception.AccessDeniedException;
import pharmacy.model.User;

// Holds the currently logged-in user and checks module permissions.
public class Session {

    public static final String USERS = "USERS";
    public static final String MEDICINES = "MEDICINES";
    public static final String SALES = "SALES";
    public static final String PRESCRIPTIONS = "PRESCRIPTIONS";
    public static final String SUPPLIERS = "SUPPLIERS";
    public static final String REPORTS = "REPORTS";

    private static User currentUser;

    public static void login(User user) {
        currentUser = user;
    }

    public static void logout() {
        if (currentUser != null) {
            FileUtil.writeLog(currentUser.getUsername(), "Logged out");
            currentUser = null;
        }
    }

    public static User getCurrentUser() {
        return currentUser;
    }

    public static String getCurrentUsername() {
        if (currentUser == null) {
            return "system";
        }
        return currentUser.getUsername();
    }

    public static void checkAccess(String moduleName) throws AccessDeniedException {
        if (currentUser == null) {
            throw new AccessDeniedException("Please log in first.");
        }
        if (!currentUser.canAccess(moduleName)) {
            FileUtil.writeLog(currentUser.getUsername(), "Blocked access to " + moduleName);
            throw new AccessDeniedException(
                    "Access Denied: " + currentUser.getRole() + " cannot open " + moduleName + "."
            );
        }
    }
}
