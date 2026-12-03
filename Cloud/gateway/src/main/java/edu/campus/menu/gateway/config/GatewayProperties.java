package edu.campus.menu.gateway.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.List;

@Data
@ConfigurationProperties(prefix = "gateway")
//以 gateway 为前缀的属性
public class GatewayProperties {

    private JwtConfig jwt = new JwtConfig();
    private RateLimitConfig rateLimit = new RateLimitConfig();
    //无需认证
    private List<String> publicPaths = List.of(
            "/api/auth/login",
            "/api/auth/register",
            "/api/auth/captcha",
            "/api/auth/refresh",
            "/actuator/health",
            "/actuator/health/**",
            "/actuator/info",
            "/fallback/**"
    );

    @Data
    public static class JwtConfig {
        private String secret;
        private String issuer = "campus-auth";
        private boolean checkRedis = true; //是否验签后校验redis
    }

    @Data
    public static class RateLimitConfig {
        private boolean enabled = true; //限流总开关

        //任意客户端路由1分钟最多200次
        private int globalLimit = 200;
        private Duration globalWindow = Duration.ofMinutes(1);

        private int loginLimit = 10;
        private Duration loginWindow = Duration.ofMinutes(1);

        private int registerLimit = 5;
        private Duration registerWindow = Duration.ofMinutes(1);
    }
}
