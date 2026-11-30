package catalogo;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

// MICROSSERVIÇO (2.1): este main inicia um processo independente da interface web.
// Ele é dono dos livros e atende à API REST em /livros, além de servir a pasta web/.
public class CatalogoApplication {
    private static final Map<String, String> MIME_TYPES = Map.of(
            ".html", "text/html; charset=utf-8",
            ".css", "text/css; charset=utf-8",
            ".js", "application/javascript; charset=utf-8"
    );

    public static void main(String[] args) throws IOException {
        String portaEnv = System.getenv("PORT");
        int porta = Integer.parseInt(portaEnv != null && !portaEnv.isBlank()
                ? portaEnv
                : System.getProperty("catalogo.porta", "8081"));
        String host = System.getProperty("catalogo.host", "0.0.0.0");

        HttpServer servidor = HttpServer.create(new InetSocketAddress(host, porta), 0);
        LivroService service = new LivroService(new LivroRepository());
        servidor.createContext("/livros", new LivroRestController(service));
        servidor.createContext("/", CatalogoApplication::servirWeb);
        servidor.start();

        int portaReal = servidor.getAddress().getPort();
        System.out.println("Interface web em http://127.0.0.1:" + portaReal + "/");
        System.out.println("API do catálogo em http://127.0.0.1:" + portaReal + "/livros");
        System.out.println("Mantenha esta janela aberta. Ctrl+C encerra o serviço.");
    }

    private static void servirWeb(HttpExchange troca) throws IOException {
        try {
            if (!"GET".equalsIgnoreCase(troca.getRequestMethod())) {
                troca.sendResponseHeaders(405, -1);
                return;
            }
            String caminho = troca.getRequestURI().getPath();
            String arquivo = "/".equals(caminho) ? "index.html" : caminho.replaceFirst("^/+", "");
            Path raiz = Path.of("web").toAbsolutePath().normalize();
            Path alvo = raiz.resolve(arquivo).normalize();
            if (!alvo.startsWith(raiz) || !Files.isRegularFile(alvo)) {
                troca.sendResponseHeaders(404, -1);
                return;
            }
            String tipo = MIME_TYPES.entrySet().stream()
                    .filter(e -> arquivo.endsWith(e.getKey()))
                    .map(Map.Entry::getValue)
                    .findFirst()
                    .orElse("application/octet-stream");
            byte[] conteudo = Files.readAllBytes(alvo);
            troca.getResponseHeaders().set("Content-Type", tipo);
            troca.sendResponseHeaders(200, conteudo.length);
            troca.getResponseBody().write(conteudo);
        } finally {
            troca.close();
        }
    }
}
