package edu.campus.menu.auth.config;


import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "jwt")
//将外部配置文件中的属性值绑定到 Java Bean 中
public class JwtConfigration
{
  private String secret;
    //access token有效期
  private long accessTokenTtl = 1800; //30分钟

  //refresh token 有效期
  private long refreshTokenTtl=604800;  //7天

  private String issuer = "campus-auth";

}
