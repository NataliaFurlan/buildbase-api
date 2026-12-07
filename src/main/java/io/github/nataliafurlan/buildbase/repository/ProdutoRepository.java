package io.github.nataliafurlan.buildbase.repository;

import io.github.nataliafurlan.buildbase.model.Produto;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Usa a conexão recebida; quem a fornece controla fechamento e transações. */
public class ProdutoRepository {
    private final Connection conexao;

    public ProdutoRepository(Connection conexao) {
        this.conexao = Objects.requireNonNull(conexao, "Conexão obrigatória.");
    }

    public Produto inserir(Produto entidade) throws SQLException {
        String sql = "INSERT INTO produto (nome, descricao, id_produto_tipo, unidade, preco, custo, codigo) VALUES (?, ?, ?, ?, ?, ?, ?) RETURNING id_produto";
        try (PreparedStatement statement = conexao.prepareStatement(sql)) {
            preencher(statement, entidade);
            try (ResultSet resultado = statement.executeQuery()) {
                if (!resultado.next()) throw new SQLException("Cadastro não retornou o identificador.");
                entidade.setIdProduto(resultado.getLong(1));
                return entidade;
            }
        }
    }

    public Optional<Produto> buscarPorId(long id) throws SQLException {
        try (PreparedStatement statement = conexao.prepareStatement("SELECT id_produto, nome, descricao, id_produto_tipo, unidade, preco, custo, codigo FROM produto WHERE id_produto = ?")) {
            statement.setLong(1, id);
            try (ResultSet resultado = statement.executeQuery()) {
                return resultado.next() ? Optional.of(mapear(resultado)) : Optional.empty();
            }
        }
    }

    public List<Produto> listar() throws SQLException {
        List<Produto> entidades = new ArrayList<>();
        try (PreparedStatement statement = conexao.prepareStatement("SELECT id_produto, nome, descricao, id_produto_tipo, unidade, preco, custo, codigo FROM produto ORDER BY id_produto");
                ResultSet resultado = statement.executeQuery()) {
            while (resultado.next()) entidades.add(mapear(resultado));
        }
        return entidades;
    }

    public boolean atualizar(Produto entidade) throws SQLException {
        try (PreparedStatement statement = conexao.prepareStatement("UPDATE produto SET nome = ?, descricao = ?, id_produto_tipo = ?, unidade = ?, preco = ?, custo = ?, codigo = ? WHERE id_produto = ?")) {
            preencher(statement, entidade);
            statement.setLong(8, entidade.getIdProduto());
            return statement.executeUpdate() == 1;
        }
    }

    public boolean excluir(long id) throws SQLException {
        try (PreparedStatement statement = conexao.prepareStatement("DELETE FROM produto WHERE id_produto = ?")) {
            statement.setLong(1, id);
            return statement.executeUpdate() == 1;
        }
    }

    private void preencher(PreparedStatement statement, Produto entidade) throws SQLException {
        statement.setString(1, entidade.getNome());
        statement.setString(2, entidade.getDescricao());
        statement.setLong(3, entidade.getIdProdutoTipo());
        statement.setString(4, entidade.getUnidade());
        statement.setDouble(5, entidade.getPreco());
        statement.setDouble(6, entidade.getCusto());
        statement.setString(7, entidade.getCodigo());
    }

    private Produto mapear(ResultSet resultado) throws SQLException {
        return new Produto(resultado.getLong("id_produto"), resultado.getString("nome"), resultado.getString("descricao"), resultado.getLong("id_produto_tipo"), resultado.getString("unidade"), resultado.getDouble("preco"), resultado.getDouble("custo"), resultado.getString("codigo"));
    }
}
