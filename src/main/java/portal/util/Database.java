package portal.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/** Creates a fresh JDBC connection for each DAO operation. */
public final class Database {
    private static final String URL = System.getenv().getOrDefault("JOBPORTAL_DB_URL", "jdbc:mysql://localhost:3306/job_portal?serverTimezone=UTC");
    private static final String USER = System.getenv().getOrDefault("JOBPORTAL_DB_USER", "root");
    private static final String PASSWORD = System.getenv().getOrDefault("JOBPORTAL_DB_PASSWORD", "");
    private Database() { }
    public static Connection connect() throws SQLException { return DriverManager.getConnection(URL, USER, PASSWORD); }
}
