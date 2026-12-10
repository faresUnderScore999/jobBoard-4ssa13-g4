package com.example.game_service.config;

import com.example.game_service.security.AdminGameCreationInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    private final AdminGameCreationInterceptor adminGameCreationInterceptor;

    public WebMvcConfig(AdminGameCreationInterceptor adminGameCreationInterceptor) {
        this.adminGameCreationInterceptor = adminGameCreationInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(adminGameCreationInterceptor)
                .addPathPatterns("/games/games");
    }
}
