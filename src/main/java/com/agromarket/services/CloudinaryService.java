package com.agromarket.services;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * Servicio para validar, subir y eliminar fotografías de productos en Cloudinary,
 * con respaldo local opcional en entorno de desarrollo.
 */
@Service
public class CloudinaryService {

    private static final long MAX_FILE_SIZE_BYTES = 5L * 1024 * 1024;
    private static final Set<String> ALLOWED_TYPES = Set.of("image/jpeg", "image/png", "image/webp");
    private static final String LOCAL_PREFIX = "local:";

    private final Cloudinary cloudinary;
    private final boolean configured;
    private final boolean localFallbackEnabled;
    private final Path localDirBase;
    private final Path localProductosDir;

    public CloudinaryService(String cloudName, String apiKey, String apiSecret) {
        this(cloudName, apiKey, apiSecret, false, "./data/uploads");
    }

    @Autowired
    public CloudinaryService(
            @Value("${cloudinary.cloud-name:}") String cloudName,
            @Value("${cloudinary.api-key:}") String apiKey,
            @Value("${cloudinary.api-secret:}") String apiSecret,
            @Value("${storage.local-fallback-enabled:false}") boolean localFallbackEnabled,
            @Value("${storage.local-dir:./data/uploads}") String localDir) {
        this.configured = isNotBlank(cloudName) && isNotBlank(apiKey) && isNotBlank(apiSecret);
        this.cloudinary = this.configured
                ? new Cloudinary(ObjectUtils.asMap(
                        "cloud_name", cloudName.trim(),
                        "api_key", apiKey.trim(),
                        "api_secret", apiSecret.trim(),
                        "secure", true))
                : null;
        this.localFallbackEnabled = localFallbackEnabled;
        this.localDirBase = Path.of(localDir).toAbsolutePath().normalize();
        this.localProductosDir = this.localDirBase.resolve("productos");
    }

    public boolean isConfigured() {
        return configured || localFallbackEnabled;
    }

    /**
     * Valida formato, firma binaria y tamaño del archivo, y lo sube a Cloudinary o al almacenamiento local.
     */
    public ImagenSubida subirImagen(MultipartFile archivo) {
        return subirImagen(archivo, "agromarket/productos", "productos");
    }

    public ImagenSubida subirImagen(MultipartFile archivo, String carpetaCloudinary, String subcarpetaLocal) {
        String extension = validarArchivo(archivo);

        if (!configured) {
            if (localFallbackEnabled) {
                return guardarEnDiscoLocal(archivo, extension, subcarpetaLocal);
            }
            throw new IllegalStateException(
                    "Cloudinary no está configurado. Define CLOUDINARY_CLOUD_NAME, CLOUDINARY_API_KEY y CLOUDINARY_API_SECRET.");
        }

        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> resultado = cloudinary.uploader().upload(
                    archivo.getBytes(),
                    ObjectUtils.asMap("folder", carpetaCloudinary));

            String url = String.valueOf(resultado.get("secure_url"));
            String publicId = String.valueOf(resultado.get("public_id"));
            return new ImagenSubida(url, publicId);
        } catch (IOException | RuntimeException ex) {
            // El SDK de Cloudinary reporta imagenes invalidas y errores de API como RuntimeException.
            throw new IllegalStateException("No fue posible subir la imagen a Cloudinary.", ex);
        }
    }

    /**
     * Elimina una imagen previamente almacenada en Cloudinary o en almacenamiento local.
     */
    public void eliminarImagen(String publicId) {
        if (!isNotBlank(publicId)) {
            return;
        }
        if (publicId.startsWith(LOCAL_PREFIX)) {
            eliminarDeDiscoLocal(publicId.substring(LOCAL_PREFIX.length()));
            return;
        }
        if (!configured) {
            return;
        }
        try {
            cloudinary.uploader().destroy(publicId, ObjectUtils.emptyMap());
        } catch (IOException ex) {
            throw new IllegalStateException("No fue posible eliminar la imagen de Cloudinary.", ex);
        }
    }

    public String validarArchivo(MultipartFile archivo) {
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

        byte[] bytes;
        try {
            bytes = archivo.getBytes();
        } catch (IOException ex) {
            throw new IllegalStateException("No fue posible leer el contenido de la imagen.", ex);
        }

        String extensionDetectada = detectarExtensionPorFirma(bytes);
        if (extensionDetectada == null) {
            throw new IllegalArgumentException("El contenido del archivo no corresponde a una imagen JPG, PNG o WEBP válida.");
        }
        return extensionDetectada;
    }

    private ImagenSubida guardarEnDiscoLocal(MultipartFile archivo, String extension, String subcarpetaLocal) {
        try {
            Path directorio = localDirBase.resolve(subcarpetaLocal).normalize();
            Files.createDirectories(directorio);
            String nombreArchivo = UUID.randomUUID() + "." + extension;
            Path destino = directorio.resolve(nombreArchivo).normalize();
            Files.write(destino, archivo.getBytes());
            // Productos conserva su publicId historico sin subcarpeta; el resto incluye "subcarpeta/archivo".
            String publicId = "productos".equals(subcarpetaLocal)
                    ? LOCAL_PREFIX + nombreArchivo
                    : LOCAL_PREFIX + subcarpetaLocal + "/" + nombreArchivo;
            return new ImagenSubida("/uploads/" + subcarpetaLocal + "/" + nombreArchivo, publicId);
        } catch (IOException ex) {
            throw new IllegalStateException("No fue posible guardar la imagen localmente.", ex);
        }
    }

    private void eliminarDeDiscoLocal(String nombreRelativo) {
        try {
            // Compatibilidad: imagenes de productos guardadas como "local:<archivo>" (sin subcarpeta).
            Path destino = nombreRelativo.contains("/")
                    ? localDirBase.resolve(nombreRelativo).normalize()
                    : localProductosDir.resolve(nombreRelativo).normalize();
            if (destino.startsWith(localDirBase)) {
                Files.deleteIfExists(destino);
            }
        } catch (IOException ex) {
            throw new IllegalStateException("No fue posible eliminar la imagen local.", ex);
        }
    }

    private String detectarExtensionPorFirma(byte[] bytes) {
        if (bytes.length >= 3
                && (bytes[0] & 0xFF) == 0xFF
                && (bytes[1] & 0xFF) == 0xD8
                && (bytes[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        if (bytes.length >= 8
                && (bytes[0] & 0xFF) == 0x89
                && bytes[1] == 'P'
                && bytes[2] == 'N'
                && bytes[3] == 'G'
                && bytes[4] == 0x0D
                && bytes[5] == 0x0A
                && bytes[6] == 0x1A
                && bytes[7] == 0x0A) {
            return "png";
        }
        if (bytes.length >= 12
                && bytes[0] == 'R'
                && bytes[1] == 'I'
                && bytes[2] == 'F'
                && bytes[3] == 'F'
                && bytes[8] == 'W'
                && bytes[9] == 'E'
                && bytes[10] == 'B'
                && bytes[11] == 'P') {
            return "webp";
        }
        return null;
    }

    private boolean isNotBlank(String value) {
        return value != null && !value.trim().isEmpty();
    }

    public record ImagenSubida(String url, String publicId) {
    }
}
