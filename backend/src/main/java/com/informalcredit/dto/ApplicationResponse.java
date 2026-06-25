package com.informalcredit.dto;

import com.informalcredit.model.ApplicationStatus;
import com.informalcredit.model.LoanApplication;
import com.informalcredit.model.RiskBand;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ApplicationResponse(
        Long id,
        String applicantName,
        String phone,
        String nationalId,
        BigDecimal monthlyIncome,
        BigDecimal monthlyExpenses,
        BigDecimal requestedAmount,
        String purpose,
        String livelihoodType,
        Integer residenceStabilityMonths,
        Boolean hasBankAccount,
        String referenceName,
        String referencePhone,
        String guarantorName,
        String guarantorPhone,
        ApplicationStatus status,
        RiskBand riskBand,
        Integer informalScore,
        BigDecimal maxEligibleAmount,
        BigDecimal approvedAmount,
        String officerNote,
        LocalDateTime submittedAt,
        LocalDateTime reviewedAt
) {
    public static ApplicationResponse from(LoanApplication application) {
        return new ApplicationResponse(
                application.getId(),
                application.getApplicantName(),
                application.getPhone(),
                application.getNationalId(),
                application.getMonthlyIncome(),
                application.getMonthlyExpenses(),
                application.getRequestedAmount(),
                application.getPurpose(),
                application.getLivelihoodType(),
                application.getResidenceStabilityMonths(),
                application.getHasBankAccount(),
                application.getReferenceName(),
                application.getReferencePhone(),
                application.getGuarantorName(),
                application.getGuarantorPhone(),
                application.getStatus(),
                application.getRiskBand(),
                application.getInformalScore(),
                application.getMaxEligibleAmount(),
                application.getApprovedAmount(),
                application.getOfficerNote(),
                application.getSubmittedAt(),
                application.getReviewedAt()
        );
    }
}
