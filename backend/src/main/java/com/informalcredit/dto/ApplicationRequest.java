package com.informalcredit.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record ApplicationRequest(
        @NotBlank String applicantName,
        @NotBlank String phone,
        String nationalId,
        @NotNull @DecimalMin("1.00") BigDecimal monthlyIncome,
        @NotNull @DecimalMin("0.00") BigDecimal monthlyExpenses,
        @NotNull @DecimalMin("100.00") BigDecimal requestedAmount,
        @NotBlank String purpose,
        String livelihoodType,
        @NotNull @Min(0) Integer residenceStabilityMonths,
        @NotNull Boolean hasBankAccount,
        String referenceName,
        String referencePhone,
        String guarantorName,
        String guarantorPhone,
        @NotNull @AssertTrue Boolean consentToDataUse
) {
}
