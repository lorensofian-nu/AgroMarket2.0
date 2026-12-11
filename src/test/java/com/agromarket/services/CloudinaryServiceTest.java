package com.agromarket.services;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CloudinaryServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void rechazaArchivoConMimeImagenPeroContenidoFalso() {
        CloudinaryService service = new CloudinaryService("", "", "", true, tempDir.toString());
        MockMultipartFile falso = new MockMultipartFile(
                "imagenes",
                "script.png",
                "image/png",
                "no-es-un-png-real".getBytes());

        assertThrows(IllegalArgumentException.class, () -> service.subirImagen(falso));
    }

    @Test
    void guardaYEliminaEnRespaldoLocalCuandoPngEsValido() {
        CloudinaryService service = new CloudinaryService("", "", "", true, tempDir.toString());
        byte[] pngHeader = new byte[]{(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0x00};
        MockMultipartFile pngValido = new MockMultipartFile(
                "imagenes",
                "foto.png",
                "image/png",
                pngHeader);

        CloudinaryService.ImagenSubida subida = service.subirImagen(pngValido);
        assertTrue(subida.url().startsWith("/uploads/productos/"));
        assertTrue(subida.publicId().startsWith("local:"));

        String nombreArchivo = subida.publicId().substring("local:".length());
        Path archivoGuardado = tempDir.resolve("productos").resolve(nombreArchivo);
        assertTrue(Files.exists(archivoGuardado));

        service.eliminarImagen(subida.publicId());
        assertFalse(Files.exists(archivoGuardado));
    }
}
