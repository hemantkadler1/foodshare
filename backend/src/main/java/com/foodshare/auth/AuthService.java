package com.foodshare.auth;

import com.foodshare.audit.AuditService;
import com.foodshare.common.BusinessException;
import com.foodshare.user.User;
import com.foodshare.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class AuthService {
    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;
    private final RefreshTokenRepository refreshTokenRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;

    public AuthService(AuthenticationManager authenticationManager,
                       JwtTokenProvider jwtTokenProvider,
                       RefreshTokenRepository refreshTokenRepository,
                       UserRepository userRepository,
                       AuditService auditService) {
        this.authenticationManager = authenticationManager;
        this.jwtTokenProvider = jwtTokenProvider;
        this.refreshTokenRepository = refreshTokenRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
    }

    public record LoginResult(AuthDtos.AuthResponse response, String rawRefreshToken) {}

    @Transactional
    public LoginResult login(AuthDtos.LoginRequest req) {
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(req.email(), req.password()));
        CustomUserDetails principal = (CustomUserDetails) auth.getPrincipal();

        User user = userRepository.findById(principal.getUserId())
                .orElseThrow(() -> new BusinessException("User not found", HttpStatus.UNAUTHORIZED));
        user.setLastLoginAt(Instant.now());
        userRepository.save(user);

        String accessToken = jwtTokenProvider.generateAccessToken(principal);
        String rawRefresh = createAndStoreRefreshToken(user.getId());

        auditService.record(user.getCollegeId(), user.getId(), user.getEmail(),
                "LOGIN", "USER", String.valueOf(user.getId()), "User logged in");

        return new LoginResult(toAuthResponse(accessToken, user), rawRefresh);
    }

    @Transactional
    public LoginResult refresh(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new BusinessException("Refresh token missing", HttpStatus.UNAUTHORIZED);
        }
        String hash = sha256(rawRefreshToken);
        RefreshToken stored = refreshTokenRepository.findByTokenHashAndRevokedFalse(hash)
                .orElseThrow(() -> new BusinessException("Invalid refresh token", HttpStatus.UNAUTHORIZED));

        if (stored.getExpiresAt().isBefore(Instant.now())) {
            stored.setRevoked(true);
            refreshTokenRepository.save(stored);
            throw new BusinessException("Refresh token expired", HttpStatus.UNAUTHORIZED);
        }

        stored.setRevoked(true);
        refreshTokenRepository.save(stored);

        User user = userRepository.findById(stored.getUserId())
                .orElseThrow(() -> new BusinessException("User not found", HttpStatus.UNAUTHORIZED));
        if (!user.isActive()) {
            throw new BusinessException("Account is disabled", HttpStatus.FORBIDDEN);
        }

        CustomUserDetails principal = new CustomUserDetails(user);
        String newAccess = jwtTokenProvider.generateAccessToken(principal);
        String newRefresh = createAndStoreRefreshToken(user.getId());
        return new LoginResult(toAuthResponse(newAccess, user), newRefresh);
    }

    @Transactional
    public void logout(String rawRefreshToken, Long userId) {
        if (rawRefreshToken != null && !rawRefreshToken.isBlank()) {
            refreshTokenRepository.findByTokenHashAndRevokedFalse(sha256(rawRefreshToken))
                    .ifPresent(rt -> {
                        rt.setRevoked(true);
                        refreshTokenRepository.save(rt);
                    });
        }
        if (userId != null) {
            userRepository.findById(userId).ifPresent(u ->
                    auditService.record(u.getCollegeId(), u.getId(), u.getEmail(),
                            "LOGOUT", "USER", String.valueOf(u.getId()), "User logged out"));
        }
    }

    @Transactional(readOnly = true)
    public AuthDtos.UserInfo getCurrentUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException("User not found", HttpStatus.NOT_FOUND));
        return toUserInfo(user);
    }

    private String createAndStoreRefreshToken(Long userId) {
        String raw = UUID.randomUUID() + "." + UUID.randomUUID();
        RefreshToken rt = new RefreshToken();
        rt.setUserId(userId);
        rt.setTokenHash(sha256(raw));
        rt.setExpiresAt(Instant.now().plusMillis(jwtTokenProvider.getRefreshExpirationMs()));
        refreshTokenRepository.save(rt);
        return raw;
    }

    private AuthDtos.AuthResponse toAuthResponse(String accessToken, User user) {
        return new AuthDtos.AuthResponse(accessToken, jwtTokenProvider.getAccessExpirationMs(), toUserInfo(user));
    }

    private AuthDtos.UserInfo toUserInfo(User user) {
        return new AuthDtos.UserInfo(
                user.getId(),
                user.getCollegeId(),
                user.getEmail(),
                user.getFullName(),
                user.getPhone(),
                user.getRoles().stream().map(r -> r.getName()).collect(Collectors.toSet())
        );
    }

    private static String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
