package edu.campus.menu.auth.config;


import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.List;

@Data
@ConfigurationProperties(prefix = "security")
//读取配置文件中以 security 开头的属性
public class SecurityProperties
{
    //配置绑定是覆盖
    private List<String> allowedOrigins=List.of("http://localhost:5173");
    private int bcryptStrength=10; //加密强度，越大越安全，但速度越慢
    //是否信任代理转发头
    private boolean trustForwardHeaders=true;

    //登录接口限流次数
    private int loginRateLimit=20;
    //限流时间窗口  duration 时间间隔，持续时间
    private Duration loginRateWindow = Duration.ofMinutes(1);

    //注册接口
    private int registerRateLimit = 5;
    private Duration registerRateWindow = Duration.ofMinutes(1);

    //刷新token接口
    private int refreshRateLimit = 20;
    private Duration refreshRateWindow = Duration.ofMinutes(1);

    //验证码
    private Duration captchaTtl=Duration.ofMinutes(3);
}
