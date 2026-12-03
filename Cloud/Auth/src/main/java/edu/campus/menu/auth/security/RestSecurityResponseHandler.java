package edu.campus.menu.auth.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import edu.campus.menu.auth.common.Errorcode;
import edu.campus.menu.auth.common.Result;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * 异常响应处理器
 * 认证   授权
 * */
@Component
@RequiredArgsConstructor
public class RestSecurityResponseHandler implements AuthenticationEntryPoint, AccessDeniedHandler
{
    public static final String ERROR_ATTRIBUTE = "auth.error-code";
    private final ObjectMapper objectMapper;

    @Override
    public void commence(HttpServletRequest request,
                         HttpServletResponse response,
                         AuthenticationException authException) throws IOException {
        Errorcode errorcode = (Errorcode) request.getAttribute(ERROR_ATTRIBUTE);
        if (errorcode == null)
        {
            errorcode = Errorcode.TOKEN_INVALID;
        }
        write(response, errorcode);
    }

    @Override
    public void handle(HttpServletRequest request,
                       HttpServletResponse response,
                       AccessDeniedException accessDeniedException) throws IOException {
        write(response, Errorcode.UNAUTHORIZED);
    }

    private void write(HttpServletResponse response, Errorcode errorcode) throws IOException {
        response.setStatus(errorcode == Errorcode.UNAUTHORIZED
                ? HttpStatus.FORBIDDEN.value()
                : HttpStatus.UNAUTHORIZED.value());
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        //设置响应缓存策略
        response.setHeader("Cache-Control", "no-store");
        //json响应体
        response.getWriter().write(objectMapper.writeValueAsString(Result.fail(errorcode)));
    }

}
