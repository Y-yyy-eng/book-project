package edu.campus.menu.auth.controller;

import edu.campus.menu.auth.DTO.*;
import edu.campus.menu.auth.Service.AuthService;
import edu.campus.menu.auth.Service.CaptchaService;
import edu.campus.menu.auth.common.Result;
import edu.campus.menu.auth.common.authConstants;
import edu.campus.menu.auth.config.SecurityProperties;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping(authConstants.Paths.BASE)
public class auth
{
   private final AuthService authService;
   private final CaptchaService captchaService;

   @PostMapping("/register")
    public Result<TokenResponse> register(@Valid @RequestBody RegisterRequest request)
   {
       return Result.success(authService.register(request));
   }
   @PostMapping("/login")
    public Result<TokenResponse> login(@Valid @RequestBody LoginRequest request)
   {
       return Result.success(authService.login(request));
   }

   @GetMapping("/captcha")
    public Result<CaptchaResponse> captcha()
   {
      return Result.success(captchaService.generate());
   }

   //required=false 请求可选是否包含请求体
   @PostMapping("/logout")
    public Result<Void> logout(HttpServletRequest request,
                               @RequestBody(required = false)RefreshRequest refresh)
   {
       authService.logout(request,refresh);
       return Result.success(null);
   }
}
