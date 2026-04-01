package com.zorvyn.finance.dto;

import com.zorvyn.finance.domain.RecordType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record FinancialRecordUpdateRequest(
        @DecimalMin(value = "0.01")
        BigDecimal amount,
        RecordType type,
        @Size(min = 2, max = 50)
        String category,
        LocalDate recordDate,
        @Size(max = 300)
        String notes
) {
}
