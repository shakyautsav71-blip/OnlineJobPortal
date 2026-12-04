# Online Job Portal 2.0 (Java Swing + MySQL)

A teaching-oriented desktop job portal built with Java 17+, Swing, JDBC, and MySQL. It has role-specific Admin, Employer, and Job Seeker workspaces and stores its records in MySQL.

## Implemented features

- Email/password sign-in, registration, BCrypt password hashes, account status checks, and role-specific workspaces.
- Admin views for users, jobs, applications, recent activity, and editable system settings; user activation/suspension and job approval/rejection/closure.
- Employer job posting, application review/status changes, per-job application counts, and internal messaging.
- Job Seeker approved-job search, duplicate-checked applications, application tracking, profile editing, recommendations using a skill match, and messages.
- Model/DAO/service/GUI separation, prepared statements, foreign keys, unique constraints, indexes, and activity events.
- Database reads for sign-in, registration, and dashboard tables run in `SwingWorker`, keeping the Swing interface responsive.

## Requirements

- Java Development Kit 17 or later
- MySQL Server 8.0 or later
- Maven 3.9+ (or an IDE that imports Maven projects)

Install a JDK from a trusted OpenJDK distribution and MySQL Server from the MySQL Community downloads. Ensure `java` and `mvn` are on PATH. MySQL 8 supports the `utf8mb4_0900_ai_ci` collation used in the script.

## Database setup

1. Start MySQL Server.
2. Import `database/job_portal.sql` using MySQL Workbench's **Open SQL Script** and **Execute**, or run `mysql -u root -p < database/job_portal.sql` in a terminal. If you already created the database with the earlier project version, first run `database/migrate_password_hash.sql` once to widen the password column.
3. By default, the program connects to `jdbc:mysql://localhost:3306/job_portal` as `root` with an empty password. If your MySQL account has a password, set these environment variables on that computer. On Windows, search **Edit environment variables for your account**, add both under **User variables**, then restart VS Code:
   - `JOBPORTAL_DB_URL` (optional full JDBC URL)
   - `JOBPORTAL_DB_USER`
   - `JOBPORTAL_DB_PASSWORD`

The application account needs SELECT, INSERT, UPDATE, and DELETE privileges on `job_portal`. Do not use an unrestricted production root account.

## Build and run

From this project directory:

```sh
mvn clean test package
java -jar target/online-job-portal-2.0.0-all.jar
```

Maven downloads the MySQL JDBC driver and BCrypt library declared in `pom.xml`. The `-all.jar` file includes runtime dependencies. In VS Code, open this folder, let the Java extension import the Maven project, then use **Run and Debug → Launch Online Job Portal 2.0**. The build runs automated tests before creating the runnable JAR.

## Demo accounts

| Role | Email | Password |
|---|---|---|
| Admin | admin@jobportal.com | admin123 |
| Employer | employer@techcorp.com | employer123 |
| Job Seeker | seeker@gmail.com | seeker123 |

These are classroom demo application accounts. Each person imports the SQL into their own local database and configures their own MySQL connection credentials; do not send your MySQL password with the project.

## Structure

```text
OnlineJobPortal/
├── .gitignore
├── .vscode/launch.json
├── database/
│   ├── job_portal.sql
│   └── migrate_password_hash.sql
├── pom.xml
├── README.md
├── RUN_ON_ANOTHER_DEVICE.txt
└── src/
    ├── main/java/portal/
    │   ├── Main.java
    │   ├── model/        Role-specific users and factory
    │   ├── dao/          JDBC repositories and dashboard operations
    │   ├── service/      Authentication and dashboard rules
    │   ├── gui/          Swing login and role dashboards
    │   └── util/         Database connection and password hashing
    └── test/java/portal/ Automated unit tests
```

