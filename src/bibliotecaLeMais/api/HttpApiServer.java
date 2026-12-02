package bibliotecaLeMais.api;

import bibliotecaLeMais.api.http.ApiRequest;
import bibliotecaLeMais.api.http.ApiResponse;
import bibliotecaLeMais.api.json.ApiJson;
import bibliotecaLeMais.api.route.ApiRouter;
import bibliotecaLeMais.service.AuthService;
import bibliotecaLeMais.service.EmprestimoService;
import bibliotecaLeMais.service.LivroService;
import bibliotecaLeMais.service.ReservaService;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class HttpApiServer implements AutoCloseable {
    private final HttpServer server;
    private final ApiRouter router;
    private final Path frontendDirectory;

    public HttpApiServer(AuthService authService, LivroService livroService,
                         EmprestimoService emprestimoService, ReservaService reservaService,
                         int port) throws IOException {
        router = new ApiRouter(authService, livroService, emprestimoService, reservaService);
        frontendDirectory = Path.of(System.getProperty("biblioteca.frontend.dir",
                Path.of("src", "bibliotecaLeMais", "view", "frontend").toString()))
                .toAbsolutePath().normalize();
        server = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), port), 0);
        server.createContext("/api", this::tratarRequisicao);
        server.createContext("/", this::servirFrontend);
    }

    public void iniciar() {
        server.start();
    }

    public int getPort() {
        return server.getAddress().getPort();
    }

    @Override
    public void close() {
        server.stop(0);
    }

    private void tratarRequisicao(HttpExchange exchange) throws IOException {
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type, Authorization");
        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
            return;
        }

        try {
            ApiResponse resposta = router.encaminhar(exchange.getRequestMethod(),
                    exchange.getRequestURI().getPath(), ApiRequest.lerParametros(exchange));
            enviar(exchange, resposta.status(), resposta.corpo());
        } catch (IllegalArgumentException e) {
            enviar(exchange, 400, ApiJson.erro(e.getMessage()));
        } catch (IllegalStateException e) {
            enviar(exchange, 409, ApiJson.erro(e.getMessage()));
        } catch (RuntimeException e) {
            enviar(exchange, 500, ApiJson.erro("Erro interno ao processar a solicitação."));
        }
    }

    private void enviar(HttpExchange exchange, int status, String corpo) throws IOException {
        byte[] conteudo = corpo.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(status, conteudo.length);
        exchange.getResponseBody().write(conteudo);
        exchange.close();
    }

    private void servirFrontend(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())
                && !"HEAD".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.getResponseHeaders().set("Allow", "GET, HEAD");
            exchange.sendResponseHeaders(405, -1);
            exchange.close();
            return;
        }

        String caminho = exchange.getRequestURI().getPath();
        Path arquivo = frontendDirectory.resolve("." + caminho).normalize();
        if (!arquivo.startsWith(frontendDirectory)) {
            exchange.sendResponseHeaders(403, -1);
            exchange.close();
            return;
        }
        if (Files.isDirectory(arquivo)) {
            arquivo = arquivo.resolve("index.html");
        }
        if (!Files.isRegularFile(arquivo)) {
            exchange.sendResponseHeaders(404, -1);
            exchange.close();
            return;
        }

        byte[] conteudo = Files.readAllBytes(arquivo);
        exchange.getResponseHeaders().set("Content-Type", tipoConteudo(arquivo));
        exchange.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        if ("HEAD".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.getResponseHeaders().set("Content-Length", String.valueOf(conteudo.length));
            exchange.sendResponseHeaders(200, -1);
        } else {
            exchange.sendResponseHeaders(200, conteudo.length);
            exchange.getResponseBody().write(conteudo);
        }
        exchange.close();
    }

    private String tipoConteudo(Path arquivo) {
        String nome = arquivo.getFileName().toString().toLowerCase(java.util.Locale.ROOT);
        if (nome.endsWith(".html")) return "text/html; charset=UTF-8";
        if (nome.endsWith(".css")) return "text/css; charset=UTF-8";
        if (nome.endsWith(".js")) return "text/javascript; charset=UTF-8";
        if (nome.endsWith(".png")) return "image/png";
        if (nome.endsWith(".jpg") || nome.endsWith(".jpeg")) return "image/jpeg";
        if (nome.endsWith(".svg")) return "image/svg+xml";
        if (nome.endsWith(".ico")) return "image/x-icon";
        return "application/octet-stream";
    }
}