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

Os nomes das classes vazias `repository.Produto`, `repository.ProdutoTipo`, `service.Produto` e `service.ProdutoTipo` passaram a ter os sufixos `Repository` e `Service`, evitando conflito com os modelos. Não há rotas HTTP de produto nesta etapa.

## Verificação local

Com PostgreSQL local disponível e `.env.local` configurado, execute na raiz da API:

```sh
mvn package
java -cp target/test-classes:target/buildbase-api-0.1.0-SNAPSHOT.jar io.github.nataliafurlan.buildbase.ProdutoIntegrationCheck
```

A verificação é explícita (não roda no `mvn test`), recusa `PROD`, cria tabelas temporárias com o SQL versionado e desfaz a transação ao terminar. Não precisa aplicar o script no banco para executá-la. Confere CRUD, entradas inválidas, ausência de registros, código único e chave estrangeira.
