# Deploy no Lenovo Server

Destino: `nati@192.168.18.73`. Execute os comandos abaixo no Mac, na pasta do projeto.

## Primeira instalação

O Lenovo precisa ter Java 21 ou superior, curl e systemd. Para instalar os requisitos no Ubuntu, se necessário, execute no Lenovo:

```bash
sudo apt update
sudo apt install openjdk-21-jre-headless curl
```

No Mac:

```bash
./scripts/deploy.sh --setup
./scripts/deploy.sh
```

O SSH pede a senha de nati. O sudo também pode pedir a senha de nati. Não coloque senhas nos scripts.

Nas próximas publicações, execute somente `./scripts/deploy.sh`.

Abra http://192.168.18.73:8080/health em um dispositivo da mesma rede. A resposta deve ser `{"status":"UP"}`. Se funcionar no servidor mas não no navegador do Mac, confira o firewall e a rede; o script não altera regras de firewall.

## Funcionamento

O script executa `mvn clean verify`, copia o JAR com dependências, confere SHA-256, troca a release ativa e reinicia o serviço. Confirma status HTTP, corpo, identificador da release e estado do serviço. Em falha de ativação, tenta restaurar a release anterior (ou para o serviço na primeira publicação). As releases ficam em `/opt/buildbase-api/releases`; não há exclusão automática. Uma queda de energia ou SIGKILL durante a publicação pode exigir intervenção manual. O rollback é da aplicação e não reverte alterações de banco.

O serviço inicia junto com o Lenovo. Usa a conta nati e porta 8080. O setup deve ser usado apenas neste servidor/usuário; ele instala a unidade `buildbase-api.service`. A verificação do deploy assume a porta 8080.

Configuração: `/etc/buildbase-api.env`, editável com `sudoedit`. A rota health indica apenas que o HTTP está funcionando; ainda não testa o PostgreSQL. Nenhuma senha de banco é necessária nesta etapa. O antigo teste de banco do Main foi substituído pela inicialização HTTP; DatabaseConnection foi preservada.

## Diagnóstico no Lenovo

```bash
sudo systemctl status buildbase-api
sudo journalctl -u buildbase-api -n 100 --no-pager
curl -i http://127.0.0.1:8080/health
```

## Teste local no Mac

```bash
mvn clean verify
java -jar target/buildbase-api-0.1.0-SNAPSHOT.jar
```

Abra http://localhost:8080/health. Encerre com Ctrl+C.

A configuração do DBeaver não cria um túnel para o Java. Quando implementarmos a persistência no Lenovo, o banco será acessado em `127.0.0.1:5432`.

## Senhas e indicadores

O deploy mostra etapas destacadas e mensagens `[OK]`/`[ERRO]`, inclusive após compilar, enviar e validar a versão. Sem terminal interativo ou com `NO_COLOR=1`, não usa cores.

Uma única conexão SSH é reutilizada durante cada execução: a senha SSH deixa de ser solicitada em cada cópia/comando. O sudo do Lenovo continua separado e pode pedir senha na ativação.

Para deixar de digitar a senha SSH, configure uma chave dedicada uma vez no Mac:

```bash
./scripts/deploy.sh --configure-ssh
```

O assistente cria `~/.ssh/buildbase_lenovo_ed25519` sem sobrescrever uma chave existente, registra apenas a chave pública no Lenovo, carrega a chave no agente e, no Mac, guarda sua frase secreta no Chaves (Keychain). Escolha uma frase secreta ao criar a chave. A senha do usuário do servidor não é gravada em arquivo. A configuração exige interação e não é executada automaticamente pelo deploy.

Em uma nova sessão, se o agente não tiver a chave carregada, execute:

```bash
ssh-add --apple-use-keychain ~/.ssh/buildbase_lenovo_ed25519
```

O script usa essa chave automaticamente quando o arquivo existe. O sudo permanece com a autenticação atual: configurar a chave SSH não elimina a senha do sudo. Nenhuma permissão sudo foi ampliada.
