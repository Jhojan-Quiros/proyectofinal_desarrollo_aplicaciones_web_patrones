package com.autorespuestos.demo.config;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@ControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(IllegalArgumentException.class)
    public String manejarError(IllegalArgumentException ex, RedirectAttributes redirect) {
        redirect.addFlashAttribute("error", ex.getMessage());
        if ("Debe iniciar sesion".equals(ex.getMessage())) {
            return "redirect:/login";
        }
        return "redirect:/";
    }
}
