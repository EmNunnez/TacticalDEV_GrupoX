# TacticalDEV Visitas — Trazabilidad y verificación de visitas en terreno

**Asignatura:** DSY1105 Desarrollo de Aplicaciones Móviles · Evaluación Final Transversal (EFT)
**Caso:** TacticalDEV, CITT Plaza Oeste · **Versión:** 1.2.0

<p align="center"><img src="docs/logo.png" width="140" alt="Logo TacticalDEV"></p>

## 1. Nombre de la app
**TacticalDEV Visitas**. Lo componen:
- `AppTacticalDev_GrupoX/`: app Android (Kotlin + Jetpack Compose + Material 3, arquitectura MVVM).
- `ms-usuarios/`: microservicio Spring Boot de **usuarios** (puerto 8081).
- `ms-operaciones/`: microservicio Spring Boot de **operaciones** (puerto 8080).

Los dos microservicios usan MariaDB y están **desplegados en AWS EC2**.

**Problema:** hoy las visitas a vitrinas freezer y conservadoras se informan por WhatsApp, Excel o papel, y muchas nunca ocurrieron ("visitas fantasma").

**Solución:** la app reemplaza ese registro por uno digital y verificable. **La foto de evidencia y el GPS se capturan en el mismo instante:** la app verifica la distancia al punto de venta y el microservicio `ms-operaciones` la vuelve a verificar al recibir la visita.

## 2. Integrante
**Emilio Nuñez**: desarrollo completo del proyecto (app Android, 2 microservicios, despliegue en AWS, pruebas unitarias y firma del APK).

## 3. Funcionalidades

### 4 roles con privilegios diferenciados
| Rol | Qué puede hacer |
|---|---|
| **Cliente** (dueño del minimarket) | Pide equipo nuevo, reparación o retiro, con foto desde cámara o galería. Edita o cancela sus solicitudes pendientes y ve el historial de sus equipos |
| **Operario** (técnico, vendedor o transportista) | Registra la visita con **foto + GPS ligados**. Funciona **sin conexión** y sincroniza después |
| **Supervisor** | Asigna solicitudes al operario compatible, **valida o rechaza** visitas (las sospechosas se marcan en rojo) y programa revisiones |
| **Administrador** | Hace el CRUD de **usuarios y roles**, **puntos de venta** y **equipos** |

### Funciones comunes a todos los roles
- **Inicio de sesión** y **registro** de clientes.
- **Recuperación de contraseña:** se verifica la identidad con el correo y el teléfono registrados.
- **Mi perfil:** cambiar nombre y teléfono, cambiar contraseña y foto de perfil (cámara o galería).

### Flujo principal (CRUD app ↔ microservicios)
```
Cliente crea solicitud ......................... POST   /api/solicitudes
Supervisor la asigna ........................... PUT    /api/solicitudes/{id}/asignar
Operario: foto -> GPS en ese instante -> envía . POST   /api/visitas   (el servidor recalcula la distancia)
Supervisor aprueba o rechaza ................... PUT    /api/visitas/{id}/validar
Cliente cancela una solicitud pendiente ........ DELETE /api/solicitudes/{id}
Administrador crea/edita/elimina usuarios ...... POST/PUT/DELETE /api/usuarios
```

### Programación orientada a objetos
| Concepto | Dónde se aplica |
|---|---|
| **Herencia + polimorfismo** | `domain/PerfilRol`: clase base sellada con 4 subclases (`Cliente`, `Operario`, `Supervisor`, `Administrador`). Cada una sobrescribe sus permisos, su título y `puedeAtender()`. La interfaz y el `SupervisorViewModel` usan `PerfilRol` sin preguntar el tipo concreto |
| **Jerarquía de excepciones** | `util/Errores.kt`: `AppException` con `ApiException`, `SinConexionException` y `ErrorInesperadoException`. Cada una sobrescribe `reintentable` y `titulo`; el repositorio guarda la visita sin conexión solo si el error es reintentable |
| **Manejo de excepciones** | `safeCall` captura cada excepción específica con `try-catch` (`HttpException`, `IOException`, etc.) y la convierte en un mensaje claro para el usuario |
| **Clases selladas** | `EstadoSesion`, `ResultadoRegistro` y `Rutas` |

