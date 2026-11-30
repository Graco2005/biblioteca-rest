package catalogo;

import api.DadosLivro;
import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.NoSuchElementException;
import model.Livro;

// REST (2.2): traduz método e URL em uma operação do serviço.
// Esta camada cuida de HTTP e JSON. A regra de cadastro está em LivroService.
final class LivroRestController implements HttpHandler {
    private final LivroService service;
    private final Gson json = new Gson();

    LivroRestController(LivroService service) {
        this.service = service;
    }

    @Override
    public void handle(HttpExchange troca) throws IOException {
        adicionarCors(troca);
        if ("OPTIONS".equalsIgnoreCase(troca.getRequestMethod())) {
            troca.sendResponseHeaders(204, -1);
            troca.close();
            return;
        }
        try {
            String caminho = troca.getRequestURI().getPath();
            if (caminho.equals("/livros") || caminho.equals("/livros/")) {
                colecao(troca);
            } else if (caminho.matches("/livros/[0-9]+")) {
                int id = Integer.parseInt(caminho.substring("/livros/".length()));
                item(troca, id);
            } else {
                erro(troca, 404, "Rota não encontrada.");
            }
        } catch (JsonParseException e) {
            erro(troca, 400, "JSON inválido.");
        } catch (NumberFormatException e) {
            erro(troca, 400, "ID inválido.");
        } catch (IllegalArgumentException e) {
            erro(troca, 400, e.getMessage());
        } catch (NoSuchElementException e) {
            erro(troca, 404, e.getMessage());
        } finally {
            troca.close();
        }
    }

    private void colecao(HttpExchange troca) throws IOException {
        switch (troca.getRequestMethod()) {
            case "GET" -> responder(troca, 200, service.listar());
            case "POST" -> {
                Livro livro = service.criar(lerNome(troca));
                troca.getResponseHeaders().set("Location", "/livros/" + livro.getId());
                responder(troca, 201, livro);
            }
            default -> metodoInvalido(troca, "GET, POST");
        }
    }

    private void item(HttpExchange troca, int id) throws IOException {
        switch (troca.getRequestMethod()) {
            case "GET" -> responder(troca, 200, service.buscar(id));
            case "PUT" -> responder(troca, 200, service.atualizar(id, lerNome(troca)));
            case "DELETE" -> {
                service.excluir(id);
                troca.sendResponseHeaders(204, -1);
            }
            default -> metodoInvalido(troca, "GET, PUT, DELETE");
        }
    }

    private String lerNome(HttpExchange troca) throws IOException {
        String corpo = new String(troca.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        DadosLivro dados = json.fromJson(corpo, DadosLivro.class);
        return dados == null ? null : dados.nome();
    }

    private void metodoInvalido(HttpExchange troca, String permitidos) throws IOException {
        troca.getResponseHeaders().set("Allow", permitidos);
        erro(troca, 405, "Método não permitido.");
    }

    private void erro(HttpExchange troca, int status, String mensagem) throws IOException {
        responder(troca, status, Map.of("erro", mensagem));
    }

    private void adicionarCors(HttpExchange troca) {
        troca.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        troca.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        troca.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type, Accept");
    }

    private void responder(HttpExchange troca, int status, Object dados) throws IOException {
        byte[] corpo = json.toJson(dados).getBytes(StandardCharsets.UTF_8);
        troca.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        troca.sendResponseHeaders(status, corpo.length);
        troca.getResponseBody().write(corpo);
    }
}
