package portal.dao;

import portal.model.PortalUser;
import portal.model.UserRole;
import portal.util.Database;

import java.sql.*;
import java.util.*;
import java.math.BigDecimal;

/** Dashboard reads and writes. Queries and mutations use a fixed allow-list and bound values. */
public final class DashboardDao {
    public record TableData(List<String> columns, List<Object[]> rows) { }
    private record Query(String sql, boolean needsUserId) { }
    private Query queryFor(String section, UserRole role) {
        return switch (role) {
            case ADMIN -> switch (section) {
                case "Overview" -> new Query("SELECT 'Users' metric,COUNT(*) total FROM users UNION ALL SELECT 'Jobs',COUNT(*) FROM jobs UNION ALL SELECT 'Applications',COUNT(*) FROM applications", false);
                case "Users" -> new Query("SELECT user_id ID,name,email,role,status,created_at FROM users", false);
                case "Jobs" -> new Query("SELECT j.job_id ID,j.title Job,e.company_name Employer,j.location,j.salary,j.status,j.created_at FROM jobs j JOIN employers e USING(employer_id)", false);
                case "Applications" -> new Query("SELECT a.application_id ID,j.title Job,u.name Candidate,a.status,a.applied_at FROM applications a JOIN jobs j USING(job_id) JOIN job_seekers s USING(seeker_id) JOIN users u ON s.user_id=u.user_id", false);
                case "Activity" -> new Query("SELECT activity_time,activity_type,description FROM activity_logs ORDER BY activity_time DESC LIMIT 200", false);
                case "Settings" -> new Query("SELECT setting_name Setting,setting_value Value,updated_at Updated FROM system_settings", false);
                default -> null;
            };
            case EMPLOYER -> switch (section) {
                case "My Jobs" -> new Query("SELECT j.job_id ID,j.title,j.location,j.salary,j.status,j.created_at,COUNT(a.application_id) applications FROM jobs j JOIN employers e USING(employer_id) LEFT JOIN applications a USING(job_id) WHERE e.user_id=? GROUP BY j.job_id", true);
                case "Applications" -> new Query("SELECT a.application_id ID,j.title Job,u.name Candidate,u.email,a.resume,a.cover_letter,a.status,a.applied_at FROM applications a JOIN jobs j USING(job_id) JOIN employers e USING(employer_id) JOIN job_seekers s USING(seeker_id) JOIN users u ON u.user_id=s.user_id WHERE e.user_id=?", true);
                case "Messages" -> new Query("SELECT sent_at,sender_id,receiver_id,subject,message FROM messages WHERE sender_id=? OR receiver_id=? ORDER BY sent_at DESC", true);
                case "Statistics" -> new Query("SELECT j.title,COUNT(a.application_id) applications FROM jobs j JOIN employers e USING(employer_id) LEFT JOIN applications a USING(job_id) WHERE e.user_id=? GROUP BY j.job_id", true);
                default -> null;
            };
            case JOB_SEEKER -> switch (section) {
                case "Search Jobs" -> new Query("SELECT j.job_id ID,j.title,em.company_name Company,j.location,j.salary,j.job_type,j.experience,j.skills,j.created_at FROM jobs j JOIN employers em USING(employer_id) WHERE j.status='APPROVED' AND j.deadline>=CURDATE()", false);
                case "My Applications" -> new Query("SELECT a.application_id ID,j.title Job,e.company_name Company,a.applied_at,a.status FROM applications a JOIN jobs j USING(job_id) JOIN employers e USING(employer_id) JOIN job_seekers s USING(seeker_id) WHERE s.user_id=?", true);
                case "Profile" -> new Query("SELECT u.name,u.email,s.phone,s.address,s.skills,s.education,s.experience,s.resume FROM users u JOIN job_seekers s USING(user_id) WHERE u.user_id=?", true);
                case "Messages" -> new Query("SELECT sent_at,sender_id,receiver_id,subject,message FROM messages WHERE sender_id=? OR receiver_id=? ORDER BY sent_at DESC", true);
                case "Recommended" -> new Query("SELECT j.job_id ID,j.title,j.location,j.skills FROM jobs j JOIN job_seekers s ON s.user_id=? WHERE j.status='APPROVED' AND j.deadline>=CURDATE() AND s.skills IS NOT NULL AND (LOWER(j.skills) LIKE CONCAT('%',LOWER(SUBSTRING_INDEX(s.skills,',',1)),'%') OR LOWER(j.requirements) LIKE CONCAT('%',LOWER(SUBSTRING_INDEX(s.skills,',',1)),'%'))", true);
                default -> null;
            };
        };
    }

