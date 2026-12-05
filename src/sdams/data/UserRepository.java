package sdams.data;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.AtomicMoveNotSupportedException;
import java.util.ArrayList;
import java.util.List;
import sdams.admin.model.AdminUserRecord;

/** Reads and preserves the group's ten-column users.txt format. */
public class UserRepository {
    private static final Path USERS_FILE = Path.of("data", "users.txt");

    public List<String> readLines() throws IOException {
        return Files.readAllLines(USERS_FILE, StandardCharsets.UTF_8);
    }

    public List<AdminUserRecord> loadUsers() throws IOException {
        List<AdminUserRecord> users = new ArrayList<>();
        int lineNumber = 0;
        for (String line : readLines()) {
            lineNumber++;
            if (line.isBlank()) continue;
            String[] fields = line.split("\\|", -1);
            if (fields.length != 10) {
                throw new IOException("Expected 10 user fields at line " + lineNumber);
            }
            users.add(new AdminUserRecord(fields));
        }
        return users;
    }

    public void saveUsers(List<AdminUserRecord> users) throws IOException {
        List<String> lines = new ArrayList<>();
        for (AdminUserRecord user : users) {
            String[] fields = user.toFields();
            for (String field : fields) {
                if (field == null || field.contains("|")
                        || field.contains("\n") || field.contains("\r")) {
                    throw new IOException("User fields cannot contain | or line breaks.");
                }
            }
            lines.add(String.join("|", fields));
        }
        Path temporary = Files.createTempFile(USERS_FILE.toAbsolutePath().getParent(),
                "users-", ".tmp");
        try {
            Files.write(temporary, lines, StandardCharsets.UTF_8);
            try {
                Files.move(temporary, USERS_FILE.toAbsolutePath(),
                        StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(temporary, USERS_FILE.toAbsolutePath(),
                        StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
