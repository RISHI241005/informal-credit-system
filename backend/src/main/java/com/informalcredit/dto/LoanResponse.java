package com.informalcredit.dto;

import com.informalcredit.model.Loan;
import com.informalcredit.model.LoanStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record LoanResponse(
        Long id,
        Long applicationId,
        String borrowerName,
        String phone,
        BigDecimal principalAmount,
        BigDecimal outstandingAmount,
        BigDecimal interestRatePercent,
        Integer termMonths,
        LoanStatus status,
        LocalDateTime disbursedAt,
        LocalDateTime closedAt
) {
    public static LoanResponse from(Loan loan) {
        return new LoanResponse(
                loan.getId(),
                loan.getApplication().getId(),
                loan.getApplication().getApplicantName(),
                loan.getApplication().getPhone(),
                loan.getPrincipalAmount(),
                loan.getOutstandingAmount(),
                loan.getInterestRatePercent(),
                loan.getTermMonths(),
                loan.getStatus(),
                loan.getDisbursedAt(),
                loan.getClosedAt()
        );
    }
}