    public TableData load(String section, PortalUser user) throws SQLException {
        Query query = queryFor(section, user.getRole());
        if (query == null) throw new IllegalArgumentException("Unknown dashboard section.");
        try (Connection c = Database.connect(); PreparedStatement statement = c.prepareStatement(query.sql())) {
            if (query.needsUserId()) {
                statement.setInt(1, user.getId());
                if (section.equals("Messages")) statement.setInt(2, user.getId());
            }
            try (ResultSet rs = statement.executeQuery()) {
                ResultSetMetaData meta = rs.getMetaData();
                List<String> columns = new ArrayList<>();
                for (int i = 1; i <= meta.getColumnCount(); i++) columns.add(meta.getColumnLabel(i));
                List<Object[]> rows = new ArrayList<>();
                while (rs.next()) {
                    Object[] row = new Object[meta.getColumnCount()];
                    for (int i = 0; i < row.length; i++) row[i] = rs.getObject(i + 1);
                    rows.add(row);
                }
                return new TableData(List.copyOf(columns), List.copyOf(rows));
            }
        }
    }

    /** Executes a small set of role-checked, parameterized dashboard mutations. */
    public void perform(String section, String action, PortalUser user, Map<String, String> values) throws SQLException {
        try (Connection c = Database.connect()) {
            if (section.equals("Search Jobs") && action.equals("Apply")) {
                try (PreparedStatement q = c.prepareStatement("INSERT INTO applications(job_id,seeker_id,resume,cover_letter) SELECT j.job_id,s.seeker_id,s.resume,? FROM jobs j JOIN job_seekers s ON s.user_id=? WHERE j.job_id=? AND j.status='APPROVED' AND j.deadline>=CURDATE()")) {
                    q.setString(1, values.getOrDefault("Cover letter", "")); q.setInt(2, user.getId()); q.setInt(3, integer(values, "Job ID"));
                    if (q.executeUpdate() == 0) throw new IllegalArgumentException("Job is not available. You may already have applied.");
                }
                log(c, user, "APPLICATION_SUBMITTED", "Applied for job #" + values.get("Job ID")); return;
            }
            if (section.equals("My Jobs") && action.equals("Post job") && user.getRole() == UserRole.EMPLOYER) {
                try (PreparedStatement q = c.prepareStatement("INSERT INTO jobs(employer_id,title,description,requirements,skills,salary,location,job_type,experience,deadline,status) SELECT employer_id,?,?,?,?,?,?,?,?,?,'PENDING' FROM employers WHERE user_id=?")) {
                    q.setString(1, required(values, "Title")); q.setString(2, required(values, "Description")); q.setString(3, values.getOrDefault("Requirements", "")); q.setString(4, values.getOrDefault("Skills", "")); q.setBigDecimal(5, new BigDecimal(required(values, "Salary"))); q.setString(6, required(values, "Location")); q.setString(7, required(values, "Job type")); q.setString(8, values.getOrDefault("Experience", "")); q.setDate(9, java.sql.Date.valueOf(required(values, "Deadline (YYYY-MM-DD)"))); q.setInt(10, user.getId());
                    if (q.executeUpdate() == 0) throw new IllegalArgumentException("Employer profile is missing.");
                }
                log(c, user, "JOB_POSTED", values.get("Title")); return;
            }
            if (section.equals("My Jobs") && action.equals("Close job") && user.getRole() == UserRole.EMPLOYER) {
                update(c, "UPDATE jobs j JOIN employers e USING(employer_id) SET j.status='CLOSED' WHERE j.job_id=? AND e.user_id=?", integer(values,"ID"), user.getId());
                log(c,user,"JOB_CLOSED","Job #"+values.get("ID")); return;
            }
            if (section.equals("Jobs") && user.getRole() == UserRole.ADMIN && action.equals("Set job status")) {
                update(c,"UPDATE jobs SET status=? WHERE job_id=?",status(values,"Status",Set.of("APPROVED","REJECTED","CLOSED")),integer(values,"ID"));
                log(c,user,"JOB_STATUS","Job #"+values.get("ID")+" updated"); return;
            }
            if (section.equals("Applications") && (user.getRole()==UserRole.EMPLOYER || user.getRole()==UserRole.ADMIN) && action.equals("Set application status")) {
                String status=status(values,"Status",Set.of("APPLIED","UNDER_REVIEW","SHORTLISTED","INTERVIEW","SELECTED","REJECTED"));
                String sql=user.getRole()==UserRole.ADMIN ? "UPDATE applications SET status=? WHERE application_id=?" : "UPDATE applications a JOIN jobs j USING(job_id) JOIN employers e USING(employer_id) SET a.status=? WHERE a.application_id=? AND e.user_id=?";
                if(user.getRole()==UserRole.ADMIN) update(c,sql,status,integer(values,"ID")); else update(c,sql,status,integer(values,"ID"),user.getId());
                log(c,user,"APPLICATION_STATUS","Application #"+values.get("ID")+" changed to "+status); return;
            }
            if (section.equals("Users") && user.getRole()==UserRole.ADMIN && action.equals("Set user status")) {
                update(c,"UPDATE users SET status=? WHERE user_id=?",status(values,"Status",Set.of("ACTIVE","SUSPENDED")),integer(values,"ID")); return;
            }
            if (section.equals("Profile") && user.getRole()==UserRole.JOB_SEEKER && action.equals("Update profile")) {
                update(c,"UPDATE job_seekers SET phone=?,address=?,skills=?,education=?,experience=?,resume=? WHERE user_id=?",values.get("Phone"),values.get("Address"),values.get("Skills"),values.get("Education"),values.get("Experience"),values.get("Resume path"),user.getId());
                log(c,user,"PROFILE_UPDATED","Profile updated"); return;
            }
            if (section.equals("Messages") && action.equals("Send message")) {
                update(c,"INSERT INTO messages(sender_id,receiver_id,subject,message) VALUES(?,?,?,?)",user.getId(),integer(values,"Recipient user ID"),required(values,"Subject"),required(values,"Message"));
                log(c,user,"MESSAGE_SENT","Message sent to user #"+values.get("Recipient user ID")); return;
            }
            if (section.equals("Settings") && user.getRole()==UserRole.ADMIN && action.equals("Update setting")) {
                update(c,"UPDATE system_settings SET setting_value=? WHERE setting_name=?",required(values,"New value"),required(values,"Setting name")); return;
            }
            if ((section.equals("My Jobs") && user.getRole()==UserRole.EMPLOYER && action.equals("Delete job")) ||
                (section.equals("Jobs") && user.getRole()==UserRole.ADMIN && action.equals("Delete job"))) {
                if(user.getRole()==UserRole.ADMIN) update(c,"DELETE FROM jobs WHERE job_id=?",integer(values,"ID"));
                else update(c,"DELETE j FROM jobs j JOIN employers e USING(employer_id) WHERE j.job_id=? AND e.user_id=?",integer(values,"ID"),user.getId());
                log(c,user,"JOB_DELETED","Job #"+values.get("ID")); return;
            }
            if (section.equals("Users") && user.getRole()==UserRole.ADMIN && action.equals("Delete user")) {
                update(c,"DELETE FROM users WHERE user_id=?",integer(values,"ID")); return;
            }
            throw new IllegalArgumentException("That action is not available for your account.");
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException(ex.getMessage()==null?"Check the entered values.":ex.getMessage(),ex);
        }
    }

