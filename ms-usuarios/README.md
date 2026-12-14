# ms-usuarios (Spring Boot + MariaDB) · puerto 8081

Microservicio de **usuarios** de TacticalDEV. Es dueño de la tabla `usuarios`.

## Estructura
```
src/main/java/cl/duoc/tacticaldev/
├── MsUsuariosApplication.java
├── controller/   # AuthController (/api/auth) y UsuarioController (/api/usuarios)
├── service/      # UsuarioService: login, registro, recuperar contraseña, perfil, CRUD
├── repository/   # UsuarioRepository (Spring Data JPA)
├── model/        # Usuario, Rol (4 roles), TipoOperario
├── dto/          # LoginRequest, UsuarioRequest/Response, PerfilRequest, CambioPasswordRequest, RecuperarPasswordRequest
├── exception/    # errores {"mensaje": "..."}
└── config/       # BCrypt, usuarios de prueba y migración de la columna rol
```

## Endpoints
| Método | Ruta | Qué hace |
|---|---|---|
| POST | `/api/auth/login` | Inicio de sesión |
| POST | `/api/auth/registro` | Registro (crea un CLIENTE) |
| POST | `/api/auth/recuperar` | Recuperar contraseña (correo + teléfono registrado) |
| GET | `/api/usuarios?rol=` | Listar (filtro opcional por rol) |
| GET/PUT/DELETE | `/api/usuarios/{id}` | Ver, editar y eliminar (Administrador) |
| POST | `/api/usuarios` | Crear (Administrador) |
| PUT | `/api/usuarios/{id}/perfil` | Cada usuario edita su nombre y teléfono |
| PUT | `/api/usuarios/{id}/password` | Cada usuario cambia su contraseña (indicando la actual) |

## Compilar y ejecutar
```bash
mvn clean package
DB_USER=tactical DB_PASS='***' java -jar target/ms-usuarios.jar
```

## Usuarios de prueba (ficticios)
admin@tacticaldev.cl / Admin1234 · supervisor@tacticaldev.cl / Super1234 · tecnico@tacticaldev.cl / Opera1234 · cliente@minimarket.cl / Cliente1234
