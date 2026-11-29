# Ambientes do Buildbase

## Local: desenvolvimento e testes no Mac

- PostgreSQL 18 via Homebrew, iniciado no login.
- Host: 127.0.0.1
- Porta: 5432
- Banco: buildbase_local
- Usuário: buildbase_app (dono deste banco, sem privilégios de superusuário).
- Senha: consulte BUILDBASE_DB_PASSWORD no arquivo .env.local, na raiz do projeto. Ele é privado (600) e ignorado pelo Git.
- DBeaver: crie uma conexão PostgreSQL chamada Buildbase LOCAL - Mac, sem túnel SSH, usando esses dados.
- O banco está inicialmente vazio: as tabelas de produto serão criadas por você.

Comandos de serviço no Mac:

```bash
brew services start postgresql@18
brew services stop postgresql@18
brew services info postgresql@18
```

Ferramentas SQL: /opt/homebrew/opt/postgresql@18/bin/psql.

## Lenovo: ambiente chamado de produção neste projeto

- Servidor SSH: nati@192.168.18.73:22
- Banco a partir do Lenovo: 127.0.0.1:5432, database buildbase, usuário buildbase_app.
- API: http://192.168.18.73:8080/health
- O DBeaver no Mac usa o túnel SSH para esse banco, conforme configurado anteriormente.
- O banco local é separado; nenhuma tabela ou dado do Lenovo foi copiado ou alterado nesta configuração.

## Código e publicação

O enum config.Ambiente usa BUILDBASE_ENV=LOCAL (padrão) ou PROD. Valores inválidos interrompem a inicialização. O Main mostra o ambiente no log.

ConfiguracaoBanco.carregar() lê automaticamente .env.local apenas em LOCAL, a partir do diretório de execução. O arquivo aceita pares simples CHAVE=valor (formato Properties, sem export e sem aspas envolvendo os valores). Variáveis de ambiente têm prioridade. Em PROD, o arquivo local é ignorado e a senha deve vir do ambiente do serviço. Defaults: host 127.0.0.1, porta 5432 e usuário buildbase_app nos dois ambientes; banco buildbase_local em LOCAL e buildbase em PROD.

Uso no futuro repository:

```java
DatabaseConnection banco = ConfiguracaoBanco.carregar().criarConexao();
banco.conect();
```

O construtor antigo permanece disponível. O /health não conecta ao banco e não exige sua senha. O deploy escreve BUILDBASE_ENV=PROD na release; não altera o código-fonte. Para aplicar ao Lenovo, execute o deploy. No Android Studio, use a raiz do projeto como Working directory para encontrar .env.local.

Para disponibilizar as variáveis no terminal do Mac, antes de executar a aplicação:

```bash
set -a
source .env.local
set +a
```

No Android Studio, você também pode configurar as variáveis na configuração de execução (Environment variables); elas têm prioridade sobre .env.local. Não versione senhas nos arquivos da IDE.

No Lenovo, as variáveis serão configuradas em /etc/buildbase-api.env, com as credenciais próprias do servidor. Não copie .env.local para lá. O deploy atual envia apenas o JAR e o script de ativação, sem o arquivo local e sem executar SQL.

Mantenha os scripts SQL de alteração do esquema versionados e teste primeiro no banco local. Publicar o JAR não atualiza o esquema: a aplicação das mudanças no banco do Lenovo será um passo separado e explícito.
