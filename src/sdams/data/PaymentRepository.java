package sdams.data;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import sdams.model.Payment;

/** Read-only adapter for paymentID|bookingID|studentID|amount|date|method. */
public class PaymentRepository {
    public List<Payment> loadPayments() throws IOException {
        List<Payment> payments = new ArrayList<>();
        int lineNumber = 0;
        for (String line : Files.readAllLines(Path.of("data", "payments.txt"),
                StandardCharsets.UTF_8)) {
            lineNumber++;
            if (line.isBlank()) continue;
            String[] fields = line.split("\\|", -1);
            if (fields.length != 6) {
                throw new IOException("Expected 6 payment fields at line " + lineNumber);
            }
            for (String field : fields) {
                if (field.isBlank()) {
                    throw new IOException("Missing payment field at line " + lineNumber);
                }
            }
            try {
                BigDecimal amount = new BigDecimal(fields[3].trim());
                double value = amount.doubleValue();
                if (amount.signum() < 0 || !Double.isFinite(value)) {
                    throw new NumberFormatException("Invalid amount");
                }
                LocalDate.parse(fields[4].trim());
                payments.add(new Payment(fields[0].trim(), fields[1].trim(),
                        fields[2].trim(), value, fields[4].trim(), fields[5].trim()));
            } catch (NumberFormatException | DateTimeParseException ex) {
                throw new IOException("Invalid payment amount or date at line " + lineNumber, ex);
            }
        }
        return payments;
    }
}
