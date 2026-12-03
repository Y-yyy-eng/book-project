package edu.campus.menu.auth.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import edu.campus.menu.auth.common.Errorcode;
import edu.campus.menu.auth.common.RedisRateLimiter;
import edu.campus.menu.auth.common.Result;
import edu.campus.menu.auth.common.authConstants;
import edu.campus.menu.auth.config.JwtConfigration;
import edu.campus.menu.auth.config.SecurityProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;


//自定义限流过滤器
@Service
@RequiredArgsConstructor
public class RateLimitFilter extends OncePerRequestFilter
{
    private final RedisRateLimiter limiter;
    private final ObjectMapper objectMapper;
    private final SecurityProperties properties;

     @Override
     public void doFilterInternal(HttpServletRequest request,
                                  HttpServletResponse response,
                                  FilterChain filterChain) throws ServletException, IOException {
         //options请求是浏览器跨域预检请求
         if(HttpMethod.OPTIONS.name().equalsIgnoreCase(request.getMethod()))
         {
             filterChain.doFilter(request,response);
             return;
         }

         if(!HttpMethod.POST.name().equalsIgnoreCase(request.getMethod()))
         {
             filterChain.doFilter(request,response);
             return;
         }

         RouteLimit limit=matchRoute(request.getServletPath());
         if(limit==null)
         {
             filterChain.doFilter(request,response);
             return;
         }
         String ClientId=resolveClientId(request);
         boolean allowed= limiter.tryAcquire(
                 authConstants.RedisKeys.rateLimit(limit.type(),ClientId),
                 limit.limit(),
                 limit.window()
         );
         if(!allowed)
         {
             response.setStatus(429);
             response.setCharacterEncoding(StandardCharsets.UTF_8.name());
             response.setContentType(MediaType.APPLICATION_JSON_VALUE);
             response.setHeader( "Cache-Control" , "no-store" );
             //往 HTTP 响应体里写入一段 JSON 格式的错误信息
             response.getWriter().write(objectMapper.writeValueAsString(Result.fail(Errorcode.RATE_LIMITED)));
             //命中限流必须中断，否则请求仍会到达 Controller
             return;
         }
         filterChain.doFilter(request,response);
     }

     /**
      * 确定当前请求的客户端标识
      * */
     private String resolveClientId(HttpServletRequest request)
     {
         if(properties.isTrustForwardHeaders())
         {
             //X-Forwarded-For 记录的是代理链IP列表
             String forward=request.getHeader("X-Forwarded-For");

             if(StringUtils.hasText(forward))
             {
                 return forward.split(",")[0].trim();
             }
             // X-Real-IP 单个ip地址
             String realIp = request.getHeader( "X-Real-IP" );
             if (StringUtils.hasText(realIp))
             {
                 return realIp.trim();
             }
         }
         //获取客户端ip地址
         String remoteAddr = request.getRemoteAddr();
         return remoteAddr == null ? "unknown" : remoteAddr;
     }


     //匹配路由
     private RouteLimit matchRoute(String path)
     {
         if(authConstants.Paths.LOGIN.equals(path))
         {
             return new RouteLimit(
                     "login",
                     properties.getLoginRateLimit(),
                     properties.getLoginRateWindow()
             );
         }
         if(authConstants.Paths.REGISTER.equals(path))
         {
             return new RouteLimit(
                     "register",
                          properties.getRegisterRateLimit(),
                          properties.getRegisterRateWindow()
             );
         }
         if(authConstants.Paths.REFRESH.equals(path))
         {
             return new RouteLimit(
                     "refresh",
                     properties.getRefreshRateLimit(),
                     properties.getRefreshRateWindow()
             );
         }
         return null;
     }
     /**
      * type 限流类型 --login
      * limit 窗口允许的最大请求数
      * window 时间窗口
      * */
     private record RouteLimit(String type, int limit, Duration window){}
}
