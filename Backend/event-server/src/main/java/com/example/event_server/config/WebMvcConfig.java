package com.example.event_server.config;

import com.example.event_server.security.AdminRegistrationReadInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    private final AdminRegistrationReadInterceptor adminRegistrationReadInterceptor;

    public WebMvcConfig(AdminRegistrationReadInterceptor adminRegistrationReadInterceptor) {
        this.adminRegistrationReadInterceptor = adminRegistrationReadInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(adminRegistrationReadInterceptor)
                .addPathPatterns("/events/registrations", "/events/registrations/**");
    }
}