    private static String required(Map<String,String> values,String key) {
        String value=values.get(key); if(value==null||value.isBlank()) throw new IllegalArgumentException(key+" is required."); return value.trim();
    }
    private static int integer(Map<String,String> values,String key) {
        try { return Integer.parseInt(required(values,key)); } catch(NumberFormatException ex) { throw new IllegalArgumentException(key+" must be a number."); }
    }
    private static String status(Map<String,String> values,String key,Set<String> allowed) {
        String value=required(values,key).toUpperCase(Locale.ROOT); if(!allowed.contains(value)) throw new IllegalArgumentException("Invalid status."); return value;
    }
    private static void update(Connection c,String sql,Object... values) throws SQLException {
        try(PreparedStatement q=c.prepareStatement(sql)) { for(int i=0;i<values.length;i++) q.setObject(i+1,values[i]); if(q.executeUpdate()==0) throw new IllegalArgumentException("No matching record was changed."); }
    }
    private static void log(Connection c,PortalUser user,String type,String description) {
        try(PreparedStatement q=c.prepareStatement("INSERT INTO activity_logs(user_id,activity_type,description) VALUES(?,?,?)")) { q.setInt(1,user.getId()); q.setString(2,type); q.setString(3,description); q.executeUpdate(); } catch(SQLException ignored) { }
    }
}
