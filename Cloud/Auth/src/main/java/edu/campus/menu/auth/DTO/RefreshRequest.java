package edu.campus.menu.auth.DTO;


import jakarta.validation.constraints.NotBlank;

//record极简语法申明不可变载体

public record RefreshRequest(
         @NotBlank(message = "刷新凭证不能为空")
        String refreshToken
)
{

}