### Microservicios
| Microservicio | Puerto | Tablas propias | Qué hace |
|---|---|---|---|
| **ms-usuarios** | 8081 | `usuarios` | Login, registro, recuperar contraseña, perfil y CRUD de usuarios |
| **ms-operaciones** | 8080 | `puntos_venta`, `equipos`, `solicitudes`, `visitas` | Solicitudes, asignación, visitas con verificación GPS, puntos de venta y equipos |

Cada microservicio es dueño de sus tablas. Cuando `ms-operaciones` necesita un usuario (por ejemplo, para asignar una solicitud a un operario compatible), se lo pide a `ms-usuarios` por REST con `client/UsuarioClient.java`. La app usa dos interfaces Retrofit, una para cada microservicio (`ApiUsuarios` y `ApiOperaciones`).

### Almacenamiento local vs. externo
| Dato | Dónde | Por qué |
|---|---|---|
| Sesión del usuario | **DataStore** (local) | Para no pedir el login cada vez |
| Foto de perfil | **Archivo interno + DataStore** (local) | Es personal del teléfono y no se envía al servidor |
| Visitas sin señal | **Room** (local) | El operario trabaja en terreno sin conexión |
| Usuarios | **MariaDB en AWS**, tabla de `ms-usuarios` (externo) | Deben estar compartidos entre todos los roles |
| Locales, equipos, solicitudes y visitas | **MariaDB en AWS**, tablas de `ms-operaciones` (externo) | Deben estar compartidos entre todos los roles |

### Requisitos técnicos
- **Formularios:** cada campo tiene un ícono propio, ícono rojo de error, ícono verde de correcto y mensaje. Componente reutilizable `CampoValidado`; las reglas están en `Validaciones` y en los ViewModels, no en la UI.
- **Navegación:** `NavHost` + `sealed class Rutas`, con TopAppBar, NavigationDrawer (perfil y permisos del rol) y NavigationBar.
- **Gestión de estado desacoplada:** cada pantalla observa un `StateFlow` de su ViewModel.
- **Animaciones:** `AnimatedVisibility`, `animateColorAsState`, `animateContentSize`, transiciones entre pantallas y splash animado.
- **Recursos nativos:** cámara (`TakePicture` + `FileProvider`), galería (`GetContent`) y GPS (`FusedLocationProvider`), con detección de GPS falso.
- **API externa:** **Open-Meteo** vía Retrofit, separada de los microservicios propios.
- **Identidad visual propia:** logo, paleta "cadena de frío" y Material 3.

## 4. Endpoints utilizados

**Microservicios propios en AWS** (EC2 con IP elástica fija `52.71.145.213`):
- `ms-usuarios`: `http://52.71.145.213:8081`
- `ms-operaciones`: `http://52.71.145.213:8080`

| Microservicio | Recurso | Endpoints |
|---|---|---|
| ms-usuarios | Auth | `POST /api/auth/login` · `POST /api/auth/registro` · `POST /api/auth/recuperar` |
| ms-usuarios | Perfil | `PUT /api/usuarios/{id}/perfil` · `PUT /api/usuarios/{id}/password` |
| ms-usuarios | Usuarios | `GET /api/usuarios?rol=` · `GET/PUT/DELETE /api/usuarios/{id}` · `POST /api/usuarios` |
| ms-operaciones | Puntos de venta | `GET /api/puntos-venta?clienteId=` · `POST` · `GET/PUT/DELETE /api/puntos-venta/{id}` |
| ms-operaciones | Equipos | `GET /api/equipos?puntoVentaId=&enBodega=` · `POST` · `GET/PUT/DELETE /api/equipos/{id}` · `GET /api/equipos/{id}/historial` |
| ms-operaciones | Solicitudes | `GET /api/solicitudes?clienteId=&operarioId=&estado=` · `POST` · `GET/PUT/DELETE /api/solicitudes/{id}` · `PUT /api/solicitudes/{id}/asignar` |
| ms-operaciones | Visitas | `GET /api/visitas?operarioId=&estado=` · `POST` · `GET /api/visitas/{id}` · `PUT /api/visitas/{id}/validar` |

