package edu.campus.menu.auth.security;



import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import edu.campus.menu.auth.DTO.TokenResponse;
import edu.campus.menu.auth.Exception.BusinssException;
import edu.campus.menu.auth.common.Errorcode;
import edu.campus.menu.auth.common.authConstants;
import edu.campus.menu.auth.config.JwtConfigration;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.*;


@Service
@RequiredArgsConstructor
public class JwtTokenService
{
    private final JwtConfigration jwtConfigration;
    private final StringRedisTemplate redis;
    //负责java和json对象互转
    private final ObjectMapper objectMapper;

    private SecretKey signingKey;  //运行时构建签名密匙

    //生命周期管理注解，用于在类实例化并完成依赖注入后自动调用特定方法
    @PostConstruct
    void init() throws IllegalAccessException {
        //将base64密匙解码为字节
      byte[] KeyBytes= Decoders.BASE64.decode(jwtConfigration.getSecret());
      if(KeyBytes.length < 32)
      {
          throw new IllegalAccessException("解码后的长度至少包含32字节");
      }
      //HMAC-SHA256 要求密钥至少 256 位（32 字节）
      signingKey= Keys.hmacShaKeyFor(KeyBytes);
    }

    public Claims parse(String token)
    {
        return Jwts.parser()
                .verifyWith(signingKey)
                .require("iss",jwtConfigration.getIssuer()) //强制校验签发者 payload 中必须包含issue
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public TokenResponse issueToken(AuthUser user)
    {
       String familyId= UUID.randomUUID().toString();
       String accessToken=createAccessToken(user);
       String refreshToken=createRefreshToken(user,familyId);

       Claims accessClaims=parse(accessToken);
       Claims refreshClaims=parse(refreshToken);

       String refreshHash=sha256(refreshToken);

       redis.opsForValue().set(
               accessKey(accessClaims),
               "1",
               Duration.ofSeconds(jwtConfigration.getAccessTokenTtl())
       );

       RefreshSession session=new RefreshSession(
               user.getId(),
               user.getUsername(),
               roleOf(user),
               familyId
       );

       redis.opsForValue().set(
               authConstants.RedisKeys.refresh(refreshHash),
               WriteSession(session),
               Duration.ofSeconds(jwtConfigration.getRefreshTokenTtl())
       );

       redis.opsForSet().add(authConstants.RedisKeys.refreshFamily(familyId),refreshHash);

       redis.expire(authConstants.RedisKeys.refreshFamily(familyId),
               Duration.ofSeconds(jwtConfigration.getRefreshTokenTtl()));

       return new TokenResponse(
               accessToken,
               refreshToken,
               "Bearer",
               jwtConfigration.getAccessTokenTtl()
       );
    }


    /**
     * 登出
     * */
    public void revoke(String accessToken,String refreshToken)
    {
        Claims accessClaims=parse(accessToken);
        if("access".equals(accessClaims.get("type",String.class)))
        {
            redis.delete(accessKey(accessClaims));
        }
       if(StringUtils.hasText(refreshToken))
       {
           try
           {
               Claims refreshClaims=parse(refreshToken);
               if("refresh".equals(refreshClaims.get("type",String.class)))
               {
                   String hash=sha256(refreshToken);
                   String familyId=refreshClaims.get("familyId",String.class);
                   redis.delete(authConstants.RedisKeys.refresh(hash));
                   if(StringUtils.hasText(familyId))
                   {
                       redis.opsForSet().remove(
                               authConstants.RedisKeys.refreshFamily(familyId),
                               hash
                       );
                   }
               }
           } catch (RuntimeException e) {

           }
       }
    }

    private String createAccessToken(AuthUser user)
    {
        Date now=new Date();
        Date expiration=new Date(now.getTime()+jwtConfigration.getAccessTokenTtl()*1000);
        return Jwts.builder()
                .issuer(jwtConfigration.getIssuer())
                .subject(String.valueOf(user.getId()))
                .id(UUID.randomUUID().toString())
                .claim("username",user.getUsername())
                .claim("role",roleOf(user))
                .claim("type","access")
                .issuedAt(now)
                .expiration(expiration)
                .signWith(signingKey)
                .compact();
    }

    private String createRefreshToken(AuthUser user,String familyId)
    {
        Date now=new Date();
        Date expiration=new Date(now.getTime()+jwtConfigration.getRefreshTokenTtl()*1000);
        return Jwts.builder()
                .issuer(jwtConfigration.getIssuer())
                .subject(String.valueOf(user.getId()))
                .id(UUID.randomUUID().toString())
                .claim("username",user.getUsername())
                .claim("familyId",familyId)
                .claim("type","refresh")
                .issuedAt(now)
                .expiration(expiration)
                .signWith(signingKey)
                .compact();
    }


    //.map把流里的每个元素，按照你给的规则“转换”成另一种元素，返回一个新的流
    //从权限列表取出角色  Stream 必须有终结操作才能取值
    private String roleOf(AuthUser user)
    {
        return user.getAuthorities().stream()
                .findFirst()
                .map(GrantedAuthority::getAuthority)
                .map(authority->authority.startsWith("ROLE_")
                          ?authority.substring("ROLE_".length()):authority
                )
                .orElse("USER");
    }

    //所有刷新令牌一次性全部作废
    private void revokeFamily(String familyId)
    {
        //字符串不为 null，其长度大于 0，并且包含至少一个非空白字符
        if(!StringUtils.hasText(familyId))
        {
             return;
        }
        String key=authConstants.RedisKeys.refreshFamily(familyId);
        Set<String> members=redis.opsForSet().members(key);
        if(members!=null)
        {
            members.forEach(hash->redis.delete(authConstants.RedisKeys.refresh(hash)));
        }
        redis.delete(key);
    }

    private String accessKey(Claims claims)
    {
        return authConstants.RedisKeys.access(claims.getSubject(),claims.getId());
    }

    //序列化
    private String WriteSession(RefreshSession session)
    {
        try
        {
            //write  写序列化器  asString 转为json字符串
            return objectMapper.writer().writeValueAsString(session);
        }
        catch (JsonProcessingException e)
        {
            throw new IllegalStateException("refresh token 序列化失败",e);
        }
    }

    //反序列化
    private RefreshSession ReadSession(String json)
    {

        try{
            return objectMapper.readValue(json,RefreshSession.class);
        }
        catch (JsonProcessingException e)
        {
            throw new IllegalStateException("refresh token 反序列化失败",e);
        }
    }

    //把任意字符串转成 SHA-256 哈希值
    private String sha256(String value)
    {
        try{
            //messagedigest用于生成数据的哈希值 按名字拿到算法实现
            MessageDigest digest=MessageDigest.getInstance("SHA-256");
            //value.getBytes(StandardCharsets.UTF_8) —— 把字符串按 UTF-8 编码成字节数组。必须指定编码
            byte[] hash=digest.digest(value.getBytes(StandardCharsets.UTF_8));
            //formatHex 把每个字节转成两位十六进制；
            return HexFormat.of().formatHex(hash);
        }
        catch (NoSuchAlgorithmException e)
        {
            throw new IllegalStateException("当前JVM不支持SHA-256算法");
        }
    }


    //刷新令牌对应的会话信息
    public record RefreshSession(
       Integer userId,
       String username,
       String role,
       String familyId  //令牌家族id
    ){}


    public boolean isAccessTokenValid (Claims claims)
    {
        if (claims == null || ! "access" .equals(claims.get( "type" , String.class)))
        {
            return false ;
        }
        return Boolean.TRUE.equals(redis.hasKey(accessKey(claims)));
    }


    /**
     * refresh token 轮换
     * */
    public TokenResponse rotate (String refreshToken)
    {
        Claims oldClaims;
    try
    {
        oldClaims = parse(refreshToken);
    } catch (RuntimeException e)
    {
        throw new BusinssException(Errorcode.TOKEN_INVALID);
    }
    if (! "refresh" .equals(oldClaims.get( "type" , String.class)))
    {
        throw new BusinssException (Errorcode.TOKEN_INVALID);
    }
    String familyId = oldClaims.get( "family_id" , String.class);
    String oldHash = sha256(refreshToken);
    String oldJson = redis.opsForValue().getAndDelete(authConstants.RedisKeys.refresh(oldHash));
    if (oldJson == null )
    {
        revokeFamily(familyId);
        throw new BusinssException (Errorcode.TOKEN_REUSED);
    }
    RefreshSession oldSession = ReadSession(oldJson);
    redis.opsForSet().remove(
            authConstants.RedisKeys.refreshFamily(oldSession.familyId()),
            oldHash
    );
    AuthUser user = new AuthUser (
            oldSession.userId(),
            oldSession.username(),
            List.of(() -> "ROLE_" + oldSession.role())
    );
    String newAccessToken = createAccessToken(user);
    String newRefreshToken = createRefreshToken(user, oldSession.familyId());
    Claims newAccessClaims = parse(newAccessToken); String newHash = sha256(newRefreshToken);

    redis.opsForValue().set(
            accessKey(newAccessClaims), "1" ,
            Duration.ofSeconds(jwtConfigration.getAccessTokenTtl())
    );
    redis.opsForValue().set(
            authConstants.RedisKeys.refresh(newHash),
            WriteSession(oldSession),
            Duration.ofSeconds(jwtConfigration.getRefreshTokenTtl())
    );
    redis.opsForSet().add(
            authConstants.RedisKeys.refreshFamily(oldSession.familyId()),
            newHash
    );
    return new TokenResponse (
            newAccessToken,
            newRefreshToken, "Bearer" ,
            jwtConfigration.getAccessTokenTtl()
    );
}

}
