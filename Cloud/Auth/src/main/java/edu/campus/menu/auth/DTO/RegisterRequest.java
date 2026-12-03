package edu.campus.menu.auth.DTO;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "用户名不能为空")
        @Size(min = 4, max = 32, message = "用户名长度必须为 4-32 位")
        @Pattern(regexp = "^[A-Za-z0-9_]{4,32}$", message = "用户名只能包含字母、数字和下划线")
        String username,

        @NotBlank(message = "邮箱不能为空")
        @Email(message = "邮箱格式不正确")
        @Size(max = 64, message = "邮箱长度不合法")
        String email,

        @NotBlank(message = "密码不能为空")
        @Size(min = 8, max = 64, message = "密码长度必须为 8-64 位")
        String password,

        @NotBlank(message = "请再次输入密码")
        String confirmPassword,

        //获取验证码时由后端返回的标识
        @NotBlank(message = "验证码标识缺失")
        String captchaKey,

        //用户在图片上看到并填写的验证码
        @NotBlank(message = "验证码不能为空")
        String captchaCode
) {
}