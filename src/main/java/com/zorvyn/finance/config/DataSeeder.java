package com.zorvyn.finance.config;

import com.zorvyn.finance.domain.FinancialRecord;
import com.zorvyn.finance.domain.RecordType;
import com.zorvyn.finance.domain.Role;
import com.zorvyn.finance.domain.User;
import com.zorvyn.finance.repository.FinancialRecordRepository;
import com.zorvyn.finance.repository.UserRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
/**
 * Seeds predictable demo data so the assignment can be reviewed immediately after startup.
 */
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final FinancialRecordRepository financialRecordRepository;

    public DataSeeder(UserRepository userRepository, FinancialRecordRepository financialRecordRepository) {
        this.userRepository = userRepository;
        this.financialRecordRepository = financialRecordRepository;
    }

    @Override
    public void run(String... args) {
        if (userRepository.count() == 0) {
            User viewer = createUser("viewer1", "Vera Viewer", Role.VIEWER, true);
            User analyst = createUser("analyst1", "Ari Analyst", Role.ANALYST, true);
            User admin = createUser("admin1", "Ada Admin", Role.ADMIN, true);
            User inactive = createUser("inactive1", "Ian Inactive", Role.VIEWER, false);

            userRepository.saveAll(List.of(viewer, analyst, admin, inactive));
        }

        if (financialRecordRepository.count() == 0) {
            User analyst = userRepository.findByUsernameIgnoreCase("analyst1").orElseThrow();
            User admin = userRepository.findByUsernameIgnoreCase("admin1").orElseThrow();

            financialRecordRepository.saveAll(List.of(
                    createRecord(new BigDecimal("3200.00"), RecordType.INCOME, "Salary", LocalDate.parse("2026-03-01"), "Monthly salary", admin),
                    createRecord(new BigDecimal("180.50"), RecordType.EXPENSE, "Groceries", LocalDate.parse("2026-03-03"), "Weekly groceries", admin),
                    createRecord(new BigDecimal("90.00"), RecordType.EXPENSE, "Transport", LocalDate.parse("2026-03-04"), "Ride share and metro", admin),
                    createRecord(new BigDecimal("450.00"), RecordType.INCOME, "Freelance", LocalDate.parse("2026-03-08"), "Design retainer", analyst),
                    createRecord(new BigDecimal("120.00"), RecordType.EXPENSE, "Utilities", LocalDate.parse("2026-03-12"), "Electricity bill", admin),
                    createRecord(new BigDecimal("75.00"), RecordType.EXPENSE, "Entertainment", LocalDate.parse("2026-03-14"), "Streaming and cinema", analyst),
                    createRecord(new BigDecimal("3100.00"), RecordType.INCOME, "Salary", LocalDate.parse("2026-04-01"), "Monthly salary", admin)
            ));
        }
    }

    private User createUser(String username, String fullName, Role role, boolean active) {
        User user = new User();
        user.setUsername(username);
        user.setFullName(fullName);
        user.setRole(role);
        user.setActive(active);
        return user;
    }

    private FinancialRecord createRecord(
            BigDecimal amount,
            RecordType type,
            String category,
            LocalDate recordDate,
            String notes,
            User createdBy
    ) {
        FinancialRecord record = new FinancialRecord();
        record.setAmount(amount);
        record.setType(type);
        record.setCategory(category);
        record.setRecordDate(recordDate);
        record.setNotes(notes);
        record.setCreatedBy(createdBy);
        return record;
    }
}
