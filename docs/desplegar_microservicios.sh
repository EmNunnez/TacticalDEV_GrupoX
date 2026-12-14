#!/bin/bash
# Instala los 2 microservicios en la EC2 como servicios systemd.
# Uso (en la EC2, con ms-usuarios.jar y ms-operaciones.jar ya copiados a /home/ec2-user):
#   bash desplegar_microservicios.sh
# Reutiliza el usuario y la clave de la base de datos del servicio anterior "tacticaldev".
set -e

ANTIGUO=/etc/systemd/system/tacticaldev.service
if [ -f "$ANTIGUO" ]; then
  DB_ENV=$(grep '^Environment=' "$ANTIGUO")
else
  read -p "Usuario de la base de datos: " U; read -s -p "Clave de la base de datos: " P; echo
  DB_ENV="Environment=\"DB_USER=$U\"
Environment=\"DB_PASS=$P\""
fi

crear_servicio () {   # $1 = nombre, $2 = descripción, $3 = dependencia extra
sudo tee /etc/systemd/system/$1.service > /dev/null <<UNIT
[Unit]
Description=$2
After=network.target mariadb.service $3
Requires=mariadb.service

[Service]
User=ec2-user
$DB_ENV
ExecStart=/usr/bin/java -Xmx300m -jar /home/ec2-user/$1.jar
Restart=always
RestartSec=5

[Install]
WantedBy=multi-user.target
UNIT
}

crear_servicio ms-usuarios    "Microservicio de usuarios TacticalDEV (puerto 8081)" ""
crear_servicio ms-operaciones "Microservicio de operaciones TacticalDEV (puerto 8080)" "ms-usuarios.service"

# El backend antiguo (un solo servicio en el 8080) se apaga para liberar el puerto
if systemctl list-unit-files | grep -q '^tacticaldev.service'; then
  sudo systemctl disable --now tacticaldev || true
fi

sudo systemctl daemon-reload
sudo systemctl enable --now ms-usuarios
sleep 25
sudo systemctl enable --now ms-operaciones
sleep 25
systemctl --no-pager status ms-usuarios ms-operaciones | grep -E "●|Active"
echo "Prueba:  curl localhost:8081/api/usuarios?rol=ADMINISTRADOR   y   curl localhost:8080/api/equipos"
