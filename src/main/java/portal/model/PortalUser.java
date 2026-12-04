package portal.model;

import java.util.List;

/** Shared identity data; concrete role classes supply their own dashboard behavior. */
public abstract class PortalUser {
    private final int id;
    private final String name;
    private final String email;

    protected PortalUser(int id, String name, String email) {
        this.id = id;
        this.name = name;
        this.email = email;
    }

    public final int getId() { return id; }
    public final String getName() { return name; }
    public final String getEmail() { return email; }
    public abstract UserRole getRole();
    public abstract List<String> getDashboardSections();
}
