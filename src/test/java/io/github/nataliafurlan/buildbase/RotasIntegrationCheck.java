package io.github.nataliafurlan.buildbase;

import com.sun.net.httpserver.HttpServer;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.nataliafurlan.buildbase.config.*;
import io.github.nataliafurlan.buildbase.http.ProdutoRoutes;
import java.net.*;
import java.net.http.*;
import java.nio.file.*;
import java.sql.*;
import java.lang.reflect.*;

/** Executar explicitamente em LOCAL; usa apenas tabelas temporárias e rollback. */
public class RotasIntegrationCheck {
    static final HttpClient CLIENT = HttpClient.newHttpClient();
    static String base;
    static String request(String method, String path, String body, int expected) throws Exception {
        var builder = HttpRequest.newBuilder(URI.create(base + path));
        if (body != null) builder.header("Content-Type", "application/json");
        var response = CLIENT.send(builder.method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != expected) throw new AssertionError(method + " " + path + ": " + response.statusCode() + " " + response.body());
        return response.body();
    }
    public static void main(String[] args) throws Exception {
        var config = ConfiguracaoBanco.carregar();
        if (config.getAmbiente() != Ambiente.LOCAL) throw new IllegalStateException("Somente LOCAL.");
        var db = config.criarConexao();
        try (var c = DriverManager.getConnection(db.getStr_conexao(), db.getUser(), db.getSenha())) {
            c.setAutoCommit(false);
            var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            try {
                String sql = Files.readString(Path.of(args.length == 0 ? "scripts/sql/001_produtos.sql" : args[0]))
                        .replace("BEGIN;", "").replace("COMMIT;", "").replace("CREATE TABLE", "CREATE TEMP TABLE");
                try (var st = c.createStatement()) { st.execute(sql); st.execute("SET LOCAL search_path TO pg_temp"); }
                // A sessão única mantém as tabelas temporárias entre requisições sequenciais.
                Connection proxy = (Connection) java.lang.reflect.Proxy.newProxyInstance(Connection.class.getClassLoader(), new Class[]{Connection.class}, (obj, method, values) -> {
                    if (method.getName().equals("close")) return null;
                    try { return method.invoke(c, values); } catch (InvocationTargetException ex) { throw ex.getCause(); }
                });
                new ProdutoRoutes(() -> proxy).registrar(server);
                server.start();
                base = "http://127.0.0.1:" + server.getAddress().getPort();
                request("GET", "/produtos", null, 200);
                request("PATCH", "/produtos", null, 405);
                request("GET", "/produtosXYZ", null, 404);
                request("GET", "/produtos/0", null, 400);
                request("POST", "/produtos", "{", 400);
                request("POST", "/produtos", "{}", 400);
                request("POST", "/produto-tipos", "{\"nome\":\"Material\",\"ativo\":\"X\"}", 400);
                var json = new ObjectMapper();
                String tipo = request("POST", "/produto-tipos", "{\"nome\":\"Material\",\"ativo\":\"S\"}", 201);
                long tid = json.readTree(tipo).get("idProdutoTipo").longValue();
                request("GET", "/produto-tipos/" + tid, null, 200);
                request("PUT", "/produto-tipos/" + tid, "{\"nome\":\"Materiais\",\"ativo\":\"S\"}", 204);
                String produto = "{\"nome\":\"Cimento\",\"idProdutoTipo\":" + tid + ",\"unidade\":\"SC\",\"preco\":35.5,\"custo\":20,\"codigo\":\"CIM-01\"}";
                String criado = request("POST", "/produtos", produto, 201);
                long pid = json.readTree(criado).get("idProduto").longValue();
                request("GET", "/produtos/" + pid, null, 200);
                request("PUT", "/produtos/" + pid, produto.replace("Cimento", "Cimento atualizado"), 204);
                if (!request("GET", "/produtos/" + pid, null, 200).contains("atualizado")) throw new AssertionError();
                var save = c.setSavepoint();
                request("POST", "/produtos", produto, 409); c.rollback(save);
                save = c.setSavepoint();
                request("DELETE", "/produto-tipos/" + tid, null, 409); c.rollback(save);
                request("DELETE", "/produtos/" + pid, null, 204);
                request("GET", "/produtos/" + pid, null, 404);
                request("PUT", "/produtos/" + pid, produto, 404);
                request("DELETE", "/produtos/" + pid, null, 404);
                request("DELETE", "/produto-tipos/" + tid, null, 204);
                request("GET", "/produto-tipos/" + tid, null, 404);
                System.out.println("Rotas HTTP: CRUD, validações, conflitos e registros ausentes OK.");
            } finally { server.stop(0); c.rollback(); }
        }
    }
}
