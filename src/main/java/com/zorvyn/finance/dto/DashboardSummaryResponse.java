package com.zorvyn.finance.dto;

import java.math.BigDecimal;
import java.util.List;

public record DashboardSummaryResponse(
        BigDecimal totalIncome,
        BigDecimal totalExpenses,
        BigDecimal netBalance,
        long recordCount,
        List<CategoryBreakdownResponse> categoryBreakdown,
        List<FinancialRecordResponse> recentActivity,
        List<TrendPointResponse> monthlyTrends
) {
}
