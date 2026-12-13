package com.foodshare.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import java.util.Set;

public final class AuthDtos {
    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password
    ) {}

    public record UserInfo(
            Long id,
            Long collegeId,
            String email,
            String fullName,
            String phone,
            Set<String> roles
    ) {}

    public record AuthResponse(
            String accessToken,
            long expiresInMs,
            UserInfo user
    ) {}

    public record RefreshRequest(String refreshToken) {}
}
