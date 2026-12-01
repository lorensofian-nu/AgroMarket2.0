package com.agromarket.config;

import com.agromarket.entities.Rol;
import com.agromarket.entities.Usuario;
import com.agromarket.repositories.UsuarioRepository;
import java.util.Locale;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Crea la cuenta inicial de administrador únicamente cuando se definen
 * las variables de entorno ADMIN_EMAIL y ADMIN_PASSWORD.
 */
@Component
public class AdminSeeder implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminEmail;
    private final String adminPassword;

    public AdminSeeder(
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            @Value("${ADMIN_EMAIL:}") String adminEmail,
            @Value("${ADMIN_PASSWORD:}") String adminPassword) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(String... args) {
        if (adminEmail == null || adminEmail.isBlank() || adminPassword == null || adminPassword.isBlank()) {
            return;
        }
        String correo = adminEmail.trim().toLowerCase(Locale.ROOT);
        if (usuarioRepository.existsByCorreoIgnoreCase(correo)) {
            return;
        }

        Usuario admin = new Usuario();
        admin.setNombre("Administrador Agromarket");
        admin.setCorreo(correo);
        admin.setPassword(passwordEncoder.encode(adminPassword));
        admin.setActivo(true);
        admin.setRoles(Set.of(Rol.ADMINISTRADOR));
        usuarioRepository.save(admin);
    }
}
