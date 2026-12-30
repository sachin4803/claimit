package com.claimit.config;

import com.claimit.web.SessionCheck;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final SessionCheck sessionCheck;

    public WebConfig(SessionCheck sessionCheck) {
        this.sessionCheck = sessionCheck;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(sessionCheck)
                .excludePathPatterns("/css/**", "/js/**", "/vendor/**", "/error", "/login");
    }
}
