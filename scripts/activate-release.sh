#!/usr/bin/env bash
set -euo pipefail
release=${1:?Informe a release}
[[ "$release" =~ ^[0-9]{8}T[0-9]{6}Z-[0-9a-f]+$ ]] || exit 1
cd /opt/buildbase-api
exec 9>.deploy.lock
flock -n 9 || { echo 'Outro deploy está em andamento.' >&2; exit 1; }
[[ -f "releases/$release/app.jar" ]] || exit 1
previous=$(readlink current || true)
[[ "$previous" != "releases/$release" ]] || { echo 'Release já ativa.'; exit 1; }
switch_to() {
    ln -s "$1" .current-next
    mv -Tf .current-next current
}
rollback() {
    trap - ERR INT TERM
    echo '[ROLLBACK] Deploy falhou. Restaurando a versão anterior.' >&2
    if [[ -n "$previous" ]]; then
        switch_to "$previous"
        sudo systemctl restart buildbase-api || true
    else
        sudo systemctl stop buildbase-api || true
        rm -f current
    fi
    sudo journalctl -u buildbase-api -n 30 --no-pager || true
    exit 1
}
# Solicita sudo antes de trocar a versão em execução.
printf '\n[ATIVAÇÃO] Autorizando reinício do serviço (sudo do Lenovo)...\n'
sudo -v
trap rollback ERR INT TERM
switch_to "releases/$release"
sudo systemctl restart buildbase-api
printf '\n[HEALTH] Aguardando a API responder com a versão publicada...\n'
healthy=false
for ((attempt=0; attempt<20; attempt++)); do
    if curl --silent --show-error --fail --max-time 2 \
        -D "/tmp/buildbase-health-$release.headers" \
        http://127.0.0.1:8080/health > "/tmp/buildbase-health-$release.body" \
        && grep -Fqi "X-buildbase-release: $release" "/tmp/buildbase-health-$release.headers" \
        && grep -Fq '"status":"UP"' "/tmp/buildbase-health-$release.body" \
        && systemctl is-active --quiet buildbase-api; then
        healthy=true
        break
    fi
    sleep 1
done
rm -f "/tmp/buildbase-health-$release.headers" "/tmp/buildbase-health-$release.body"
[[ "$healthy" == true ]] || rollback
trap - ERR INT TERM
printf 'Deploy confirmado: %s\n' "$release"
