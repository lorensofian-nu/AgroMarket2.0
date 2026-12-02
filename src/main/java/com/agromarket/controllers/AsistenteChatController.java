package com.agromarket.controllers;

import com.agromarket.dto.ChatMensajeRequest;
import com.agromarket.dto.ChatRespuestaDTO;
import com.agromarket.services.AsistenteChatService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoint REST para el widget conversacional AgroBot.
 */
@RestController
@RequestMapping("/api/asistente")
public class AsistenteChatController {

    private static final String SESSION_VENTANA_INICIO = "agrobot_ventana_inicio";
    private static final String SESSION_CONTEO = "agrobot_conteo";
    private static final int MAX_MENSAJES_POR_MINUTO = 20;

    private final AsistenteChatService asistenteChatService;

    public AsistenteChatController(AsistenteChatService asistenteChatService) {
        this.asistenteChatService = asistenteChatService;
    }

    @PostMapping("/chat")
    public ResponseEntity<ChatRespuestaDTO> chatear(
            @Valid @RequestBody ChatMensajeRequest request,
            HttpSession session) {
        if (excedioLimite(session)) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(new ChatRespuestaDTO(
                            "Has enviado demasiadas consultas seguidas. Espera unos segundos antes de intentar nuevamente.",
                            List.of(),
                            List.of(),
                            "local"));
        }

        ChatRespuestaDTO respuesta = asistenteChatService.responder(request.getMensaje());
        return ResponseEntity.ok(respuesta);
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, IllegalArgumentException.class})
    public ResponseEntity<ChatRespuestaDTO> manejarErrorValidacion() {
        return ResponseEntity.badRequest()
                .body(new ChatRespuestaDTO(
                        "Escribe una consulta válida (máximo 500 caracteres).",
                        List.of(),
                        List.of("Recomiéndame productos", "Precios estimados hoy"),
                        "mistral"));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ChatRespuestaDTO> manejarErrorProveedorIa(IllegalStateException ex) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(new ChatRespuestaDTO(
                        ex.getMessage(),
                        List.of(),
                        List.of(),
                        "mistral"));
    }

    private boolean excedioLimite(HttpSession session) {
        long ahora = System.currentTimeMillis();
        Long inicio = (Long) session.getAttribute(SESSION_VENTANA_INICIO);
        Integer conteo = (Integer) session.getAttribute(SESSION_CONTEO);

        if (inicio == null || conteo == null || (ahora - inicio) > 60_000L) {
            session.setAttribute(SESSION_VENTANA_INICIO, ahora);
            session.setAttribute(SESSION_CONTEO, 1);
            return false;
        }
        if (conteo >= MAX_MENSAJES_POR_MINUTO) {
            return true;
        }
        session.setAttribute(SESSION_CONTEO, conteo + 1);
        return false;
    }
}
