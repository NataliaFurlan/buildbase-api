package io.github.nataliafurlan.buildbase;

import io.github.nataliafurlan.buildbase.config.Ambiente;
import io.github.nataliafurlan.buildbase.config.ConfiguracaoBanco;
import io.github.nataliafurlan.buildbase.model.Produto;
import io.github.nataliafurlan.buildbase.model.ProdutoTipo;
import io.github.nataliafurlan.buildbase.repository.ProdutoRepository;
import io.github.nataliafurlan.buildbase.repository.ProdutoTipoRepository;
import io.github.nataliafurlan.buildbase.service.ProdutoService;
import io.github.nataliafurlan.buildbase.service.ProdutoTipoService;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.sql.SQLException;

/** Verificação explícita com PostgreSQL local e tabelas temporárias da sessão. */
public class ProdutoIntegrationCheck {
    public static void main(String[] args) throws Exception {
        var configuracao = ConfiguracaoBanco.carregar();
        if (configuracao.getAmbiente() != Ambiente.LOCAL) {
            throw new IllegalStateException("Execute somente em LOCAL.");
        }
        var banco = configuracao.criarConexao();
        try (var conexao = DriverManager.getConnection(banco.getStr_conexao(), banco.getUser(), banco.getSenha())) {
            conexao.setAutoCommit(false);
            try {
                String sql = Files.readString(Path.of(args.length == 0 ? "scripts/sql/001_produtos.sql" : args[0]))
                        .replace("BEGIN;", "").replace("COMMIT;", "")
                        .replace("CREATE TABLE", "CREATE TEMP TABLE");
                try (var statement = conexao.createStatement()) {
                    statement.execute(sql);
                    // Impede qualquer acesso às tabelas permanentes durante a verificação.
                    statement.execute("SET LOCAL search_path TO pg_temp");
                }
                var tipos = new ProdutoTipoService(new ProdutoTipoRepository(conexao));
                var produtos = new ProdutoService(new ProdutoRepository(conexao));
                check(tipos.listar().isEmpty() && produtos.listar().isEmpty());
                invalido(() -> tipos.cadastrar(new ProdutoTipo(" ", "S")));
                invalido(() -> tipos.cadastrar(new ProdutoTipo("Material", "X")));
                var tipo = tipos.cadastrar(new ProdutoTipo("Material", "S"));
                check(tipo.getIdProdutoTipo() > 0);
                tipo.setNome("Materiais");
                check(tipos.atualizar(tipo));
                check(tipos.buscarPorId(tipo.getIdProdutoTipo()).orElseThrow().getNome().equals("Materiais"));
                var produto = new Produto("Cimento d'água", null, tipo.getIdProdutoTipo(), "SC", 35.50, 20, "CIM-01");
                produto.setPreco(Double.NaN);
                invalido(() -> produtos.cadastrar(produto));
                produto.setPreco(-1);
                invalido(() -> produtos.cadastrar(produto));
                produto.setPreco(35.50);
                produtos.cadastrar(produto);
                check(produto.getIdProduto() > 0);
                check(produtos.buscarPorId(produto.getIdProduto()).orElseThrow().getNome().equals("Cimento d'água"));
                produto.setNome("Cimento atualizado");
                produto.setDescricao("Saco 50 kg");
                produto.setPreco(40);
                check(produtos.atualizar(produto));
                var lido = produtos.listar().getFirst();
                check(lido.getPreco() == 40 && lido.getDescricao().equals("Saco 50 kg"));
                var savepoint = conexao.setSavepoint();
                try {
                    tipos.excluir(tipo.getIdProdutoTipo());
                    throw new AssertionError("A chave estrangeira deveria impedir exclusão do tipo em uso.");
                } catch (SQLException esperado) {
                    check("23503".equals(esperado.getSQLState()));
                    conexao.rollback(savepoint);
                }
                savepoint = conexao.setSavepoint();
                try {
                    produtos.cadastrar(new Produto("Outro", "", tipo.getIdProdutoTipo(), "UN", 0, 0, "CIM-01"));
                    throw new AssertionError("O código duplicado deveria ser rejeitado.");
                } catch (SQLException esperado) {
                    check("23505".equals(esperado.getSQLState()));
                    conexao.rollback(savepoint);
                }
                check(produtos.excluir(produto.getIdProduto()));
                check(!produtos.excluir(produto.getIdProduto()));
                check(!produtos.atualizar(produto));
                check(produtos.buscarPorId(produto.getIdProduto()).isEmpty());
                check(tipos.excluir(tipo.getIdProdutoTipo()));
                check(!tipos.atualizar(tipo));
                check(!tipos.excluir(tipo.getIdProdutoTipo()));
                invalido(() -> produtos.buscarPorId(0));
                invalido(() -> produtos.cadastrar(null));
                System.out.println("OK: CRUD, validações, código único e chave estrangeira; dados temporários.");
            } finally {
                conexao.rollback();
            }
        }
    }

    private static void check(boolean condicao) {
        if (!condicao) throw new AssertionError("Verificação falhou.");
    }

    private static void invalido(Acao acao) throws Exception {
        try {
            acao.executar();
            throw new AssertionError("Esperava IllegalArgumentException.");
        } catch (IllegalArgumentException esperado) {
            // Validação rejeitou a entrada antes de consultar o banco.
        }
    }

    private interface Acao { void executar() throws Exception; }
}
