package sdams.admin.service;

import java.io.IOException;
import java.util.List;
import sdams.data.UserRepository;
import sdams.admin.model.AdminUserRecord;

public class AdminUserService {

    private final UserRepository repository =
            new UserRepository();

    public void addUser(AdminUserRecord user) throws IOException {
        String[] requiredFields = {
            user.getId(),
            user.getName(),
            user.getPassword(),
            user.getEmail(),
            user.getPhone(),
            user.getRole()
        };

        for (String field : requiredFields) {
            if (field == null || field.isBlank()) {
                throw new IllegalArgumentException(
                        "Please complete all fields.");
            }
        }

        if (!List.of("Instructor", "Facilities Officer",
                "Attendance Officer", "Student")
                .contains(user.getRole())) {
            throw new IllegalArgumentException(
                    "Invalid user role.");
        }

        if (!user.getEmail().matches(
                "[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) {
            throw new IllegalArgumentException(
                    "Please enter a valid email address.");
        }

        if (!user.getPhone().matches("\\+?[0-9]{7,15}")) {
            throw new IllegalArgumentException(
                    "Phone must contain 7 to 15 digits, optionally starting with +.");
        }

        List<AdminUserRecord> users = repository.loadUsers();

        for (AdminUserRecord existing : users) {
            if (existing.getId().equalsIgnoreCase(user.getId())) {
                throw new IllegalArgumentException(
                        "This user ID already exists.");
            }
        }

        users.add(user);
        repository.saveUsers(users);
    }
public void updateUser(String originalId, AdminUserRecord updatedUser)
        throws IOException {

    List<String> managedRoles = List.of(
            "Instructor", "Facilities Officer",
            "Attendance Officer", "Student");

    List<AdminUserRecord> users = repository.loadUsers();
    AdminUserRecord target = null;

    for (AdminUserRecord user : users) {
        if (user.getId().equals(originalId)) {
            target = user;
            break;
        }
    }

    if (target == null) {
        throw new IllegalArgumentException(
                "Please select an existing user.");
    }

    if (!managedRoles.contains(target.getRole())) {
        throw new IllegalArgumentException(
                "You cannot update this user role.");
    }

    if (!target.getId().equals(updatedUser.getId())) {
        throw new IllegalArgumentException(
                "User ID cannot be changed.");
    }

    boolean wasStudent = "Student".equals(target.getRole());
    boolean isStudent = "Student".equals(updatedUser.getRole());

    if (wasStudent != isStudent) {
        throw new IllegalArgumentException(
                "Cannot change between student and staff.");
    }

    if (updatedUser.getPassword() == null
            || updatedUser.getPassword().isBlank()) {
        updatedUser.setPassword(target.getPassword());
    }

    String[] requiredFields = {
        updatedUser.getId(),
        updatedUser.getName(),
        updatedUser.getPassword(),
        updatedUser.getEmail(),
        updatedUser.getPhone(),
        updatedUser.getRole()
    };

    for (String field : requiredFields) {
        if (field == null || field.isBlank()) {
            throw new IllegalArgumentException(
                    "Please complete all required fields.");
        }
    }

    if (!managedRoles.contains(updatedUser.getRole())) {
        throw new IllegalArgumentException("Invalid user role.");
    }

    if (!updatedUser.getEmail().matches(
            "[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) {
        throw new IllegalArgumentException(
                "Please enter a valid email address.");
    }

    if (!updatedUser.getPhone().matches("\\+?[0-9]{7,15}")) {
        throw new IllegalArgumentException(
                "Phone must contain 7 to 15 digits, optionally starting with +.");
    }

    if (!target.getRole().equals(updatedUser.getRole())) {
        ensureNoReferences(target.getId());
    }
    target.setName(updatedUser.getName());
    target.setPassword(updatedUser.getPassword());
    target.setEmail(updatedUser.getEmail());
    target.setPhone(updatedUser.getPhone());
    target.setRole(updatedUser.getRole());

    repository.saveUsers(users);
}
public void deleteUser(String userId) throws IOException {
    List<AdminUserRecord> users = repository.loadUsers();
    AdminUserRecord target = null;

    for (AdminUserRecord user : users) {
        if (user.getId().equals(userId)) {
            target = user;
            break;
        }
    }

    if (target == null) {
        throw new IllegalArgumentException(
                "Please select an existing user.");
    }

    if (!List.of("Instructor", "Facilities Officer",
            "Attendance Officer", "Student")
            .contains(target.getRole())) {
        throw new IllegalArgumentException(
                "You cannot delete this user role.");
    }

    ensureNoReferences(target.getId());
    users.remove(target);
    repository.saveUsers(users);
}

    private void ensureNoReferences(String userId) throws IOException {
        checkReferences("classes.txt", 11, userId, 1);
        checkReferences("bookings.txt", 5, userId, 1);
        checkReferences("payments.txt", 6, userId, 2);
        checkReferences("ratings.txt", 7, userId, 2, 3);
    }

    private void checkReferences(String file, int fieldCount, String userId,
            int... columns) throws IOException {
        java.nio.file.Path path = java.nio.file.Path.of("data", file);
        if (!java.nio.file.Files.exists(path)) {
            throw new IOException("Cannot check related records: missing " + file);
        }
        for (String line : java.nio.file.Files.readAllLines(path,
                java.nio.charset.StandardCharsets.UTF_8)) {
            if (line.isBlank()) continue;
            String[] fields = line.split("\\|", -1);
            if (fields.length != fieldCount) {
                throw new IOException("Cannot check related records: invalid " + file);
            }
            for (int column : columns) {
                if (fields[column].equalsIgnoreCase(userId)) {
                    throw new IllegalArgumentException(
                            "This user has related records in " + file
                            + ". Keep this account to preserve history.");
                }
            }
        }
    }

}
