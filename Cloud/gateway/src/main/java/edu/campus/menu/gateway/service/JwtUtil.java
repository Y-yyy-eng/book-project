package edu.campus.menu.gateway.service;
import edu.campus.menu.gateway.config.GatewayProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import javax.crypto.SecretKey;


@Slf4j
@Component
@RequiredArgsConstructor
public class JwtUtil
{
    //管理配置网关属性
   private final GatewayProperties properties;
   private SecretKey signingKey ;

   //依赖注入完成后执行初始化方法
   @PostConstruct
    void init()
   {
      byte[] keyBytes= Decoders.BASE64.decode(properties.getJwt().getSecret());
      if (keyBytes.length < 32) {
         throw new IllegalStateException("JWT secret must be at least 256 bits (32 bytes) after Base64 decoding");
      }
      signingKey = Keys.hmacShaKeyFor(keyBytes);
      log.info("JWT signing key initialized successfully");
   }

   public Claims parse(String token)
   {
      return Jwts.parser()
              .verifyWith(signingKey )
              .require("iss",properties.getJwt().getIssuer())
              .build()
              .parseSignedClaims(token)
              .getPayload();
   }
}