`portal.Main` is a small composition root. `model` contains the abstract `PortalUser` and role-specific `AdminUser`, `EmployerUser`, and `JobSeekerUser` subclasses. Each subtype supplies its own dashboard sections; `UserFactory` selects the subtype from the database role. `dao` contains JDBC operations and approved dashboard queries. `service` contains authentication validation and persistence abstractions. `gui` contains the Swing login and dashboard windows. `util` contains database configuration and password hashing. Dashboard queries are selected from a fixed allow-list and parameters (including user IDs) are bound with `PreparedStatement`.

### Password storage and upgrading an existing database

New registrations use BCrypt with a per-password random salt and work factor 12. The database column is `VARCHAR(255)` to hold the encoded BCrypt hash. The original sample accounts contain SHA-256 digests, so the authentication DAO supports those legacy demo hashes temporarily. On a successful legacy sign-in, it replaces that digest with a BCrypt hash automatically. New accounts never use SHA-256. Run `database/migrate_password_hash.sql` against an existing installation before running this version; importing the refreshed main SQL script creates the wider column for a new installation.

### Automated tests

Run `mvn test` from the project folder. Tests cover BCrypt salting and verification, legacy sample-password upgrade detection, validation before persistence, and polymorphic role-specific model behavior. They do not require a running MySQL server. Maven must be installed and available on PATH; the first build needs internet access to download dependencies.

## ER diagram description

`users` has one optional one-to-one row in `job_seekers` or `employers`; the role column distinguishes account types. One employer owns many jobs. A job has many applications and each job seeker can submit at most one application per job (`UNIQUE(job_id,seeker_id)`). Users send and receive messages. Activity rows optionally reference a user, and system settings are key/value rows. Foreign keys cascade profile, job, application, and message data when their owner is deleted; activity user references become null so the audit record remains.

## Viva walkthrough

- **Encapsulation:** `PortalUser` keeps identity fields private and exposes read-only getters.
- **Abstraction:** `PortalUser` is abstract; `UserRepository` and `AuthService` are interfaces separating business rules from JDBC storage.
- **Inheritance and polymorphism:** `AdminUser`, `EmployerUser`, and `JobSeekerUser` extend `PortalUser` and override role/section behavior. Dashboard code handles the common `PortalUser` abstraction and asks each subtype which sections it can access.
- **JDBC and SQL:** each action uses try-with-resources and prepared statements; joins combine jobs, employers, seekers, and applications.
- **Authorization:** login selects the role and the UI exposes the corresponding dashboard. Data-changing employer queries also constrain ownership by the signed-in user ID.
- **Validation and constraints:** registration validates email/password; SQL enforces uniqueness and relationships; duplicate applications are prevented in the database.

## Current scope notes

This remains a compact teaching-oriented desktop implementation. Resume management stores a resume path/text field rather than providing a binary upload workflow. Search filtering is a text filter over loaded results. Passwords use BCrypt; existing databases require the one-time column migration described above. UI error dialogs intentionally avoid showing raw SQL messages.

## Sample viva questions

1. **Why use JDBC?** It provides Java's standard API for executing SQL and mapping result sets.
2. **How is SQL injection reduced?** User-controlled values are passed through `PreparedStatement` parameters.
3. **How is a duplicate application prevented?** The application table has a unique constraint on job and seeker, in addition to UI feedback.
4. **What is a foreign key?** A database constraint that ensures a reference points to an existing parent row.
5. **How does job approval work?** Employer submissions start as `PENDING`; an administrator updates the status; seeker search selects only approved, unexpired jobs.
6. **How are roles handled?** Login retrieves the database role and opens its corresponding dashboard; employer actions also filter by owner ID.
7. **What does try-with-resources do?** It closes JDBC resources automatically, including when exceptions occur.
8. **How do recommendations work?** The first comma-separated seeker skill is compared against job skills and requirements.
9. **Why separate profile tables from users?** Each role has role-specific data, while shared credentials and account state live in one table.
10. **How are passwords stored?** New passwords are encoded with BCrypt, which adds a random salt and uses a configurable slow work factor. Existing sample SHA-256 digests are upgraded after a successful login.
