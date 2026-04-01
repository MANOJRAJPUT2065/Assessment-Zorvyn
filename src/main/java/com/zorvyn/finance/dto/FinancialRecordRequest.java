package com.zorvyn.finance.dto;

import com.zorvyn.finance.domain.RecordType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record FinancialRecordRequest(
        @NotNull
        @DecimalMin(value = "0.01")
        BigDecimal amount,
        @NotNull
        RecordType type,
        @NotBlank
        @Size(min = 2, max = 50)
        String category,
        @NotNull
        LocalDate recordDate,
        @Size(max = 300)
        String notes
) {
}
