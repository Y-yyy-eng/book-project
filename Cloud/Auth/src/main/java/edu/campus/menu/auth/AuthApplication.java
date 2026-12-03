package edu.campus.menu.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import edu.campus.menu.auth.config.JwtConfigration;
import edu.campus.menu.auth.config.SecurityProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;


//.\mvnw.cmd spring-boot:run "-Dspring-boot.run.jvmArguments=-Dspring.cloud.nacos.config.namespace=dev -Dspring.cloud.nacos.discovery.namespace=dev"


@SpringBootApplication
@EnableConfigurationProperties({JwtConfigration.class, SecurityProperties.class})
public class AuthApplication {

    public static void main(String[] args) {
        SpringApplication.run(AuthApplication.class, args);
    }

    @Bean
    ObjectMapper objectMapper() {
        return new ObjectMapper();
    }

}
