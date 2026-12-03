package edu.campus.menu.gateway.filter;

import edu.campus.menu.gateway.common.GatewayConstants;
import edu.campus.menu.gateway.config.GatewayProperties;
import edu.campus.menu.gateway.util.RedisRateLimiter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;

import java.nio.charset.StandardCharsets;
import java.time.Duration;


/**
 * 全局限流过滤器
 * GlobalFilter 定义一个对所有路由都生效的filter
 * ordered 定义filter执行顺序
 * mono 一个代表“0 个或 1 个元素”的异步序列的发布者--一次操作最多返回一个结果
 * */

@RequiredArgsConstructor
@Component
@Slf4j
public class RateLimitGlobalFilter implements GlobalFilter,Ordered
{
    private final GatewayProperties properties;
    private final RedisRateLimiter rateLimiter;
    @Override
    public int getOrder() {
        return -2;
    }

    /**
     * ServerWebExchange --一次 HTTP 请求与响应交互的全过程 --当前请求的完整上下文
     * GatewayFilterChain --filter()执行当前过滤器之后的所有剩余过滤器
     */
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain filterChain)
    {
       if (!properties.getRateLimit().isEnabled()) {
           return filterChain.filter(exchange);
       }
       if (HttpMethod.OPTIONS.name().equalsIgnoreCase(exchange.getRequest().getMethod().name())) {
           return filterChain.filter(exchange);
       }
       String path=exchange.getRequest().getURI().getPath();
       String clientIp=resolveClientIp(exchange);

       LimitRule rule=matchRule(path);

       String key=GatewayConstants.RedisKey.getRateLimit(rule.type(),clientIp);


       //.flatMap 对 Mono 里的唯一元素应用一个返回 Mono 的异步函数
       return rateLimiter.tryAcquire(key,rule.limit(),rule.window())
               .flatMap(allowed->{
                   if (Boolean.TRUE.equals(allowed)) {
                       return filterChain.filter(exchange);
                   }
                   log.warn("Rate limit exceeded: type={}, ip={}, path={}", rule.type(), clientIp, path);
                   return writeRateLimitedResponse(exchange);
               }).then();
    }

    private LimitRule matchRule(String path)
    {
        GatewayProperties.RateLimitConfig config = properties.getRateLimit();
        if("/api/auth/login".equals(path))
        {
            return new LimitRule("login",config.getLoginLimit(),config.getLoginWindow());
        }
        if("/api/auth/register".equals(path))
        {
            return new LimitRule("register",config.getRegisterLimit(),config.getRegisterWindow());
        }
        return new LimitRule("global",config.getGlobalLimit(),config.getGlobalWindow());
    }

    private String resolveClientIp(ServerWebExchange change)
    {
        String forwarded=change.getRequest().getHeaders().getFirst("X-Forwarded-For");
        if(StringUtils.hasText(forwarded))
        {
           return forwarded.split(",")[0].trim();
        }
        String realIp=change.getRequest().getHeaders().getFirst("X-Real-IP");
        //返回TCP连接的对端IP
        var remoteAddress = change.getRequest().getRemoteAddress();
        return remoteAddress != null ? remoteAddress.getAddress().getHostAddress() : "unknown";
    }


    /**
     * 限流被触发时的"短路响应"方法
     * getHeaders()拿到响应头集合
     * writeWith 异步写入响应体
     * */

    private Mono<Void> writeRateLimitedResponse(ServerWebExchange exchange)
    {
        exchange.getResponse().setStatusCode(HttpStatus.TOO_MANY_REQUESTS);

        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
        exchange.getResponse().getHeaders().set("Cache-Control", "no-store");
        String body = "{\"code\":4290,\"msg\":\"操作过于频繁，请稍后再试\",\"data\":null}";

        //字节缓冲区 可以被池化
        DataBuffer buffer = exchange.getResponse().bufferFactory()
                .wrap(body.getBytes(StandardCharsets.UTF_8));
        return exchange.getResponse().writeWith(Mono.just(buffer));
    }
    private record LimitRule(String type, int limit, Duration window){}
}

