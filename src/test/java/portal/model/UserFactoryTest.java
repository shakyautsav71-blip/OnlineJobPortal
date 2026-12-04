package portal.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UserFactoryTest {
    @Test void createsRoleSpecificSubtypesWithPolymorphicSections() {
        PortalUser admin = UserFactory.create(1, "Admin", "admin@example.com", UserRole.ADMIN);
        PortalUser employer = UserFactory.create(2, "Recruiter", "jobs@example.com", UserRole.EMPLOYER);
        PortalUser seeker = UserFactory.create(3, "Candidate", "person@example.com", UserRole.JOB_SEEKER);

        assertInstanceOf(AdminUser.class, admin);
        assertInstanceOf(EmployerUser.class, employer);
        assertInstanceOf(JobSeekerUser.class, seeker);
        assertTrue(admin.getDashboardSections().contains("Settings"));
        assertTrue(employer.getDashboardSections().contains("Applications"));
        assertTrue(seeker.getDashboardSections().contains("Recommended"));
        assertNotEquals(admin.getDashboardSections(), seeker.getDashboardSections());
    }
}
