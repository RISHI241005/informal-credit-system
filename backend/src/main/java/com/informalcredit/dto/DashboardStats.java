package com.informalcredit.dto;

import java.math.BigDecimal;

public record DashboardStats(
        long pendingApplications,
        long approvedApplications,
        long rejectedApplications,
        long activeLoans,
        long closedLoans,
        BigDecimal totalCollected
) {
}
