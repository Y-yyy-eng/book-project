package edu.campus.menu.gateway;

import edu.campus.menu.gateway.config.GatewayProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;


/**
 * 网关做认证
 * 服务做授权
 * */
@SpringBootApplication
//把 GatewayProperties 显式注册为 Spring Bean，并激活它的配置属性绑定
@EnableConfigurationProperties(GatewayProperties.class)
public class GatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
    }

}
