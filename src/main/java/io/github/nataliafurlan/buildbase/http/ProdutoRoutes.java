package io.github.nataliafurlan.buildbase.http;

import com.fasterxml.jackson.databind.*;
import com.sun.net.httpserver.*;
import io.github.nataliafurlan.buildbase.model.*;
import io.github.nataliafurlan.buildbase.repository.*;
import io.github.nataliafurlan.buildbase.service.*;
import java.io.IOException;
import java.sql.*;
import java.util.Map;

/** Rotas CRUD; cada requisição usa e fecha sua própria conexão. */
public final class ProdutoRoutes {
    @FunctionalInterface
    public interface ConnectionFactory {
        Connection abrir() throws SQLException;
    }

    private static final ObjectMapper JSON = new ObjectMapper()
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);
    private final ConnectionFactory conexoes;

    public ProdutoRoutes(ConnectionFactory conexoes) {
        this.conexoes = conexoes;
    }

    public void registrar(HttpServer server) {
        server.createContext("/produtos", e -> atender(e, "/produtos", false));
        server.createContext("/produto-tipos", e -> atender(e, "/produto-tipos", true));
    }

    private void atender(HttpExchange e, String base, boolean tipo) throws IOException {
        try {
            String path = e.getRequestURI().getPath();
            boolean colecao = path.equals(base) || path.equals(base + "/");
            long id = 0;
            if (!colecao) {
                if (!path.startsWith(base + "/") || !path.substring(base.length() + 1).matches("[0-9]+")) {
                    responder(e, 404, Map.of("erro", "Rota não encontrada."));
                    return;
                }
                try {
                    id = Long.parseLong(path.substring(base.length() + 1));
                } catch (NumberFormatException ex) {
                    throw new IllegalArgumentException("Identificador inválido.");
                }
                if (id <= 0) throw new IllegalArgumentException("Identificador deve ser positivo.");
            }
            String metodo = e.getRequestMethod();
            String permitidos = colecao ? "GET, POST" : "GET, PUT, DELETE";
            if (!(colecao ? metodo.equals("GET") || metodo.equals("POST")
                    : metodo.equals("GET") || metodo.equals("PUT") || metodo.equals("DELETE"))) {
                e.getResponseHeaders().set("Allow", permitidos);
                responder(e, 405, Map.of("erro", "Método não permitido."));
                return;
            }
            Object entrada = null;
            if (metodo.equals("POST") || metodo.equals("PUT")) {
                String contentType = e.getRequestHeaders().getFirst("Content-Type");
                if (contentType == null || !contentType.split(";", 2)[0].trim().equalsIgnoreCase("application/json")) {
                    responder(e, 415, Map.of("erro", "Use Content-Type application/json."));
                    return;
                }
                byte[] bytes = e.getRequestBody().readNBytes(65537);
                if (bytes.length > 65536) {
                    responder(e, 413, Map.of("erro", "Corpo excede 64 KiB."));
                    return;
                }
                JsonNode body;
                try { body = JSON.readTree(bytes); }
                catch (IOException ex) { throw new IllegalArgumentException("JSON inválido."); }
                if (body == null || !body.isObject()) throw new IllegalArgumentException("Informe um objeto JSON.");
                String chave = tipo ? "idProdutoTipo" : "idProduto";
                if (body.has(chave) && numero(body, chave) != (colecao ? 0 : id)) {
                    throw new IllegalArgumentException("Identificador do corpo difere da rota.");
                }
                entrada = tipo
                        ? new ProdutoTipo(id, texto(body, "nome", false), texto(body, "ativo", false))
                        : new Produto(id, texto(body, "nome", false), texto(body, "descricao", true),
                                numero(body, "idProdutoTipo"), texto(body, "unidade", false),
                                decimal(body, "preco"), decimal(body, "custo"), texto(body, "codigo", false));
            }
            try (Connection c = conexoes.abrir()) {
                var tipos = new ProdutoTipoService(new ProdutoTipoRepository(c));
                var produtos = new ProdutoService(new ProdutoRepository(c));
                switch (metodo) {
                    case "GET" -> {
                        Object resultado = colecao ? (tipo ? tipos.listar() : produtos.listar())
                                : (tipo ? tipos.buscarPorId(id).orElse(null) : produtos.buscarPorId(id).orElse(null));
                        responder(e, resultado == null ? 404 : 200,
                                resultado == null ? Map.of("erro", "Registro não encontrado.") : resultado);
                    }
                    case "POST" -> {
                        Object criado = tipo ? tipos.cadastrar((ProdutoTipo) entrada) : produtos.cadastrar((Produto) entrada);
                        long novoId = tipo ? ((ProdutoTipo) criado).getIdProdutoTipo() : ((Produto) criado).getIdProduto();
                        e.getResponseHeaders().set("Location", base + "/" + novoId);
                        responder(e, 201, criado);
                    }
                    case "PUT", "DELETE" -> {
                        boolean ok = metodo.equals("PUT")
                                ? (tipo ? tipos.atualizar((ProdutoTipo) entrada) : produtos.atualizar((Produto) entrada))
                                : (tipo ? tipos.excluir(id) : produtos.excluir(id));
                        responder(e, ok ? 204 : 404, ok ? null : Map.of("erro", "Registro não encontrado."));
                    }
                    default -> throw new IllegalStateException("Método inesperado.");
                }
            }
        } catch (IllegalArgumentException ex) {
            responder(e, 400, Map.of("erro", ex.getMessage()));
        } catch (SQLException ex) {
            String estado = ex.getSQLState();
            int status = "23505".equals(estado) || "23503".equals(estado) ? 409
                    : "23514".equals(estado) || "23502".equals(estado) || "22003".equals(estado) ? 400 : 500;
            responder(e, status, Map.of("erro", status == 409 ? "Registro duplicado ou vínculo impede a operação."
                    : status == 400 ? "Dados inválidos." : "Não foi possível acessar o banco."));
        } catch (RuntimeException ex) {
            responder(e, 500, Map.of("erro", "Erro interno."));
        } finally {
            e.close();
        }
    }

    private static String texto(JsonNode body, String campo, boolean opcional) {
        JsonNode valor = body.get(campo);
        if (opcional && (valor == null || valor.isNull())) return null;
        if (valor == null || !valor.isTextual()) throw new IllegalArgumentException(campo + " deve ser texto.");
        return valor.textValue();
    }

    private static long numero(JsonNode body, String campo) {
        JsonNode valor = body.get(campo);
        if (valor == null || !valor.isIntegralNumber() || !valor.canConvertToLong())
            throw new IllegalArgumentException(campo + " deve ser inteiro.");
        return valor.longValue();
    }

    private static double decimal(JsonNode body, String campo) {
        JsonNode valor = body.get(campo);
        if (valor == null || !valor.isNumber() || !Double.isFinite(valor.doubleValue()))
            throw new IllegalArgumentException(campo + " deve ser número finito.");
        return valor.doubleValue();
    }

    private static void responder(HttpExchange e, int status, Object body) throws IOException {
        e.getResponseHeaders().set("Cache-Control", "no-store");
        if (status == 204) { e.sendResponseHeaders(status, -1); return; }
        byte[] bytes = JSON.writeValueAsBytes(body);
        e.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        e.sendResponseHeaders(status, bytes.length);
        e.getResponseBody().write(bytes);
    }
}
