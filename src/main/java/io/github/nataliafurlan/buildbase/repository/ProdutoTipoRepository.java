package io.github.nataliafurlan.buildbase.repository;

import io.github.nataliafurlan.buildbase.model.ProdutoTipo;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Usa a conexão recebida; quem a fornece controla fechamento e transações. */
public class ProdutoTipoRepository {
    private final Connection conexao;

    public ProdutoTipoRepository(Connection conexao) {
        this.conexao = Objects.requireNonNull(conexao, "Conexão obrigatória.");
    }

    public ProdutoTipo inserir(ProdutoTipo entidade) throws SQLException {
        String sql = "INSERT INTO produto_tipo (nome, ativo) VALUES (?, ?) RETURNING id_produto_tipo";
        try (PreparedStatement statement = conexao.prepareStatement(sql)) {
            preencher(statement, entidade);
            try (ResultSet resultado = statement.executeQuery()) {
                if (!resultado.next()) throw new SQLException("Cadastro não retornou o identificador.");
                entidade.setIdProdutoTipo(resultado.getLong(1));
                return entidade;
            }
        }
    }

    public Optional<ProdutoTipo> buscarPorId(long id) throws SQLException {
        try (PreparedStatement statement = conexao.prepareStatement("SELECT id_produto_tipo, nome, ativo FROM produto_tipo WHERE id_produto_tipo = ?")) {
            statement.setLong(1, id);
            try (ResultSet resultado = statement.executeQuery()) {
                return resultado.next() ? Optional.of(mapear(resultado)) : Optional.empty();
            }
        }
    }

    public List<ProdutoTipo> listar() throws SQLException {
        List<ProdutoTipo> entidades = new ArrayList<>();
        try (PreparedStatement statement = conexao.prepareStatement("SELECT id_produto_tipo, nome, ativo FROM produto_tipo ORDER BY id_produto_tipo");
                ResultSet resultado = statement.executeQuery()) {
            while (resultado.next()) entidades.add(mapear(resultado));
        }
        return entidades;
    }

    public boolean atualizar(ProdutoTipo entidade) throws SQLException {
        try (PreparedStatement statement = conexao.prepareStatement("UPDATE produto_tipo SET nome = ?, ativo = ? WHERE id_produto_tipo = ?")) {
            preencher(statement, entidade);
            statement.setLong(3, entidade.getIdProdutoTipo());
            return statement.executeUpdate() == 1;
        }
    }

    public boolean excluir(long id) throws SQLException {
        try (PreparedStatement statement = conexao.prepareStatement("DELETE FROM produto_tipo WHERE id_produto_tipo = ?")) {
            statement.setLong(1, id);
            return statement.executeUpdate() == 1;
        }
    }

    private void preencher(PreparedStatement statement, ProdutoTipo entidade) throws SQLException {
        statement.setString(1, entidade.getNome());
        statement.setString(2, entidade.getAtivo());
    }

    private ProdutoTipo mapear(ResultSet resultado) throws SQLException {
        return new ProdutoTipo(resultado.getLong("id_produto_tipo"), resultado.getString("nome"), resultado.getString("ativo"));
    }
}
