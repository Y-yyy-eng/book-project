package edu.campus.menu.auth.security;

import edu.campus.menu.auth.common.Errorcode;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;


//多异常捕获语法用的是 |

//JWT  过滤器
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter
{
    private final JwtTokenService jwtService;
    private final RestSecurityResponseHandler responseHandler;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                 HttpServletResponse response,
                                 FilterChain filterChain) throws ServletException, IOException {
        String auth=request.getHeader(HttpHeaders.AUTHORIZATION);
        if(!StringUtils.hasText(auth)|| !auth.startsWith("Bearer "))
        {
            filterChain.doFilter(request,response);
            return;
        }
        String token=auth.substring("Bearer ".length()).trim();
        if(!StringUtils.hasText(token))
        {
            reject(request,response,Errorcode.TOKEN_INVALID);
            return;
        }
        Claims claims;
        try{
            claims=jwtService.parse(token);
            if(!jwtService.isAccessTokenValid(claims))
            {
                reject(request,response,Errorcode.TOKEN_INVALID);
                return;
            }

            Integer userId=Integer.valueOf(claims.getSubject());
            String username=claims.get("username",String.class);
            String role=claims.get("role",String.class);

            if(!StringUtils.hasText(username)||!StringUtils.hasText(role))
            {
                reject(request,response,Errorcode.TOKEN_INVALID);
                return;
            }
            //把ROLE_+role 角色交给spring security看能不能访问某个接口 SimpleGrantedAuthority-不可变只包含一个的权限对象
            List<SimpleGrantedAuthority> authorities=List.of(new SimpleGrantedAuthority("ROLE_"+role));
            AuthUser authUser=new AuthUser(userId,username,authorities);

            /**
             * Authentication的实现类
             * 一次基于“用户名 + 密码”的认证请求
             * 两个核心状态 未认证 已认证
             * 已认证状态
             * */
            UsernamePasswordAuthenticationToken authentication=new UsernamePasswordAuthenticationToken(authUser,null,authorities);
            //保存当前请求的认证信息(谁，权限，是否已认证)  创建一个空的对象
            SecurityContext context= SecurityContextHolder.createEmptyContext();
            context.setAuthentication(authentication);
            SecurityContextHolder.setContext(context);

            //认证通过必须放行，否则请求到不了 Controller
            filterChain.doFilter(request,response);
        }catch (ExpiredJwtException e)
        {
            reject(request,response,Errorcode.TOKEN_EXPIRED);
        }
        catch (RuntimeException e)
        {
            reject(request,response,Errorcode.TOKEN_INVALID);
        }
        finally {
            SecurityContextHolder.clearContext();
        }
    }

    private void reject(HttpServletRequest request,
                        HttpServletResponse response,
                        Errorcode errorcode) throws IOException {
        request.setAttribute(RestSecurityResponseHandler.ERROR_ATTRIBUTE,errorcode);
        responseHandler.commence(
                request,
                response,
                new AuthenticationServiceException(errorcode.getMsg())
        );
    }
}
