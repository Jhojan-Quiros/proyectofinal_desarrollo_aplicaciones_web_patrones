package com.autorespuestos.demo.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {
    private final AutenticacionInterceptor autenticacionInterceptor;

    public WebConfig(AutenticacionInterceptor autenticacionInterceptor) {
        this.autenticacionInterceptor = autenticacionInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(autenticacionInterceptor)
                .addPathPatterns(
                        "/perfil/**", "/vehiculos/**", "/publicaciones/**",
                        "/carrito/**", "/checkout", "/pedidos/**",
                        "/vendedor/**", "/logout",
                        "/repuestos/*/favorito", "/repuestos/*/reportar", "/repuestos/*/contactar",
                        "/favoritos/**", "/mensajes/**", "/admin", "/admin/**", "/notificaciones/**", "/devoluciones/**"
                );
    }
}
