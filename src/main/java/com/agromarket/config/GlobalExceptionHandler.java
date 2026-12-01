package com.agromarket.config;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

/**
 * Manejo controlado de excepciones para evitar filtrar detalles internos al usuario.
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    @ResponseStatus(HttpStatus.CONTENT_TOO_LARGE)
    public String handleMaxUploadSize(MaxUploadSizeExceededException ex, HttpServletRequest request, Model model) {
        model.addAttribute("status", 413);
        model.addAttribute("titulo", "Archivo demasiado grande");
        model.addAttribute("mensaje", "El tamaño de las imágenes supera el límite permitido (5 MB por archivo, 20 MB en total).");
        model.addAttribute("ruta", request.getRequestURI());
        return "error";
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String handleIllegalArgument(IllegalArgumentException ex, HttpServletRequest request, Model model) {
        model.addAttribute("status", 400);
        model.addAttribute("titulo", "Solicitud no válida");
        model.addAttribute("mensaje", ex.getMessage());
        model.addAttribute("ruta", request.getRequestURI());
        return "error";
    }
}
