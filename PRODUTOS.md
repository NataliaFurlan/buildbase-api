# Produto e tipo de produto

Os repositories usam JDBC e recebem uma `java.sql.Connection`. O chamador controla a transação e o fechamento da conexão; statements e resultados são fechados pelo repository. Erros de banco são propagados como `SQLException`.

Antes do primeiro uso, aplique explicitamente `scripts/sql/001_produtos.sql` no banco desejado. O script cria as tabelas em uma transação e deve ser executado apenas uma vez. O build e o início da API não executam esse SQL.

Exemplo, após configurar a conexão:

```java
var banco = ConfiguracaoBanco.carregar().criarConexao();
try (var conexao = java.sql.DriverManager.getConnection(
        banco.getStr_conexao(), banco.getUser(), banco.getSenha())) {
    var tipos = new ProdutoTipoService(new ProdutoTipoRepository(conexao));
    var produtos = new ProdutoService(new ProdutoRepository(conexao));
    var tipo = tipos.cadastrar(new ProdutoTipo("Material", "S"));
    var produto = produtos.cadastrar(new Produto(
            "Cimento", "Saco 50 kg", tipo.getIdProdutoTipo(), "SC", 35.50, 20, "CIM-01"));
}
```

As classes do exemplo estão nos pacotes `config`, `model`, `repository` e `service` de `io.github.nataliafurlan.buildbase`.

Ambos os services oferecem `cadastrar`, `buscarPorId`, `listar`, `atualizar` e `excluir`. A consulta individual retorna `Optional`; atualização e exclusão retornam `false` quando o registro não existe. O cadastro retorna o modelo com o identificador gerado. Tipo usa `S` ou `N` para ativo. Produto exige nome, tipo, unidade e código, além de preço e custo finitos e não negativos. Descrição é opcional. Código é único e o banco impede excluir tipos usados por produtos.

Os nomes das classes vazias `repository.Produto`, `repository.ProdutoTipo`, `service.Produto` e `service.ProdutoTipo` passaram a ter os sufixos `Repository` e `Service`, evitando conflito com os modelos. As rotas HTTP abaixo usam estes services.

## Verificação local

Com PostgreSQL local disponível e `.env.local` configurado, execute na raiz da API:

```sh
mvn package
java -cp target/test-classes:target/buildbase-api-0.1.0-SNAPSHOT.jar io.github.nataliafurlan.buildbase.ProdutoIntegrationCheck
```

A verificação é explícita (não roda no `mvn test`), recusa `PROD`, cria tabelas temporárias com o SQL versionado e desfaz a transação ao terminar. Não precisa aplicar o script no banco para executá-la. Confere CRUD, entradas inválidas, ausência de registros, código único e chave estrangeira.

## Rotas HTTP

As coleções são `/produtos` e `/produto-tipos`:

| Método | Caminho | Resultado |
| --- | --- | --- |
| GET | coleção | 200, lista JSON |
| POST | coleção | 201, registro criado e cabeçalho Location |
| GET | coleção/{id} | 200, registro JSON |
| PUT | coleção/{id} | 204, substitui os campos editáveis |
| DELETE | coleção/{id} | 204, exclui o registro |

POST e PUT exigem `Content-Type: application/json`. Os campos usam camelCase.
Exemplo de tipo: `{"nome":"Material","ativo":"S"}`.
Exemplo de produto: `{"nome":"Cimento","descricao":"Saco 50 kg","idProdutoTipo":1,"unidade":"SC","preco":35.5,"custo":20,"codigo":"CIM-01"}`.
Descrição é opcional; os demais campos do exemplo são obrigatórios.
No POST, omita o ID do próprio registro; no PUT, o ID vem da URL e, se enviado também no corpo, deve coincidir.

Erros retornam JSON com `erro`: 400 para dados inválidos, 404 para registro/rota ausente,
405 para método não permitido (com Allow), 409 para duplicidade ou conflito de vínculo,
413 para corpo maior que 64 KiB, 415 para Content-Type incompatível e 500 para falha interna.
Cada requisição abre e fecha sua conexão; detalhes do banco não são enviados na resposta.
O script SQL continua exigindo aplicação explícita. `/health` continua disponível sem conexão ao banco.

Para verificar as rotas em LOCAL, após `mvn package`:

```sh
java -cp target/test-classes:target/buildbase-api-0.1.0-SNAPSHOT.jar io.github.nataliafurlan.buildbase.RotasIntegrationCheck
```

Esta verificação explícita inicia HTTP em porta aleatória local, usa tabelas temporárias e rollback,
e cobre CRUD dos dois recursos, validações, conflitos e registros ausentes. Não roda automaticamente no `mvn test`.
