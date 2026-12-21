package pharmacy.model;

import java.util.List;

// Defines module access rules for each user role.
public interface AccessControl {
    List<String> getAllowedModules();
    boolean canAccess(String moduleName);
}
