package io.github.nataliafurlan.buildbase.model;

public class Produto {

    private long idProduto;
    private String nome;
    private String descricao;
    private long idProdutoTipo;
    private String unidade;
    private double preco;
    private double custo;
    private String codigo;

    public Produto(long idProduto, String nome, String descricao, long idProdutoTipo, String unidade, double preco, double custo, String codigo) {
        this.idProduto = idProduto;
        this.nome = nome;
        this.descricao = descricao;
        this.idProdutoTipo = idProdutoTipo;
        this.unidade = unidade;
        this.preco = preco;
        this.custo = custo;
        this.codigo = codigo;
    }

    public Produto(String nome, String descricao, long idProdutoTipo, String unidade, double preco, double custo, String codigo) {
        this.nome = nome;
        this.descricao = descricao;
        this.idProdutoTipo = idProdutoTipo;
        this.unidade = unidade;
        this.preco = preco;
        this.custo = custo;
        this.codigo = codigo;
    }

    public long getIdProduto() {
        return idProduto;
    }

    public void setIdProduto(long idProduto) {
        this.idProduto = idProduto;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public long getIdProdutoTipo() {
        return idProdutoTipo;
    }

    public void setIdProdutoTipo(long idProdutoTipo) {
        this.idProdutoTipo = idProdutoTipo;
    }

    public String getUnidade() {
        return unidade;
    }

    public void setUnidade(String unidade) {
        this.unidade = unidade;
    }

    public double getPreco() {
        return preco;
    }

    public void setPreco(double preco) {
        this.preco = preco;
    }

    public double getCusto() {
        return custo;
    }

    public void setCusto(double custo) {
        this.custo = custo;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

}