**API externa:**
`GET https://api.open-meteo.com/v1/forecast?latitude=..&longitude=..&current=temperature_2m,relative_humidity_2m,weather_code`

## 5. Instrucciones para ejecutar

### Microservicios (AWS)
Los dos microservicios ya están desplegados y **arrancan solos** al iniciar el laboratorio de AWS (servicios `ms-usuarios` y `ms-operaciones`). Los detalles de la instalación están en [docs/DESPLIEGUE_AWS.md](docs/DESPLIEGUE_AWS.md).

Para comprobar que responden:
- `http://52.71.145.213:8081/api/usuarios?rol=OPERARIO`
- `http://52.71.145.213:8080/api/equipos`

Para compilarlos localmente (Java 17), primero `ms-usuarios` y después `ms-operaciones`:
```bash
cd ms-usuarios    && mvn clean package   # -> target/ms-usuarios.jar     (puerto 8081)
cd ../ms-operaciones && mvn clean package   # -> target/ms-operaciones.jar  (puerto 8080)
```

### App Android
1. Abre `AppTacticalDev_GrupoX/` en Android Studio y espera el *Gradle Sync*.
2. Las URLs de los microservicios están en `gradle.properties`: `API_USUARIOS_URL=http://52.71.145.213:8081/` y `API_OPERACIONES_URL=http://52.71.145.213:8080/`.
3. Presiona **Run ▶**, o instala el APK firmado de la carpeta `apk/`.

Desde la terminal hay que usar Java 17: `export JAVA_HOME=$(/usr/libexec/java_home -v 17)`.

### Cuentas de prueba (datos ficticios)
| Rol | Correo | Contraseña | Teléfono (para recuperar) |
|---|---|---|---|
| Administrador | admin@tacticaldev.cl | Admin1234 | +56900000000 |
| Supervisor | supervisor@tacticaldev.cl | Super1234 | +56900000000 |
| Técnico | tecnico@tacticaldev.cl | Opera1234 | +56900000000 |
| Vendedor | vendedor@tacticaldev.cl | Opera1234 | +56900000000 |
| Transportista | transportista@tacticaldev.cl | Opera1234 | +56900000000 |
| Cliente | cliente@minimarket.cl | Cliente1234 | +56900000000 |

### Pruebas unitarias (cobertura ≥ 80 %)
```bash
cd AppTacticalDev_GrupoX
./gradlew testDebugUnitTest koverHtmlReportDebug koverVerifyDebug
# reporte: app/build/reports/kover/htmlDebug/index.html
```
- **Herramientas:** Kotest, MockK, kotlinx-coroutines-test y MockWebServer.
- **Qué cubren:** ViewModels, Repositories, el dominio (`PerfilRol`), las excepciones, las utilidades, la navegación, los modelos y las interfaces Retrofit.
- **Contrato con los microservicios:** `ContratoBackendTest` verifica cada endpoint contra el mismo JSON que devuelven los microservicios en AWS.
- **Resultado:** 165 pruebas, 0 fallas. Cobertura: **100 % líneas, 96 % ramas, 99,8 % instrucciones**.
- **Microservicios:** 90 pruebas con JUnit 5 y Mockito (`ms-usuarios`: 29, `ms-operaciones`: 61). Cubren todos los services (reglas de negocio), el cliente REST entre microservicios y el manejo global de errores.
  - Se corren con `mvn verify` en cada microservicio. **JaCoCo** genera `target/site/jacoco/index.html` y **falla el build si la lógica (`service`, `client`, `exception`) baja de 80 % de líneas**.
  - Resultado: `ms-usuarios` **98,9 % líneas / 92 % ramas**; `ms-operaciones` **98,6 % líneas / 96,6 % ramas** en la capa de lógica.
