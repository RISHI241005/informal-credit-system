package com.informalcredit.repository;

import com.informalcredit.model.Repayment;
import java.math.BigDecimal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface RepaymentRepository extends JpaRepository<Repayment, Long> {
    @Query("select coalesce(sum(r.amount), 0) from Repayment r")
    BigDecimal totalCollected();
}
