package com.clubdeportivo.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

/**
 * Confuguración global el cual nos ayuda a correr y usar cada una de las APIs
 * que se puedan ir creando con el tiempo
*/
@Configuration
public class RestApiConfig {
    
    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}
