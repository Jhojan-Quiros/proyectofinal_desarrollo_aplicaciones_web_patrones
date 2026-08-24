package com.autorespuestos.demo.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.util.UriUtils;

import java.nio.charset.StandardCharsets;

@Component
public class AutenticacionInterceptor implements HandlerInterceptor {
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if (request.getSession(false) != null
                && request.getSession(false).getAttribute("usuarioId") != null) {
            return true;
        }

        String destino = request.getContextPath() + "/login";
        if ("GET".equalsIgnoreCase(request.getMethod())) {
            String destinoOriginal = request.getRequestURI();
            if (request.getQueryString() != null) {
                destinoOriginal += "?" + request.getQueryString();
            }
            destino += "?redirect=" + UriUtils.encode(destinoOriginal, StandardCharsets.UTF_8);
        }
        response.sendRedirect(destino);
        return false;
    }
}
