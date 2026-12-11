package com.agromarket.config;

import com.agromarket.services.AlertaService;
import java.security.Principal;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Expone a todas las vistas cuántas alertas sin leer tiene el usuario, para el contador del menú.
 */
@ControllerAdvice
public class AlertasModelAttributes {

    /** Se resuelve al usarse porque las pruebas @WebMvcTest cargan este componente sin los servicios. */
    private final ObjectProvider<AlertaService> alertaService;

    public AlertasModelAttributes(ObjectProvider<AlertaService> alertaService) {
        this.alertaService = alertaService;
    }

    @ModelAttribute("alertasSinLeer")
    public long alertasSinLeer(Principal principal) {
        return principal != null ? alertaService.getObject().contarSinLeer(principal.getName()) : 0;
    }
}
