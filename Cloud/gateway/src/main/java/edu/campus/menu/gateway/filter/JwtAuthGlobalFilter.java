package edu.campus.menu.gateway.filter;

import edu.campus.menu.gateway.common.GatewayConstants;
import edu.campus.menu.gateway.config.GatewayProperties;
import edu.campus.menu.gateway.service.JwtUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

/**
 * 统一身份认证
 * */

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthGlobalFilter implements Ordered, GlobalFilter
{
    private final GatewayProperties properties;
    //响应式redis客户端--token是否被注销
    private final ReactiveRedisTemplate<String,String> redis;
    private final JwtUtil jwtUtil;
    private final AntPathMatcher matcher = new AntPathMatcher();

    //执行顺序  -- -1优先级很高
    @Override
    public int getOrder()
    {
        return -1;
    }

    /**
     * 整个请求处理过程中的上下文（Context） 对象
     * 一次 HTTP 请求-响应交互的所有信息
     * 过滤器链的执行器
     * */
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain filterChain)
    {
         String path=exchange.getRequest().getURI().getPath();
         if(isPublicPath(path))
         {
             return filterChain.filter(exchange);
         }
         String Header=exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);

         if(!StringUtils.hasText(Header)|| !Header.startsWith("Bearer "))
         {
             return writeUnauthorized(exchange,"未提供令牌不为空");
         }
         String token=Header.substring(7).trim();
         if(!StringUtils.hasText(token))
         {
             return writeUnauthorized(exchange,"令牌不能为空");
         }
         Claims claims;
         try
         {
             claims= jwtUtil.parse(token);
         }
         catch (ExpiredJwtException e)
         {
             return writeUnauthorized(exchange,"令牌过期");
         }
         catch (JwtException e)
         {
             return writeUnauthorized(exchange,"token无效");
         }
         String userId=claims.getSubject();
         String username=claims.get("username",String.class);
         String role=claims.get("role",String.class);

         Mono<ServerWebExchange>  enrichedExchange;
         if(properties.getJwt().isCheckRedis())
         {
             String jti=claims.getId();
             String redisKey=GatewayConstants.RedisKey.accessToken(userId,jti);
             /**
              * flatMap 每个元素，执行一个返回 Mono（或 Flux）的函数然后展平一个单一的 Mono,
              * 展平--订阅内层 Mono，把内层发出的信号当作外层自己的信号发出去：
              * */
             enrichedExchange = redis.hasKey(redisKey)
                     .flatMap(exists -> {
                         if (Boolean.TRUE.equals(exists)) {
                             return Mono.just(enrichRequest(exchange, userId, username, role));
                         }
                         return Mono.<ServerWebExchange>error(
                                 new JwtException("Token has been revoked"));
                     });
         }
         else
         {
             enrichedExchange = Mono.just(enrichRequest(exchange, userId, username, role));
         }
        return enrichedExchange
                .flatMap(filterChain::filter)
                .onErrorResume(JwtException.class, e ->
                        writeUnauthorized(exchange, "认证令牌已失效"));
}

    //把已经认证/解析出来的用户身份信息（userId、username、role）写进转发给下游服务的请求头里
    private ServerWebExchange enrichRequest(ServerWebExchange exchange, String userId, String username, String role)
    {
        //mutate --基于现有对象，创建一个修改后的新副本，而不直接修改原始对象
        ServerHttpRequest mutatedRequest = exchange.getRequest().mutate()
                .header(GatewayConstants.Header.USER_ID, userId)
                .header(GatewayConstants.Header.USERNAME, username)
                .header(GatewayConstants.Header.USER_ROLE, role)
                .build();
        return exchange.mutate().request(mutatedRequest).build();
    }

    private Boolean isPublicPath(String path)
    {
        return properties.getPublicPaths().stream()
                .anyMatch(pattern->matcher.match(pattern,path));
    }

    //返回401--未授权
    private Mono<Void> writeUnauthorized(ServerWebExchange exchange,String message)
    {
        exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
        exchange.getResponse().getHeaders().set("Cache-Control", "no-store");

        String body = "{\"code\":4013,\"msg\":\"" + message + "\",\"data\":null}";
        // databuffer字节缓冲区
        DataBuffer buffer = exchange.getResponse().bufferFactory()
                .wrap(body.getBytes(StandardCharsets.UTF_8));

        return exchange.getResponse().writeWith(Mono.just(buffer));
    }
}
