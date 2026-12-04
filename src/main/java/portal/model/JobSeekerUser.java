package portal.model;

import java.util.List;

public final class JobSeekerUser extends PortalUser {
    public JobSeekerUser(int id, String name, String email) { super(id, name, email); }
    @Override public UserRole getRole() { return UserRole.JOB_SEEKER; }
    @Override public List<String> getDashboardSections() { return List.of("Search Jobs", "My Applications", "Profile", "Messages", "Recommended"); }
}
