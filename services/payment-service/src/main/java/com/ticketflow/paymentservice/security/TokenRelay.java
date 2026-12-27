package com.ticketflow.paymentservice.security;

import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

// Transmet le jeton de l'utilisateur : booking-service vérifie alors qu'il est propriétaire
@Configuration
public class TokenRelay {

    @Bean
    public RequestInterceptor bearerToken() {
        return template -> {
            if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
                String header = attributes.getRequest().getHeader("Authorization");
                if (header != null) template.header("Authorization", header);
            }
        };
    }
}
