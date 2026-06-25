package com.informalcredit.repository;

import com.informalcredit.model.Loan;
import com.informalcredit.model.LoanStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LoanRepository extends JpaRepository<Loan, Long> {
    List<Loan> findAllByOrderByDisbursedAtDesc();
    Optional<Loan> findByApplicationId(Long applicationId);
    long countByStatus(LoanStatus status);
}
