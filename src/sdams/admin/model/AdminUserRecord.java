package sdams.admin.model;

import java.time.LocalDate;

/** A complete storage record, separate from the shared login-role hierarchy. */
public final class AdminUserRecord {
    private final String[] fields;

    public AdminUserRecord(String id, String name, String password,
            String email, String phone, String role) {
        this(new String[]{id, password, name, "-", email, phone, "-",
            roleCode(role), "ACTIVE", LocalDate.now().toString()});
    }

    public AdminUserRecord(String[] fields) {
        if (fields.length != 10) {
            throw new IllegalArgumentException("Expected 10 user fields.");
        }
        this.fields = fields.clone();
    }

    public String getId() { return fields[0]; }
    public String getPassword() { return fields[1]; }
    public String getName() { return fields[2]; }
    public String getEmail() { return fields[4]; }
    public String getPhone() { return fields[5]; }
    public String getRole() {
        return switch (fields[7]) {
            case "INSTRUCTOR" -> "Instructor";
            case "FACILITIES_OFFICER" -> "Facilities Officer";
            case "ATTENDANCE_OFFICER" -> "Attendance Officer";
            case "STUDENT" -> "Student";
            default -> fields[7];
        };
    }
    public void setName(String value) { fields[2] = value; }
    public void setPassword(String value) { fields[1] = value; }
    public void setEmail(String value) { fields[4] = value; }
    public void setPhone(String value) { fields[5] = value; }
    public void setRole(String value) { fields[7] = roleCode(value); }
    public String[] toFields() { return fields.clone(); }

    private static String roleCode(String role) {
        if (role == null) return null;
        return switch (role) {
            case "Instructor" -> "INSTRUCTOR";
            case "Facilities Officer" -> "FACILITIES_OFFICER";
            case "Attendance Officer" -> "ATTENDANCE_OFFICER";
            case "Student" -> "STUDENT";
            default -> role;
        };
    }
}
