# Despliegue del backend en AWS (EC2)

Así quedó instalado el backend en la nube. Las secciones 1 a 7 describen la instalación original (un solo servicio, `tacticaldev-backend`). **La versión actual, con dos microservicios, está en la sección 8.**

| Elemento | Valor |
|---|---|
| Servicio | AWS EC2 (AWS Academy, región us-east-1) |
| Sistema operativo | Amazon Linux 2023 |
| IP pública fija (Elastic IP) | **52.71.145.213** |
| Java | Amazon Corretto 17 |
| Base de datos | MariaDB 10.5 (compatible con MySQL), en la misma instancia |
| Puertos | 8081 (ms-usuarios) y 8080 (ms-operaciones) |
| Arranque automático | Servicios `systemd` `ms-usuarios` y `ms-operaciones` (antes `tacticaldev`) |

## 1. Instalar Java 17 y MariaDB
```bash
sudo dnf install -y java-17-amazon-corretto-headless mariadb105-server
sudo systemctl enable --now mariadb
```

## 2. Crear el usuario de la base de datos
```bash
sudo mysql <<'SQL'
CREATE USER IF NOT EXISTS 'tactical'@'localhost' IDENTIFIED BY '<CLAVE>';
GRANT ALL PRIVILEGES ON *.* TO 'tactical'@'localhost';
FLUSH PRIVILEGES;
SQL
```
La base `tacticaldev` y sus tablas se crean solas al arrancar el backend (`createDatabaseIfNotExist` + `ddl-auto: update`). Los datos ficticios de prueba también se cargan solos.

## 3. Compilar y subir el .jar
En el PC, con Java 17:
```bash
cd tacticaldev-backend
mvn clean package
scp -i <llave>.pem target/tacticaldev-backend.jar ec2-user@52.71.145.213:~
```

## 4. Servicio systemd (arranca solo al encender la instancia)
```bash
sudo tee /etc/systemd/system/tacticaldev.service > /dev/null <<'UNIT'
[Unit]
Description=Backend TacticalDEV (Spring Boot)
After=network.target mariadb.service
Requires=mariadb.service

[Service]
User=ec2-user
Environment="DB_USER=tactical"
Environment="DB_PASS=<CLAVE>"
ExecStart=/usr/bin/java -Xmx400m -jar /home/ec2-user/tacticaldev-backend.jar
Restart=always
RestartSec=5

[Install]
WantedBy=multi-user.target
UNIT

sudo systemctl daemon-reload
sudo systemctl enable --now tacticaldev
sudo systemctl status tacticaldev       # Active: active (running)
sudo journalctl -u tacticaldev -f       # ver logs
```

## 5. Red
- **Security Group:** puertos **22** (SSH) y **8080** (backend) abiertos.
- **Elastic IP:** `52.71.145.213`, asociada a la instancia para que la IP no cambie al reiniciar el laboratorio.

## 6. Mostrar los datos de la base (defensa)
Se instaló el comando `bd` en `/usr/local/bin/bd`:

| Comando | Muestra |
|---|---|
| `bd resumen` | Cantidad de registros por tabla |
| `bd tablas` | Tablas de la base de datos |
| `bd usuarios` | Usuarios y roles (sin contraseñas) |
| `bd puntos` | Puntos de venta con GPS y radio |
| `bd equipos` | Equipos y su ubicación |
| `bd solicitudes` | Solicitudes con su estado |
| `bd visitas` | Visitas: GPS, distancia, verificación, temperatura y validación |
| `bd visitas 3` | Detalle de un registro por id |
| `bd estructura equipos` | Columnas de una tabla |

## 7. Entrar a la instancia desde cualquier PC
Consola de AWS → **EC2 → Instancias** → selecciona la instancia → **Conectar** → **EC2 Instance Connect** → **Conectar**.
No necesita la llave `.pem`.

## 8. Versión EFT: dos microservicios
Desde el EFT el backend se separó en **dos microservicios** que corren en la misma EC2 y usan la misma MariaDB. Cada uno es dueño de sus propias tablas:

| Microservicio | Puerto | Tablas | Servicio systemd |
|---|---|---|---|
| `ms-usuarios` | **8081** | `usuarios` | `ms-usuarios` |
| `ms-operaciones` | **8080** | `puntos_venta`, `equipos`, `solicitudes`, `visitas` | `ms-operaciones` |

`ms-operaciones` no lee la tabla `usuarios`. Cuando necesita los datos de un usuario (por ejemplo, para asignar una solicitud a un operario), se los pide a `ms-usuarios` por REST (`GET http://localhost:8081/api/usuarios/{id}`, clase `UsuarioClient`).

### Pasos para actualizar
1. **Security Group:** agrega una regla de entrada **TCP 8081** desde `0.0.0.0/0` (igual que la del 8080).
2. En el PC, con Java 17, compila los dos:
   ```bash
   cd ms-usuarios && mvn clean package && cd ..
   cd ms-operaciones && mvn clean package && cd ..
   ```
3. Copia los dos .jar y el script a la EC2:
   ```bash
   scp -i <llave>.pem ms-usuarios/target/ms-usuarios.jar ms-operaciones/target/ms-operaciones.jar docs/desplegar_microservicios.sh ec2-user@52.71.145.213:~
   ```
4. En la EC2:
   ```bash
   bash desplegar_microservicios.sh
   ```
   El script crea los servicios `ms-usuarios` y `ms-operaciones`, reutiliza la clave de la base del servicio antiguo y apaga el servicio `tacticaldev`.

Al arrancar, `ms-usuarios` cambia la columna `usuarios.rol` de ENUM a `VARCHAR(20)` para aceptar el rol `ADMINISTRADOR`, y crea la cuenta `admin@tacticaldev.cl / Admin1234` si no existe. Los datos que ya estaban no se pierden.

### Ver estado y logs
```bash
sudo systemctl status ms-usuarios ms-operaciones
sudo journalctl -u ms-usuarios -f
sudo journalctl -u ms-operaciones -f
```
