package io.github.nataliafurlan.buildbase.service;

import io.github.nataliafurlan.buildbase.model.Produto;
import io.github.nataliafurlan.buildbase.repository.ProdutoRepository;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class ProdutoService {
    private final ProdutoRepository repository;

    public ProdutoService(ProdutoRepository repository) {
        this.repository = Objects.requireNonNull(repository, "Repository obrigatório.");
    }

    public Produto cadastrar(Produto entidade) throws SQLException {
        validar(entidade);
        if (entidade.getIdProduto() != 0) {
            throw new IllegalArgumentException("Novo cadastro não deve possuir identificador.");
        }
        return repository.inserir(entidade);
    }

    public Optional<Produto> buscarPorId(long id) throws SQLException {
        idValido(id);
        return repository.buscarPorId(id);
    }

    public List<Produto> listar() throws SQLException {
        return repository.listar();
    }

    public boolean atualizar(Produto entidade) throws SQLException {
        validar(entidade);
        idValido(entidade.getIdProduto());
        return repository.atualizar(entidade);
    }

    public boolean excluir(long id) throws SQLException {
        idValido(id);
        return repository.excluir(id);
    }

    private void validar(Produto entidade) {
        if (entidade == null) throw new IllegalArgumentException("Cadastro obrigatório.");
        texto(entidade.getNome(), "Nome");
        idValido(entidade.getIdProdutoTipo());
        texto(entidade.getUnidade(), "Unidade");
        texto(entidade.getCodigo(), "Código");
        if (!Double.isFinite(entidade.getPreco()) || entidade.getPreco() < 0
                || !Double.isFinite(entidade.getCusto()) || entidade.getCusto() < 0) {
            throw new IllegalArgumentException("Preço e custo devem ser finitos e não negativos.");
        }
    }

    private void texto(String valor, String campo) {
        if (valor == null || valor.isBlank()) throw new IllegalArgumentException(campo + " obrigatório.");
    }

    private void idValido(long id) {
        if (id <= 0) throw new IllegalArgumentException("Identificador deve ser positivo.");
    }
}
