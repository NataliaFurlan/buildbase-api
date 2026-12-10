package io.github.nataliafurlan.buildbase.db;

import java.sql.*;
import java.util.List;
import java.util.Objects;
import javax.sql.rowset.CachedRowSet;
import javax.sql.rowset.RowSetProvider;

public class DatabaseConnection {

    private String local;
    private String user;
    private String senha;
    private Connection c;
    private Statement statment;
    private String str_conexao;
    private String driverjdbc;

    /** Usa uma conexão já aberta; o chamador controla seu fechamento e transação. */
    public DatabaseConnection(Connection conexao) {
        setC(Objects.requireNonNull(conexao, "Conexão obrigatória."));
    }

    public DatabaseConnection(String bd, String local, String porta, String banco, String user, String senha) {
        if (bd.equals("PostgreSql")) {
            setStr_conexao("jdbc:postgresql://" + local + ":" + porta + "/" + banco);
            setLocal(local);
            setSenha(senha);
            setUser(user);
            setDriverjdbc("org.postgresql.Driver");
        } else {
            if (bd.equals("MySql")) {
                setStr_conexao("jdbc:mysql://" + local + ":" + porta + "/" + banco);
                setLocal(local);
                setSenha(senha);
                setUser(user);
                setDriverjdbc("com.mysql.jdbc.Driver");
            }
        }
    }

    public void configUser(String user, String senha) {
        setUser(user);
        setSenha(senha);
    }

    public void configLocal(String banco) {
        setLocal(banco);
    }

    //Conexão com o Banco de Dados
    public void conect() {
        try {
            Class.forName(getDriverjdbc());
            setC(DriverManager.getConnection(getStr_conexao(), getUser(), getSenha()));
            setStatment(getC().createStatement());
        } catch (Exception e) {
            System.err.println(e);
            e.printStackTrace();
        }
    }

    public void disconect() {
        try {
            getC().close();
        } catch (SQLException ex) {
            System.err.println(ex);
            ex.printStackTrace();
        }
    }

    public ResultSet query(String query) {
        try {
            return getStatment().executeQuery(query);
        } catch (SQLException ex) {
            ex.printStackTrace();
            return null;
        }
    }

    /**
     * Insere um registro e retorna a primeira chave gerada pelo banco.
     */
    public long insert(CharSequence sql, List<?> valores) throws SQLException {
        try (PreparedStatement statement = preparar(sql, valores, Statement.RETURN_GENERATED_KEYS)) {
            if (statement.executeUpdate() != 1) {
                throw new SQLException("O insert deve afetar exatamente um registro.");
            }
            try (ResultSet resultado = statement.getGeneratedKeys()) {
                if (!resultado.next()) {
                    throw new SQLException("Insert não retornou o identificador.");
                }
                return resultado.getLong(1);
            }
        }
    }

    /**
     * Executa UPDATE ou DELETE e retorna a quantidade de registros afetados.
     */
    public int update(CharSequence sql, List<?> valores) throws SQLException {
        try (PreparedStatement statement = preparar(sql, valores, Statement.NO_GENERATED_KEYS)) {
            return statement.executeUpdate();
        }
    }

    /**
     * Executa SQL genérico; true indica resultado tabular, false indica
     * contagem ou ausência de resultado.
     */
    public boolean execute(CharSequence sql, List<?> valores) throws SQLException {
        try (PreparedStatement statement = preparar(sql, valores, Statement.NO_GENERATED_KEYS)) {
            return statement.execute();
        }
    }

    /**
     * Retorna uma cópia em memória, independente do statement e da conexão.
     */
    public CachedRowSet query(CharSequence sql, List<?> valores) throws SQLException {
        try (PreparedStatement statement = preparar(sql, valores, Statement.NO_GENERATED_KEYS); ResultSet resultado = statement.executeQuery()) {
            CachedRowSet linhas = RowSetProvider.newFactory().createCachedRowSet();
            try {
                linhas.populate(resultado);
                linhas.beforeFirst();
                return linhas;
            } catch (SQLException ex) {
                try {
                    linhas.close();
                } catch (SQLException fechamento) {
                    ex.addSuppressed(fechamento);
                }
                throw ex;
            }
        }
    }

    private PreparedStatement preparar(CharSequence sql, List<?> valores, int chaves) throws SQLException {
        Objects.requireNonNull(sql, "SQL obrigatório.");
        Objects.requireNonNull(valores, "Lista de valores obrigatória.");
        if (getC() == null || getC().isClosed()) {
            throw new SQLException("Conexão não está aberta.");
        }
        PreparedStatement statement = getC().prepareStatement(sql.toString(), chaves);
        try {
            for (int i = 0; i < valores.size(); i++) {
                statement.setObject(i + 1, valores.get(i));
            }
            return statement;
        } catch (SQLException | RuntimeException ex) {
            try {
                statement.close();
            } catch (SQLException fechamento) {
                ex.addSuppressed(fechamento);
            }
            throw ex;
        }
    }

    // GETs AND SETs
    public String getLocal() {
        return local;
    }

    public void setLocal(String local) {
        this.local = local;
    }

    public String getUser() {
        return user;
    }

    public void setUser(String user) {
        this.user = user;
    }

    public String getSenha() {
        return senha;
    }

    public void setSenha(String senha) {
        this.senha = senha;
    }

    public Connection getC() {
        return c;
    }

    public void setC(Connection c) {
        this.c = c;
    }

    public Statement getStatment() {
        return statment;
    }

    public void setStatment(Statement statment) {
        this.statment = statment;
    }

    public String getStr_conexao() {
        return str_conexao;
    }

    public void setStr_conexao(String str_conexao) {
        this.str_conexao = str_conexao;
    }

    public String getDriverjdbc() {
        return driverjdbc;
    }

    public void setDriverjdbc(String driverjdbc) {
        this.driverjdbc = driverjdbc;
    }

}
