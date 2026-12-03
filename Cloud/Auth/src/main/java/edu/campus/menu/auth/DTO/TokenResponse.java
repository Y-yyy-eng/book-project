package edu.campus.menu.auth.DTO;

public record TokenResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        //有效期
        long expiresIn
) {
}