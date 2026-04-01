package com.zorvyn.finance.dto;

import com.zorvyn.finance.domain.RecordType;
import java.math.BigDecimal;

public record CategoryBreakdownResponse(
        String category,
        RecordType type,
        BigDecimal total
) {
}
