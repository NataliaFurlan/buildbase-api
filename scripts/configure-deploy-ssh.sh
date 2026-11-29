#!/usr/bin/env bash
set -euo pipefail
target=nati@192.168.18.73
identity="$HOME/.ssh/buildbase_lenovo_ed25519"
printf '\n=== CONFIGURAR CHAVE SSH DO DEPLOY (UMA VEZ) ===\n'
mkdir -p "$HOME/.ssh"
chmod 700 "$HOME/.ssh"
if [[ ! -f "$identity" ]]; then
    printf '\nCriaremos uma chave exclusiva. Escolha uma frase secreta para protegê-la.\n'
    ssh-keygen -t ed25519 -f "$identity" -C buildbase-deploy-lenovo
fi
[[ -f "$identity.pub" ]] || { echo 'Chave pública ausente; nenhuma chave foi sobrescrita.' >&2; exit 1; }
printf '\n[1/3] Registrando a chave PÚBLICA no Lenovo. Informe a senha SSH de nati.\n'
ssh -o ConnectTimeout=10 "$target" 'set -eu; umask 077; mkdir -p "$HOME/.ssh"; touch "$HOME/.ssh/authorized_keys"; key=$(cat); if ! grep -qxF -- "$key" "$HOME/.ssh/authorized_keys"; then printf "\n%s\n" "$key" >> "$HOME/.ssh/authorized_keys"; fi; chmod 700 "$HOME/.ssh"; chmod 600 "$HOME/.ssh/authorized_keys"' < "$identity.pub"
printf '\n[2/3] Carregando chave no agente SSH. Pode pedir a frase secreta da chave.\n'
if [[ "$(uname -s)" == Darwin ]]; then
    ssh-add --apple-use-keychain "$identity"
else
    ssh-add "$identity"
fi
printf '\n[3/3] Testando autenticação por chave, sem senha SSH...\n'
ssh -o ConnectTimeout=10 -o BatchMode=yes -o IdentitiesOnly=yes -i "$identity" "$target" 'echo "[OK] Autenticação por chave funcionando."'
printf '\n[OK] Configuração concluída. Execute ./scripts/deploy.sh\nO sudo do Lenovo ainda pode pedir a senha uma vez por publicação.\n'
