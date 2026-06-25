package com.informalcredit.dto;

import com.informalcredit.model.ApplicationStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record DecisionRequest(
        @NotNull ApplicationStatus status,
        @DecimalMin("100.00") BigDecimal approvedAmount,
        @DecimalMin("0.00") BigDecimal interestRatePercent,
        @Min(1) @Max(60) Integer termMonths,
        String officerNote
) {
}
