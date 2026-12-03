package edu.campus.menu.auth.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@RequiredArgsConstructor
public class CorsConfig implements WebMvcConfigurer
{
    private final SecurityProperties properties;

    @Override
    public void addCorsMappings(CorsRegistry registry)
    {
         registry.addMapping("/**")
                 //toarray()将集合或者流转为数组, new String[0]告诉 toArray 方法要返回什么类型
                .allowedOrigins(properties.getAllowedOrigins().toArray(new String[0]))
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true);
    }
}
