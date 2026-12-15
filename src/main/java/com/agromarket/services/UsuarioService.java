package com.agromarket.services;

import com.agromarket.dto.CambiarPasswordForm;
import com.agromarket.dto.PerfilForm;
import com.agromarket.dto.RegistroForm;
import com.agromarket.entities.PerfilProductor;
import com.agromarket.entities.Rol;
import com.agromarket.entities.Usuario;
import com.agromarket.repositories.UsuarioRepository;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * Lógica de negocio para registro de cuentas y gestión del perfil propio.
 */
@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final CloudinaryService cloudinaryService;

    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder,
            CloudinaryService cloudinaryService) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.cloudinaryService = cloudinaryService;
    }

    /**
     * Registra una nueva cuenta validando correo único, coincidencia de contraseñas
     * y roles permitidos en registro público (COMPRADOR y/o PRODUCTOR).
     */
    @Transactional
    public Usuario registrar(RegistroForm form) {
        String correoNormalizado = form.getCorreo().trim().toLowerCase(Locale.ROOT);

        if (usuarioRepository.existsByCorreoIgnoreCase(correoNormalizado)) {
            throw new IllegalArgumentException("Ya existe una cuenta registrada con ese correo.");
        }

        if (!form.getPassword().equals(form.getConfirmarPassword())) {
            throw new IllegalArgumentException("Las contraseñas no coinciden.");
        }

        Set<Rol> roles = new HashSet<>();
        if (form.isRolComprador()) {
            roles.add(Rol.COMPRADOR);
        }
        if (form.isRolProductor()) {
            roles.add(Rol.PRODUCTOR);
        }
        if (roles.isEmpty()) {
            throw new IllegalArgumentException("Debes seleccionar al menos un rol (Comprador o Productor).");
        }

        Usuario usuario = new Usuario();
        usuario.setNombre(form.getNombre().trim());
        usuario.setCorreo(correoNormalizado);
        usuario.setPassword(passwordEncoder.encode(form.getPassword()));
        usuario.setTelefono(limpiarTexto(form.getTelefono()));
        usuario.setDepartamento(limpiarTexto(form.getDepartamento()));
        usuario.setMunicipio(limpiarTexto(form.getMunicipio()));
        usuario.setActivo(true);
        usuario.setRoles(roles);

        if (roles.contains(Rol.PRODUCTOR)) {
            PerfilProductor perfil = new PerfilProductor();
            perfil.setUsuario(usuario);
            perfil.setDepartamento(usuario.getDepartamento());
            perfil.setMunicipio(usuario.getMunicipio());
            usuario.setPerfilProductor(perfil);
        }

        return usuarioRepository.save(usuario);
    }

    @Transactional(readOnly = true)
    public Usuario buscarPorCorreo(String correo) {
        return usuarioRepository.findByCorreoIgnoreCase(correo)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado."));
    }

    @Transactional(readOnly = true)
    public PerfilForm cargarPerfilForm(Usuario usuario) {
        PerfilForm form = new PerfilForm();
        form.setNombre(usuario.getNombre());
        form.setTelefono(usuario.getTelefono());
        form.setDepartamento(usuario.getDepartamento());
        form.setMunicipio(usuario.getMunicipio());

        if (usuario.getPerfilProductor() != null) {
            PerfilProductor perfil = usuario.getPerfilProductor();
            form.setNombreFinca(perfil.getNombreFinca());
            form.setDescripcionFinca(perfil.getDescripcion());
            form.setDepartamentoFinca(perfil.getDepartamento());
            form.setMunicipioFinca(perfil.getMunicipio());
        }
        return form;
    }

    /**
     * Actualiza los datos básicos del usuario y, si tiene rol PRODUCTOR, su perfil comercial.
     */
    @Transactional
    public Usuario actualizarPerfil(String correo, PerfilForm form) {
        Usuario usuario = buscarPorCorreo(correo);
        usuario.setNombre(form.getNombre().trim());
        usuario.setTelefono(limpiarTexto(form.getTelefono()));
        usuario.setDepartamento(limpiarTexto(form.getDepartamento()));
        usuario.setMunicipio(limpiarTexto(form.getMunicipio()));

        if (usuario.tieneRol(Rol.PRODUCTOR)) {
            PerfilProductor perfil = usuario.getPerfilProductor();
            if (perfil == null) {
                perfil = new PerfilProductor();
                perfil.setUsuario(usuario);
                usuario.setPerfilProductor(perfil);
            }
            perfil.setNombreFinca(limpiarTexto(form.getNombreFinca()));
            perfil.setDescripcion(limpiarTexto(form.getDescripcionFinca()));
            perfil.setDepartamento(limpiarTexto(form.getDepartamentoFinca()));
            perfil.setMunicipio(limpiarTexto(form.getMunicipioFinca()));
        }

        return usuarioRepository.save(usuario);
    }

    /**
     * Sube o reemplaza la foto de perfil del usuario. Si la subida falla no se toca la foto anterior;
     * la anterior solo se elimina del almacenamiento una vez guardada la nueva.
     */
    @Transactional
    public Usuario actualizarFotoPerfil(String correo, MultipartFile archivo) {
        Usuario usuario = buscarPorCorreo(correo);
        CloudinaryService.ImagenSubida subida = cloudinaryService.subirImagen(
                archivo, "agromarket/perfiles", "perfiles");

        String anteriorPublicId = usuario.getFotoPerfilPublicId();
        usuario.setFotoPerfilUrl(subida.url());
        usuario.setFotoPerfilPublicId(subida.publicId());
        Usuario guardado = usuarioRepository.save(usuario);

        eliminarImagenAnterior(anteriorPublicId, subida.publicId());
        return guardado;
    }

    @Transactional
    public void eliminarFotoPerfil(String correo) {
        Usuario usuario = buscarPorCorreo(correo);
        String anteriorPublicId = usuario.getFotoPerfilPublicId();
        usuario.setFotoPerfilUrl(null);
        usuario.setFotoPerfilPublicId(null);
        usuarioRepository.save(usuario);
        eliminarImagenAnterior(anteriorPublicId, null);
    }

    private void eliminarImagenAnterior(String anteriorPublicId, String publicIdActual) {
        if (anteriorPublicId == null || anteriorPublicId.isBlank()
                || anteriorPublicId.equals(publicIdActual)) {
            return;
        }
        try {
            cloudinaryService.eliminarImagen(anteriorPublicId);
        } catch (RuntimeException ignored) {
            // Mejor esfuerzo: la foto nueva ya quedo guardada; la anterior puede quedar huerfana al fallar el borrado.
        }
    }

    /**
     * Cambia la contraseña del usuario verificando su contraseña actual.
     */
    @Transactional
    public void cambiarPassword(String correo, CambiarPasswordForm form) {
        Usuario usuario = buscarPorCorreo(correo);
        if (!passwordEncoder.matches(form.getPasswordActual(), usuario.getPassword())) {
            throw new IllegalArgumentException("La contraseña actual es incorrecta.");
        }
        if (!form.getNuevaPassword().equals(form.getConfirmarPassword())) {
            throw new IllegalArgumentException("Las nuevas contraseñas no coinciden.");
        }
        if (passwordEncoder.matches(form.getNuevaPassword(), usuario.getPassword())) {
            throw new IllegalArgumentException("La nueva contraseña debe ser diferente a la actual.");
        }
        usuario.setPassword(passwordEncoder.encode(form.getNuevaPassword()));
        usuarioRepository.save(usuario);
    }

    private String limpiarTexto(String valor) {
        if (valor == null) {
            return null;
        }
        String trimmed = valor.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
