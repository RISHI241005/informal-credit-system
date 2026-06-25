package com.informalcredit.service;

import com.informalcredit.dto.LoginRequest;
import com.informalcredit.dto.LoginResponse;
import com.informalcredit.model.AdminSession;
import com.informalcredit.model.AdminUser;
import com.informalcredit.repository.AdminSessionRepository;
import com.informalcredit.repository.AdminUserRepository;
import jakarta.annotation.PostConstruct;
import jakarta.transaction.Transactional;
import java.time.LocalDateTime;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class AdminAuthService {
    private final AdminUserRepository adminUserRepository;
    private final AdminSessionRepository adminSessionRepository;
    private final PasswordService passwordService;
    private final String bootstrapUsername;
    private final String bootstrapPassword;

    public AdminAuthService(
            AdminUserRepository adminUserRepository,
            AdminSessionRepository adminSessionRepository,
            PasswordService passwordService,
            @Value("${app.admin.username}") String bootstrapUsername,
            @Value("${app.admin.password}") String bootstrapPassword
    ) {
        this.adminUserRepository = adminUserRepository;
        this.adminSessionRepository = adminSessionRepository;
        this.passwordService = passwordService;
        this.bootstrapUsername = bootstrapUsername;
        this.bootstrapPassword = bootstrapPassword;
    }

    @PostConstruct
    @Transactional
    public void ensureBootstrapAdmin() {
        if (adminUserRepository.existsByUsername(bootstrapUsername)) {
            return;
        }
        AdminUser admin = new AdminUser();
        admin.setUsername(bootstrapUsername);
        admin.setPasswordHash(passwordService.hashPassword(bootstrapPassword));
        admin.setDisplayName("Primary Administrator");
        admin.setRole("ADMIN");
        admin.setActive(true);
        adminUserRepository.save(admin);
    }

    @Transactional
    public LoginResponse login(LoginRequest request) {
        AdminUser admin = adminUserRepository.findByUsername(request.username())
                .filter(user -> Boolean.TRUE.equals(user.getActive()))
                .orElseThrow(() -> new UnauthorizedException("Invalid username or password."));
        if (!passwordService.verifyPassword(request.password(), admin.getPasswordHash())) {
            throw new UnauthorizedException("Invalid username or password.");
        }

        String token = UUID.randomUUID() + "-" + UUID.randomUUID();
        AdminSession session = new AdminSession();
        session.setAdminUser(admin);
        session.setTokenHash(passwordService.hashToken(token));
        session.setExpiresAt(LocalDateTime.now().plusHours(12));
        adminSessionRepository.save(session);

        return new LoginResponse(token, admin.getUsername(), admin.getDisplayName(), admin.getRole());
    }

    @Transactional
    public AdminUser requireAdmin(String authorizationHeader) {
        String token = bearerToken(authorizationHeader);
        AdminSession session = adminSessionRepository.findByTokenHash(passwordService.hashToken(token))
                .orElseThrow(() -> new UnauthorizedException("Admin login required."));
        if (session.getRevokedAt() != null || session.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new UnauthorizedException("Admin session expired.");
        }
        AdminUser admin = session.getAdminUser();
        if (!Boolean.TRUE.equals(admin.getActive())) {
            throw new UnauthorizedException("Admin account disabled.");
        }
        return admin;
    }

    @Transactional
    public void logout(String authorizationHeader) {
        String token = bearerToken(authorizationHeader);
        adminSessionRepository.findByTokenHash(passwordService.hashToken(token)).ifPresent(session -> {
            session.setRevokedAt(LocalDateTime.now());
            adminSessionRepository.save(session);
        });
    }

    private String bearerToken(String authorizationHeader) {
        if (!StringUtils.hasText(authorizationHeader) || !authorizationHeader.startsWith("Bearer ")) {
            throw new UnauthorizedException("Admin login required.");
        }
        return authorizationHeader.substring("Bearer ".length()).trim();
    }
}
