package com.informalcredit.service;

import com.informalcredit.model.LoanApplication;
import com.informalcredit.model.RiskBand;
import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class RiskAssessmentService {
    private static final BigDecimal STANDARD_TERM_MONTHS = BigDecimal.valueOf(6);

    public void score(LoanApplication application) {
        BigDecimal disposableIncome = application.getMonthlyIncome().subtract(application.getMonthlyExpenses());
        BigDecimal income = application.getMonthlyIncome();
        BigDecimal requestedAmount = application.getRequestedAmount();
        BigDecimal estimatedInstallment = requestedAmount.divide(STANDARD_TERM_MONTHS, 2, RoundingMode.HALF_UP);
        int score = 0;

        if (disposableIncome.compareTo(BigDecimal.ZERO) > 0 && estimatedInstallment.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal coverage = disposableIncome.divide(estimatedInstallment, 2, RoundingMode.HALF_UP);
            if (coverage.compareTo(BigDecimal.valueOf(2.5)) >= 0) {
                score += 35;
            } else if (coverage.compareTo(BigDecimal.valueOf(1.75)) >= 0) {
                score += 26;
            } else if (coverage.compareTo(BigDecimal.valueOf(1.2)) >= 0) {
                score += 16;
            } else if (coverage.compareTo(BigDecimal.valueOf(0.8)) >= 0) {
                score += 6;
            }
        }

        if (income.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal expenseRatio = application.getMonthlyExpenses().divide(income, 2, RoundingMode.HALF_UP);
            if (expenseRatio.compareTo(BigDecimal.valueOf(0.45)) <= 0) {
                score += 20;
            } else if (expenseRatio.compareTo(BigDecimal.valueOf(0.65)) <= 0) {
                score += 12;
            } else if (expenseRatio.compareTo(BigDecimal.valueOf(0.85)) <= 0) {
                score += 5;
            }

            BigDecimal amountToIncome = requestedAmount.divide(income, 2, RoundingMode.HALF_UP);
            if (amountToIncome.compareTo(BigDecimal.ONE) <= 0) {
                score += 15;
            } else if (amountToIncome.compareTo(BigDecimal.valueOf(2)) <= 0) {
                score += 10;
            } else if (amountToIncome.compareTo(BigDecimal.valueOf(3)) <= 0) {
                score += 4;
            }
        }

        int stabilityMonths = application.getResidenceStabilityMonths();
        if (stabilityMonths >= 24) {
            score += 10;
        } else if (stabilityMonths >= 12) {
            score += 6;
        } else if (stabilityMonths >= 6) {
            score += 2;
        } else {
            score -= 5;
        }

        if (hasBoth(application.getReferenceName(), application.getReferencePhone())) {
            score += 6;
        }
        if (hasBoth(application.getGuarantorName(), application.getGuarantorPhone())) {
            score += 8;
        }
        if (Boolean.TRUE.equals(application.getHasBankAccount())) {
            score += 4;
        }
        if (StringUtils.hasText(application.getPurpose()) && application.getPurpose().length() >= 20) {
            score += 2;
        }

        int normalizedScore = Math.max(0, Math.min(100, score));
        application.setInformalScore(normalizedScore);
        application.setRiskBand(toRiskBand(normalizedScore));

        BigDecimal multiplier = eligibilityMultiplier(normalizedScore);
        BigDecimal eligibleFromCashFlow = disposableIncome.max(BigDecimal.ZERO)
                .multiply(multiplier)
                .setScale(2, RoundingMode.HALF_UP);
        application.setMaxEligibleAmount(eligibleFromCashFlow.min(requestedAmount));
    }

    private RiskBand toRiskBand(int score) {
        if (score >= 75) {
            return RiskBand.LOW;
        }
        if (score >= 50) {
            return RiskBand.MEDIUM;
        }
        return RiskBand.HIGH;
    }

    private BigDecimal eligibilityMultiplier(int score) {
        if (score >= 75) {
            return BigDecimal.valueOf(8);
        }
        if (score >= 50) {
            return BigDecimal.valueOf(5);
        }
        return BigDecimal.valueOf(3);
    }

    private boolean hasBoth(String first, String second) {
        return StringUtils.hasText(first) && StringUtils.hasText(second);
    }
}
