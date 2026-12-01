# AGROMARKET
## Especificación maestra — MVP versión 3.0

**Nombre:** Agromarket  
**Tipo:** Plataforma web de comercialización agrícola  
**Ámbito:** Colombia  
**Versión:** 3.0  
**Enfoque:** Producto mínimo viable (MVP), sencillo, funcional y escalable.

---

# 1. Propósito

Agromarket es una plataforma web que conecta productores agrícolas con compradores en Colombia.

Su propósito es permitir que los productores publiquen sus productos y que los compradores puedan consultar ofertas, comparar información comercial y enviar solicitudes de compra o información.

La primera versión debe resolver estas necesidades sin incorporar funcionalidades innecesarias.

# 2. Principios de desarrollo

El proyecto seguirá estas reglas:

1. Desarrollar únicamente funcionalidades aprobadas.
2. No inventar requisitos ni comportamientos.
3. No duplicar funcionalidades.
4. No crear código que todavía no se necesita.
5. No implementar módulos anticipadamente.
6. Utilizar una arquitectura sencilla y organizada.
7. Validar las operaciones en frontend y backend.
8. Proteger los datos y permisos desde el inicio.
9. Probar cada funcionalidad antes de continuar.
10. Incorporar nuevas funcionalidades únicamente cuando sean necesarias.

**Principio central:** crear solamente lo que se utiliza. La escalabilidad se conseguirá mediante una estructura organizada, no mediante complejidad anticipada.

# 3. Tecnologías confirmadas

| Componente | Tecnología |
|---|---|
| Lenguaje | Java |
| Framework | Spring Boot |
| Arquitectura | MVC |
| Interfaz | Thymeleaf |
| Estilos | HTML, CSS y JavaScript |
| Base de datos | MySQL |
| Persistencia | Spring Data JPA / Hibernate |
| Seguridad | Spring Security |
| Imágenes | Cloudinary |
| Alojamiento | Railway |
| Versionamiento | Git local |

Se utilizará una aplicación monolítica MVC. No se separará el frontend y backend en proyectos independientes.

No se incorporarán tecnologías adicionales sin una necesidad concreta.

# 4. Usuarios y roles

Agromarket tendrá tres roles:

**Visitante**
- Consultar el catálogo.
- Buscar productos.
- Aplicar filtros.
- Consultar detalles y productores.

**Comprador**
- Consultar y administrar su perfil.
- Consultar productos.
- Enviar solicitudes.
- Consultar sus solicitudes.
- Publicar reseñas básicas conforme a las reglas establecidas.

**Productor**
- Administrar su perfil.
- Crear productos.
- Editar sus propios productos.
- Subir fotografías.
- Consultar sus publicaciones.
- Marcar productos como agotados.
- Desactivar publicaciones.
- Consultar y gestionar solicitudes recibidas.

**Administrador**
- Administrar usuarios.
- Administrar categorías.
- Revisar publicaciones.
- Aprobar o rechazar productos.
- Suspender publicaciones o cuentas.
- Consultar solicitudes.
- Consultar estadísticas básicas.

Una misma cuenta podrá tener los roles de comprador y productor simultáneamente.

El administrador será un rol exclusivo y no podrá asignarse mediante el registro público.

# 5. Alcance funcional del MVP

## 5.1 Autenticación y perfiles

- Registro.
- Inicio y cierre de sesión.
- Recuperación de contraseña únicamente cuando se configure el servicio necesario.
- Gestión de roles.
- Edición del perfil propio.
- Protección de rutas y permisos.

## 5.2 Productos

Cada producto tendrá:

- Nombre.
- Descripción.
- Categoría.
- Precio en COP.
- Unidad de venta.
- Cantidad disponible.
- Departamento.
- Municipio.
- Fotografías.
- Productor responsable.
- Estado.

Estados necesarios:

- Pendiente de aprobación.
- Disponible.
- Agotado.
- Rechazado.
- Inactivo.

Los productos nuevos requerirán aprobación administrativa antes de aparecer en el catálogo.

El productor podrá modificar sus propios productos, pero no los de otros usuarios.

## 5.3 Catálogo

- Consultar productos aprobados y disponibles.
- Buscar por nombre.
- Filtrar por categoría.
- Filtrar por departamento y municipio.
- Consultar detalles.
- Consultar información del productor.

Se incorporará paginación cuando sea necesaria para manejar los listados.

## 5.4 Solicitudes comerciales

El comprador podrá enviar una solicitud asociada a un producto.

La solicitud contendrá:

