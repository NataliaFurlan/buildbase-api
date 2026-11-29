#!/usr/bin/env bash
set -euo pipefail
[[ $EUID -eq 0 ]] || { echo 'Execute com sudo.' >&2; exit 1; }
id nati >/dev/null
command -v curl >/dev/null || { echo 'Instale curl no Lenovo antes de continuar.' >&2; exit 1; }
command -v java >/dev/null || { echo 'Instale Java 21 no Lenovo antes de continuar.' >&2; exit 1; }
java_major=$(java -version 2>&1 | awk -F '"' '/version/ {split($2,v,"."); print v[1]; exit}')
[[ "$java_major" =~ ^[0-9]+$ ]] && (( java_major >= 21 )) || { echo 'Java 21 ou superior necessário.' >&2; exit 1; }
install -d -o nati -g "$(id -gn nati)" /opt/buildbase-api /opt/buildbase-api/releases
if [[ ! -f /etc/buildbase-api.env ]]; then
    printf 'BUILDBASE_HTTP_HOST=0.0.0.0\nBUILDBASE_HTTP_PORT=8080\n' > /etc/buildbase-api.env
    chmod 600 /etc/buildbase-api.env
fi
java_bin=$(command -v java)
cat > /etc/systemd/system/buildbase-api.service <<UNIT
[Unit]
Description=Buildbase API
After=network.target

[Service]
Type=simple
User=nati
WorkingDirectory=/opt/buildbase-api/current
EnvironmentFile=/etc/buildbase-api.env
EnvironmentFile=/opt/buildbase-api/current/release.env
ExecStart=$java_bin -jar /opt/buildbase-api/current/app.jar
Restart=on-failure
RestartSec=3
TimeoutStopSec=15
NoNewPrivileges=true
PrivateTmp=true
UMask=0027

[Install]
WantedBy=multi-user.target
UNIT
systemctl daemon-reload
systemctl enable buildbase-api
printf 'Serviço configurado. Execute agora ./scripts/deploy.sh\n'
