package edu.campus.menu.auth.config;

import edu.campus.menu.auth.common.authConstants;
import edu.campus.menu.auth.security.AdminInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer
{
    private final AdminInterceptor adminInterceptor;

    //InterceptorRegistry 注册管理拦截器
    @Override
    public void addInterceptors(InterceptorRegistry registry)
    {
        registry.addInterceptor(adminInterceptor)
                .addPathPatterns(authConstants.Paths.ADMIN_BASE+"/**");
    }
}
