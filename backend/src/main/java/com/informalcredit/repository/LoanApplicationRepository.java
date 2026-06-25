package com.informalcredit.repository;

import com.informalcredit.model.ApplicationStatus;
import com.informalcredit.model.LoanApplication;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LoanApplicationRepository extends JpaRepository<LoanApplication, Long> {
    List<LoanApplication> findByStatusOrderBySubmittedAtDesc(ApplicationStatus status);
    List<LoanApplication> findAllByOrderBySubmittedAtDesc();
    long countByStatus(ApplicationStatus status);
}