- Comprador.
- Producto.
- Productor destinatario.
- Cantidad solicitada.
- Unidad.
- Mensaje opcional.
- Fecha.
- Estado.

El productor podrá consultar y responder las solicitudes recibidas.

Crear una solicitud no significa que exista una venta confirmada ni una reserva de inventario.

No se implementarán pagos ni logística en el MVP.

## 5.5 Reseñas básicas

Se incluirá un sistema sencillo de reseñas.

No se implementarán inicialmente sistemas avanzados de reputación, estadísticas de opiniones ni recomendaciones.

Las reglas de publicación y moderación deberán respetar los permisos de cada usuario.

# 6. Paneles

## 6.1 Panel del comprador

- Información general.
- Mis solicitudes.
- Acceso al catálogo.
- Perfil.

## 6.2 Panel del productor

- Resumen de productos.
- Mis publicaciones.
- Crear producto.
- Solicitudes recibidas.
- Perfil.

## 6.3 Panel del administrador

Interfaz sencilla con menú lateral y seis módulos:

1. Dashboard.
2. Gestión de usuarios.
3. Gestión de productos.
4. Gestión de categorías.
5. Gestión de solicitudes.
6. Reportes y estadísticas básicas.

Las funcionalidades administrativas serán:

**Usuarios:** consultar, buscar, revisar perfiles y roles, activar o suspender cuentas.

**Productos:** consultar, aprobar, rechazar indicando motivo, suspender y revisar estados.

**Categorías:** crear, editar, activar, desactivar y consultar productos asociados.

**Solicitudes:** consultar solicitudes y sus estados, sin intervenir en acuerdos comerciales.

**Reportes:** consultar cantidades básicas de usuarios, productos y solicitudes.

**Dashboard:** resumen general de la actividad.

Se conservará un registro sencillo de las operaciones administrativas importantes.

# 7. Modelo de datos inicial

La base de datos se construirá únicamente con las entidades necesarias para las funcionalidades aprobadas.

Entidades iniciales:

1. Usuario.
2. PerfilProductor.
3. Categoría.
4. Producto.
5. ImagenProducto.
6. Solicitud.
7. Reseña.

Las relaciones y restricciones deberán garantizar integridad referencial.

Los roles múltiples deberán representarse correctamente, evitando limitar una cuenta a un único rol funcional.

No se crearán tablas para favoritos, pagos, envíos, notificaciones avanzadas o funcionalidades futuras.

Las entidades de auditoría adicionales solo se incorporarán si son necesarias para registrar las acciones administrativas aprobadas.

# 8. Reglas de negocio esenciales

1. El correo de cada cuenta será único.
2. Las contraseñas nunca se almacenarán en texto plano.
3. El administrador no podrá registrarse públicamente como administrador.
4. Un productor solo podrá modificar sus propios productos.
5. Todo producto nuevo deberá pasar por moderación.
6. Solo los productos aprobados y disponibles aparecerán en el catálogo.
7. El precio deberá ser mayor que cero.
8. La cantidad disponible no podrá ser negativa.
9. Los productos agotados no aparecerán como disponibles.
10. Las solicitudes deberán pertenecer a usuarios y productos existentes.
11. Los compradores solo podrán consultar sus solicitudes.
12. Los productores solo podrán consultar solicitudes relacionadas con sus productos.
13. Las acciones administrativas deberán comprobar permisos.
14. Las operaciones deberán preservar la integridad de los datos.

# 9. Seguridad

Se implementará:

- Spring Security.
- Hash seguro de contraseñas.
- Control de acceso por roles.
- Validaciones en servidor.
- Protección de operaciones por propiedad.
- Consultas mediante JPA.
- Protección de sesiones.
- Validación de archivos.
- Variables de entorno para secretos.
- HTTPS en producción.
- Manejo controlado de errores.

No se implementarán sistemas avanzados de seguridad que no sean necesarios para el alcance inicial.

# 10. Imágenes

Cloudinary será el servicio de almacenamiento de fotografías.

Se deberá:

- Validar formato y tamaño.
- Almacenar las referencias de las imágenes en MySQL.
- Evitar almacenar archivos directamente en la base de datos.
- Controlar la asociación de cada imagen con su producto.
- Gestionar correctamente la eliminación o sustitución de fotografías.

# 11. Interfaz

El diseño deberá ser:

- Moderno.
- Limpio.
- Adaptable.
- Fácil de utilizar.
- Consistente entre módulos.

Se utilizarán componentes sencillos y reutilizables cuando realmente se necesiten.

No se diseñarán pantallas que no correspondan a funcionalidades implementadas.

# 12. Arquitectura del código

