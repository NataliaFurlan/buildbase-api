package io.github.nataliafurlan.buildbase.model;

public class ProdutoTipo {

    private long idProdutoTipo;
    private String nome;
    private String ativo;

    public ProdutoTipo(long idProdutoTipo, String nome, String ativo) {
        this.idProdutoTipo = idProdutoTipo;
        this.nome = nome;
        this.ativo = ativo;
    }

    public ProdutoTipo(String nome, String ativo) {
        this.nome = nome;
        this.ativo = ativo;
    }

    public long getIdProdutoTipo() {
        return this.idProdutoTipo;
    }

    public void setIdProdutoTipo(long idProdutoTipo) {
        this.idProdutoTipo = idProdutoTipo;
    }

    public String getNome() {
        return this.nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getAtivo() {
        return this.ativo;
    }

    public void setAtivo(String ativo) {
        this.ativo = ativo;
    }
}
