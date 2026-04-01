package com.zorvyn.finance.service;

import com.zorvyn.finance.domain.FinancialRecord;
import com.zorvyn.finance.domain.RecordType;
import com.zorvyn.finance.dto.CategoryBreakdownResponse;
import com.zorvyn.finance.dto.DashboardSummaryResponse;
import com.zorvyn.finance.dto.TrendPointResponse;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
/**
 * Converts raw financial records into dashboard-friendly analytics.
 * The aggregation logic lives here so controllers stay thin and the business rules are easy to review.
 */
public class DashboardService {

    private final FinancialRecordService financialRecordService;

    public DashboardService(FinancialRecordService financialRecordService) {
        this.financialRecordService = financialRecordService;
    }

    /**
     * Computes totals, recent activity, category totals, and month-level trends for the dashboard.
     */
    public DashboardSummaryResponse getSummary(LocalDate startDate, LocalDate endDate) {
        List<FinancialRecord> records = financialRecordService.findAllForSummary(startDate, endDate);

        BigDecimal totalIncome = sumByType(records, RecordType.INCOME);
        BigDecimal totalExpenses = sumByType(records, RecordType.EXPENSE);
        BigDecimal netBalance = totalIncome.subtract(totalExpenses).setScale(2, RoundingMode.HALF_UP);

        // Group by category and type so the UI can distinguish expense-heavy and income-heavy categories cleanly.
        List<CategoryBreakdownResponse> categoryBreakdown = records.stream()
                .collect(Collectors.groupingBy(
                        record -> record.getCategory() + "|" + record.getType().name(),
                        Collectors.reducing(BigDecimal.ZERO, FinancialRecord::getAmount, BigDecimal::add)
                ))
                .entrySet()
                .stream()
                .map(entry -> {
                    String[] parts = entry.getKey().split("\\|");
                    return new CategoryBreakdownResponse(
                            parts[0],
                            RecordType.valueOf(parts[1]),
                            entry.getValue().setScale(2, RoundingMode.HALF_UP)
                    );
                })
                .sorted(Comparator.comparing(CategoryBreakdownResponse::total).reversed()
                        .thenComparing(CategoryBreakdownResponse::category))
                .toList();

        // Group records by month to create a small time-series for the dashboard.
        List<TrendPointResponse> monthlyTrends = records.stream()
                .collect(Collectors.groupingBy(
                        record -> record.getRecordDate().withDayOfMonth(1),
                        Collectors.toList()
                ))
                .entrySet()
                .stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> {
                    BigDecimal income = sumByType(entry.getValue(), RecordType.INCOME);
                    BigDecimal expense = sumByType(entry.getValue(), RecordType.EXPENSE);
                    return new TrendPointResponse(
                            entry.getKey().toString().substring(0, 7),
                            income,
                            expense,
                            income.subtract(expense).setScale(2, RoundingMode.HALF_UP)
                    );
                })
                .toList();

        return new DashboardSummaryResponse(
                totalIncome,
                totalExpenses,
                netBalance,
                records.size(),
                categoryBreakdown,
                records.stream().limit(5).map(financialRecordService::toResponse).toList(),
                monthlyTrends
        );
    }

    private BigDecimal sumByType(List<FinancialRecord> records, RecordType type) {
        return records.stream()
                .filter(record -> record.getType() == type)
                .map(FinancialRecord::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }
}
