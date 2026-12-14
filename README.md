# Agromarket — MVP

Plataforma web monolítica MVC de comercialización agrícola en Colombia que conecta productores y compradores.

## Tecnologías

- **Lenguaje / Framework:** Java 21, Spring Boot 4.1.3 (WebMVC, Data JPA, Security, Validation)
- **Interfaz:** Thymeleaf, HTML, CSS
- **Base de datos:** H2 persistente en archivo (`./data/agromarket.mv.db`)
- **Almacenamiento de imágenes:** Cloudinary
- **Despliegue:** Railway con PostgreSQL y Flyway

## Configuración local

1. Copia [.env.example](.env.example) a `.env` y completa las credenciales:
   ```dotenv
   DB_URL=jdbc:h2:file:./data/agromarket;DB_CLOSE_DELAY=-1;AUTO_SERVER=TRUE
   DB_USERNAME=sa
   DB_PASSWORD=

   CLOUDINARY_CLOUD_NAME=tu_cloud_name
   CLOUDINARY_API_KEY=tu_api_key
   CLOUDINARY_API_SECRET=tu_api_secret

   ADMIN_EMAIL=admin@agromarket.local
   ADMIN_PASSWORD=clave_segura_admin
   ```
2. Ejecuta la aplicación:
   ```bash
   ./mvnw spring-boot:run
   ```
3. Abre `http://localhost:8080`.

## Pruebas

```bash
./mvnw test
```

## Despliegue en Railway

1. Crea un servicio PostgreSQL y un servicio web en Railway conectados a este repositorio.
2. Configura las variables de entorno en Railway:
   - `SPRING_PROFILES_ACTIVE=prod`
   - `DB_URL`: URL JDBC de PostgreSQL, por ejemplo `jdbc:postgresql://host:5432/agromarket`
   - `DB_USERNAME` y `DB_PASSWORD`
   - `DB_DRIVER=org.postgresql.Driver`
   - `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET`
   - `ADMIN_EMAIL` y `ADMIN_PASSWORD` (para crear la cuenta inicial de administrador)
3. Comando de compilación y arranque:
   - **Build:** `./mvnw clean package -DskipTests`
   - **Start:** `java -Dserver.port=$PORT -jar target/agromarket-0.0.1-SNAPSHOT.jar` (incluido en `Procfile`)
