# Métodos SQL da conexão

`DatabaseConnection` aceita `String` ou `StringBuilder` (via `CharSequence`) e `List<?>`, incluindo `ArrayList<Object>`. Os valores são associados aos `?` na ordem da lista usando `setObject`. Não coloque aspas em volta dos `?` e não concatene valores ou filtros recebidos do usuário ao SQL. Para SQL sem parâmetros, use `List.of()`; para valores nulos, use uma lista que aceite `null`, como `ArrayList`.

- `insert(sql, valores)`: insere exatamente um registro e retorna a primeira chave gerada como `long`. Use INSERT sem RETURNING, com chave numérica gerada pelo banco. Para INSERT RETURNING, use `query`.
- `update(sql, valores)`: executa UPDATE ou DELETE e retorna a quantidade de linhas afetadas.
- `execute(sql, valores)`: executa SQL genérico, como DDL. Retorna o booleano JDBC: true indica resultado tabular; false indica contagem ou ausência de resultado. Para consumir resultados, use `query`.
- `query(sql, valores)`: retorna `CachedRowSet`, compatível com `ResultSet`, posicionado antes da primeira linha. Carrega todo o resultado em memória e fecha o statement; o chamador fecha o rowset com try-with-resources. Use filtros/paginação para consultas grandes.

Os métodos novos propagam `SQLException`, fecham seus statements e não abrem/fecham a conexão, nem executam commit/rollback. Quem fornece a conexão controla sua duração e transação. A API antiga continua disponível; os repositories atuais ainda não foram migrados.

Exemplo usando uma conexão JDBC já aberta, recebida por parâmetro:

```java
var banco = ConfiguracaoBanco.carregar().criarConexao();
banco.setC(conexao);

var sql = new StringBuilder();
sql.append("INSERT INTO produto_tipo (nome, ativo) VALUES (?, ?)");
var valores = new ArrayList<Object>();
valores.add("Material");
valores.add("S");
long id = banco.insert(sql, valores);

try (var resultado = banco.query(
        new StringBuilder("SELECT nome FROM produto_tipo WHERE id_produto_tipo = ?"),
        List.of(id))) {
    if (resultado.next()) {
        String nome = resultado.getString("nome");
    }
}

int alterados = banco.update(
        new StringBuilder("UPDATE produto_tipo SET nome = ? WHERE id_produto_tipo = ?"),
        List.of("Materiais", id));
```

Imports: `java.util.ArrayList`, `java.util.List` e `io.github.nataliafurlan.buildbase.config.ConfiguracaoBanco`.
