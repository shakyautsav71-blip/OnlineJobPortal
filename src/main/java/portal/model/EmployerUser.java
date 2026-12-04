package portal.model;

import java.util.List;

public final class EmployerUser extends PortalUser {
    public EmployerUser(int id, String name, String email) { super(id, name, email); }
    @Override public UserRole getRole() { return UserRole.EMPLOYER; }
    @Override public List<String> getDashboardSections() { return List.of("My Jobs", "Applications", "Messages", "Statistics"); }
}
