package com.simanPrueba.fullstack_bakend.configuracion;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Configuración de CORS con lista blanca de orígenes por entorno.
 * Los orígenes permitidos se configuran en application.properties.
 */
@Configuration
public class CorsConfiguracion {

    @Value("${cors.allowed-origins}")
    private String[] allowedOrigins;

    @Bean
    public WebMvcConfigurer corsConfigurer() {
        return new WebMvcConfigurer() {
            @Override
            public void addCorsMappings(CorsRegistry registry) {
                registry.addMapping("/**")
                        .allowedOrigins(allowedOrigins) // Lista blanca desde properties
                        .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                        .allowedHeaders(
                            "Authorization",
                            "Content-Type",
                            "X-Requested-With",
                            "Accept",
                            "X-Trace-Id"
                        )
                        .exposedHeaders("X-Trace-Id") // Exponer traceId al frontend
                        .allowCredentials(true) // Permitir cookies con sameSite=strict
                        .maxAge(3600); // Cache preflight por 1 hora
            }
        };
    }
}
