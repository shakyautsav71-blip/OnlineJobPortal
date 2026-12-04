package portal.model;

/** Maps persisted role values to application-specific user subtypes (polymorphic behavior). */
public final class UserFactory {
    private UserFactory() { }
    public static PortalUser create(int id, String name, String email, UserRole role) {
        return switch (role) {
            case ADMIN -> new AdminUser(id, name, email);
            case EMPLOYER -> new EmployerUser(id, name, email);
            case JOB_SEEKER -> new JobSeekerUser(id, name, email);
        };
    }
}
