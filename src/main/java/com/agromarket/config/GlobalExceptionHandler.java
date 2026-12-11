package com.agromarket.config;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Manejo controlado de excepciones para evitar filtrar detalles internos al usuario.
 */
@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    @ResponseStatus(HttpStatus.CONTENT_TOO_LARGE)
    public String handleMaxUploadSize(MaxUploadSizeExceededException ex, HttpServletRequest request, Model model) {
        return construirVistaError(
                model,
                413,
                "Archivo demasiado grande",
                "El tamaño de las imágenes supera el límite permitido (5 MB por archivo, 20 MB en total).",
                request);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String handleIllegalArgument(IllegalArgumentException ex, HttpServletRequest request, Model model) {
        return construirVistaError(model, 400, "Solicitud no válida", ex.getMessage(), request);
    }

    @ExceptionHandler(IllegalStateException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public String handleIllegalState(IllegalStateException ex, HttpServletRequest request, Model model) {
        log.error("Error de estado en {}", request.getRequestURI(), ex);
        return construirVistaError(
                model,
                500,
                "Error de procesamiento",
                ex.getMessage(),
                request);
    }

    @ExceptionHandler(AccessDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public String handleAccessDenied(AccessDeniedException ex, HttpServletRequest request, Model model) {
        return construirVistaError(
                model,
                403,
                "Acceso denegado",
                "No tienes permisos para acceder a este recurso.",
                request);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String handleNotFound(NoResourceFoundException ex, HttpServletRequest request, Model model) {
        return construirVistaError(
                model,
                404,
                "Página no encontrada",
                "El recurso solicitado no existe o fue movido.",
                request);
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public String handleUnexpected(Exception ex, HttpServletRequest request, Model model) {
        log.error("Error inesperado en {}", request.getRequestURI(), ex);
        return construirVistaError(
                model,
                500,
                "Error interno del servidor",
                "Ocurrió un problema inesperado al procesar tu solicitud. Intenta nuevamente.",
                request);
    }

    private String construirVistaError(Model model, int status, String titulo, String mensaje, HttpServletRequest request) {
        model.addAttribute("status", status);
        model.addAttribute("titulo", titulo);
        model.addAttribute("mensaje", mensaje);
        model.addAttribute("ruta", request.getRequestURI());
        return "error";
    }
}
