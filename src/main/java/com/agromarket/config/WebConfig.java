package com.agromarket.config;

import java.nio.file.Path;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Expone el directorio local de imágenes cuando está habilitado el almacenamiento de respaldo en desarrollo.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final boolean localFallbackEnabled;
    private final String localDir;

    public WebConfig(
            @Value("${storage.local-fallback-enabled:false}") boolean localFallbackEnabled,
            @Value("${storage.local-dir:./data/uploads}") String localDir) {
        this.localFallbackEnabled = localFallbackEnabled;
        this.localDir = localDir;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        if (localFallbackEnabled) {
            String location = Path.of(localDir).toAbsolutePath().normalize().toUri().toString();
            registry.addResourceHandler("/uploads/**")
                    .addResourceLocations(location);
        }
    }
}
