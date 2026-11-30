package com.clubdeportivo.config;

import java.util.Arrays;
import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

/**
 * Configuración global para los CORS en Java API REST
 * Ayuda a configurar los diferentes dominios y links los cuales pueden interactuar con
 * nuestra API Final.
*/
@Configuration
public class CorsConfig {
    
    @Bean
    public CorsFilter corsFilter() {
        CorsConfiguration config = new CorsConfiguration();

        // configuramos orígenes permitidos
        List<String> allowedOrigins = Arrays.asList(
            "http://localhost:5173",
            "https://*.run.app",
            "https://*.onrender.com",
            "https://tu-dominio.com",
            "app://"         
        );
        config.setAllowedOrigins(allowedOrigins);

        // Métodos HTTP Permitidos
        config.setAllowedMethods(Arrays.asList(
            "GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"
        ));

        // Headers permitidos
        config.setAllowedHeaders(Arrays.asList(
      "Authorization",
            "Content-Type",
            "Accept",
            "Refresh-Token",
            "X-Requested-With",
            "Origin",
            "Access-Control-Request-Method",
            "Access-Control-Request-Headers"
        ));

        // Headers expuestas
        config.setExposedHeaders(Arrays.asList(
      "Authorization",
            "Refresh-Token"
        ));

        // Credenciales
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);

        return new CorsFilter(source);
    }
}