- **Regla de verificación:** `koverVerifyDebug` exige **≥ 80 % en líneas, ramas e instrucciones**.

Los reportes completos están en `docs/reportes/pruebas-unitarias/index.html`, `docs/reportes/cobertura-kover/index.html` (app) y `docs/reportes/cobertura-jacoco-ms-usuarios/index.html` y `docs/reportes/cobertura-jacoco-ms-operaciones/index.html` (microservicios). Se abren en el navegador.

## 6. APK firmado y ubicación del .jks
- **APK:** [`apk/app-release.apk`](apk/) (versión 1.2.0, firmado con esquema v2)
- **Llave:** `AppTacticalDev_GrupoX/keystore/tacticaldev-release.jks` (alias `tacticaldev`, a nombre de *CN=Emilio Nuñez, OU=DSY1105 Grupo X, O=Duoc UC*, válida hasta 2051)
- **Configuración:** `signingConfigs { create("release") }` en `AppTacticalDev_GrupoX/app/build.gradle.kts`
- **Contraseñas:** no están en el repositorio. Se leen desde `keystore.properties` (archivo local, en `.gitignore`; plantilla en `keystore.properties.example`) o desde las variables de entorno `TACTICALDEV_STORE_PASSWORD` y `TACTICALDEV_KEY_PASSWORD`. Si el docente las necesita, se entregan por AVA.

**Cómo generar el APK firmado (desde `AppTacticalDev_GrupoX/`, con Java 17):**
```bash
cp keystore.properties.example keystore.properties   # y escribir las 2 contraseñas
./gradlew assembleRelease
cp app/build/outputs/apk/release/app-release.apk ../apk/app-release.apk
```
En Android Studio: *Build > Generate Signed App Bundle / APK > APK*, elegir `keystore/tacticaldev-release.jks`, alias `tacticaldev`, variante `release`.

**Cómo se verifica:** `apksigner verify --print-certs apk/app-release.apk` → `Verified using v2 scheme: true` y el certificado `CN=Emilio Nuñez`.

## 7. Planificación y trabajo
Proyecto desarrollado de forma individual por **Emilio Nuñez**: todos los commits del repositorio son de su autoría.
- Historial de commits: https://github.com/EmNunnez/TacticalDEV_GrupoX/commits/main
- Tablero Trello (planificación): https://trello.com/b/fnzyI3Ju/tacticaldev-visitas-eft-dsy1105
- Issues del proyecto: https://github.com/EmNunnez/TacticalDEV_GrupoX/issues
- Repositorio GitHub: https://github.com/EmNunnez/TacticalDEV_GrupoX

## Estructura del repositorio
```
TacticalDEV_GrupoX/
├── AppTacticalDev_GrupoX/          # App Android (MVVM)
│   └── app/src/main/java/cl/duoc/tacticaldev/
│       ├── data/ (model, remote, local)   # DTOs, Retrofit, Room, DataStore
│       ├── domain/                        # PerfilRol + Permiso (POO: herencia y polimorfismo)
│       ├── repository/                    # acceso a datos (offline first)
│       ├── viewmodel/                     # lógica de presentación (StateFlow)
│       ├── ui/ (screens, components, navigation, theme)
│       └── util/                          # validaciones, errores, GPS, Haversine
├── ms-usuarios/                    # Microservicio de usuarios (8081): controller → service → repository → MariaDB
├── ms-operaciones/                 # Microservicio de operaciones (8080): controller → service → repository → MariaDB
├── apk/                            # APK release firmado
└── docs/                           # despliegue AWS, script de despliegue, reportes de pruebas y logo
```
