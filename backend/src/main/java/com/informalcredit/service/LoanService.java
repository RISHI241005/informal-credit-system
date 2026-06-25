package com.informalcredit.service;

import com.informalcredit.dto.ApplicationRequest;
import com.informalcredit.dto.DashboardStats;
import com.informalcredit.dto.DecisionRequest;
import com.informalcredit.dto.RepaymentRequest;
import com.informalcredit.model.ApplicationStatus;
import com.informalcredit.model.Loan;
import com.informalcredit.model.LoanApplication;
import com.informalcredit.model.LoanStatus;
import com.informalcredit.model.Repayment;
import com.informalcredit.repository.LoanApplicationRepository;
import com.informalcredit.repository.LoanRepository;
import com.informalcredit.repository.RepaymentRepository;
import jakarta.transaction.Transactional;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class LoanService {
    private final LoanApplicationRepository applicationRepository;
    private final LoanRepository loanRepository;
    private final RepaymentRepository repaymentRepository;
    private final RiskAssessmentService riskAssessmentService;
    private final BigDecimal defaultInterestRatePercent;
    private final Integer defaultTermMonths;

    public LoanService(
            LoanApplicationRepository applicationRepository,
            LoanRepository loanRepository,
            RepaymentRepository repaymentRepository,
            RiskAssessmentService riskAssessmentService,
            @Value("${app.lending.default-interest-rate-percent}") BigDecimal defaultInterestRatePercent,
            @Value("${app.lending.default-term-months}") Integer defaultTermMonths
    ) {
        this.applicationRepository = applicationRepository;
        this.loanRepository = loanRepository;
        this.repaymentRepository = repaymentRepository;
        this.riskAssessmentService = riskAssessmentService;
        this.defaultInterestRatePercent = defaultInterestRatePercent;
        this.defaultTermMonths = defaultTermMonths;
    }

    @Transactional
    public LoanApplication submit(ApplicationRequest request) {
        LoanApplication application = new LoanApplication();
        application.setApplicantName(request.applicantName());
        application.setPhone(request.phone());
        application.setNationalId(request.nationalId());
        application.setMonthlyIncome(request.monthlyIncome());
        application.setMonthlyExpenses(request.monthlyExpenses());
        application.setRequestedAmount(request.requestedAmount());
        application.setPurpose(request.purpose());
        application.setLivelihoodType(request.livelihoodType());
        application.setResidenceStabilityMonths(request.residenceStabilityMonths());
        application.setHasBankAccount(request.hasBankAccount());
        application.setReferenceName(request.referenceName());
        application.setReferencePhone(request.referencePhone());
        application.setGuarantorName(request.guarantorName());
        application.setGuarantorPhone(request.guarantorPhone());
        application.setConsentToDataUse(request.consentToDataUse());
        application.setStatus(ApplicationStatus.PENDING);
        riskAssessmentService.score(application);
        return applicationRepository.save(application);
    }

    public List<LoanApplication> applications(ApplicationStatus status) {
        if (status == null) {
            return applicationRepository.findAllByOrderBySubmittedAtDesc();
        }
        return applicationRepository.findByStatusOrderBySubmittedAtDesc(status);
    }

    public LoanApplication application(Long id) {
        return applicationRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Application not found: " + id));
    }

    public List<Loan> loans() {
        return loanRepository.findAllByOrderByDisbursedAtDesc();
    }

    @Transactional
    public LoanApplication decide(Long id, DecisionRequest request) {
        LoanApplication application = application(id);
        if (application.getStatus() != ApplicationStatus.PENDING) {
            throw new IllegalArgumentException("Only pending applications can be reviewed.");
        }
        if (request.status() == ApplicationStatus.APPROVED) {
            BigDecimal approvedAmount = request.approvedAmount() == null
                    ? application.getMaxEligibleAmount()
                    : request.approvedAmount();
            if (approvedAmount.compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException("Approved amount must be greater than zero.");
            }
            if (approvedAmount.compareTo(application.getRequestedAmount()) > 0) {
                throw new IllegalArgumentException("Approved amount cannot exceed requested amount.");
            }
            application.setApprovedAmount(approvedAmount);
            application.setStatus(ApplicationStatus.APPROVED);
            application.setOfficerNote(request.officerNote());
            application.setReviewedAt(LocalDateTime.now());

            Loan loan = new Loan();
            loan.setApplication(application);
            loan.setPrincipalAmount(approvedAmount);
            loan.setOutstandingAmount(approvedAmount);
            loan.setInterestRatePercent(request.interestRatePercent() == null
                    ? defaultInterestRatePercent
                    : request.interestRatePercent());
            loan.setTermMonths(request.termMonths() == null ? defaultTermMonths : request.termMonths());
            loan.setStatus(LoanStatus.ACTIVE);
            loan.setDisbursedAt(LocalDateTime.now());
            loanRepository.save(loan);
        } else if (request.status() == ApplicationStatus.REJECTED) {
            application.setStatus(ApplicationStatus.REJECTED);
            application.setOfficerNote(request.officerNote());
            application.setReviewedAt(LocalDateTime.now());
        } else {
            throw new IllegalArgumentException("Decision status must be APPROVED or REJECTED.");
        }
        return applicationRepository.save(application);
    }

    @Transactional
    public Loan recordRepayment(Long loanId, RepaymentRequest request) {
        Loan loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new IllegalArgumentException("Loan not found: " + loanId));
        if (loan.getStatus() != LoanStatus.ACTIVE) {
            throw new IllegalArgumentException("Repayments can only be recorded on active loans.");
        }
        BigDecimal amount = request.amount();
        if (amount.compareTo(loan.getOutstandingAmount()) > 0) {
            amount = loan.getOutstandingAmount();
        }

        Repayment repayment = new Repayment();
        repayment.setLoan(loan);
        repayment.setAmount(amount);
        repayment.setPaidAt(LocalDateTime.now());
        repayment.setNote(request.note());
        repaymentRepository.save(repayment);

        BigDecimal outstanding = loan.getOutstandingAmount().subtract(amount);
        loan.setOutstandingAmount(outstanding);
        if (outstanding.compareTo(BigDecimal.ZERO) <= 0) {
            loan.setOutstandingAmount(BigDecimal.ZERO);
            loan.setStatus(LoanStatus.CLOSED);
            loan.setClosedAt(LocalDateTime.now());
            loan.getApplication().setStatus(ApplicationStatus.CLOSED);
        }
        return loanRepository.save(loan);
    }

    public DashboardStats dashboard() {
        return new DashboardStats(
                applicationRepository.countByStatus(ApplicationStatus.PENDING),
                applicationRepository.countByStatus(ApplicationStatus.APPROVED),
                applicationRepository.countByStatus(ApplicationStatus.REJECTED),
                loanRepository.countByStatus(LoanStatus.ACTIVE),
                loanRepository.countByStatus(LoanStatus.CLOSED),
                repaymentRepository.totalCollected()
        );
    }
}
