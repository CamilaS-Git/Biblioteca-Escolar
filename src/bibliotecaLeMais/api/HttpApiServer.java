package bibliotecaLeMais.api;

import bibliotecaLeMais.api.http.ApiRequest;
import bibliotecaLeMais.api.http.ApiResponse;
import bibliotecaLeMais.api.http.DemoPageHandler;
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

public class HttpApiServer implements AutoCloseable {
    private final HttpServer server;
    private final ApiRouter router;

    public HttpApiServer(AuthService authService, LivroService livroService,
                         EmprestimoService emprestimoService, ReservaService reservaService,
                         int port) throws IOException {
        router = new ApiRouter(authService, livroService, emprestimoService, reservaService);
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 0);
        server.createContext("/api", this::tratarRequisicao);
        server.createContext("/", new DemoPageHandler());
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
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, DELETE, OPTIONS");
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
}