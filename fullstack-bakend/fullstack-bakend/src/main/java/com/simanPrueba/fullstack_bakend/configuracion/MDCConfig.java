package com.simanPrueba.fullstack_bakend.configuracion;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/**
 * Filtro para agregar traceId al MDC (Mapped Diagnostic Context) de SLF4J.
 * Permite rastrear requests a través de toda la aplicación mediante logs.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class MDCConfig extends OncePerRequestFilter {

    private static final String TRACE_ID_HEADER = "X-Trace-Id";
    private static final String TRACE_ID_KEY = "traceId";

    @Override
    protected void doFilterInternal(HttpServletRequest request, 
                                    HttpServletResponse response, 
                                    FilterChain filterChain) throws ServletException, IOException {
        try {
            // Obtener traceId del header o generar uno nuevo
            String traceId = request.getHeader(TRACE_ID_HEADER);
            if (traceId == null || traceId.isBlank()) {
                traceId = UUID.randomUUID().toString();
            }
            
            // Agregar al MDC para que aparezca en todos los logs
            MDC.put(TRACE_ID_KEY, traceId);
            
            // Propagar en la respuesta
            response.setHeader(TRACE_ID_HEADER, traceId);
            
            filterChain.doFilter(request, response);
        } finally {
            // Limpiar MDC al finalizar el request
            MDC.clear();
        }
    }
}
