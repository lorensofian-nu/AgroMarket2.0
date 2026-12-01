package com.agromarket.services;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import java.io.IOException;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * Servicio para validar, subir y eliminar fotografías de productos en Cloudinary.
 */
@Service
public class CloudinaryService {

    private static final long MAX_FILE_SIZE_BYTES = 5L * 1024 * 1024;
    private static final Set<String> ALLOWED_TYPES = Set.of("image/jpeg", "image/png", "image/webp");

    private final Cloudinary cloudinary;
    private final boolean configured;

    public CloudinaryService(
            @Value("${cloudinary.cloud-name:}") String cloudName,
            @Value("${cloudinary.api-key:}") String apiKey,
            @Value("${cloudinary.api-secret:}") String apiSecret) {
        this.configured = isNotBlank(cloudName) && isNotBlank(apiKey) && isNotBlank(apiSecret);
        this.cloudinary = this.configured
                ? new Cloudinary(ObjectUtils.asMap(
                        "cloud_name", cloudName.trim(),
                        "api_key", apiKey.trim(),
                        "api_secret", apiSecret.trim(),
                        "secure", true))
                : null;
    }

    public boolean isConfigured() {
        return configured;
    }

    /**
     * Valida formato y tamaño del archivo y lo sube a Cloudinary.
     */
    public ImagenSubida subirImagen(MultipartFile archivo) {
        validarArchivo(archivo);

        if (!configured) {
            throw new IllegalStateException(
                    "Cloudinary no está configurado. Define CLOUDINARY_CLOUD_NAME, CLOUDINARY_API_KEY y CLOUDINARY_API_SECRET.");
        }

        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> resultado = cloudinary.uploader().upload(
                    archivo.getBytes(),
                    ObjectUtils.asMap("folder", "agromarket/productos"));

            String url = String.valueOf(resultado.get("secure_url"));
            String publicId = String.valueOf(resultado.get("public_id"));
            return new ImagenSubida(url, publicId);
        } catch (IOException ex) {
            throw new IllegalStateException("No fue posible subir la imagen a Cloudinary.", ex);
        }
    }

    /**
     * Elimina una imagen previamente almacenada en Cloudinary.
     */
    public void eliminarImagen(String publicId) {
        if (!configured || !isNotBlank(publicId)) {
            return;
        }
        try {
            cloudinary.uploader().destroy(publicId, ObjectUtils.emptyMap());
        } catch (IOException ex) {
            throw new IllegalStateException("No fue posible eliminar la imagen de Cloudinary.", ex);
        }
    }

    public void validarArchivo(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new IllegalArgumentException("El archivo de imagen está vacío.");
        }
        if (archivo.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new IllegalArgumentException("Cada imagen debe pesar máximo 5 MB.");
        }
        String contentType = archivo.getContentType();
        if (contentType == null || !ALLOWED_TYPES.contains(contentType.toLowerCase())) {
            throw new IllegalArgumentException("Solo se permiten imágenes JPG, PNG o WEBP.");
        }
    }

    private boolean isNotBlank(String value) {
        return value != null && !value.trim().isEmpty();
    }

    public record ImagenSubida(String url, String publicId) {
    }
}
