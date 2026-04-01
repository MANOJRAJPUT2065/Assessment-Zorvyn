package com.zorvyn.finance.dto;

import com.zorvyn.finance.domain.RecordType;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record FinancialRecordResponse(
        Long id,
        BigDecimal amount,
        RecordType type,
        String category,
        LocalDate recordDate,
        String notes,
        Long createdByUserId,
        Instant createdAt,
        Instant updatedAt
) {
}
