package com.smartdungeon.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final AuthIntercepteur authIntercepteur;

    public WebConfig(AuthIntercepteur authIntercepteur) {
        this.authIntercepteur = authIntercepteur;
    }

    /** Les parties demandent un jeton ; /api/auth, /api/statut et /api/des restent ouverts. */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authIntercepteur).addPathPatterns("/api/parties", "/api/parties/**");
    }
}