Se utilizará MVC con separación de responsabilidades.

La organización podrá incluir:

- Controllers.
- Services.
- Repositories.
- Entities.
- DTOs, cuando sean necesarios.
- Config.
- Validations, cuando corresponda.
- Templates.
- Static.

No es obligatorio crear todos los paquetes o clases desde el principio.

Cada componente se incorporará cuando una funcionalidad lo requiera.

No se crearán interfaces, implementaciones, abstracciones o patrones adicionales sin justificación técnica.

# 13. Pruebas

Se probarán los flujos esenciales:

- Registro e inicio de sesión.
- Permisos de roles.
- Creación y edición de productos.
- Moderación de productos.
- Carga de fotografías.
- Búsqueda y filtros.
- Envío de solicitudes.
- Gestión de solicitudes.
- Reseñas básicas.
- Gestión administrativa.

También se probarán validaciones, errores y accesos no autorizados.

# 14. Desarrollo por etapas

**Etapa 1. Configuración**
- Preparar el proyecto Spring Boot.
- Configurar Thymeleaf.
- Conectar MySQL.
- Preparar la estructura MVC.

**Etapa 2. Usuarios**
- Registro.
- Autenticación.
- Roles.
- Perfiles.

**Etapa 3. Productos**
- Categorías.
- Publicaciones.
- Fotografías.
- Moderación.

**Etapa 4. Catálogo**
- Listado.
- Búsqueda.
- Filtros.
- Detalles.

**Etapa 5. Solicitudes y reseñas**
- Envío.
- Consulta.
- Gestión de estados.
- Reseñas básicas.

**Etapa 6. Administración**
- Usuarios.
- Productos.
- Categorías.
- Solicitudes.
- Estadísticas básicas.

**Etapa 7. Entrega**
- Pruebas.
- Correcciones.
- Configuración de Railway.
- Documentación.

Las etapas podrán ajustarse según las dependencias reales del desarrollo.

# 15. Funcionalidades futuras

No forman parte del MVP:

- Pagos en línea.
- Logística propia.
- Seguimiento GPS.
- Chat en tiempo real.
- Aplicación móvil.
- Recomendaciones inteligentes.
- Inteligencia artificial.
- Analítica avanzada.
- Notificaciones avanzadas.
- Favoritos.
- Integraciones comerciales adicionales.

Estas funcionalidades se evaluarán cuando exista una necesidad real.

# 16. Criterios de aceptación

Agromarket estará listo para su primera entrega cuando:

- El proyecto se ejecute correctamente.
- MySQL almacene los datos de forma persistente.
- Los usuarios puedan registrarse y autenticarse.
- Los roles y permisos funcionen.
- Los productores puedan administrar sus productos.
- Las publicaciones requieran aprobación.
- El catálogo muestre los productos correspondientes.
- Los compradores puedan enviar solicitudes.
- Los productores puedan gestionarlas.
- Las reseñas básicas funcionen.
- El administrador pueda gestionar los módulos aprobados.
- Cloudinary almacene correctamente las fotografías.
- Los errores y validaciones estén controlados.
- La aplicación funcione en dispositivos móviles y computadores.
- Los flujos principales hayan sido probados.

# 17. Reglas para las IA de programación

Antes de desarrollar:

1. Leer este documento completo.
2. Inspeccionar el repositorio.
3. Revisar las tecnologías existentes.
4. Identificar qué funcionalidad se desarrollará.
5. Verificar si ya existe código que resuelva esa necesidad.

Durante el desarrollo:

1. Crear únicamente lo necesario.
2. Reutilizar código existente cuando corresponda.
3. Evitar duplicaciones.
4. No agregar dependencias innecesarias.
5. No inventar funcionalidades.
6. No dejar botones sin funcionamiento.
7. No utilizar datos simulados como sustitutos de persistencia real.
8. No declarar funcionalidades terminadas sin probarlas.

Al finalizar cada etapa, informar:

- Archivos creados.
- Archivos modificados.
- Funcionalidades implementadas.
- Pruebas ejecutadas.
- Errores encontrados.
- Pendientes reales.

**No avanzar a una funcionalidad nueva si existen errores críticos en la funcionalidad actual.**

---

# 18. Conclusión

Agromarket comenzará como una plataforma web sencilla para conectar productores agrícolas y compradores.

Su primera versión priorizará la publicación de productos, consulta del catálogo, solicitudes comerciales, reseñas básicas y administración.

La arquitectura permitirá ampliar el sistema gradualmente sin incorporar complejidad innecesaria desde el inicio.

**Agromarket: conectando el campo con nuevas oportunidades.**
