package edu.campus.menu.auth.config;


import edu.campus.menu.auth.common.authConstants;
import edu.campus.menu.auth.security.JwtAuthenticationFilter;
import edu.campus.menu.auth.security.RateLimitFilter;
import edu.campus.menu.auth.security.RestSecurityResponseHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@RequiredArgsConstructor
@Configuration
@EnableWebSecurity
public class SecurityConfig
{
   private final SecurityProperties properties;
   private final JwtAuthenticationFilter jwtFilter;
   private final RateLimitFilter rateLimitFilter;
   private final RestSecurityResponseHandler responseHandler;

   @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception
   {
       http
               .csrf(AbstractHttpConfigurer::disable)  //jwt无状态，不用session --关掉
               .cors(cors->{}) //启用cors
               .sessionManagement(session->session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
               .authorizeHttpRequests(auth->auth
                       .requestMatchers(
                               HttpMethod.POST,
                               authConstants.Paths.LOGIN,
                               authConstants.Paths.REGISTER,
                               authConstants.Paths.REFRESH
                       ).permitAll()
                       .requestMatchers(
                               HttpMethod.GET,
                               authConstants.Paths.CAPTCHA,
                               "/actuator/health/**",
                               "/actuator/info"
                       ).permitAll()
                       .anyRequest().authenticated()
               )
               .exceptionHandling(exception->exception
                       .authenticationEntryPoint(responseHandler)
                       .accessDeniedHandler(responseHandler)
               )
               .addFilterBefore(
                       rateLimitFilter,
                       UsernamePasswordAuthenticationFilter.class   //在认证之前先限流
               )
               .addFilterAfter(
                       jwtFilter,
                       RateLimitFilter.class
               )
               //登出逻辑业务自己实现 --这里关闭
               .logout(AbstractHttpConfigurer::disable);
       return http.build();
   }

    /**
     * 密码编码器
     * 加密强度从properties中读取
     */
   @Bean
    PasswordEncoder passwordEncoder()
   {
       return new BCryptPasswordEncoder(properties.getBcryptStrength());
   }

   /**
    * 认证管理器
    * */
   @Bean
    AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception
   {
       return configuration.getAuthenticationManager();
   }

   //全局 CORS：允许的前端域名从 security.allowed-origins 读取
   @Bean
   CorsConfigurationSource corsConfigurationSource()
   {
       CorsConfiguration configuration = new CorsConfiguration();
       configuration.setAllowedOrigins(properties.getAllowedOrigins());
       configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
       configuration.setAllowedHeaders(List.of("*"));
       configuration.setAllowCredentials(true);
       configuration.setMaxAge(3600L);

       UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
       source.registerCorsConfiguration("/**", configuration);
       return source;
   }

   /**
    * 禁用过滤器的自动注册
    * */

   @Bean
   FilterRegistrationBean<RateLimitFilter> rateLimitFilterRegistration(RateLimitFilter filter) {
       FilterRegistrationBean<RateLimitFilter> registration = new FilterRegistrationBean<>(filter);
       registration.setEnabled(false);
       return registration;
   }

    @Bean
    FilterRegistrationBean<JwtAuthenticationFilter> jwtAuthenticationFilterRegistration(
            JwtAuthenticationFilter filter) {
        FilterRegistrationBean<JwtAuthenticationFilter> registration =
                new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }
}
