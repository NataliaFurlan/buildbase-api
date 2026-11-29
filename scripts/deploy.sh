#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
target=nati@192.168.18.73
stage="Inicialização"
blue='' green='' red='' reset=''
if [[ -t 1 && -z "${NO_COLOR:-}" ]]; then
    blue=$'\033[1;36m'; green=$'\033[1;32m'; red=$'\033[1;31m'; reset=$'\033[0m'
fi
banner() { printf '\n%s============================================================\n  %s\n============================================================%s\n' "$blue" "$1" "$reset"; }
ok() { printf '\n%s[OK] %s%s\n' "$green" "$1" "$reset"; }
fail() { printf '\n%s[ERRO] Etapa interrompida: %s. Confira a mensagem acima.%s\n' "$red" "$stage" "$reset" >&2; }
trap fail ERR
if [[ "${1:-}" == '--configure-ssh' ]]; then
    exec bash scripts/configure-deploy-ssh.sh
fi
[[ $# -eq 0 || ( $# -eq 1 && "$1" == '--setup' ) ]] || { echo 'Uso: ./scripts/deploy.sh [--setup|--configure-ssh]' >&2; exit 1; }
ssh_options=(-o ConnectTimeout=10)
identity="$HOME/.ssh/buildbase_lenovo_ed25519"
if [[ -f "$identity" ]]; then ssh_options+=(-i "$identity"); fi
# Uma conexão autenticada é reaproveitada por SSH e SCP neste deploy.
control_dir=$(mktemp -d /tmp/buildbase-ssh.XXXXXX)
ssh_options+=(-o ControlPath="$control_dir/socket" -o ControlMaster=auto -o ControlPersist=60)
cleanup() {
    ssh "${ssh_options[@]}" -O exit "$target" >/dev/null 2>&1 || true
    rm -rf "$control_dir"
}
trap cleanup EXIT
stage="Conexão SSH"
banner '1. CONECTANDO AO LENOVO — senha SSH de nati, se solicitada'
ssh "${ssh_options[@]}" -MNf "$target"
ok 'Conexão SSH estabelecida; será reutilizada nesta execução.' 
if [[ "${1:-}" == '--setup' ]]; then
    stage="Instalação inicial"
    banner '2. CONFIGURANDO SERVIÇO — sudo usa a senha de nati no Lenovo'
    scp "${ssh_options[@]}" scripts/setup-server.sh "$target:buildbase-setup.sh"
    ssh -t "${ssh_options[@]}" "$target" 'sudo bash "$HOME/buildbase-setup.sh"'
    ok 'Instalação inicial concluída. Agora execute ./scripts/deploy.sh'
    exit
fi
[[ $# -eq 0 ]] || { echo 'Uso: ./scripts/deploy.sh [--setup]' >&2; exit 1; }
for tool in java mvn ssh scp shasum; do
    command -v "$tool" >/dev/null || { echo "Comando ausente: $tool" >&2; exit 1; }
done
stage="Verificação do servidor"
banner '2. VERIFICANDO A INSTALAÇÃO NO SERVIDOR'
# Verifica a instalação antes de gastar tempo compilando.
ssh "${ssh_options[@]}" "$target" 'bash -s' <<'REMOTE'
set -eu
if [ ! -d /opt/buildbase-api/releases ] || [ ! -f /etc/systemd/system/buildbase-api.service ]; then
    echo 'A instalação inicial não foi concluída no Lenovo.' >&2
    echo 'No Mac, execute: ./scripts/deploy.sh --setup' >&2
    echo 'Depois que o setup terminar com sucesso: ./scripts/deploy.sh' >&2
    exit 1
fi
if [ ! -w /opt/buildbase-api/releases ]; then
    echo 'O usuário SSH não tem permissão de escrita em /opt/buildbase-api/releases.' >&2
    echo 'Execute novamente ./scripts/deploy.sh --setup no Mac.' >&2
    exit 1
fi
REMOTE
ok 'Servidor preparado para receber a aplicação.'
stage="Compilação"
banner '3. COMPILANDO O PROJETO E EXECUTANDO OS TESTES'
# Clean evita publicar um JAR antigo; verify inclui os testes existentes.
mvn --batch-mode clean verify
jar=target/buildbase-api-0.1.0-SNAPSHOT.jar
[[ -s "$jar" ]] || { echo 'JAR não encontrado.' >&2; exit 1; }
ok 'PROJETO COMPILADO — JAR executável gerado com sucesso.'
stage="Envio da versão"
banner '4. ENVIANDO A VERSÃO AO LENOVO'
digest=$(shasum -a 256 "$jar" | awk '{print $1}')
release="$(date -u +%Y%m%dT%H%M%SZ)-${digest:0:12}"
remote_dir="/opt/buildbase-api/releases/$release"
# mkdir falha se a release já existir, impedindo sobrescrita.
ssh "${ssh_options[@]}" "$target" "mkdir '$remote_dir'"
scp "${ssh_options[@]}" "$jar" "$target:$remote_dir/app.jar"
scp "${ssh_options[@]}" scripts/activate-release.sh "$target:$remote_dir/activate.sh"
ssh "${ssh_options[@]}" "$target" "cd '$remote_dir' && printf '%s  app.jar\n' '$digest' | sha256sum -c - && printf 'BUILDBASE_ENV=PROD\nBUILDBASE_RELEASE=%s\n' '$release' > release.env"
ok 'Arquivos enviados e integridade SHA-256 confirmada.'
stage="Ativação e health check"
banner '5. ATIVANDO A VERSÃO — sudo pode pedir a senha de nati'
ssh -t "${ssh_options[@]}" "$target" "bash '$remote_dir/activate.sh' '$release'"
ok 'DEPLOY CONCLUÍDO — versão ativa e /health verificado no Lenovo.'
printf '\nAPI publicada. Abra: http://192.168.18.73:8080/health\n'
