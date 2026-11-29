package io.github.nataliafurlan.buildbase.config;

import io.github.nataliafurlan.buildbase.db.DatabaseConnection;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Properties;

public final class ConfiguracaoBanco {

    private final Ambiente ambiente;
    private final String host;
    private final String porta;
    private final String banco;
    private final String usuario;
    private final String senha;

    private ConfiguracaoBanco(Ambiente ambiente, String host, String porta,
            String banco, String usuario, String senha) {
        this.ambiente = ambiente;
        this.host = host;
        this.porta = porta;
        this.banco = banco;
        this.usuario = usuario;
        this.senha = senha;
    }

    public static ConfiguracaoBanco carregar() {
        return carregar(System.getenv(), Path.of(".env.local"));
    }

    static ConfiguracaoBanco carregar(Map<String, String> variaveis, Path arquivoLocal) {
        Ambiente ambiente = Ambiente.identificar(variaveis);
        Properties locais = new Properties();
        
        // PROD nunca lê o arquivo de desenvolvimento.
        if (ambiente == Ambiente.LOCAL && Files.exists(arquivoLocal)) {
            try (Reader reader = Files.newBufferedReader(arquivoLocal, StandardCharsets.UTF_8)) {
                locais.load(reader);
            } catch (IOException e) {
                throw new IllegalStateException("Não foi possível ler .env.local.", e);
            }
        }
        
        String bancoPadrao = switch (ambiente) {
            case LOCAL ->
                "buildbase_local";
            case PROD ->
                "buildbase";
        };
        
        String host = valor(variaveis, locais, "BUILDBASE_DB_HOST", "127.0.0.1");
        String porta = valor(variaveis, locais, "BUILDBASE_DB_PORT", "5432");
        String banco = valor(variaveis, locais, "BUILDBASE_DB_NAME", bancoPadrao);
        String usuario = valor(variaveis, locais, "BUILDBASE_DB_USER", "buildbase_app");
        String senha = valor(variaveis, locais, "BUILDBASE_DB_PASSWORD", "");
        if (host.isBlank() || banco.isBlank() || usuario.isBlank() || senha.isBlank()) {
            throw new IllegalStateException("Preencha host, banco, usuário e BUILDBASE_DB_PASSWORD para " + ambiente + ".");
        }
        try {
            int numero = Integer.parseInt(porta);
            if (numero < 1 || numero > 65535) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("BUILDBASE_DB_PORT deve estar entre 1 e 65535.");
        }
        return new ConfiguracaoBanco(ambiente, host, porta, banco, usuario, senha);
    }

    private static String valor(Map<String, String> variaveis, Properties locais, String chave, String padrao) {
        return variaveis.getOrDefault(chave, locais.getProperty(chave, padrao));
    }

    // Cria a configuração da conexão; conect() continua sendo chamado explicitamente.
    public DatabaseConnection criarConexao() {
        return new DatabaseConnection("PostgreSql", host, porta, banco, usuario, senha);
    }

    public Ambiente getAmbiente() {
        return ambiente;
    }

    public String getHost() {
        return host;
    }

    public String getPorta() {
        return porta;
    }

    public String getBanco() {
        return banco;
    }

    public String getUsuario() {
        return usuario;
    }
}
