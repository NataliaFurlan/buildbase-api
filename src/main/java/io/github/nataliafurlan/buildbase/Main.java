package io.github.nataliafurlan.buildbase;

import com.sun.net.httpserver.HttpServer;
import io.github.nataliafurlan.buildbase.http.ProdutoRoutes;
import io.github.nataliafurlan.buildbase.config.ConfiguracaoBanco;
import java.sql.DriverManager;
import io.github.nataliafurlan.buildbase.config.Ambiente;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

public class Main {
    public static void main(String[] args) throws IOException {
        Ambiente ambiente = Ambiente.atual();
        System.out.println("Ambiente: " + ambiente);
        String host = System.getenv().getOrDefault("BUILDBASE_HTTP_HOST", "0.0.0.0");
        int port = Integer.parseInt(System.getenv().getOrDefault("BUILDBASE_HTTP_PORT", "8080"));
        String release = System.getenv().getOrDefault("BUILDBASE_RELEASE", "local");
        HttpServer server = HttpServer.create(new InetSocketAddress(host, port), 0);
        server.createContext("/health", exchange -> {
            try {
                if (!"/health".equals(exchange.getRequestURI().getPath())) {
                    exchange.sendResponseHeaders(404, -1);
                    return;
                }
                if (!"GET".equals(exchange.getRequestMethod())) {
                    exchange.getResponseHeaders().set("Allow", "GET");
                    exchange.sendResponseHeaders(405, -1);
                    return;
                }
                byte[] body = "{\"status\":\"UP\"}".getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
                exchange.getResponseHeaders().set("Cache-Control", "no-store");
                exchange.getResponseHeaders().set("X-Buildbase-Release", release);
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
            } finally {
                exchange.close();
            }
        });
        new ProdutoRoutes(() -> {
            var banco = ConfiguracaoBanco.carregar().criarConexao();
            return DriverManager.getConnection(banco.getStr_conexao(), banco.getUser(), banco.getSenha());
        }).registrar(server);
        Runtime.getRuntime().addShutdownHook(new Thread(() -> server.stop(1)));
        server.start();
        System.out.printf("Buildbase API: http://%s:%d/health (release %s)%n", host, port, release);
    }
}
