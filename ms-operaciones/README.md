# ms-operaciones (Spring Boot + MariaDB) · puerto 8080

Microservicio de **operaciones** de TacticalDEV. Es dueño de las tablas `puntos_venta`, `equipos`, `solicitudes` y `visitas`.
Para los datos de usuarios llama a **ms-usuarios** por REST (`client/UsuarioClient.java`, URL en `usuarios.url`).

## Estructura
```
src/main/java/cl/duoc/tacticaldev/
├── MsOperacionesApplication.java
├── client/       # UsuarioClient: llamadas REST a ms-usuarios
├── controller/   # PuntoVenta, Equipo, Solicitud y Visita
├── service/      # reglas de negocio + VerificacionService (GPS, Haversine)
├── repository/   # Spring Data JPA
├── model/        # entidades JPA y enums
├── dto/          # objetos de entrada/salida
├── exception/    # errores {"mensaje": "..."}
└── config/       # datos de prueba
```

## Endpoints
| Recurso | Endpoints |
|---|---|
| Puntos de venta | `GET/POST /api/puntos-venta` · `GET/PUT/DELETE /api/puntos-venta/{id}` |
| Equipos | `GET/POST /api/equipos` · `GET/PUT/DELETE /api/equipos/{id}` · `GET /api/equipos/{id}/historial` |
| Solicitudes | `GET/POST /api/solicitudes` · `GET/PUT/DELETE /api/solicitudes/{id}` · `PUT /api/solicitudes/{id}/asignar` |
| Visitas | `GET/POST /api/visitas` · `GET /api/visitas/{id}` · `PUT /api/visitas/{id}/validar` |

## Compilar y ejecutar (primero debe estar arriba ms-usuarios)
```bash
mvn clean package
DB_USER=tactical DB_PASS='***' USUARIOS_URL=http://localhost:8081 java -jar target/ms-operaciones.jar
```
