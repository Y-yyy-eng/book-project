package edu.campus.menu.auth.DTO;


import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank(message = "账号不能为空")
        @Size(max = 64, message = "账号长度不合法")
        String account,

        @NotBlank(message = "密码不能为空")
        @Size(max = 64, message = "密码长度不合法")
        String password)
{

}
