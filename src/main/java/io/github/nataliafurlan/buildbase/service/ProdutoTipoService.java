package io.github.nataliafurlan.buildbase.service;

import io.github.nataliafurlan.buildbase.model.ProdutoTipo;
import io.github.nataliafurlan.buildbase.repository.ProdutoTipoRepository;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class ProdutoTipoService {
    private final ProdutoTipoRepository repository;

    public ProdutoTipoService(ProdutoTipoRepository repository) {
        this.repository = Objects.requireNonNull(repository, "Repository obrigatório.");
    }

    public ProdutoTipo cadastrar(ProdutoTipo entidade) throws SQLException {
        validar(entidade);
        if (entidade.getIdProdutoTipo() != 0) {
            throw new IllegalArgumentException("Novo cadastro não deve possuir identificador.");
        }
        return repository.inserir(entidade);
    }

    public Optional<ProdutoTipo> buscarPorId(long id) throws SQLException {
        idValido(id);
        return repository.buscarPorId(id);
    }

    public List<ProdutoTipo> listar() throws SQLException {
        return repository.listar();
    }

    public boolean atualizar(ProdutoTipo entidade) throws SQLException {
        validar(entidade);
        idValido(entidade.getIdProdutoTipo());
        return repository.atualizar(entidade);
    }

    public boolean excluir(long id) throws SQLException {
        idValido(id);
        return repository.excluir(id);
    }

    private void validar(ProdutoTipo entidade) {
        if (entidade == null) throw new IllegalArgumentException("Cadastro obrigatório.");
        texto(entidade.getNome(), "Nome");
        if (!"S".equals(entidade.getAtivo()) && !"N".equals(entidade.getAtivo())) {
            throw new IllegalArgumentException("Ativo deve ser S ou N.");
        }
    }

    private void texto(String valor, String campo) {
        if (valor == null || valor.isBlank()) throw new IllegalArgumentException(campo + " obrigatório.");
    }

    private void idValido(long id) {
        if (id <= 0) throw new IllegalArgumentException("Identificador deve ser positivo.");
    }
}
