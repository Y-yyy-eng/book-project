package edu.campus.menu.auth.DTO;

public record CaptchaResponse(
        String captchaKey,
        String captchaImage
) {
}
