package com.informalcredit.controller;

import com.informalcredit.dto.ApplicationRequest;
import com.informalcredit.dto.ApplicationResponse;
import com.informalcredit.dto.DashboardStats;
import com.informalcredit.dto.DecisionRequest;
import com.informalcredit.dto.LoanResponse;
import com.informalcredit.dto.LoginRequest;
import com.informalcredit.dto.LoginResponse;
import com.informalcredit.dto.RepaymentRequest;
import com.informalcredit.model.ApplicationStatus;
import com.informalcredit.service.AdminAuthService;
import com.informalcredit.service.LoanService;
import com.informalcredit.service.UnauthorizedException;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class LoanController {
    private final LoanService loanService;
    private final AdminAuthService adminAuthService;

    public LoanController(LoanService loanService, AdminAuthService adminAuthService) {
        this.loanService = loanService;
        this.adminAuthService = adminAuthService;
    }

    @GetMapping("/health")
    public String health() {
        return "OK";
    }

    @PostMapping("/applications")
    public ResponseEntity<ApplicationResponse> submit(@Valid @RequestBody ApplicationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApplicationResponse.from(loanService.submit(request)));
    }

    @PostMapping("/auth/admin/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return adminAuthService.login(request);
    }

    @PostMapping("/auth/admin/logout")
    public ResponseEntity<Void> logout(@RequestHeader(value = "Authorization", required = false) String authorizationHeader) {
        adminAuthService.logout(authorizationHeader);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/admin/applications")
    public List<ApplicationResponse> applications(
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader,
            @RequestParam(required = false) ApplicationStatus status
    ) {
        adminAuthService.requireAdmin(authorizationHeader);
        return loanService.applications(status)
                .stream()
                .map(ApplicationResponse::from)
                .toList();
    }

    @GetMapping("/admin/applications/{id}")
    public ApplicationResponse application(
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader,
            @PathVariable Long id
    ) {
        adminAuthService.requireAdmin(authorizationHeader);
        return ApplicationResponse.from(loanService.application(id));
    }

    @PatchMapping("/admin/applications/{id}/decision")
    public ApplicationResponse decide(
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader,
            @PathVariable Long id,
            @Valid @RequestBody DecisionRequest request
    ) {
        adminAuthService.requireAdmin(authorizationHeader);
        return ApplicationResponse.from(loanService.decide(id, request));
    }

    @GetMapping("/admin/loans")
    public List<LoanResponse> loans(@RequestHeader(value = "Authorization", required = false) String authorizationHeader) {
        adminAuthService.requireAdmin(authorizationHeader);
        return loanService.loans()
                .stream()
                .map(LoanResponse::from)
                .toList();
    }

    @PostMapping("/admin/loans/{id}/repayments")
    public LoanResponse repay(
            @RequestHeader(value = "Authorization", required = false) String authorizationHeader,
            @PathVariable Long id,
            @Valid @RequestBody RepaymentRequest request
    ) {
        adminAuthService.requireAdmin(authorizationHeader);
        return LoanResponse.from(loanService.recordRepayment(id, request));
    }

    @GetMapping("/admin/dashboard")
    public DashboardStats dashboard(@RequestHeader(value = "Authorization", required = false) String authorizationHeader) {
        adminAuthService.requireAdmin(authorizationHeader);
        return loanService.dashboard();
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiError> handleIllegalArgument(IllegalArgumentException exception) {
        return ResponseEntity.badRequest().body(new ApiError(exception.getMessage()));
    }

    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<ApiError> handleUnauthorized(UnauthorizedException exception) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(new ApiError(exception.getMessage()));
    }

    public record ApiError(String message) {
    }
}
