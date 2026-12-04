package portal.model;

public enum UserRole {
    ADMIN, EMPLOYER, JOB_SEEKER;

    public static UserRole parse(String value) {
        return UserRole.valueOf(value.trim().toUpperCase());
    }
}
