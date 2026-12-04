package portal.model;

import java.util.List;

public final class AdminUser extends PortalUser {
    public AdminUser(int id, String name, String email) { super(id, name, email); }
    @Override public UserRole getRole() { return UserRole.ADMIN; }
    @Override public List<String> getDashboardSections() { return List.of("Overview", "Users", "Jobs", "Applications", "Activity", "Settings"); }
}
